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

package org.openecomp.sdc.be.server;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.annotation.Priority;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import org.eclipse.jetty.ee10.webapp.WebAppContext;
import org.eclipse.jetty.server.Connector;
import org.eclipse.jetty.server.HttpConnectionFactory;
import org.eclipse.jetty.server.LocalConnector;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openecomp.sdc.be.filters.BasicAuthenticationFilter;
import org.openecomp.sdc.be.filters.BeServletFilter;
import org.openecomp.sdc.be.filters.ComponentsAvailabilityFilter;
import org.openecomp.sdc.be.wiring.WiringSnapshot;
import org.springframework.boot.web.embedded.jetty.JettyServletWebServerFactory;

class WebAppWiringTest {

    @Test
    void serverIsWiredAsSnapshotted(@TempDir Path directory) throws Exception {
        WiringSnapshot.assertMatches(ServerSnapshot.render(configureServer(directory)), "server.txt");
    }

    @Test
    void redirectsTheRootAndRejectsAmbiguousPaths(@TempDir Path directory) throws Exception {
        Server server = configureServer(directory);
        var configuration = ((ServerConnector) server.getConnectors()[0]).getConnectionFactory(HttpConnectionFactory.class)
            .getHttpConfiguration();
        LocalConnector connector = new LocalConnector(server, new HttpConnectionFactory(configuration));
        server.setConnectors(new Connector[]{connector});
        server.start();
        try {
            assertThat(connector.getResponse(request("/"))).startsWith("HTTP/1.1 302")
                .contains("Location: http://localhost/swagger-ui/index.html");
            for (String path : List.of("/sdc2/rest/x%2Fy", "/sdc2/rest//x", "/sdc2/rest/%2e%2e/x")) {
                assertThat(connector.getResponse(request(path))).startsWith("HTTP/1.1 400");
            }
        } finally {
            server.stop();
        }
    }

    private static String request(String path) {
        return "GET " + path + " HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n";
    }

    private static Server configureServer(Path directory) throws Exception {
        JettyServletWebServerFactory factory = new JettyServletWebServerFactory();
        CatalogBeServer.customize(factory);
        Server server = new Server(factory.getThreadPool());
        WebAppContext context = new WebAppContext();
        context.setBaseResourceAsPath(directory);
        server.setHandler(context);
        Path keystore = Files.createFile(directory.resolve("keystore"));
        Properties properties = new Properties();
        properties.setProperty("jetty.sslContext.keyStorePath", keystore.toString());
        properties.setProperty("jetty.sslContext.trustStorePath", keystore.toString());
        CatalogBeServer.configure(server, properties);
        return server;
    }

    @Test
    void keepsJakartaPrioritiesOnCatalogFilters() {
        assertThat(BeServletFilter.class.getAnnotation(Priority.class)).isNotNull().extracting(Priority::value).isEqualTo(1);
        assertThat(BasicAuthenticationFilter.class.getAnnotation(Priority.class)).isNotNull().extracting(Priority::value).isEqualTo(10);
        assertThat(ComponentsAvailabilityFilter.class.getAnnotation(Priority.class)).isNotNull().extracting(Priority::value).isEqualTo(11);
    }

    @Test
    void webAppIsWiredAsSnapshotted() throws Exception {
        WebAppContext context = new WebAppContext();
        context.clearAliasChecks();
        new CatalogBeWebApp().configure(context);
        WiringSnapshot.assertMatches(ServerSnapshot.render(context), "webapp.txt");
    }
}
