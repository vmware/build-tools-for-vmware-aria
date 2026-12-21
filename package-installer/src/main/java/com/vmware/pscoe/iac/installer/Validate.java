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

import org.beryx.textio.TextIO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.net.ssl.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import com.vmware.pscoe.iac.artifact.common.rest.RestClientFactory;
import com.vmware.pscoe.iac.artifact.vcf.automation.configuration.VcfAutoConfiguration;

public final class Validate {

	private static final int DEFAULT_TIMEOUT = 5000;
	private static final int MAX_PORT_NUMBER = 0x00FFFF;

	private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

	private Validate() {
	}

	public static boolean host(String host, TextIO input) {
		try {
			InetAddress inet = InetAddress.getByName(host);
			input.getTextTerminal()
					.println("  Using: " + inet.getHostName() + " with address: " + inet.getHostAddress());
			return true;
		} catch (UnknownHostException unknown) {
			input.getTextTerminal()
					.println("  WARNING: Unknown host \"" + host + "\" " + unknown.getLocalizedMessage());
			return false;
		}
	}

	public static boolean timeout(String timeout, TextIO input) {
		try {
			Integer.parseInt(timeout);
			return true;
		} catch (NumberFormatException nfe) {
			input.getTextTerminal()
					.println("  WARNING: Unknown value for timeout \"" + timeout + "\" " + nfe.getLocalizedMessage());
			return false;
		}
	}

	public static boolean port(int port, TextIO input) {
		if (port < 0 || port > MAX_PORT_NUMBER) {
			input.getTextTerminal()
					.println("  WARNING: Port " + port + " is outside allowed range: 0 - " + MAX_PORT_NUMBER);
			return false;
		}
		return true;
	}

	public static boolean hostAndPort(String host, int port, TextIO input) {
		try (Socket socket = new Socket(host, port)) {
			return true;
		} catch (IOException e) {
			input.getTextTerminal().println(
					"  WARNING: Cannot open connection to " + host + ":" + port + " : " + e.getLocalizedMessage());
			return false;
		}
	}

	public static boolean isVcfAutomation9(String host, int port, TextIO input) {
		String urlString = "https://" + host + ":" + port + "/vco/api/about";
		try {
			URL url = new URL(urlString);
			HttpsURLConnection https = (HttpsURLConnection) url.openConnection();
			configureSsl(https, null);
			https.setConnectTimeout(DEFAULT_TIMEOUT); // millis
			https.setReadTimeout(DEFAULT_TIMEOUT); // millis
			https.setDoOutput(false);
			https.setDoInput(true);
			https.setRequestMethod("GET");
			https.setRequestProperty("Accept", "application/json");

			int code = https.getResponseCode();
			if (code != HttpURLConnection.HTTP_OK) {
				return false;
			}
			Map<?, ?> response = jsonParse(readFully(https.getInputStream()));
			String version = response == null ? null : "" + response.get("version");
			return version != null && !"null".equals(version) && version.startsWith("9.");
		} catch (IOException | NoSuchAlgorithmException | KeyManagementException e) {
			return false;
		}
	}

	public static String vrang(String csp, int port, String user, String pass, TextIO input) {
		String urlString = "https://" + csp + ":" + port + "/csp/gateway/am/api/login?access_token";
		try {
			URL url = new URL(urlString);
			HttpsURLConnection https = (HttpsURLConnection) (url.openConnection());
			configureSsl(https, null);
			https.setConnectTimeout(DEFAULT_TIMEOUT); // millis
			https.setReadTimeout(DEFAULT_TIMEOUT); // millis
			https.setDoOutput(true);
			https.setDoInput(true);
			https.setRequestMethod("POST");
			https.setRequestProperty("Content-Type", "application/json; utf-8");
			String body = "{ \"username\": \"" + user + "\", \"password\": \"" + pass + "\" }";
			OutputStream out = https.getOutputStream();
			out.write(body.getBytes(StandardCharsets.UTF_8));
			out.flush();
			out.close();

			int code = https.getResponseCode();
			String message = https.getResponseMessage();
			if (code != HttpURLConnection.HTTP_OK) {
				if (input != null) {
					input.getTextTerminal().println("  WARNING: Cannot successfully login with \"" + user
							+ "\" against \"" + url.toString() + "\". " + code + " " + message);
				}
				return null;
			}
			Map<?, ?> response = jsonParse(readFully(https.getInputStream()));
			String refreshToken = "" + response.get("refresh_token");
			return refreshToken;
		} catch (IOException | NoSuchAlgorithmException | KeyManagementException e) {
			if (input != null) {
				input.getTextTerminal()
						.println("  WARNING: Cannot successfully login with \"" + user + "\" against \"" + urlString
								+ "\" : " + e.getClass().getName()
								+ " : " + e.getLocalizedMessage());
			}
			return null;
		}
	}

