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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.openecomp.sdc.common.api.Constants.HEALTH_CHECK_SERVICE_ATTR;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.cert.X509Certificate;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SNIHostName;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import javax.servlet.ServletContext;
import javax.ws.rs.core.Response;
import org.eclipse.jetty.ee8.nested.ContextHandler.CoreContextHandler;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openecomp.sdc.fe.impl.HealthCheckService;

/**
 * What a browser, a gateway or a probe sees from the assembled server, with both contexts and the test configuration.
 */
class FeServerHttpTest {

    private static final String INDEX = "<html>catalog</html>";
    private static final String BACKEND_USER = "{\"userId\":\"cs0008\"}";
    private static final String HEALTH = "{\"componentsInfo\":[]}";

    @TempDir
    static Path root;

    private static Server server;
    private static HttpServer backend;
    private static int httpPort;
    private static int httpsPort;
    private static String previousConfigHome;

    @BeforeAll
    static void start() throws Exception {
        Path webapp = root.resolve("webapp");
        write(webapp.resolve("sdc1/index.html"), INDEX);
        write(webapp.resolve("sdc1/scripts/a.js"), "var a;");
        write(webapp.resolve("sdc1/big.js"), "var b = 1;\n".repeat(400));
        write(webapp.resolve("sdc1/META-INF/MANIFEST.MF"), "Manifest-Version: 1.0\nImplementation-Title: catalog-fe\nImplementation-Version: test\n");
        write(webapp.resolve("onboarding/x.js"), "var x;");
        Path keystore = root.resolve("keystore");
        Process keytool = new ProcessBuilder(Paths.get(System.getProperty("java.home"), "bin", "keytool").toString(),
            "-genkeypair", "-alias", "jetty", "-keyalg", "RSA", "-keysize", "2048", "-validity", "1", "-dname", "CN=sdc-fe",
            "-storetype", "JKS", "-keystore", keystore.toString(), "-storepass", "storepwd", "-keypass", "keypwd")
            .inheritIO().start();
        assertEquals(0, keytool.waitFor());

        previousConfigHome = System.getProperty("config.home");
        Path config = root.resolve("config");
        Path imageConfig = Paths.get("sdc-frontend", "artifacts", "files", "catalog-fe");
        Files.createDirectories(config.resolve("catalog-fe"));
        try (Stream<Path> files = Files.list(imageConfig)) {
            for (Path file : (Iterable<Path>) files::iterator) {
                Files.copy(file, config.resolve("catalog-fe").resolve(file.getFileName()));
            }
        }
        backend = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        backend.createContext("/sdc2/rest/v1/user/cs0008", exchange -> {
            byte[] response = BACKEND_USER.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (var output = exchange.getResponseBody()) {
                output.write(response);
            }
        });
        backend.start();
        Path configuration = config.resolve("catalog-fe/configuration.yaml");
        Files.writeString(configuration, Files.readString(configuration)
            .replace("beHost: sdc-BE", "beHost: 127.0.0.1")
            .replace("beHttpPort: 8080", "beHttpPort: " + backend.getAddress().getPort()));
        System.setProperty("config.home", config.toString());
        Properties properties = new Properties();
        properties.setProperty("jetty.http.port", "0");
        properties.setProperty("jetty.ssl.port", "0");
        properties.setProperty("jetty.sslContext.keyStorePath", keystore.toString());
        properties.setProperty("jetty.sslContext.trustStorePath", keystore.toString());
        properties.setProperty("jetty.ssl.sniHostCheck", "false");
        properties.setProperty("jetty.sslContext.keyStorePassword", "storepwd");
        properties.setProperty("jetty.sslContext.trustStorePassword", "storepwd");
        properties.setProperty("jetty.sslContext.keyManagerPassword", "keypwd");
        server = FeServer.create(properties, webapp);
        server.start();
        httpPort = ((ServerConnector) server.getConnectors()[0]).getLocalPort();
        httpsPort = ((ServerConnector) server.getConnectors()[1]).getLocalPort();
    }

    @AfterAll
    static void stop() throws Exception {
        if (backend != null) {
            backend.stop(0);
        }
        if (server != null) {
            server.stop();
        }
        if (previousConfigHome == null) {
            System.clearProperty("config.home");
        } else {
            System.setProperty("config.home", previousConfigHome);
        }
    }

    @Test
    void rootRedirectsToSdc1() throws IOException {
        HttpURLConnection connection = request("GET", "/");

        assertEquals(302, connection.getResponseCode());
        assertEquals("/sdc1", connection.getHeaderField("Location"));
    }

    @Test
    void unknownPathsAreNotRedirected() throws IOException {
        HttpURLConnection connection = request("GET", "/nope");

        assertEquals(404, connection.getResponseCode());
        assertNull(connection.getHeaderField("Location"));
    }

    @Test
    void bareContextsRedirectTemporarilyAndKeepTheQuery() throws IOException {
        String query = "?return=%2Fcatalog&filter=a+b";
        for (String contextPath : List.of("/sdc1", "/onboarding")) {
            HttpURLConnection connection = request("GET", contextPath + query);

            assertEquals(302, connection.getResponseCode(), contextPath);
            assertEquals(contextPath + "/" + query, connection.getHeaderField("Location"));
        }
    }

    @Test
    void welcomeFileIsServed() throws IOException {
        HttpURLConnection connection = request("GET", "/sdc1/");

        assertEquals(200, connection.getResponseCode());
        assertEquals(INDEX, body(connection));
    }

    @Test
    void directoryListingIsRefused() throws IOException {
        HttpURLConnection connection = request("GET", "/sdc1/scripts/");

        assertEquals(403, connection.getResponseCode());
        assertFalse(errorBody(connection).contains("a.js"));
    }

