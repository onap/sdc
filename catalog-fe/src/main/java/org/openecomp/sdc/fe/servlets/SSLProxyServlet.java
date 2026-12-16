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

import jakarta.servlet.ServletException;

import org.eclipse.jetty.client.HttpClient;
import org.eclipse.jetty.ee10.proxy.ProxyServlet;
import org.eclipse.jetty.io.ClientConnector;
import org.eclipse.jetty.util.ssl.SslContextFactory;
import org.onap.config.api.JettySSLUtils;
import org.openecomp.sdc.common.api.Constants;
import org.openecomp.sdc.fe.config.Configuration;
import org.openecomp.sdc.fe.config.ConfigurationManager;
import org.openecomp.sdc.fe.utils.BeProtocol;

public abstract class SSLProxyServlet extends ProxyServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected HttpClient createHttpClient() throws ServletException {
        HttpClient client = super.createHttpClient();
        int requestTimeout = configuration().getRequestTimeout() * 1000;
        if (requestTimeout == 0) {
            requestTimeout = 1200_000;
        }
        setTimeout(requestTimeout);
        client.setIdleTimeout(requestTimeout);
        return client;
    }

    @Override
    protected ClientConnector newClientConnector() {
        ClientConnector connector = super.newClientConnector();
        if (!configuration().getBeProtocol().equals(BeProtocol.HTTP.getProtocolName())) {
            connector.setSslContextFactory(backendSslContextFactory());
        }
        return connector;
    }

    private Configuration configuration() {
        return ((ConfigurationManager) getServletConfig().getServletContext().getAttribute(Constants.CONFIGURATION_MANAGER_ATTR))
            .getConfiguration();
    }

    private static SslContextFactory.Client backendSslContextFactory() {
        JettySSLUtils.JettySslConfig sslConfig = JettySSLUtils.getSSLConfig();
        SslContextFactory.Client sslContextFactory = new SslContextFactory.Client();
        sslContextFactory.setKeyStorePath(sslConfig.getKeystorePath());
        sslContextFactory.setKeyStoreType(sslConfig.getKeystoreType());
        sslContextFactory.setKeyStorePassword(sslConfig.getKeystorePass());
        sslContextFactory.setKeyManagerPassword(sslConfig.getKeyStoreManager());
        sslContextFactory.setTrustStorePath(sslConfig.getTruststorePath());
        sslContextFactory.setTrustStoreType(sslConfig.getTruststoreType());
        sslContextFactory.setTrustStorePassword(sslConfig.getTruststorePass());
        return sslContextFactory;
    }
}