	public static String vcfa(String csp, int port, String user, String pass, TextIO input) {
		return vcfa(csp, port, user, pass, VcfAutoConfiguration.DEFAULT_AUTH_PROVIDER, input);
	}

	public static String vcfa(String csp, int port, String user, String pass, String authProvider, TextIO input) {
		if (VcfAutoConfiguration.AUTH_PROVIDER_VIDM.equalsIgnoreCase(authProvider)) {
			return vrang(csp, port, user, pass, input);
		}
		if (!VcfAutoConfiguration.AUTH_PROVIDER_VCFA.equalsIgnoreCase(authProvider)) {
			if (input != null) {
				input.getTextTerminal().println("  WARNING: Unsupported VCFA authentication provider '" + authProvider
						+ "'. Choose VCFA or VIDM.");
			}
			return null;
		}

		String urlString = "https://" + csp + ":" + port + "/cloudapi/1.0.0/sessions";
		if (user.toLowerCase().contains("@system")) {
			urlString = urlString + "/provider";
		}

		try {
			URL url = new URL(urlString);
			HttpsURLConnection https = (HttpsURLConnection) (url.openConnection());
			configureSsl(https, null);
			https.setConnectTimeout(DEFAULT_TIMEOUT); // millis
			https.setReadTimeout(DEFAULT_TIMEOUT); // millis
			https.setDoOutput(true);
			https.setDoInput(true);
			https.setRequestMethod("POST");
			https.setRequestProperty("Accept", "application/json;version=9.0.0");
			String credentials = user + ":" + pass;
			String encoded = Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
			https.setRequestProperty("Authorization", "Basic " + encoded);

			int code = https.getResponseCode();
			String message = https.getResponseMessage();
			if (code != HttpURLConnection.HTTP_OK) {
				if (input != null) {
					input.getTextTerminal().println("  WARNING: Cannot successfully login with \"" + user
							+ "\" against \"" + url.toString() + "\". " + code + " " + message);
				}
				return null;
			}
			String refreshToken = "" + https.getHeaderField("x-vmware-vcloud-access-token");
			return refreshToken;
		} catch (IOException | NoSuchAlgorithmException | KeyManagementException e) {
			if (input != null) {
				input.getTextTerminal()
						.println("  WARNING: Cannot successfully login with \"" + user + "\" against \"" + urlString
								+ "\" : " + e.getClass().getName()
								+ " : " + e.getLocalizedMessage());
			}
			return null;
		}
	}

	public static String token(String csp, int port, String refresh, TextIO input) {
		String urlString = "https://" + csp + ":" + port + "/iaas/api/login";
		try {
			URL url = new URL(urlString);
			HttpsURLConnection https = (HttpsURLConnection) (url.openConnection());
			configureSsl(https, null);
			https.setConnectTimeout(DEFAULT_TIMEOUT); // millis
			https.setReadTimeout(DEFAULT_TIMEOUT); // millis
			https.setDoOutput(true);
			https.setDoInput(true);
			https.setRequestMethod("POST");
			https.setRequestProperty("Content-Type", "application/json; utf-8");
			String body = "{\"refreshToken\": \"" + refresh.trim() + "\"}";
			OutputStream out = https.getOutputStream();
			out.write(body.getBytes(StandardCharsets.UTF_8));
			out.flush();
			out.close();

			int code = https.getResponseCode();
			String message = https.getResponseMessage();
			if (code != HttpURLConnection.HTTP_OK) {
				if (input != null) {
					input.getTextTerminal().println("  WARNING: Cannot successfully authenticate with token against \""
							+ url.toString() + "\". " + code + " " + message);
				}
				return null;
			}
			Map<?, ?> response = jsonParse(readFully(https.getInputStream()));
			String accessToken = "" + response.get("token");
			return accessToken;
		} catch (IOException | NoSuchAlgorithmException | KeyManagementException e) {
			if (input != null) {
				input.getTextTerminal()
						.println("  WARNING: Cannot successfully authenticate with token against \"" + urlString
								+ "\" : " + e.getClass().getName()
								+ " : " + e.getLocalizedMessage());
			}
			return null;
		}
	}

