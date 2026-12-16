/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2017 AT&T Intellectual Property. All rights reserved.
 * Modifications Copyright (C) 2026 Deutsche Telekom AG. All rights reserved.
 * ================================================================================
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * 
 *      http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * ============LICENSE_END=========================================================
 */

package org.openecomp.sdc.fe.servlets;

import org.eclipse.jetty.client.HttpClient;
import org.eclipse.jetty.client.Request;
import org.eclipse.jetty.http.HttpFields;
import org.eclipse.jetty.http.HttpHeader;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;
import org.openecomp.sdc.common.api.Constants;
import org.openecomp.sdc.fe.config.Configuration;
import org.openecomp.sdc.fe.config.ConfigurationManager;
import org.openecomp.sdc.fe.config.PluginsConfiguration;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import java.net.MalformedURLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.when;

public class FeProxyServletTest {
	/*
	 * Example Url Mappings:
	 * http://localhost:8080/sdc1/feProxy/rest/services/MichaelTest2/0.0.1/csar
	 * --> http://localhost:8090/sdc2/rest/services/MichaelTest2/0.0.1/csar
	 * http://localhost:8080/sdc1/feProxy/dummy/not/working -->
	 * http://localhost:8090/sdc2/dummy/not/working
	 */
	FeProxyServletForTest feProxy = new FeProxyServletForTest();
	final static HttpServletRequest servletRequest = Mockito.mock(HttpServletRequest.class);
	final static ServletContext servletContext = Mockito.mock(ServletContext.class);
	final static ConfigurationManager configurationManager = Mockito.mock(ConfigurationManager.class);
	final static Configuration configuration = Mockito.mock(Configuration.class);
	final static Configuration.OnboardingConfig onboardingConfiguration = Mockito.mock(Configuration.OnboardingConfig.class);
    private final static Configuration.CatalogFacadeMsConfig catalogFacadeMsConfig = Mockito.mock(Configuration.CatalogFacadeMsConfig.class);
	final static Request proxyRequest = Mockito.spy(Request.class);
	final static HttpFields httpFields = Mockito.mock(HttpFields.class);
	private static final PluginsConfiguration pluginsConfiguration = Mockito.mock(PluginsConfiguration.class);
	private static final PluginsConfiguration.Plugin plugin = Mockito.mock(PluginsConfiguration.Plugin.class);

	final static String BE_PROTOCOL = "http";
	final static String BE_HOST = "172.20.43.124";
	final static int BE_PORT = 8090;
	final static String ONBOARDING_BE_PROTOCOL = "http";
	final static String ONBOARDING_BE_HOST = "172.20.43.125";
	final static int ONBOARDING_BE_PORT = 8091;
	final static String WF_PROTOCOL = "http";
	final static String WF_HOST = "172.20.43.126";
	final static int WF_PORT = 8092;
	final static String HEADER_1 = "Header1";
	final static String HEADER_2 = "Header2";
	final static String HEADER_3 = "Header3";
	final static String HEADER_1_VAL = "Header1_Val";
	final static String HEADER_2_VAL = "Header2_Val";
	final static String HEADER_3_VAL = "Header3_Val";
	final static String REQUEST_ID_VAL = "4867495a-5ed7-49e4-8be2-cc8d66fdd52b";
	private final static String msProtocol = "http";
	private final static String msHealth = "/healthCheck";
	private final static String msHost = "localhost";
	private final static Integer msPort = 8080;
	private final static String msPath = "/uicache";
	private final static String msUrl = String.format("%s://%s:%s", msProtocol, msHost, msPort);

