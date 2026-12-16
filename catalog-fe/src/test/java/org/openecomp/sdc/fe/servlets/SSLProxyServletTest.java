/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2026 Deutsche Telekom AG. All rights reserved.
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

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import org.eclipse.jetty.client.HttpClient;
import org.eclipse.jetty.http.HttpCookieStore;
import org.eclipse.jetty.util.thread.QueuedThreadPool;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.openecomp.sdc.common.api.Constants;
import org.openecomp.sdc.fe.config.Configuration;
import org.openecomp.sdc.fe.config.ConfigurationManager;

class SSLProxyServletTest {

    private final ExposedProxyServlet servlet = new ExposedProxyServlet();
    private final QueuedThreadPool serverThreads = new QueuedThreadPool();

    @AfterEach
    void destroy() throws Exception {
        servlet.destroy();
        serverThreads.stop();
    }

    @Test
    void plainBackendClientKeepsNoCookies() throws Exception {
        HttpClient client = startedClientFor("http");

        assertTrue(client.isStarted());
        assertInstanceOf(HttpCookieStore.Empty.class, client.getHttpCookieStore());
    }

    @Test
    void secureBackendClientKeepsNoCookies() throws Exception {
        HttpClient client = startedClientFor("https");

        assertTrue(client.isStarted());
        assertInstanceOf(HttpCookieStore.Empty.class, client.getHttpCookieStore());
    }

    private HttpClient startedClientFor(String beProtocol) throws Exception {
        Configuration configuration = mock(Configuration.class);
        when(configuration.getBeProtocol()).thenReturn(beProtocol);
        ConfigurationManager configurationManager = mock(ConfigurationManager.class);
        when(configurationManager.getConfiguration()).thenReturn(configuration);
        ServletContext context = mock(ServletContext.class);
        when(context.getAttribute(Constants.CONFIGURATION_MANAGER_ATTR)).thenReturn(configurationManager);
        serverThreads.start();
        when(context.getAttribute("org.eclipse.jetty.server.Executor")).thenReturn(serverThreads);
        ServletConfig config = mock(ServletConfig.class);
        when(config.getServletContext()).thenReturn(context);
        when(config.getServletName()).thenReturn("FeProxy");

        servlet.init(config);
        return servlet.client();
    }

    private static final class ExposedProxyServlet extends FeProxyServlet {

        private static final long serialVersionUID = 1L;

        HttpClient client() {
            return getHttpClient();
        }
    }
}