	public static boolean vroauth(String host, int port, String user, String pass, TextIO input) {
		String baseString = "https://" + host + ":" + port;
		String urlString = baseString + "/vco/api/users/";
		try {
			URL url = new URL(urlString);
			HttpsURLConnection https = (HttpsURLConnection) (url.openConnection());
			configureSsl(https, null);
			https.setConnectTimeout(DEFAULT_TIMEOUT); // millis
			https.setReadTimeout(DEFAULT_TIMEOUT); // millis
			https.setDoOutput(false);
			https.setDoInput(true);
			https.setRequestMethod("GET");
			https.setRequestProperty("Content-Type", "application/json; utf-8");
			int index = user == null ? -1 : user.indexOf("@");
			if (index >= 0) {
				user = user.substring(0, index);
			}
			String credentials = user + ":" + pass;
			https.setRequestProperty("Authorization",
					"Basic " + new String(Base64.getEncoder().encode(credentials.getBytes(StandardCharsets.UTF_8))));

			int code = https.getResponseCode();
			String message = https.getResponseMessage();
			if (code != HttpURLConnection.HTTP_OK) {
				if (input != null) {
					input.getTextTerminal().println("  WARNING: Cannot successfully login with \"" + user
							+ "\" against \"" + url.toString() + "\". " + code + " " + message);
				}
				return false;
			}
			input.getTextTerminal()
					.println("  Using: Basic Authentication with user \"" + user + "\" agains \"" + baseString + "\".");
			return true;
		} catch (IOException | NoSuchAlgorithmException | KeyManagementException e) {
			if (input != null) {
				input.getTextTerminal()
						.println("  WARNING: Cannot successfully login with \"" + user + "\" against \"" + urlString
								+ "\" : " + e.getClass().getName()
								+ " : " + e.getLocalizedMessage());
			}
			return false;
		}
	}

	public static ProjectAndOrg getOrgFromId(Properties props, String access, String orgId) {
		String host = null;
		int port = -1;
		String csp = null;
		try {
			host = props.getProperty("vrang_host");
			port = Integer.parseInt(props.getProperty("vrang_port"));
			csp = props.getProperty("vrang_csp_host");
		} catch (Throwable t) {
			return new ProjectAndOrg(null, null, orgId);
		}

		String urlString = "https://" + host + ":" + port + "/csp/gateway/am/api/orgs/" + orgId;
		try {
			URL url = new URL(urlString);
			HttpsURLConnection https = (HttpsURLConnection) (url.openConnection());
			configureSsl(https, props);
			https.setConnectTimeout(DEFAULT_TIMEOUT); // millis
			https.setReadTimeout(DEFAULT_TIMEOUT); // millis
			https.setDoOutput(false);
			https.setDoInput(true);
			https.setRequestMethod("GET");
			https.setRequestProperty("Accept", "application/json");
			https.setRequestProperty("Authorization", "Bearer " + access);

			int code = https.getResponseCode();
			String message = https.getResponseMessage();
			if (code != HttpURLConnection.HTTP_OK) {
				return new ProjectAndOrg(null, null, orgId);
			}
			Map<?, ?> response = (Map<?, ?>) jsonParse(readFully(https.getInputStream()));
			String name = "" + response.get("name");
			return new ProjectAndOrg(null, name, orgId);
		} catch (IOException | NoSuchAlgorithmException | KeyManagementException e) {
			return new ProjectAndOrg(null, null, orgId);
		}
	}

	public static ProjectAndOrg project(Properties props, String project, TextIO input) {
		String host = null;
		int port = -1;
		try {
			host = props.getProperty("vrang_host");
			port = Integer.parseInt(props.getProperty("vrang_port"));
		} catch (Throwable t) {
			return new ProjectAndOrg();
		}

		if (isVcfAutomation9(host, port, input)) {
			return projectVcf9(props, project, input, host, port);
		}
		return projectVra8(props, project, input, host, port);
	}