	@BeforeClass
	public static void beforeClass() {
		when(servletRequest.getServletContext()).thenReturn(servletContext);
		when(servletContext.getAttribute(Constants.CONFIGURATION_MANAGER_ATTR)).thenReturn(configurationManager);
		when(configurationManager.getConfiguration()).thenReturn(configuration);
		when(configuration.getBeProtocol()).thenReturn(BE_PROTOCOL);
		when(configuration.getBeHost()).thenReturn(BE_HOST);
		when(configuration.getBeHttpPort()).thenReturn(BE_PORT);
		when(configuration.getOnboarding()).thenReturn(onboardingConfiguration);
		when(configuration.getOnboarding().getProtocolBe()).thenReturn(ONBOARDING_BE_PROTOCOL);
		when(configuration.getOnboarding().getHostBe()).thenReturn(ONBOARDING_BE_HOST);
		when(configuration.getOnboarding().getPortBe()).thenReturn(ONBOARDING_BE_PORT);

		List<String> strList = new ArrayList<>();
		strList.add(HEADER_1);
		strList.add(HEADER_2);
		strList.add(HEADER_3);

		when(servletRequest.getHeaderNames()).thenReturn(Collections.enumeration(strList));
		when(servletRequest.getHeader(HEADER_1)).thenReturn(HEADER_1_VAL);
		when(servletRequest.getHeader(HEADER_2)).thenReturn(HEADER_2_VAL);
		when(servletRequest.getHeader(HEADER_3)).thenReturn(HEADER_3_VAL);
		when(servletRequest.getHeader(Constants.X_ECOMP_REQUEST_ID_HEADER)).thenReturn(REQUEST_ID_VAL);

		when(proxyRequest.getHeaders()).thenReturn(httpFields);
		when(httpFields.contains(HEADER_1)).thenReturn(true);
		when(httpFields.contains(HEADER_2)).thenReturn(true);
		when(httpFields.contains(HEADER_3)).thenReturn(false);

		List<PluginsConfiguration.Plugin> pluginList = new ArrayList<PluginsConfiguration.Plugin>();
		when(plugin.getPluginId()).thenReturn("WORKFLOW");
		when(plugin.getPluginSourceUrl()).thenReturn(WF_PROTOCOL + "://" + WF_HOST + ":" + WF_PORT);
		when(plugin.getPluginDiscoveryUrl()).thenReturn(WF_PROTOCOL + "://" + WF_HOST + ":" + WF_PORT);
		pluginList.add(plugin);
		when(configurationManager.getPluginsConfiguration()).thenReturn(pluginsConfiguration);
		when(pluginsConfiguration.getPluginsList()).thenReturn(pluginList);

	}

	@Before
	public void setUp() {
		when(configuration.getCatalogFacadeMs()).thenReturn(catalogFacadeMsConfig);
		when(configuration.getOnboardingForwardContext()).thenReturn(null);
		when(servletRequest.getQueryString()).thenReturn(null);
		when(catalogFacadeMsConfig.getPath()).thenReturn(null);
	}
	@Test
	public void testRewriteURI_APIRequest() {
		when(servletRequest.getRequestURI()).thenReturn("/sdc1/feProxy/rest/dummyBeAPI");
		String requestResourceUrl = "http://localhost:8080/sdc1/feProxy/rest/dummyBeAPI";
		String expectedChangedUrl = BE_PROTOCOL + "://" + BE_HOST + ":" + BE_PORT + "/sdc2/rest/dummyBeAPI";
		when(servletRequest.getRequestURL()).thenReturn(new StringBuffer(requestResourceUrl));

		when(servletRequest.getContextPath()).thenReturn("/sdc1");
		when(servletRequest.getServletPath()).thenReturn("/feProxy/rest/dummyBeAPI");

		String rewriteURI = feProxy.rewriteTarget(servletRequest);

		assertTrue(rewriteURI.equals(expectedChangedUrl));
	}

	@Test
	public void testRewriteURIWithOnboardingAPIRequest() {
		when(servletRequest.getRequestURI()).thenReturn("/sdc1/feProxy/onboarding-api/gg%20g?subtype=VF");
		String requestResourceUrl = "http://localhost:8080/sdc1/feProxy/onboarding-api/gg%20g?subtype=VF";
		String expectedChangedUrl = ONBOARDING_BE_PROTOCOL + "://" + ONBOARDING_BE_HOST + ":" + ONBOARDING_BE_PORT + "/onboarding-api/gg%20g?subtype=VF";
		when(servletRequest.getRequestURL()).thenReturn(new StringBuffer(requestResourceUrl));

		when(servletRequest.getContextPath()).thenReturn("/sdc1");
		when(servletRequest.getServletPath()).thenReturn("/feProxy/onboarding-api/gg%20g?subtype=VF");

		String rewriteURI = feProxy.rewriteTarget(servletRequest);

		assertTrue(rewriteURI.equals(expectedChangedUrl));
	}

