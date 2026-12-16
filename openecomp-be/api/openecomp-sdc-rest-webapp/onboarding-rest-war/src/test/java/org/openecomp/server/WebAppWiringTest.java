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

package org.openecomp.server;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.eclipse.jetty.ee10.webapp.WebAppContext;
import org.eclipse.jetty.http.HttpTester;
import org.eclipse.jetty.rewrite.handler.RewriteHandler;
import org.eclipse.jetty.server.Connector;
import org.eclipse.jetty.server.HttpConnectionFactory;
import org.eclipse.jetty.server.LocalConnector;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.server.handler.DefaultHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openecomp.server.wiring.WiringSnapshot;
import org.springframework.boot.web.embedded.jetty.JettyServletWebServerFactory;

class WebAppWiringTest {

    @Test
    void serverIsWiredAsSnapshotted(@TempDir Path tlsFiles) throws Exception {
        WiringSnapshot.assertMatches(ServerSnapshot.render(configureServer(tlsFiles)), "server.txt");
    }

    @Test
    void redirectsContextRootsWithAbsoluteLocationsAndOriginalQueries(@TempDir Path tlsFiles) throws Exception {
        Server server = configureServer(tlsFiles);
        var configuration = ((ServerConnector) server.getConnectors()[0]).getConnectionFactory(HttpConnectionFactory.class)
            .getHttpConfiguration();
        LocalConnector connector = new LocalConnector(server, new HttpConnectionFactory(configuration));
        server.setConnectors(new Connector[]{connector});
        // The docs WAR is assembled after unit tests. Exercise the configured redirects without deploying it.
        ((RewriteHandler) server.getHandler()).setHandler(new DefaultHandler());
        server.start();
        try {
            var docs = HttpTester.parseResponse(connector.getResponse(
                "GET /api-docs?term=a%20b&literal=%25&blank= HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n"));
            assertEquals(302, docs.getStatus());
            assertEquals("http://localhost/api-docs/?term=a%20b&literal=%25&blank=", docs.get("Location"));
            var onboarding = HttpTester.parseResponse(connector.getResponse(
                "POST /onboarding-api HTTP/1.1\r\nHost: localhost\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"));
            assertEquals(302, onboarding.getStatus());
            assertEquals("http://localhost/onboarding-api/", onboarding.get("Location"));
        } finally {
            server.stop();
        }
    }

    private static Server configureServer(Path tlsFiles) throws Exception {
        JettyServletWebServerFactory factory = new JettyServletWebServerFactory();
        OnboardingBeServer.customize(factory);
        Server server = new Server(factory.getThreadPool());
        WebAppContext context = new WebAppContext();
        context.setContextPath(factory.getContextPath());
        server.setHandler(context);
        Properties properties = new Properties();
        properties.setProperty("jetty.sslContext.keyStorePath", Files.createFile(tlsFiles.resolve("keys.p12")).toString());
        properties.setProperty("jetty.sslContext.trustStorePath", Files.createFile(tlsFiles.resolve("trust.jks")).toString());
        properties.setProperty("jetty.sslContext.keyStorePassword", "test");
        properties.setProperty("jetty.sslContext.keyManagerPassword", "test");
        properties.setProperty("jetty.sslContext.trustStorePassword", "test");
        OnboardingBeServer.configure(server, properties);
        return server;
    }

    @Test
    void webAppIsWiredAsSnapshotted() throws Exception {
        WebAppContext context = new WebAppContext();
        context.clearAliasChecks();
        new OnboardingBeWebApp().configure(context);
        WiringSnapshot.assertMatches(ServerSnapshot.render(context), "webapp.txt");
    }
}