	public static ProjectAndOrg projectVcfa(Properties props, String project, TextIO input) {
		String host = props.getProperty("vcfa_host");
		try {
			int port = Integer.parseInt(props.getProperty("vcfa_port"));
			if (isVcfAutomation9(host, port, input)) {
				return projectVcf9(props, project, input, host, port);
			}
		} catch (NumberFormatException e) {
			// Return an empty result if no valid VCFA endpoint was configured.
		}
		return new ProjectAndOrg();
	}

	public static String vrangToken(String csp, int port, String refresh, TextIO input) {
		if (refresh == null || refresh.trim().isEmpty()) {
			return null;
		}
		String urlString = "https://" + csp + ":" + port + "/csp/gateway/am/api/auth/api-tokens/authorize";
		try {
			URL url = new URL(urlString);
			HttpsURLConnection https = (HttpsURLConnection) url.openConnection();
			configureSsl(https, null);
			https.setConnectTimeout(DEFAULT_TIMEOUT);
			https.setReadTimeout(DEFAULT_TIMEOUT);
			https.setDoOutput(true);
			https.setRequestMethod("POST");
			https.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
			String body = "refresh_token=" + URLEncoder.encode(refresh.trim(), StandardCharsets.UTF_8);
			try (OutputStream out = https.getOutputStream()) {
				out.write(body.getBytes(StandardCharsets.UTF_8));
			}

			int code = https.getResponseCode();
			if (code != HttpURLConnection.HTTP_OK) {
				if (input != null) {
					input.getTextTerminal().println("  WARNING: Cannot successfully authenticate with vIDM refresh token against \""
							+ urlString + "\". " + code + " " + https.getResponseMessage());
				}
				return null;
			}
			Map<?, ?> response = jsonParse(readFully(https.getInputStream()));
			Object accessToken = response == null ? null : response.get("access_token");
			return accessToken == null ? null : accessToken.toString();
		} catch (IOException | NoSuchAlgorithmException | KeyManagementException e) {
			if (input != null) {
				input.getTextTerminal().println("  WARNING: Cannot successfully authenticate with vIDM refresh token against \""
						+ urlString + "\" : " + e.getClass().getName() + " : " + e.getLocalizedMessage());
			}
			return null;
		}
	}

	static class ProjectAndOrg {
		public String projectId = null;
		public String org = null;
		public String orgId = null;

		ProjectAndOrg() {
		}

		ProjectAndOrg(String projectId, String org, String orgId) {
			this.projectId = projectId;
			this.org = org;
			this.orgId = orgId;
		}
	}

	private static ProjectAndOrg projectVra8(Properties props, String project, TextIO input, String host, int port) {
		String csp = null;
		String refresh = null;
		String user = null;
		String pass = null;
		String access = null;
		try {
			csp = props.getProperty("vrang_csp_host");
			refresh = props.getProperty("vrang_refresh_token");
			user = props.getProperty("vrang_username");
			pass = props.getProperty("vrang_password");
			csp = csp == null || csp.trim().length() <= 0 ? host : csp;
			if (refresh == null) {
				refresh = "" + vrang(csp, port, user, pass, null);
			}
			access = token(csp, port, refresh, null);
		} catch (Throwable t) {
			return new ProjectAndOrg();
		}

		String urlString = "https://" + host + ":" + port + "/iaas/api/projects";
		try {
			URL url = new URL(urlString);
			HttpsURLConnection https = (HttpsURLConnection) (url.openConnection());
			configureSsl(https, props);
			https.setConnectTimeout(DEFAULT_TIMEOUT); // millis
			https.setReadTimeout(DEFAULT_TIMEOUT); // millis
			https.setDoOutput(false);
			https.setDoInput(true);
			https.setRequestMethod("GET");
			https.setRequestProperty("Accept", "application/json");
			https.setRequestProperty("Authorization", "Bearer " + access);

			int code = https.getResponseCode();
			String message = https.getResponseMessage();
			if (code != HttpURLConnection.HTTP_OK) {
				return new ProjectAndOrg();
			}
			Map<?, ?> response = jsonParse(readFully(https.getInputStream()));
			List<Map<?, ?>> content = (List<Map<?, ?>>) response.get("content");
			String projectList = "";
			for (Map<?, ?> prj : content) {
				String name = "" + prj.get("name");
				projectList += name + "\t";
				if (name != null && name.equals(project.trim())) {
					String id = "" + prj.get("id");
					String orgId = "" + prj.get("orgId");
					input.getTextTerminal()
							.println("  Using project \"" + name + "\" (" + id + ") Organization Id: " + orgId);
					ProjectAndOrg result = getOrgFromId(props, access, orgId);
					result.projectId = id;
					return result;
				}
			}
			input.getTextTerminal().println(
					"  WARNING: There is no project with the name \"" + project + "\". Possible value: " + projectList);
			return new ProjectAndOrg();
		} catch (IOException | NoSuchAlgorithmException | KeyManagementException e) {
			input.getTextTerminal()
					.println("  WARNING: Cannot successfully authenticate with token against \"" + urlString + "\" : "
							+ e.getClass().getName()
							+ " : " + e.getLocalizedMessage());
			return new ProjectAndOrg();
		}
	}

