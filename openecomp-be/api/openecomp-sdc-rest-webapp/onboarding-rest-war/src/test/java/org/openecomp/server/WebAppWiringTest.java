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

import static org.eclipse.jetty.ee10.servlet.ServletContextHandler.MAX_FORM_CONTENT_SIZE_KEY;
import static org.eclipse.jetty.ee10.servlet.ServletContextHandler.MAX_FORM_KEYS_KEY;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.Consumer;
import org.eclipse.jetty.ee10.webapp.WebAppContext;
import org.eclipse.jetty.http.HttpTester;
import org.eclipse.jetty.rewrite.handler.RewriteHandler;
import org.eclipse.jetty.server.Connector;
import org.eclipse.jetty.server.ForwardedRequestCustomizer;
import org.eclipse.jetty.server.HttpConfiguration;
import org.eclipse.jetty.server.HttpConnectionFactory;
import org.eclipse.jetty.server.LocalConnector;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.server.handler.DefaultHandler;
import org.eclipse.jetty.util.thread.QueuedThreadPool;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openecomp.server.configuration.OnboardingMvcConfiguration;
import org.openecomp.server.wiring.WiringSnapshot;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.web.embedded.jetty.JettyServletWebServerFactory;
import org.springframework.test.context.support.TestPropertySourceUtils;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;

class WebAppWiringTest {

    @Test
    void serverIsWiredAsSnapshotted(@TempDir Path tlsFiles) throws Exception {
        try (var context = new AnnotationConfigWebApplicationContext()) {
            var factory = loadJettyFactory(context);
            var environment = context.getEnvironment();
            assertEquals("20s", environment.getProperty("spring.lifecycle.timeout-per-shutdown-phase"));
            assertEquals("off", environment.getProperty("spring.main.banner-mode"));
            assertEquals("none", environment.getProperty("server.forward-headers-strategy"));
            assertEquals("0", environment.getProperty("server.jetty.max-form-keys"));
            assertEquals("0B", environment.getProperty("server.jetty.max-http-form-post-size"));
            WiringSnapshot.assertMatches(ServerSnapshot.render(configureServer(factory, tlsFiles)), "server.txt");
        }
    }

    @Test
    void redirectsContextRootsWithAbsoluteLocationsAndOriginalQueries(@TempDir Path tlsFiles) throws Exception {
        try (var context = new AnnotationConfigWebApplicationContext()) {
            var factory = loadJettyFactory(context);
            withLocalConnector(configureServer(factory, tlsFiles), connector -> {
                var docs = request(connector,
                    "GET /api-docs?term=a%20b&literal=%25&blank= HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n");
                assertEquals(302, docs.getStatus());
                assertEquals("http://localhost/api-docs/?term=a%20b&literal=%25&blank=", docs.get("Location"));
                var onboarding = request(connector,
                    "POST /onboarding-api HTTP/1.1\r\nHost: localhost\r\nContent-Length: 0\r\nConnection: close\r\n\r\n");
                assertEquals(302, onboarding.getStatus());
                assertEquals("http://localhost/onboarding-api/", onboarding.get("Location"));
            });
        }
    }

