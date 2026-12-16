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

package org.openecomp.sdc.fe.server;

import ch.qos.logback.classic.ViewStatusMessagesServlet;
import ch.qos.logback.classic.servlet.LogbackServletContextListener;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import javax.servlet.DispatcherType;
import javax.servlet.Filter;
import javax.servlet.Servlet;
import org.eclipse.jetty.ee8.nested.ServletConstraint;
import org.eclipse.jetty.ee8.security.ConstraintMapping;
import org.eclipse.jetty.ee8.security.ConstraintSecurityHandler;
import org.eclipse.jetty.ee8.servlet.DefaultServlet;
import org.eclipse.jetty.ee8.servlet.ErrorPageErrorHandler;
import org.eclipse.jetty.ee8.servlet.FilterHolder;
import org.eclipse.jetty.ee8.servlet.ServletContextHandler;
import org.eclipse.jetty.ee8.servlet.ServletHolder;
import org.eclipse.jetty.http.HttpCompliance;
import org.eclipse.jetty.rewrite.handler.RedirectPatternRule;
import org.eclipse.jetty.rewrite.handler.RedirectRegexRule;
import org.eclipse.jetty.rewrite.handler.RewriteHandler;
import org.eclipse.jetty.server.AsyncRequestLogWriter;
import org.eclipse.jetty.server.CustomRequestLog;
import org.eclipse.jetty.server.ForwardedRequestCustomizer;
import org.eclipse.jetty.server.HttpConfiguration;
import org.eclipse.jetty.server.Handler;
import org.eclipse.jetty.server.HttpConnectionFactory;
import org.eclipse.jetty.server.SecureRequestCustomizer;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.server.SslConnectionFactory;
import org.eclipse.jetty.server.handler.ContextHandlerCollection;
import org.eclipse.jetty.server.handler.DefaultHandler;
import org.eclipse.jetty.server.handler.gzip.GzipHandler;
import org.eclipse.jetty.util.ssl.SslContextFactory;
import org.eclipse.jetty.util.thread.QueuedThreadPool;
import org.glassfish.jersey.media.multipart.MultiPartFeature;
import org.glassfish.jersey.server.ServerProperties;
import org.glassfish.jersey.servlet.ServletContainer;
import org.openecomp.sdc.fe.filters.CacheControlFilter;
import org.openecomp.sdc.fe.filters.ContentSecurityPolicyHeaderFilter;
import org.openecomp.sdc.fe.filters.DefaultUserIdFilter;
import org.openecomp.sdc.fe.filters.GzipFilter;
import org.openecomp.sdc.fe.filters.SdcAuditLogServletFilter;
import org.openecomp.sdc.fe.listen.FEAppContextListener;
import org.openecomp.sdc.fe.servlets.FeProxyServlet;
import org.openecomp.sdc.fe.servlets.PortalServlet;

/**
 * The sdc-frontend server: the catalog UI and its proxy at {@code /sdc1}, the onboarding UI at {@code /onboarding}.
 * It is configured the way the Jetty distribution configured it with the image's {@code start.d} files, and reads the
 * same {@code jetty.*} properties those files set, so a deployment that overrode them sets them as system properties.
 * {@code jetty.ssl.enabled=false} stands in for leaving out the {@code ssl} and {@code https} modules, and setting
 * {@code jetty.requestlog.filePath} for adding the request log module.
 */
public final class FeServer {

    private static final String DIR_ALLOWED = "org.eclipse.jetty.servlet.Default.dirAllowed";
    private static final EnumSet<DispatcherType> REQUEST = EnumSet.of(DispatcherType.REQUEST);
    private static final Path WEBAPP = Paths.get("webapp");

    /**
     * The default servlet of Jetty's {@code webdefault.xml}, which the distribution added to every web application.
     */
    private static final Map<String, String> WEBDEFAULT_DEFAULT_SERVLET = Map.of(
        "acceptRanges", "true",
        "dirAllowed", "true",
        "welcomeServlets", "false",
        "redirectWelcome", "false",
        "maxCacheSize", "256000000",
        "maxCachedFileSize", "200000000",
        "maxCachedFiles", "2048",
        "etags", "false",
        "useFileMappedBuffer", "true");