	private static ProjectAndOrg projectVcf9(Properties props, String project, TextIO input, String host, int port) {
		String csp = null;
		String refresh = null;
		String user = null;
		String pass = null;
		String access = null;
		try {
			csp = getVcfaProperty(props, "csp_host");
			refresh = getVcfaProperty(props, "refresh_token");
			user = getVcfaProperty(props, "username");
			pass = getVcfaProperty(props, "password");
			csp = csp == null || csp.trim().length() <= 0 ? host : csp;
			if (VcfAutoConfiguration.AUTH_PROVIDER_VIDM.equalsIgnoreCase(getVcfaAuthProvider(props))) {
				if (refresh == null) {
					refresh = vrang(csp, port, user, pass, null);
				}
				access = vrangToken(csp, port, refresh, null);
			} else if (refresh != null) {
				access = token(csp, port, refresh, null);
			} else {
				access = vcfa(csp, port, user, pass, null);
			}
		} catch (Throwable t) {
			return new ProjectAndOrg();
		}

		String urlString = "https://" + host + ":" + port + "/project-service/api/projects";
		try {
			URL url = new URL(urlString);
			HttpsURLConnection https = (HttpsURLConnection) (url.openConnection());
			configureSsl(https, props);
			https.setConnectTimeout(DEFAULT_TIMEOUT); // millis
			https.setReadTimeout(DEFAULT_TIMEOUT); // millis
			https.setDoOutput(false);
			https.setDoInput(true);
			https.setRequestMethod("GET");
			https.setRequestProperty("Accept", "application/json");
			https.setRequestProperty("Authorization", "Bearer " + access);

			int code = https.getResponseCode();
			String message = https.getResponseMessage();
			if (code != HttpURLConnection.HTTP_OK) {
				return new ProjectAndOrg();
			}
			Map<?, ?> response = jsonParse(readFully(https.getInputStream()));
			List<Map<?, ?>> content = (List<Map<?, ?>>) response.get("content");
			String projectList = "";
			for (Map<?, ?> prj : content) {
				String name = "" + prj.get("name");
				projectList += name + "\t";
				if (name != null && name.equals(project.trim())) {
					String id = "" + prj.get("id");
					String orgId = "" + prj.get("orgId");
					input.getTextTerminal()
							.println("  Using project \"" + name + "\" (" + id + ") Organization Id: " + orgId);
					ProjectAndOrg result = getOrgFromIdVcf9(props, host, port, access, orgId);
					result.projectId = id;
					return result;
				}
			}
			input.getTextTerminal().println(
					"  WARNING: There is no project with the name \"" + project + "\". Possible value: " + projectList);
			return new ProjectAndOrg();
		} catch (IOException | NoSuchAlgorithmException | KeyManagementException e) {
			input.getTextTerminal()
					.println("  WARNING: Cannot successfully query projects against \"" + urlString + "\" : "
							+ e.getClass().getName()
							+ " : " + e.getLocalizedMessage());
			return new ProjectAndOrg();
		}
	}

	private static String getVcfaAuthProvider(Properties props) {
		return props.getProperty("vcfa_auth_provider",
				props.getProperty("vrang_auth_provider", props.getProperty(VcfAutoConfiguration.AUTH_PROVIDER,
						VcfAutoConfiguration.DEFAULT_AUTH_PROVIDER)));
	}

	private static String getVcfaProperty(Properties props, String suffix) {
		String vcfaValue = props.getProperty("vcfa_" + suffix);
		return vcfaValue == null ? props.getProperty("vrang_" + suffix) : vcfaValue;
	}

