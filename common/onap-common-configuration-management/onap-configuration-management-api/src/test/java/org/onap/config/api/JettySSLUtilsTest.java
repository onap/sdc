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

package org.onap.config.api;

import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class JettySSLUtilsTest {

    private static final String PREFIX = "jetty.sslContext.";
    private static final String STORE_PASSWORD = "storepwd";
    private static final String KEY_PASSWORD = "keypwd";
    private static final int TIMEOUT_MS = 5000;

    @ClassRule
    public static final TemporaryFolder DIR = new TemporaryFolder();

    private static Path serverStore;
    private static Path otherStore;

    @BeforeClass
    public static void createKeyStores() throws Exception {
        serverStore = createKeyStore("server");
        otherStore = createKeyStore("other");
    }

    @Test
    public void readsTheJettySystemPropertiesWhenThereIsNoSslIni() {
        Properties properties = new Properties();
        properties.setProperty(PREFIX + "keyStorePath", "/app/etc/keystore.p12");
        properties.setProperty(PREFIX + "keyStorePassword", "store");
        properties.setProperty(PREFIX + "keyManagerPassword", "manager");
        properties.setProperty(PREFIX + "trustStorePath", "/app/etc/truststore.jks");
        properties.setProperty(PREFIX + "trustStorePassword", "trust");
        properties.setProperty(PREFIX + "needClientAuth", "true");

        JettySSLUtils.JettySslConfig config = JettySSLUtils.getSSLConfig(DIR.getRoot().toPath().resolve("missing.ini"), properties);

        assertEquals("/app/etc/keystore.p12", config.getKeystorePath());
        assertEquals("store", config.getKeystorePass());
        assertEquals("manager", config.getKeyStoreManager());
        assertEquals("/app/etc/truststore.jks", config.getTruststorePath());
        assertEquals("trust", config.getTruststorePass());
        assertTrue(config.getNeedClientAuth());
    }

    @Test
    public void readsOnlyTheIniWhenItExists() throws Exception {
        Path ini = DIR.newFile("ssl.ini").toPath();
        Files.writeString(ini, PREFIX + "trustStorePath=/legacy/truststore.jks");
        Properties properties = new Properties();
        properties.setProperty(PREFIX + "trustStorePath", "/app/etc/truststore.jks");
        properties.setProperty(PREFIX + "trustStorePassword", "embedded");
        properties.setProperty(PREFIX + "keyStorePath", "/app/etc/keystore.jks");

        JettySSLUtils.JettySslConfig config = JettySSLUtils.getSSLConfig(ini, properties);

        assertEquals("/legacy/truststore.jks", config.getTruststorePath());
        assertNull(config.getTruststorePass());
        assertNull(config.getKeystorePath());
    }

    @Test
    public void configuresNothingWhenNeitherIsSet() {
        JettySSLUtils.JettySslConfig config = JettySSLUtils.getSSLConfig(null, new Properties());

        assertNull(config.getKeystorePath());
        assertNull(config.getTruststorePath());
        assertEquals(Boolean.FALSE, config.getNeedClientAuth());
    }

    @Test
    public void connectsWithSeparatePrivateKeyPasswordAndTruststoreWithoutPassword() throws Exception {
        handshake(trustContext(serverStore));
    }

    @Test
    public void rejectsSelfSignedCertificateOutsideTheJvmTruststore() throws Exception {
        SSLContext client = trustContext(otherStore);

        assertThrows(SSLHandshakeException.class, () -> handshake(client));
    }

    private static SSLContext trustContext(Path trustStore) throws Exception {
        Properties properties = new Properties();
        properties.setProperty(PREFIX + "trustStorePath", trustStore.toString());
        properties.setProperty(PREFIX + "trustStoreType", "JKS");
        return JettySSLUtils.getSslContext(JettySSLUtils.getSSLConfig(null, properties));
    }

    private static void handshake(SSLContext client) throws Exception {
        Properties properties = new Properties();
        properties.setProperty(PREFIX + "keyStorePath", serverStore.toString());
        properties.setProperty(PREFIX + "keyStoreType", "JKS");
        properties.setProperty(PREFIX + "keyStorePassword", STORE_PASSWORD);
        properties.setProperty(PREFIX + "keyManagerPassword", KEY_PASSWORD);
        SSLContext server = JettySSLUtils.getSslContext(JettySSLUtils.getSSLConfig(null, properties));
        InetAddress loopback = InetAddress.getLoopbackAddress();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try (SSLServerSocket listener = (SSLServerSocket) server.getServerSocketFactory().createServerSocket(0, 1, loopback)) {
            listener.setSoTimeout(TIMEOUT_MS);
            Future<Void> accepted = executor.submit(() -> {
                try (SSLSocket socket = (SSLSocket) listener.accept()) {
                    socket.setSoTimeout(TIMEOUT_MS);
                    socket.startHandshake();
                }
                return null;
            });
            try (SSLSocket socket = (SSLSocket) client.getSocketFactory().createSocket(loopback, listener.getLocalPort())) {
                socket.setSoTimeout(TIMEOUT_MS);
                socket.startHandshake();
            }
            accepted.get(TIMEOUT_MS, MILLISECONDS);
        } finally {
            executor.shutdownNow();
        }
    }

    private static Path createKeyStore(String alias) throws Exception {
        Path keyStore = DIR.getRoot().toPath().resolve(alias + ".jks");
        Process keytool = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "keytool").toString(),
            "-genkeypair", "-alias", alias, "-keyalg", "RSA", "-keysize", "2048", "-validity", "1", "-dname", "CN=" + alias,
            "-storetype", "JKS", "-keystore", keyStore.toString(), "-storepass", STORE_PASSWORD, "-keypass", KEY_PASSWORD)
            .inheritIO().start();
        assertEquals(0, keytool.waitFor());
        return keyStore;
    }
}