    private FeServer() {
    }

    public static void main(String[] args) throws Exception {
        Server server = create(System.getProperties());
        server.start();
        server.join();
    }

    static Server create(Properties properties) {
        return create(properties, WEBAPP);
    }

    static Server create(Properties properties, Path webappRoot) {
        Server server = new Server(new QueuedThreadPool(200, 10, 60000));
        server.setStopAtShutdown(true);
        server.setStopTimeout(5000);

        HttpConfiguration httpConfig = new HttpConfiguration();
        httpConfig.setSecurePort(8443);
        httpConfig.setSendServerVersion(false);
        httpConfig.setSendDateHeader(false);
        httpConfig.setHeaderCacheSize(1024);
        // SDC is reached through a TLS-terminating gateway; without these Jetty sees plain HTTP and redirects the browser to http://.
        httpConfig.addCustomizer(new ForwardedRequestCustomizer());
        httpConfig.setRelativeRedirectAllowed(true);
        server.addConnector(httpConnector(server, httpConfig, properties));
        if (Boolean.parseBoolean(properties.getProperty("jetty.ssl.enabled", "true"))) {
            server.addConnector(httpsConnector(server, httpConfig, properties));
        }

        DefaultHandler defaultHandler = new DefaultHandler();
        defaultHandler.setShowContexts(false);
        Handler.Sequence handlers = new Handler.Sequence(new ContextHandlerCollection(
            catalogContext(webappRoot).getCoreContextHandler(), onboardingContext(webappRoot).getCoreContextHandler()), defaultHandler);

        GzipHandler gzip = new GzipHandler();
        gzip.setMinGzipSize(1024);
        gzip.setIncludedMethodList("GET,POST");
        gzip.setHandler(handlers);

        RewriteHandler rewrite = new RewriteHandler();
        rewrite.addRule(new RedirectPatternRule("", "/sdc1"));
        RedirectRegexRule contextRedirect = new RedirectRegexRule("^(/sdc1|/onboarding)$", "$1/");
        contextRedirect.setMatchQuery(false);
        contextRedirect.setAddQueries(true);
        rewrite.addRule(contextRedirect);
        rewrite.setHandler(gzip);
        server.setHandler(rewrite);
        if (properties.getProperty("jetty.requestlog.filePath") != null) {
            server.setRequestLog(requestLog(properties));
        }
        return server;
    }

    /**
     * What the {@code customrequestlog} module configured. The format is read under the name Jetty 10 and later use as
     * well as under the Jetty 9.4 one.
     */
    private static CustomRequestLog requestLog(Properties properties) {
        AsyncRequestLogWriter writer = new AsyncRequestLogWriter(
            Paths.get(properties.getProperty("jetty.requestlog.filePath")).toAbsolutePath().toString());
        writer.setFilenameDateFormat(properties.getProperty("jetty.requestlog.filenameDateFormat", "yyyy_MM_dd"));
        writer.setRetainDays(Integer.parseInt(properties.getProperty("jetty.requestlog.retainDays", "90")));
        writer.setAppend(Boolean.parseBoolean(properties.getProperty("jetty.requestlog.append", "false")));
        writer.setTimeZone(properties.getProperty("jetty.requestlog.timezone", "GMT"));
        String format = properties.getProperty("jetty.requestlog.formatString",
            properties.getProperty("jetty.customrequestlog.formatString", CustomRequestLog.EXTENDED_NCSA_FORMAT));
        return new CustomRequestLog(writer, format);
    }

    private static ServerConnector httpConnector(Server server, HttpConfiguration httpConfig, Properties properties) {
        HttpConfiguration plainConfig = new HttpConfiguration(httpConfig);
        plainConfig.setHttpCompliance(HttpCompliance.RFC7230.with("RFC7230_CASE_INSENSITIVE_METHOD",
            HttpCompliance.Violation.CASE_INSENSITIVE_METHOD));
        ServerConnector connector = new ServerConnector(server, new HttpConnectionFactory(plainConfig));
        connector.setHost(properties.getProperty("jetty.http.host"));
        connector.setPort(Integer.parseInt(properties.getProperty("jetty.http.port", "8181")));
        connector.setIdleTimeout(Long.parseLong(properties.getProperty("jetty.http.idleTimeout", "30000")));
        return connector;
    }

