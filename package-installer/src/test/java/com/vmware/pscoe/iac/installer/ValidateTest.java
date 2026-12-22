/*
 * #%L
 * installer
 * %%
 * Copyright (C) 2023 VMware
 * %%
 * Build Tools for VMware Aria
 * Copyright 2023 VMware, Inc.
 * 
 * This product is licensed to you under the BSD-2 license (the "License"). You may not use this product except in compliance with the BSD-2 License.  
 * 
 * This product may include a number of subcomponents with separate copyright notices and license terms. Your use of these subcomponents is subject to the terms and conditions of the subcomponent's license, as noted in the LICENSE file.
 * #L%
 */
package com.vmware.pscoe.iac.installer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyStore;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import com.vmware.pscoe.iac.artifact.common.rest.RestClientFactory;

class ValidateTest {

    private static final char[] STORE_PASS = "changeit".toCharArray();

    @TempDir
    Path tempDir;

    private SSLSocketFactory originalSocketFactory;
    private HostnameVerifier originalHostnameVerifier;
    private HttpsServer server;
    private final AtomicBoolean requestReceived = new AtomicBoolean(false);
    private final AtomicReference<String> capturedAuthHeader = new AtomicReference<>();

    @BeforeEach
    void setUp() {
        originalSocketFactory = HttpsURLConnection.getDefaultSSLSocketFactory();
        originalHostnameVerifier = HttpsURLConnection.getDefaultHostnameVerifier();
        System.clearProperty(RestClientFactory.IGNORE_SSL_CERTIFICATE_VERIFICATION);
        System.clearProperty(RestClientFactory.IGNORE_SSL_HOSTNAME_VERIFICATION);
        requestReceived.set(false);
        capturedAuthHeader.set(null);
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
        HttpsURLConnection.setDefaultSSLSocketFactory(originalSocketFactory);
        HttpsURLConnection.setDefaultHostnameVerifier(originalHostnameVerifier);
        System.clearProperty(RestClientFactory.IGNORE_SSL_CERTIFICATE_VERIFICATION);
        System.clearProperty(RestClientFactory.IGNORE_SSL_HOSTNAME_VERIFICATION);
    }

    @Test
    void testRejectsUntrustedCertByDefaultWithoutTransmittingSecrets() throws Exception {
        Path ksPath = generateKeyStore("untrusted.p12", "CN=untrusted-wrong-domain.invalid", null);
        int port = startHttpsServer(ksPath);

        String accessToken = Validate.token("127.0.0.1", port, "QA_SYNTHETIC_REFRESH_TOKEN", null);
        assertNull(accessToken);
        assertFalse(requestReceived.get(), "Refresh token must not be transmitted over untrusted TLS");

        Validate.ProjectAndOrg org = Validate.getOrgFromId(hostProps(port), "QA_SYNTHETIC_ARIA_BEARER_TOKEN",
                "org-prod-01");
        assertNull(org.org);
        assertFalse(requestReceived.get(), "Bearer token must not be transmitted over untrusted TLS");
        assertNull(capturedAuthHeader.get());
    }

    @Test
    void testRejectsHostnameMismatchWhenOnlyCertVerificationIgnored() throws Exception {
        Path ksPath = generateKeyStore("wrong-host.p12", "CN=untrusted-wrong-domain.invalid", null);
        int port = startHttpsServer(ksPath);

        System.setProperty(RestClientFactory.IGNORE_SSL_CERTIFICATE_VERIFICATION, "true");
        System.setProperty(RestClientFactory.IGNORE_SSL_HOSTNAME_VERIFICATION, "false");

        String accessToken = Validate.token("127.0.0.1", port, "QA_SYNTHETIC_REFRESH_TOKEN", null);
        assertNull(accessToken);
        assertFalse(requestReceived.get(), "RFC 2818 hostname check must block mismatched certificate");
    }

    @Test
    void testAllowsSelfSignedWhenExplicitlyOptedIn() throws Exception {
        Path ksPath = generateKeyStore("optin.p12", "CN=untrusted-wrong-domain.invalid", null);
        int port = startHttpsServer(ksPath);

        System.setProperty(RestClientFactory.IGNORE_SSL_CERTIFICATE_VERIFICATION, "true");
        System.setProperty(RestClientFactory.IGNORE_SSL_HOSTNAME_VERIFICATION, "true");

        String accessToken = Validate.token("127.0.0.1", port, "QA_SYNTHETIC_REFRESH_TOKEN", null);
        assertEquals("VALIDATED_IAAS_TOKEN", accessToken);

        Validate.ProjectAndOrg org = Validate.getOrgFromId(hostProps(port), "QA_SYNTHETIC_ARIA_BEARER_TOKEN",
                "org-prod-01");
        assertEquals("ProdOrg", org.org);
        assertEquals("Bearer QA_SYNTHETIC_ARIA_BEARER_TOKEN", capturedAuthHeader.get());
    }