	@Test
	public void testRewriteOnboardingRequestWithCustomUpstreamContext() {
		when(servletRequest.getRequestURI()).thenReturn("/sdc1/feProxy/onboarding-api/v1.0/healthcheck");
		when(servletRequest.getRequestURL()).thenReturn(new StringBuffer(
			"http://localhost:8080/sdc1/feProxy/onboarding-api/v1.0/healthcheck"));
		when(servletRequest.getQueryString()).thenReturn("detail=true");
		String upstream = ONBOARDING_BE_PROTOCOL + "://" + ONBOARDING_BE_HOST + ":" + ONBOARDING_BE_PORT;

		when(configuration.getOnboardingForwardContext()).thenReturn("/onboarding.v2");
		assertEquals(upstream + "/onboarding.v2/v1.0/healthcheck?detail=true", feProxy.rewriteTarget(servletRequest));

		when(configuration.getOnboardingForwardContext()).thenReturn("");
		assertEquals(upstream + "/v1.0/healthcheck?detail=true", feProxy.rewriteTarget(servletRequest));
	}


	@Test
	public void testRewriteURIWithQureyParam_APIRequest() {
		when(servletRequest.getRequestURI()).thenReturn("/sdc1/feProxy/dcae-api/gg%20g?subtype=VF");
		String requestResourceUrl = "http://localhost:8080/sdc1/feProxy/dcae-api/gg%20g?subtype=VF";
		String expectedChangedUrl = BE_PROTOCOL + "://" + BE_HOST + ":" + BE_PORT + "/dcae-api/gg%20g?subtype=VF";
		when(servletRequest.getRequestURL()).thenReturn(new StringBuffer(requestResourceUrl));

		when(servletRequest.getContextPath()).thenReturn("/sdc1");
		when(servletRequest.getServletPath()).thenReturn("/feProxy/dcae-api/gg%20g?subtype=VF");

		String rewriteURI = feProxy.rewriteTarget(servletRequest);

		assertTrue(rewriteURI.equals(expectedChangedUrl));
	}

	@Test
	public void testRewriteTargetWithRedeirectAPIRequest() {
		when(servletRequest.getRequestURI()).thenReturn("/sdc1/feProxy/rest/gg%20g?subtype=VF");
		String requestResourceUrl = "http://localhost:8080/sdc1/feProxy/rest/gg%20g?subtype=VF";
		String expectedChangedUrl = BE_PROTOCOL + "://" + BE_HOST + ":" + BE_PORT + "/sdc2/rest/gg%20g?subtype=VF";
		when(servletRequest.getRequestURL()).thenReturn(new StringBuffer(requestResourceUrl));

		when(servletRequest.getContextPath()).thenReturn("/sdc1");
		when(servletRequest.getServletPath()).thenReturn("/feProxy/rest/gg%20g?subtype=VF");

		String rewriteURI = feProxy.rewriteTarget(servletRequest);

		assertTrue(rewriteURI.equals(expectedChangedUrl));
	}



	@Test
	public void testRewriteURIWithWFAPIRequest() {
		when(servletRequest.getRequestURI()).thenReturn("/sdc1/feProxy/wf/workflows");
		String requestResourceUrl = "http://localhost:8080/sdc1/feProxy/wf/workflows";
		String expectedChangedUrl = WF_PROTOCOL + "://" + WF_HOST + ":" + WF_PORT + "/wf/workflows";
		when(servletRequest.getRequestURL()).thenReturn(new StringBuffer(requestResourceUrl));

		when(servletRequest.getContextPath()).thenReturn("/sdc1");
		when(servletRequest.getServletPath()).thenReturn("/feProxy/wf/workflows");

		String rewriteURI = feProxy.rewriteTarget(servletRequest);

		assertEquals(expectedChangedUrl, rewriteURI);
	}

	@Test
	public void testRedirectToMSWhenMsUrlExists() throws MalformedURLException {
		final String urlParams = "x=1&y=2&z=3";
		final String url = "http//test.com:8080/uicache/v1/catalog";
		setUpConfigMocks();
		when(servletRequest.getRequestURL()).thenReturn(new StringBuffer(url));
		when(servletRequest.getQueryString()).thenReturn(urlParams);
		assertTrue(feProxy.isMsRequest(url + urlParams));
		assertEquals(msUrl + "/uicache/v1/catalog?" + urlParams,
				feProxy.redirectMsRequestToMservice(servletRequest, configuration));
	}
	