    /**
     * The keystore defaults are those of Jetty's {@code jetty-ssl-context.xml}; the image generates its self-signed
     * {@code etc/keystore} with the passwords they stand for.
     */
    private static ServerConnector httpsConnector(Server server, HttpConfiguration httpConfig, Properties properties) {
        SslContextFactory.Server ssl = new SslContextFactory.Server();
        String configuredKeyStore = properties.getProperty("jetty.sslContext.keyStorePath");
        String keyStorePath = configuredKeyStore == null ? "etc/keystore" : configuredKeyStore;
        ssl.setKeyStorePath(Paths.get(keyStorePath).toAbsolutePath().toString());
        ssl.setKeyStorePassword(properties.getProperty("jetty.sslContext.keyStorePassword", "OBF:1vny1zlo1x8e1vnw1vn61x8g1zlu1vn4"));
        ssl.setKeyManagerPassword(properties.getProperty("jetty.sslContext.keyManagerPassword", "OBF:1u2u1wml1z7s1z7a1wnl1u2g"));
        ssl.setKeyStoreType(properties.getProperty("jetty.sslContext.keyStoreType", "JKS"));
        ssl.setTrustStorePath(Paths.get(properties.getProperty("jetty.sslContext.trustStorePath", "etc/keystore")).toAbsolutePath().toString());
        ssl.setTrustStorePassword(properties.getProperty("jetty.sslContext.trustStorePassword"));
        ssl.setTrustStoreType(properties.getProperty("jetty.sslContext.trustStoreType"));
        ssl.setNeedClientAuth(Boolean.parseBoolean(properties.getProperty("jetty.sslContext.needClientAuth", "false")));

        HttpConfiguration httpsConfig = new HttpConfiguration(httpConfig);
        httpsConfig.setHttpCompliance(HttpCompliance.RFC7230);
        // Service names and pod IPs may be absent from the certificate generated in the image.
        boolean sniHostCheck = Boolean.parseBoolean(properties.getProperty("jetty.ssl.sniHostCheck",
            Boolean.toString(configuredKeyStore != null)));
        httpsConfig.addCustomizer(new SecureRequestCustomizer(sniHostCheck));
        ServerConnector connector = new ServerConnector(server, new SslConnectionFactory(ssl, "http/1.1"), new HttpConnectionFactory(httpsConfig));
        connector.setHost(properties.getProperty("jetty.ssl.host"));
        connector.setPort(Integer.parseInt(properties.getProperty("jetty.ssl.port", "9443")));
        connector.setIdleTimeout(Long.parseLong(properties.getProperty("jetty.ssl.idleTimeout", "30000")));
        return connector;
    }

    static ServletContextHandler catalogContext() {
        return catalogContext(WEBAPP);
    }

    static ServletContextHandler catalogContext(Path webappRoot) {
        ServletContextHandler context = webAppContext(webappRoot, "/sdc1", "sdc1");
        context.addEventListener(new FEAppContextListener());
        context.addEventListener(new LogbackServletContextListener());

        addFilter(context, "contentSecurityPolicyHeaderFilter", ContentSecurityPolicyHeaderFilter.class, "/*");
        addFilter(context, "defaultUserIdFilter", DefaultUserIdFilter.class, "/*");
        addFilter(context, "AuditLogServletFilter", SdcAuditLogServletFilter.class, "/*");
        addFilter(context, "gzipFilter", GzipFilter.class, "*.jsgz");
        addFilter(context, "cacheControlFilter", CacheControlFilter.class, "*.jsgz", "*.js", "*.css", "*.png", "*.woff", "*.woff2");

        ServletHolder jersey = servlet("jersey", ServletContainer.class);
        jersey.setInitParameter(ServerProperties.PROVIDER_PACKAGES, "org.openecomp.sdc.fe.servlets");
        jersey.setInitParameter(ServerProperties.PROVIDER_CLASSNAMES, MultiPartFeature.class.getName());
        jersey.setInitOrder(1);
        context.addServlet(jersey, "/rest/*");
        context.addServlet(servlet("ViewStatusMessages", ViewStatusMessagesServlet.class), "/lbClassicStatus");
        ServletHolder feProxy = servlet("FeProxy", FeProxyServlet.class);
        feProxy.setInitOrder(1);
        context.addServlet(feProxy, "/feProxy/*");
        context.addServlet(servlet("Portal", PortalServlet.class), "/portal");

        ServletHolder defaultServlet = new ServletHolder("default", DefaultServlet.class);
        defaultServlet.setInitParameters(WEBDEFAULT_DEFAULT_SERVLET);
        defaultServlet.setInitOrder(0);
        defaultServlet.setAsyncSupported(false);
        context.addServlet(defaultServlet, "/");
        return context;
    }

