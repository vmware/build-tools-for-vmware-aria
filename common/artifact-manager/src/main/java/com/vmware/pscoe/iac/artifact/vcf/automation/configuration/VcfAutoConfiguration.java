/*
 * #%L
 * artifact-manager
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
package com.vmware.pscoe.iac.artifact.vcf.automation.configuration;

import java.net.URISyntaxException;
import java.util.Properties;

import org.apache.hc.core5.http.HttpHost;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;

import com.vmware.pscoe.iac.artifact.common.configuration.Configuration;
import com.vmware.pscoe.iac.artifact.common.configuration.ConfigurationException;
import com.vmware.pscoe.iac.artifact.common.store.PackageType;

/**
 * Important - when modify properties refer to comments in @Configuration.
 */
public class VcfAutoConfiguration extends Configuration {

	/**
	 * param CSP_HOST.
	 */
	public static final String CSP_HOST = "csp.host";
	/**
	 * param DATA_COLLECTION_DELAY_SECONDS.
	 */
	public static final String DATA_COLLECTION_DELAY_SECONDS = "data.collection.delay.seconds";
	/**
	 * param DELETE_CONTENT. If this is set, the environment will be cleaned up
	 * based on the content.yaml
	 */
	public static final String DELETE_CONTENT = "delete.content";
	/**
	 * param PROJECT_NAME.
	 */
	public static final String PROJECT_NAME = "project.name";
	/**
	 * param ORGANIZATION_NAME.
	 */
	public static final String ORGANIZATION_NAME = "org.name";
	/**
	 * param REFRESH_TOKEN.
	 */
	public static final String REFRESH_TOKEN = "refresh.token";
	/**
	 * Selects VCFA 9 authentication: VCFA uses Cloud Director sessions, VIDM uses
	 * the Aria Automation CSP flow for upgraded environments.
	 */
	public static final String AUTH_PROVIDER = "auth.provider";
	/**
	 * param AUTH_PROVIDER_VCFA (VCF9).
	 */	
	public static final String AUTH_PROVIDER_VCFA = "VCFA";
	/**
	 * param AUTH_PROVIDER_VIDM (VRA8).
	 */	
	public static final String AUTH_PROVIDER_VIDM = "VIDM";
	/**
	 * param DEFAULT_AUTH_PROVIDER (set to VCFA).
	 */		
	public static final String DEFAULT_AUTH_PROVIDER = AUTH_PROVIDER_VCFA;
	/**
	 * param IMPORT_TIMEOUT.
	 */
	public static final String IMPORT_TIMEOUT = "import.timeout";
	/**
	 * param VRO_INTEGRATION.
	 */
	public static final String VRO_INTEGRATION = "vro.integration";
	/**
	 * param PROXY.
	 */
	public static final String PROXY = "proxy";
	/**
	 * param PROXY_REQUIRED.
	 */
	public static final String PROXY_REQUIRED = "proxy.required";
	/**
	 * param CLOUD_PROXY_NAME.
	 */
	public static final String CLOUD_PROXY_NAME = "cloud.proxy.name";
	/**
	 * param UNRELEASE_BLUEPRINT_VERSIONS.
	 */
	public static final String UNRELEASE_BLUEPRINT_VERSIONS = "bp.unrelease.versions";
	/**
	 * param DEFAULT_IMPORT_TIMEOUT.
	 */
	public static final Integer DEFAULT_IMPORT_TIMEOUT = 6000;

	/**
	 * vRA Package Import content conflict resolution mode.
	 * 
	 * param PACKAGE_IMPORT_OVERWRITE_MODE
	 */
	public static final String PACKAGE_IMPORT_OVERWRITE_MODE = "packageImportOverwriteMode";

	/**
	 * @param logger
	 */
	private final Logger logger;

	protected VcfAutoConfiguration(Properties props) {
		super(PackageType.VCFA_ALL_APPS, props);
		this.logger = LoggerFactory.getLogger(this.getClass());
	}

	protected VcfAutoConfiguration(PackageType pkgType, Properties props) {
		super(pkgType, props);
		this.logger = LoggerFactory.getLogger(this.getClass());
	}

	/**
	 * @return String
	 */
	public String getPackageImportOverwriteMode() {
		return this.properties.getProperty(PACKAGE_IMPORT_OVERWRITE_MODE, "SKIP,OVERWRITE");
	}

	/**
	 * @return String
	 */
	public String getAuthHost() {
		if (this.properties.getProperty(CSP_HOST) == null || this.properties.getProperty(CSP_HOST).isEmpty()) {
			return this.properties.getProperty(HOST);
		} else {
			return this.properties.getProperty(CSP_HOST);
		}
	}

