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

import java.nio.file.Paths;
import java.util.List;
import java.util.Properties;
import java.util.regex.Pattern;
import org.eclipse.jetty.ee10.webapp.WebAppContext;
import org.eclipse.jetty.http.HttpCompliance;
import org.eclipse.jetty.rewrite.handler.RedirectRegexRule;
import org.eclipse.jetty.rewrite.handler.RewriteHandler;
import org.eclipse.jetty.server.Connector;
import org.eclipse.jetty.server.Handler;
import org.eclipse.jetty.server.HttpConfiguration;
import org.eclipse.jetty.server.HttpConnectionFactory;
import org.eclipse.jetty.server.SecureRequestCustomizer;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.server.SslConnectionFactory;
import org.eclipse.jetty.server.handler.ContextHandlerCollection;
import org.eclipse.jetty.server.handler.DefaultHandler;
import org.eclipse.jetty.util.ssl.SslContextFactory;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.web.embedded.EmbeddedWebServerFactoryCustomizerAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.ServletWebServerFactoryAutoConfiguration;
import org.springframework.boot.web.embedded.jetty.JettyServletWebServerFactory;
import org.springframework.boot.web.server.MimeMappings;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The Jetty server around onboarding-be, configured the way the Jetty distribution configured it from
 * {@code jetty.xml} and the http, https and ssl modules. It reads the same {@code jetty.*} properties as the
 * {@code start.d} files the deployments mounted, with their values as defaults, so a deployment that overrode them
 * sets them as system properties.
 */
@Configuration(proxyBeanMethods = false)
@ImportAutoConfiguration({ServletWebServerFactoryAutoConfiguration.class, EmbeddedWebServerFactoryCustomizerAutoConfiguration.class})
class OnboardingBeServer {

    private static final String API_DOCS_CONTEXT_PATH = "/api-docs";

    @Bean
    WebServerFactoryCustomizer<JettyServletWebServerFactory> onboardingBeServerCustomizer() {
        return OnboardingBeServer::customize;
    }

    private static void customize(JettyServletWebServerFactory factory) {
        // Rather than Boot's "application": the WAR's context was named after the WAR file.
        factory.setDisplayName("onboarding-be");
        // Jetty's own MIME types, as in the distribution, rather than Boot's list on top of them.
        factory.setMimeMappings(new MimeMappings());
        factory.addConfigurations(new OnboardingBeWebApp());
        factory.addServerCustomizers(server -> configure(server, System.getProperties(), factory.getContextPath()));
    }

    /**
     * Replaces the connector Boot created, and puts the application next to the swagger UI's {@code api-docs.war}
     * and in front of the default handler, as the distribution's deployer did.
     */
    static void configure(Server server, Properties properties, String contextPath) {
        if (contextPath.equals(API_DOCS_CONTEXT_PATH) || contextPath.startsWith(API_DOCS_CONTEXT_PATH + "/")) {
            throw new IllegalArgumentException("server.servlet.context-path cannot use the reserved " + API_DOCS_CONTEXT_PATH + " path");
        }
        HttpConfiguration httpConfig = new HttpConfiguration();
        httpConfig.setSecurePort(8443);
        httpConfig.setSendServerVersion(false);
        httpConfig.setSendDateHeader(false);
        httpConfig.setHeaderCacheSize(1024);
        httpConfig.setRelativeRedirectAllowed(false);
        server.setConnectors(new Connector[]{httpConnector(server, httpConfig, properties), httpsConnector(server, httpConfig, properties)});

        WebAppContext apiDocs = new WebAppContext();
        apiDocs.setContextPath(API_DOCS_CONTEXT_PATH);
        apiDocs.setDisplayName("api-docs");
        apiDocs.setWar(Paths.get("webapps/api-docs.war").toAbsolutePath().toString());
        ContextHandlerCollection contexts = new ContextHandlerCollection();
        contexts.setHandlers(List.of(server.getHandler(), apiDocs));
        // Preserve the distribution's 302 for context roots requested without a trailing slash.
        String docsPattern = Pattern.quote(apiDocs.getContextPath());
        String contextRoots = contextPath.isEmpty() ? docsPattern : Pattern.quote(contextPath) + "|" + docsPattern;
        RedirectRegexRule contextRedirect = new RedirectRegexRule("(" + contextRoots + ")", "$1/");
        contextRedirect.setMatchQuery(false);
        contextRedirect.setAddQueries(true);
        RewriteHandler rewrite = new RewriteHandler();
        rewrite.addRule(contextRedirect);
        rewrite.setHandler(new Handler.Sequence(contexts, new DefaultHandler()));
        server.setHandler(rewrite);
    }

    private static ServerConnector httpConnector(Server server, HttpConfiguration httpConfig, Properties properties) {
        HttpConfiguration plainConfig = new HttpConfiguration(httpConfig);
        plainConfig.setHttpCompliance(HttpCompliance.RFC7230.with("RFC7230_CASE_INSENSITIVE_METHOD",
            HttpCompliance.Violation.CASE_INSENSITIVE_METHOD));
        ServerConnector connector = new ServerConnector(server, new HttpConnectionFactory(plainConfig));
        connector.setHost(properties.getProperty("jetty.http.host"));
        connector.setPort(Integer.parseInt(properties.getProperty("jetty.http.port", "8081")));
        connector.setIdleTimeout(Long.parseLong(properties.getProperty("jetty.http.idleTimeout", "30000")));
        return connector;
    }

    /**
     * The image's {@code etc/org.onap.sdc.p12} serves the HTTPS connector unless a deployment configures its own;
     * {@code startup.sh} sets its passwords.
     */
    private static ServerConnector httpsConnector(Server server, HttpConfiguration httpConfig, Properties properties) {
        SslContextFactory.Server ssl = new SslContextFactory.Server();
        ssl.setKeyStorePath(Paths.get(properties.getProperty("jetty.sslContext.keyStorePath", "etc/org.onap.sdc.p12")).toAbsolutePath().toString());
        ssl.setKeyStorePassword(properties.getProperty("jetty.sslContext.keyStorePassword"));
        ssl.setKeyManagerPassword(properties.getProperty("jetty.sslContext.keyManagerPassword"));
        ssl.setKeyStoreType(properties.getProperty("jetty.sslContext.keyStoreType", "JKS"));
        ssl.setTrustStorePath(Paths.get(properties.getProperty("jetty.sslContext.trustStorePath", "etc/org.onap.sdc.trust.jks")).toAbsolutePath().toString());
        ssl.setTrustStorePassword(properties.getProperty("jetty.sslContext.trustStorePassword"));
        ssl.setTrustStoreType(properties.getProperty("jetty.sslContext.trustStoreType"));
        ssl.setNeedClientAuth(Boolean.parseBoolean(properties.getProperty("jetty.sslContext.needClientAuth", "false")));

        HttpConfiguration httpsConfig = new HttpConfiguration(httpConfig);
        httpsConfig.addCustomizer(new SecureRequestCustomizer());
        httpsConfig.setHttpCompliance(HttpCompliance.RFC7230);
        ServerConnector connector = new ServerConnector(server, new SslConnectionFactory(ssl, "http/1.1"),
            new HttpConnectionFactory(httpsConfig));
        connector.setHost(properties.getProperty("jetty.ssl.host"));
        connector.setPort(Integer.parseInt(properties.getProperty("jetty.ssl.port", "8445")));
        connector.setIdleTimeout(Long.parseLong(properties.getProperty("jetty.ssl.idleTimeout", "30000")));
        return connector;
    }
}