    static ServletContextHandler onboardingContext() {
        return onboardingContext(WEBAPP);
    }

    static ServletContextHandler onboardingContext(Path webappRoot) {
        ServletContextHandler context = webAppContext(webappRoot, "/onboarding", "onboarding");
        ServletHolder scripts = new ServletHolder("js", DefaultServlet.class);
        scripts.setInitParameter("cacheControl", "public, no-cache");
        scripts.setInitParameter("etags", "true");
        scripts.setAsyncSupported(false);
        context.addServlet(scripts, "*.js");
        ServletHolder resources = new ServletHolder("resources", DefaultServlet.class);
        resources.setInitParameter("cacheControl", "public, max-age=31536000");
        resources.setInitParameter("etags", "true");
        resources.setAsyncSupported(false);
        context.addServlet(resources, "/");
        return context;
    }

    /**
     * A context with what a deployed WAR got from Jetty's {@code webdefault.xml} besides the default servlet: sessions
     * that time out after 30 minutes and TRACE refused with 403. The image stages both UIs in {@code webapp/}.
     */
    private static ServletContextHandler webAppContext(Path webappRoot, String contextPath, String staticRoot) {
        ServletContextHandler context = new ServletContextHandler(ServletContextHandler.SESSIONS | ServletContextHandler.SECURITY);
        context.setContextPath(contextPath);
        context.setBaseResourceAsPath(webappRoot.resolve(staticRoot).toAbsolutePath());
        context.setProtectedTargets(new String[]{"/WEB-INF", "/META-INF"});
        context.setWelcomeFiles(new String[]{"index.html"});
        context.setInitParameter(DIR_ALLOWED, "false");
        context.getSessionHandler().setMaxInactiveInterval(30 * 60);
        context.setErrorHandler(new ErrorPageErrorHandler());
        context.setSecurityHandler(traceDisabled());
        return context;
    }

    private static ConstraintSecurityHandler traceDisabled() {
        ServletConstraint forbidden = new ServletConstraint();
        forbidden.setName("Disable TRACE");
        forbidden.setAuthenticate(true);
        forbidden.setRoles(new String[0]);
        ConstraintMapping trace = new ConstraintMapping();
        trace.setPathSpec("/");
        trace.setMethod("TRACE");
        trace.setConstraint(forbidden);

        ServletConstraint open = new ServletConstraint();
        open.setName("Enable everything but TRACE");
        ConstraintMapping everythingElse = new ConstraintMapping();
        everythingElse.setPathSpec("/");
        everythingElse.setMethodOmissions(new String[]{"TRACE"});
        everythingElse.setConstraint(open);

        ConstraintSecurityHandler security = new ConstraintSecurityHandler();
        security.setConstraintMappings(List.of(trace, everythingElse));
        return security;
    }

    private static void addFilter(ServletContextHandler context, String name, Class<? extends Filter> filterClass, String... pathSpecs) {
        FilterHolder holder = new FilterHolder(filterClass);
        holder.setName(name);
        holder.setAsyncSupported(true);
        for (String pathSpec : pathSpecs) {
            context.addFilter(holder, pathSpec, REQUEST);
        }
    }

    private static ServletHolder servlet(String name, Class<? extends Servlet> servletClass) {
        ServletHolder holder = new ServletHolder(name, servletClass);
        holder.setAsyncSupported(true);
        return holder;
    }
}