    @Test
    void appliesBootOverridesToJettyFactory(@TempDir Path tlsFiles) throws Exception {
        try (var context = new AnnotationConfigWebApplicationContext()) {
            var factory = loadJettyFactory(context, "ONBOARDING_CONTEXT_PATH=/onboarding.v2",
                "server.jetty.threads.min=13", "server.jetty.threads.max=250", "server.jetty.threads.idle-timeout=45s");
            assertEquals("/onboarding.v2", factory.getContextPath());
            var threadPool = (QueuedThreadPool) factory.getThreadPool();
            assertEquals(13, threadPool.getMinThreads());
            assertEquals(250, threadPool.getMaxThreads());
            assertEquals(45000, threadPool.getIdleTimeout());

            withLocalConnector(configureServer(factory, tlsFiles), connector -> {
                var onboarding = request(connector,
                    "GET /onboarding.v2?term=a%20b HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n");
                assertEquals(302, onboarding.getStatus());
                assertEquals("http://localhost/onboarding.v2/?term=a%20b", onboarding.get("Location"));
                var other = request(connector,
                    "GET /onboardingXv2 HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n");
                assertEquals(404, other.getStatus());
                assertNull(other.get("Location"));
            });
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api-docs", "/api-docs/assets"})
    void rejectsReservedDocsContextPath(String contextPath) {
        try (var context = new AnnotationConfigWebApplicationContext()) {
            var factory = loadJettyFactory(context, "server.servlet.context-path=" + contextPath);
            var error = assertThrows(IllegalArgumentException.class, () -> factory.getWebServer().destroy());
            assertEquals("server.servlet.context-path cannot use the reserved /api-docs path", error.getMessage());
        }
    }

    @Test
    @ResourceLock(Resources.SYSTEM_PROPERTIES)
    void productionFactoryPreservesForwardedHeaderBehaviorAndNativeFormLimits(@TempDir Path tlsFiles) throws Exception {
        var properties = tlsProperties(tlsFiles);
        properties.setProperty(MAX_FORM_KEYS_KEY, "123");
        properties.setProperty(MAX_FORM_CONTENT_SIZE_KEY, "12345");
        Map<String, String> previousProperties = new HashMap<>();
        for (String name : properties.stringPropertyNames()) {
            previousProperties.put(name, System.setProperty(name, properties.getProperty(name)));
        }
        try (var context = new AnnotationConfigWebApplicationContext()) {
            var factory = loadJettyFactory(context, "spring.main.cloud-platform=cloud_foundry");
            List<HttpConfiguration> httpConfigurations = new ArrayList<>();
            factory.addServerCustomizers(server -> {
                var rewrite = assertInstanceOf(RewriteHandler.class, server.getHandler());
                var onboarding = rewrite.getDescendants(WebAppContext.class).stream()
                    .filter(webApp -> webApp.getContextPath().equals("/onboarding-api")).findFirst().orElseThrow();
                assertEquals(123, onboarding.getMaxFormKeys());
                assertEquals(12345, onboarding.getMaxFormContentSize());
                for (Connector connector : server.getConnectors()) {
                    httpConfigurations.add(connector.getConnectionFactory(HttpConnectionFactory.class).getHttpConfiguration());
                }
                // Keep the factory's connector customization while skipping deployment of the two web applications.
                server.setHandler(new DefaultHandler());
            });
            var webServer = factory.getWebServer();
            try {
                assertEquals(2, httpConfigurations.size());
                for (HttpConfiguration configuration : httpConfigurations) {
                    assertNull(configuration.getCustomizer(ForwardedRequestCustomizer.class));
                }
            } finally {
                webServer.destroy();
            }
        } finally {
            previousProperties.forEach(WebAppWiringTest::restoreSystemProperty);
        }
    }

    private static void restoreSystemProperty(String name, String previousValue) {
        if (previousValue == null) {
            System.clearProperty(name);
        } else {
            System.setProperty(name, previousValue);
        }
    }

    private static JettyServletWebServerFactory loadJettyFactory(AnnotationConfigWebApplicationContext context, String... overrides) {
        TestPropertySourceUtils.addInlinedPropertiesToEnvironment(context, "spring.config.location=classpath:/");
        TestPropertySourceUtils.addInlinedPropertiesToEnvironment(context, overrides);
        ConfigDataEnvironmentPostProcessor.applyTo(context.getEnvironment());
        context.setAllowBeanDefinitionOverriding(true);
        context.setAllowCircularReferences(true);
        context.addBeanFactoryPostProcessor(beanFactory -> {
            var registry = (BeanDefinitionRegistry) beanFactory;
            String mvcConfiguration = OnboardingMvcConfiguration.class.getName();
            for (String beanName : beanFactory.getBeanDefinitionNames()) {
                var definition = beanFactory.getBeanDefinition(beanName);
                // MVC handler mappings require a servlet context and instantiate Cassandra-backed REST services.
                if (mvcConfiguration.equals(definition.getFactoryBeanName())) {
                    registry.removeBeanDefinition(beanName);
                } else {
                    definition.setLazyInit(true);
                }
            }
        });
        context.register(OnboardingBeApplication.class);
        // Attaching a ServletContext would make Boot skip its embedded Jetty customizer.
        context.refresh();
        return context.getBean(JettyServletWebServerFactory.class);
    }

    private static void withLocalConnector(Server server, Consumer<LocalConnector> assertions) throws Exception {
        var configuration = ((ServerConnector) server.getConnectors()[0]).getConnectionFactory(HttpConnectionFactory.class)
            .getHttpConfiguration();
        LocalConnector connector = new LocalConnector(server, new HttpConnectionFactory(configuration));
        server.setConnectors(new Connector[]{connector});
        // The docs WAR is assembled after unit tests. Exercise the configured redirects without deploying it.
        ((RewriteHandler) server.getHandler()).setHandler(new DefaultHandler());
        server.start();
        try {
            assertions.accept(connector);
        } finally {
            server.stop();
        }
    }

    private static HttpTester.Response request(LocalConnector connector, String request) {
        return assertDoesNotThrow(() -> HttpTester.parseResponse(connector.getResponse(request)));
    }

    private static Server configureServer(JettyServletWebServerFactory factory, Path tlsFiles) throws Exception {
        Server server = new Server(factory.getThreadPool());
        WebAppContext context = new WebAppContext();
        context.setContextPath(factory.getContextPath());
        server.setHandler(context);
        OnboardingBeServer.configure(server, tlsProperties(tlsFiles), factory.getContextPath());
        return server;
    }

    private static Properties tlsProperties(Path tlsFiles) throws Exception {
        Properties properties = new Properties();
        properties.setProperty("jetty.sslContext.keyStorePath", Files.createFile(tlsFiles.resolve("keys.p12")).toString());
        properties.setProperty("jetty.sslContext.trustStorePath", Files.createFile(tlsFiles.resolve("trust.jks")).toString());
        properties.setProperty("jetty.sslContext.keyStorePassword", "test");
        properties.setProperty("jetty.sslContext.keyManagerPassword", "test");
        properties.setProperty("jetty.sslContext.trustStorePassword", "test");
        return properties;
    }

    @Test
    void webAppIsWiredAsSnapshotted() throws Exception {
        WebAppContext context = new WebAppContext();
        context.clearAliasChecks();
        new OnboardingBeWebApp().configure(context);
        WiringSnapshot.assertMatches(ServerSnapshot.render(context), "webapp.txt");
    }
}