	private static ProjectAndOrg getOrgFromIdVcf9(Properties props, String host, int port, String access,
			String orgId) {
		String urlString = "https://" + host + ":" + port + "/cloudapi/1.0.0/orgs";
		try {
			URL url = new URL(urlString);
			HttpsURLConnection https = (HttpsURLConnection) (url.openConnection());
			configureSsl(https, props);
			https.setConnectTimeout(DEFAULT_TIMEOUT); // millis
			https.setReadTimeout(DEFAULT_TIMEOUT); // millis
			https.setDoOutput(false);
			https.setDoInput(true);
			https.setRequestMethod("GET");
			https.setRequestProperty("Accept", "application/json");
			https.setRequestProperty("Authorization", "Bearer " + access);

			int code = https.getResponseCode();
			String message = https.getResponseMessage();
			if (code != HttpURLConnection.HTTP_OK) {
				return new ProjectAndOrg(null, null, orgId);
			}
			Map<?, ?> response = (Map<?, ?>) jsonParse(readFully(https.getInputStream()));
			List<Map<?, ?>> values = (List<Map<?, ?>>) response.get("values");
			String orgUrn = "urn:vcloud:org:" + orgId;
			for (Map<?, ?> org : values) {
				String id = "" + org.get("id");
				if (orgUrn.equalsIgnoreCase(id)) {
					String name = "" + org.get("name");
					return new ProjectAndOrg(null, name, orgId);
				}
			}
			return new ProjectAndOrg(null, null, orgId);
		} catch (IOException | NoSuchAlgorithmException | KeyManagementException e) {
			return new ProjectAndOrg(null, null, orgId);
		}
	}

	private static void configureSsl(HttpsURLConnection https, Properties props)
			throws NoSuchAlgorithmException, KeyManagementException {
		if (isIgnoreSslHostname(props)) {
			https.setHostnameVerifier(new HostnameVerifier() {
				public boolean verify(String host, SSLSession session) {
					return true;
				}
			});
		}
		if (isIgnoreSslCertificate(props)) {
			TrustManager tm = new X509TrustManager() {
				public void checkClientTrusted(X509Certificate[] chain, String authType)
						throws CertificateException {
				}

				public void checkServerTrusted(X509Certificate[] chain, String authType)
						throws CertificateException {
				}

				public X509Certificate[] getAcceptedIssuers() {
					return new X509Certificate[0];
				}
			};
			SSLContext tls = SSLContext.getInstance("TLS");
			tls.init(null, new TrustManager[] { tm }, null);
			SSLSocketFactory factory = tls.getSocketFactory();
			https.setSSLSocketFactory(factory);
		}
	}

	private static Map<?, ?> jsonParse(String str) {
		if (str == null || str.trim().isEmpty()) {
			return null;
		}
		try {
			return OBJECT_MAPPER.readValue(str, Map.class);
		} catch (JsonProcessingException e) {
			return null;
		}
	}

	private static String readFully(InputStream stream) throws IOException {
		final int bufferSize = 1024;
		final char[] buffer = new char[bufferSize];
		final StringBuilder out = new StringBuilder();
		Reader in = new InputStreamReader(stream, StandardCharsets.UTF_8);
		int charsRead;
		while ((charsRead = in.read(buffer, 0, buffer.length)) > 0) {
			out.append(buffer, 0, charsRead);
		}
		return out.toString();
	}

	private static boolean isIgnoreSslCertificate(Properties props) {
		String sysProp = System.getProperty(RestClientFactory.IGNORE_SSL_CERTIFICATE_VERIFICATION);
		if (sysProp != null) {
			return Boolean.parseBoolean(sysProp);
		}
		if (props != null) {
			String prop = props.getProperty(Option.IGNORE_SSL_CERT_CHECK.getName(),
					props.getProperty(RestClientFactory.IGNORE_SSL_CERTIFICATE_VERIFICATION));
			return Boolean.parseBoolean(prop);
		}
		return false;
	}

	private static boolean isIgnoreSslHostname(Properties props) {
		String sysProp = System.getProperty(RestClientFactory.IGNORE_SSL_HOSTNAME_VERIFICATION);
		if (sysProp != null) {
			return Boolean.parseBoolean(sysProp);
		}
		if (props != null) {
			String prop = props.getProperty(Option.IGNORE_SSL_HOST_CHECK.getName(),
					props.getProperty(RestClientFactory.IGNORE_SSL_HOSTNAME_VERIFICATION));
			return Boolean.parseBoolean(prop);
		}
		return false;
	}

}