    @Test
    void testSucceedsWithTrustedCustomCaAndMatchingSanByDefault() throws Exception {
        Path ksPath = generateKeyStore("trusted.p12", "CN=127.0.0.1", "SAN=IP:127.0.0.1,DNS:localhost");
        int port = startHttpsServer(ksPath);

        KeyStore trustStore = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(ksPath)) {
            trustStore.load(in, STORE_PASS);
        }
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(trustStore);
        SSLContext trustedContext = SSLContext.getInstance("TLS");
        trustedContext.init(null, tmf.getTrustManagers(), null);
        HttpsURLConnection.setDefaultSSLSocketFactory(trustedContext.getSocketFactory());

        String accessToken = Validate.token("127.0.0.1", port, "QA_SYNTHETIC_REFRESH_TOKEN", null);
        assertEquals("VALIDATED_IAAS_TOKEN", accessToken);
        assertTrue(requestReceived.get());
    }

    @Test
    void testExchangesVidmRefreshTokenForAccessToken() throws Exception {
        Path ksPath = generateKeyStore("vidm-token.p12", "CN=untrusted-wrong-domain.invalid", null);
        int port = startHttpsServer(ksPath);
        System.setProperty(RestClientFactory.IGNORE_SSL_CERTIFICATE_VERIFICATION, "true");
        System.setProperty(RestClientFactory.IGNORE_SSL_HOSTNAME_VERIFICATION, "true");

        String accessToken = Validate.vrangToken("127.0.0.1", port, "QA_SYNTHETIC_REFRESH_TOKEN", null);

        assertEquals("VALIDATED_VIDM_ACCESS_TOKEN", accessToken);
        assertTrue(requestReceived.get());
    }

    private Properties hostProps(int port) {
        Properties props = new Properties();
        props.setProperty("vrang_host", "127.0.0.1");
        props.setProperty("vrang_port", Integer.toString(port));
        return props;
    }

    private Path generateKeyStore(String fileName, String dname, String sanExt) throws Exception {
        Path ksPath = tempDir.resolve(fileName);
        String keytoolBin = Paths.get(System.getProperty("java.home"), "bin", "keytool").toString();
        ProcessBuilder pb = sanExt == null
                ? new ProcessBuilder(keytoolBin, "-genkeypair", "-alias", "server", "-keyalg", "RSA",
                        "-keysize", "2048", "-storetype", "PKCS12", "-keystore", ksPath.toString(),
                        "-storepass", "changeit", "-dname", dname, "-validity", "1")
                : new ProcessBuilder(keytoolBin, "-genkeypair", "-alias", "server", "-keyalg", "RSA",
                        "-keysize", "2048", "-storetype", "PKCS12", "-keystore", ksPath.toString(),
                        "-storepass", "changeit", "-dname", dname, "-ext", sanExt, "-validity", "1");
        pb.redirectErrorStream(true);
        Process proc = pb.start();
        String output = new String(proc.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        int exit = proc.waitFor();
        assertEquals(0, exit, "keytool failed: " + output);
        return ksPath;
    }

    private int startHttpsServer(Path ksPath) throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(ksPath)) {
            ks.load(in, STORE_PASS);
        }
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(ks, STORE_PASS);
        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(kmf.getKeyManagers(), null, null);

        server = HttpsServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setHttpsConfigurator(new HttpsConfigurator(sslContext));
        server.createContext("/iaas/api/login", exchange -> {
            requestReceived.set(true);
            byte[] body = "{\"token\":\"VALIDATED_IAAS_TOKEN\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.createContext("/csp/gateway/am/api/auth/api-tokens/authorize", exchange -> {
            requestReceived.set(true);
            byte[] body = "{\"access_token\":\"VALIDATED_VIDM_ACCESS_TOKEN\"}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.createContext("/csp/gateway/am/api/orgs/org-prod-01", exchange -> {
            requestReceived.set(true);
            capturedAuthHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] body = "{\"name\":\"ProdOrg\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();
        return server.getAddress().getPort();
    }
}