    @Test
    void traceIsForbidden() throws IOException {
        assertEquals(403, request("TRACE", "/sdc1/").getResponseCode());
    }

    @Test
    void staticResponsesAreGzipped() throws IOException {
        HttpURLConnection connection = request("GET", "/sdc1/big.js");
        connection.setRequestProperty("Accept-Encoding", "gzip");

        assertEquals(200, connection.getResponseCode());
        assertEquals("gzip", connection.getHeaderField("Content-Encoding"));
    }

    @Test
    void onboardingScriptsRevalidate() throws IOException {
        HttpURLConnection connection = request("GET", "/onboarding/x.js");

        assertEquals(200, connection.getResponseCode());
        assertEquals("public, no-cache", connection.getHeaderField("Cache-Control"));
        assertNotNull(connection.getHeaderField("ETag"));
    }

    @Test
    void noServerOrDateHeader() throws IOException {
        HttpURLConnection connection = request("GET", "/sdc1/");

        assertEquals(200, connection.getResponseCode());
        assertNull(connection.getHeaderField("Server"));
        assertNull(connection.getHeaderField("Date"));
    }

    @Test
    void encodedSlashInPath() throws IOException {
        assertEquals(400, request("GET", "/sdc1/a%2Fb").getResponseCode());
    }

    @Test
    void doubledSlashesInStaticPathsAreRejected() throws IOException {
        assertEquals(400, request("GET", "/sdc1//index.html").getResponseCode());
    }

    @Test
    void healthCheckCreatesNoSession() throws IOException {
        ServletContext context = server.getDescendants(CoreContextHandler.class).stream()
            .filter(handler -> "/sdc1".equals(handler.getContextPath()))
            .findFirst().orElseThrow().getContextHandler().getServletContext();
        HealthCheckService healthCheck = mock(HealthCheckService.class);
        when(healthCheck.getFeHealth()).thenReturn(Response.ok(HEALTH).build());
        Object previous = context.getAttribute(HEALTH_CHECK_SERVICE_ATTR);
        context.setAttribute(HEALTH_CHECK_SERVICE_ATTR, healthCheck);
        try {
            HttpURLConnection connection = request("GET", "/sdc1/rest/healthCheck");

            assertEquals(200, connection.getResponseCode());
            assertEquals(HEALTH, body(connection));
            assertNull(connection.getHeaderField("Set-Cookie"));
        } finally {
            context.setAttribute(HEALTH_CHECK_SERVICE_ATTR, previous);
        }
    }

    @Test
    void proxiedRequestCreatesNoSession() throws IOException {
        HttpURLConnection connection = request("GET", "/sdc1/feProxy/rest/v1/user/cs0008");

        assertEquals(200, connection.getResponseCode());
        assertEquals(BACKEND_USER, body(connection));
        assertNull(connection.getHeaderField("Set-Cookie"));
    }

    @Test
    void httpsAnswersForServiceNamesWhenSniHostCheckIsDisabled() throws Exception {
        HttpsURLConnection connection = (HttpsURLConnection) new URL("https://127.0.0.1:" + httpsPort + "/sdc1/").openConnection();
        connection.setSSLSocketFactory(new SniSocketFactory(trustAll().getSocketFactory(), "sdc-fe.onap.svc.cluster.local"));
        connection.setHostnameVerifier((host, session) -> true);

        assertEquals(200, connection.getResponseCode());
        assertEquals(INDEX, body(connection));
    }

    private static HttpURLConnection request(String method, String path) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:" + httpPort + path).openConnection();
        connection.setRequestMethod(method);
        connection.setInstanceFollowRedirects(false);
        return connection;
    }

    private static String body(HttpURLConnection connection) throws IOException {
        try (InputStream in = connection.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String errorBody(HttpURLConnection connection) throws IOException {
        try (InputStream in = connection.getErrorStream()) {
            return in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void write(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private static SSLContext trustAll() throws Exception {
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, new TrustManager[]{new X509TrustManager() {
            @Override
            public void checkClientTrusted(X509Certificate[] chain, String authType) {
            }

            @Override
            public void checkServerTrusted(X509Certificate[] chain, String authType) {
            }

            @Override
            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }
        }}, null);
        return context;
    }

    /**
     * Connects by IP but announces a service name in SNI, as a client inside the cluster does.
     */
    private static final class SniSocketFactory extends SSLSocketFactory {

        private final SSLSocketFactory delegate;
        private final String serverName;

        SniSocketFactory(SSLSocketFactory delegate, String serverName) {
            this.delegate = delegate;
            this.serverName = serverName;
        }

        @Override
        public Socket createSocket(Socket socket, String host, int port, boolean autoClose) throws IOException {
            return withSni(delegate.createSocket(socket, host, port, autoClose));
        }

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            return withSni(delegate.createSocket(host, port));
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
            return withSni(delegate.createSocket(host, port, localHost, localPort));
        }

        @Override
        public Socket createSocket(InetAddress host, int port) throws IOException {
            return withSni(delegate.createSocket(host, port));
        }

        @Override
        public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException {
            return withSni(delegate.createSocket(address, port, localAddress, localPort));
        }

        @Override
        public String[] getDefaultCipherSuites() {
            return delegate.getDefaultCipherSuites();
        }

        @Override
        public String[] getSupportedCipherSuites() {
            return delegate.getSupportedCipherSuites();
        }

        private Socket withSni(Socket socket) {
            SSLParameters parameters = ((SSLSocket) socket).getSSLParameters();
            parameters.setServerNames(List.of(new SNIHostName(serverName)));
            ((SSLSocket) socket).setSSLParameters(parameters);
            return socket;
        }
    }
}