	@Test
	public void testRedirectToMSWhenMsUrlExistsWithoutParams() throws MalformedURLException {
		final String uri = "/uicache/v1/home";
		final String url = String.format("http//test.com:8080%s", uri);
		setUpConfigMocks();
		when(servletRequest.getRequestURL()).thenReturn(new StringBuffer(url));
		when(servletRequest.getRequestURI()).thenReturn(uri);
		assertTrue(feProxy.isMsRequest(url));
		assertEquals(msUrl + "/uicache/v1/home", feProxy.redirectMsRequestToMservice(servletRequest, configuration));
	}
	@Test
	public void testRedirectToBeOnToggleOff() throws MalformedURLException {
		final String uri = "/uicache/v1/catalog";
		final String url = String.format("http//test.com:8080%s", uri);
		when(catalogFacadeMsConfig.getPath()).thenReturn(null);

		when(servletRequest.getRequestURL()).thenReturn(new StringBuffer(url));
		when(servletRequest.getRequestURI()).thenReturn(uri);
		assertTrue(feProxy.isMsRequest(url));
		String expectedUrl = String.format("%s://%s:%s/rest/v1/screen?excludeTypes=VFCMT&excludeTypes=Configuration",
				BE_PROTOCOL, BE_HOST, BE_PORT);
		assertEquals(expectedUrl, feProxy.redirectMsRequestToMservice(servletRequest, configuration));
	}
	@Test(expected = StringIndexOutOfBoundsException.class)
	public void testRedirectToMSWhenMsUrlExistsButItIsNotCatalogRequest() throws MalformedURLException {
		final String url = "http//test.com:8080/rest/v1/sc";
		final String urlParams = "x=1&y=2&z=3";
		setUpConfigMocks();
		when(servletRequest.getRequestURL()).thenReturn(new StringBuffer(url));
		when(servletRequest.getQueryString()).thenReturn(urlParams);
		assertFalse(feProxy.isMsRequest(url));
		feProxy.redirectMsRequestToMservice(servletRequest, configuration);
	}

	@Test
	public void addsBasicAuthToTheProxiedRequest() {
		Configuration.BasicAuthConfig basicAuth = Mockito.mock(Configuration.BasicAuthConfig.class);
		when(basicAuth.isEnabled()).thenReturn(true);
		when(basicAuth.getUserName()).thenReturn("sdc");
		when(basicAuth.getUserPass()).thenReturn("secret");
		when(configuration.getBasicAuth()).thenReturn(basicAuth);
		when(servletRequest.getProtocol()).thenReturn("HTTP/1.1");
		Request request = new HttpClient().newRequest("http://" + BE_HOST + ":" + BE_PORT + "/sdc2/rest/v1/user")
			.attribute(FeProxyServletForTest.CLIENT_REQUEST, servletRequest);

		feProxy.addProxyHeaders(servletRequest, request);

		assertEquals("Basic c2RjOnNlY3JldA==", request.getHeaders().get(HttpHeader.AUTHORIZATION));
	}

	private void setUpConfigMocks() {
		when(catalogFacadeMsConfig.getPath()).thenReturn(msPath);
		when(catalogFacadeMsConfig.getProtocol()).thenReturn(msProtocol);
		when(catalogFacadeMsConfig.getHost()).thenReturn(msHost);
		when(catalogFacadeMsConfig.getPort()).thenReturn(msPort);
		when(catalogFacadeMsConfig.getHealthCheckUri()).thenReturn(msHealth);
	}
	
	/* class for testing only exposes the protected method.*/
	public static class FeProxyServletForTest extends FeProxyServlet{
		private static final long serialVersionUID = 1L;
		static final String CLIENT_REQUEST = CLIENT_REQUEST_ATTRIBUTE;
		@Override
		public String rewriteTarget(HttpServletRequest request) {
			return super.rewriteTarget(request);
		}
		@Override
		public void addProxyHeaders(HttpServletRequest clientRequest, Request proxyRequest) {
			super.addProxyHeaders(clientRequest, proxyRequest);
		}
		@Override
		boolean isMsRequest(String currentUrl) {
			return super.isMsRequest(currentUrl);
		}
	}
}