	/**
	 * @return String
	 */
	public String getDataCollectionDelaySeconds() {
		return this.properties.getProperty(DATA_COLLECTION_DELAY_SECONDS);
	}

	/**
	 * @return String
	 */
	public String getProjectName() {
		return this.properties.getProperty(PROJECT_NAME);
	}

	/**
	 * @return String
	 */
	public String getOrgName() {
		return this.properties.getProperty(ORGANIZATION_NAME);
	}

	/**
	 * @return String
	 */
	public String getVroIntegration() {
		return this.properties.getProperty(VRO_INTEGRATION);
	}

	/**
	 * @return String
	 */
	public String getRefreshToken() {
		return this.properties.getProperty(REFRESH_TOKEN);
	}

	/**
	 * @return the configured VCFA 9 authentication provider
	 */
	public String getAuthProvider() {
		return this.properties.getProperty(AUTH_PROVIDER, DEFAULT_AUTH_PROVIDER).trim();
	}

	/**
	 * @return String
	 */
	public String getCloudProxyName() {
		return this.properties.getProperty(CLOUD_PROXY_NAME);
	}

	/**
	 * @return boolean
	 */
	public boolean getDeleteContent() {
		return Boolean.parseBoolean(this.properties.getProperty(DELETE_CONTENT, "false"));
	}

	/**
	 * @return Integer
	 */
	public Integer getImportTimeout() {
		if (StringUtils.isEmpty(this.properties.getProperty(IMPORT_TIMEOUT))) {
			return DEFAULT_IMPORT_TIMEOUT;
		}
		try {
			return Integer.valueOf(this.properties.getProperty(IMPORT_TIMEOUT));
		} catch (NumberFormatException e) {
			return DEFAULT_IMPORT_TIMEOUT;
		}
	}

	/**
	 * @return HttpHost
	 */
	public HttpHost getProxy() {
		String proxy = this.properties.getProperty(PROXY);
		if (StringUtils.isEmpty(proxy)) {
			return null;
		}
		try {
			return HttpHost.create(proxy);
		} catch (URISyntaxException e) {
			throw new ConfigurationException(e.getMessage(), e);
		}
	}

	/**
	 * @return boolean
	 */
	public boolean getUnreleaseBlueprintVersions() {
		return Boolean.parseBoolean(this.properties.getProperty(UNRELEASE_BLUEPRINT_VERSIONS, "true"));
	}

	/**
	 * @param domainOptional is doamin optional indicator
	 * @throws ConfigurationException throws configuration exception if validation
	 *                                fails
	 */
	@Override
	public void validate(boolean domainOptional) throws ConfigurationException {
		StringBuilder message = new StringBuilder();

		if (StringUtils.isEmpty(getHost())) {
			message.append("Hostname ");
		}

		if (StringUtils.isEmpty(getAuthHost())) {
			message.append("Authentication hostname ");
		}

		if (StringUtils.isEmpty(getPort())) {
			message.append("Port ");
		}

		if (StringUtils.isEmpty(getProjectName())) {
			message.append("Project name ");
		}

		if (StringUtils.isEmpty(getOrgName())) {
			message.append("Organization Name ");
		}

		if (StringUtils.isEmpty(getRefreshToken()) && StringUtils.isEmpty(super.getUsername())) {
			message.append("Refresh token or Username ");
		}

		String authProvider = getAuthProvider();
		if (!AUTH_PROVIDER_VCFA.equalsIgnoreCase(authProvider) && !AUTH_PROVIDER_VIDM.equalsIgnoreCase(authProvider)) {
			throw new ConfigurationException("Unsupported authentication provider '" + authProvider
					+ "'. Supported providers: VCFA, VIDM");
		}

		if (message.length() != 0) {
			throw new ConfigurationException("Configuration validation failed: Empty " + message);
		}
	}

	/**
	 * Shows deprecation warnings for different flags.
	 */
	public void deprecationWarnings() {
		String[] deprecatedFlags = new String[] {
				"bp.ignore.versions",
				"bp.release",
				"project.id",
				"org.id"
		};

		for (String flag : deprecatedFlags) {
			this.logger.warn("%s has been deprecated, it is ignored. Consult the releases %s for more information",
					flag, "https://github.com/vmware/build-tools-for-vmware-aria/releases");
		}
	}

	/**
	 * @param props form properties
	 * @return ConfigurationVraNg
	 * @throws ConfigurationException throws configuration exception if validation
	 *                                fails
	 */
	public static VcfAutoConfiguration fromProperties(Properties props) throws ConfigurationException {
		VcfAutoConfiguration config = new VcfAutoConfiguration(props);

		config.validate(false);

		return config;
	}
}
