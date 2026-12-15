/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2019 AT&T Intellectual Property. All rights reserved.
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
package org.onap.config.api;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Properties;
import javax.net.ssl.SSLContext;
import org.apache.http.conn.ssl.TrustSelfSignedStrategy;
import org.apache.http.ssl.SSLContextBuilder;
import org.apache.http.ssl.SSLContexts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JettySSLUtils {

    private static final Logger LOGGER = LoggerFactory.getLogger(JettySSLUtils.class);
    private static final String SSL_PROPERTY_PREFIX = "jetty.sslContext.";

    private JettySSLUtils() {
    }

    /**
     * Reads the {@code jetty.sslContext.*} settings from {@code $JETTY_BASE/start.d/ssl.ini} where a deployment still
     * mounts one, and otherwise from the system properties of the same names, which is how the SDC images get them.
     */
    public static JettySslConfig getSSLConfig() {
        String jettyBase = System.getenv("JETTY_BASE");
        Path sslIni = isNotEmpty(jettyBase) ? Path.of(jettyBase, "start.d", "ssl.ini") : null;
        return getSSLConfig(sslIni, System.getProperties());
    }

    static JettySslConfig getSSLConfig(Path sslIni, Properties systemProperties) {
        if (sslIni != null) {
            try (InputStream input = Files.newInputStream(sslIni)) {
                Properties properties = new Properties();
                properties.load(input);
                return new JettySslConfig(properties, true);
            } catch (NoSuchFileException exception) {
                // Embedded deployments supply the SSL settings as JVM properties.
            } catch (IOException | IllegalArgumentException exception) {
                LOGGER.error("Failed to read '{}'", sslIni, exception);
                return new JettySslConfig(new Properties(), true);
            }
        }
        Properties properties = new Properties();
        for (String name : systemProperties.stringPropertyNames()) {
            if (name.startsWith(SSL_PROPERTY_PREFIX)) {
                String value = systemProperties.getProperty(name);
                if (value != null) {
                    properties.setProperty(name, value);
                }
            }
        }
        return new JettySslConfig(properties, false);
    }

    public static SSLContext getSslContext() throws GeneralSecurityException, IOException {
        return getSslContext(getSSLConfig());
    }

    static SSLContext getSslContext(JettySslConfig config) throws GeneralSecurityException, IOException {
        SSLContextBuilder builder = SSLContexts.custom();
        if (isNotEmpty(config.getTruststorePath())) {
            KeyStore trustStore = loadStore(config.getTruststorePath(), config.getTruststoreType(), config.getTruststorePass());
            builder.loadTrustMaterial(trustStore, config.fromSslIni ? TrustSelfSignedStrategy.INSTANCE : null);
        }
        if (isNotEmpty(config.getKeystorePath())) {
            KeyStore keyStore = loadStore(config.getKeystorePath(), config.getKeystoreType(), config.getKeystorePass());
            builder.loadKeyMaterial(keyStore, passwordChars(config.getKeyStoreManager()));
        }
        return builder.build();
    }

    private static KeyStore loadStore(String path, String type, String password) throws GeneralSecurityException, IOException {
        KeyStore store = KeyStore.getInstance(type);
        try (InputStream input = Files.newInputStream(Path.of(path))) {
            store.load(input, passwordChars(password));
        }
        return store;
    }

    private static char[] passwordChars(String password) {
        return password == null ? null : password.toCharArray();
    }

    private static boolean isNotEmpty(final String value) {
        return value != null && !value.isEmpty();
    }

    public static class JettySslConfig {

        static final String JETTY_BASE = System.getenv("JETTY_BASE");
        static final String KEY_STORE_TYPE_PROPERTY_NAME = "jetty.sslContext.keyStoreType";
        static final String TRUST_STORE_TYPE_PROPERTY_NAME = "jetty.sslContext.trustStoreType";
        private final Properties sslProperties;
        private final boolean fromSslIni;

        private JettySslConfig(Properties sslProperties, boolean fromSslIni) {
            this.sslProperties = sslProperties;
            this.fromSslIni = fromSslIni;
        }

        public String getJettyBase() {
            return JettySslConfig.JETTY_BASE;
        }

        public String getKeystorePath() {
            return sslProperties.getProperty("jetty.sslContext.keyStorePath");
        }

        public String getKeystorePass() {
            return sslProperties.getProperty("jetty.sslContext.keyStorePassword");
        }

        public String getKeystoreType() {
            return sslProperties.getProperty(KEY_STORE_TYPE_PROPERTY_NAME, KeyStore.getDefaultType());
        }

        public String getTruststorePath() {
            return sslProperties.getProperty("jetty.sslContext.trustStorePath");
        }

        public String getTruststorePass() {
            return sslProperties.getProperty("jetty.sslContext.trustStorePassword");
        }

        public String getTruststoreType() {
            return sslProperties.getProperty(TRUST_STORE_TYPE_PROPERTY_NAME, KeyStore.getDefaultType());
        }

        public String getKeyStoreManager() {
            return sslProperties.getProperty("jetty.sslContext.keyManagerPassword", getKeystorePass());
        }

        public Boolean getNeedClientAuth() {
            return Boolean.valueOf(sslProperties.getProperty("jetty.sslContext.needClientAuth"));
        }

        public String getProperty(String key) {
            return sslProperties.getProperty(key);
        }
    }
}
