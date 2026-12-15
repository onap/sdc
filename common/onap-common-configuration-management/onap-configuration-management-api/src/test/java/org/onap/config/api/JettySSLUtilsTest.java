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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.junit.After;
import org.junit.Test;

public class JettySSLUtilsTest {

    private static final List<String> PROPERTIES = List.of("jetty.sslContext.keyStorePath", "jetty.sslContext.keyStorePassword",
        "jetty.sslContext.keyManagerPassword", "jetty.sslContext.trustStorePath", "jetty.sslContext.trustStorePassword",
        "jetty.sslContext.needClientAuth");

    @After
    public void clearProperties() {
        PROPERTIES.forEach(System::clearProperty);
    }

    @Test
    public void readsTheJettySystemPropertiesWhenThereIsNoSslIni() {
        System.setProperty("jetty.sslContext.keyStorePath", "/app/etc/keystore.p12");
        System.setProperty("jetty.sslContext.keyStorePassword", "store");
        System.setProperty("jetty.sslContext.keyManagerPassword", "manager");
        System.setProperty("jetty.sslContext.trustStorePath", "/app/etc/truststore.jks");
        System.setProperty("jetty.sslContext.trustStorePassword", "trust");
        System.setProperty("jetty.sslContext.needClientAuth", "true");

        JettySSLUtils.JettySslConfig config = JettySSLUtils.getSSLConfig();

        assertEquals("/app/etc/keystore.p12", config.getKeystorePath());
        assertEquals("store", config.getKeystorePass());
        assertEquals("manager", config.getKeyStoreManager());
        assertEquals("/app/etc/truststore.jks", config.getTruststorePath());
        assertEquals("trust", config.getTruststorePass());
        assertTrue(config.getNeedClientAuth());
    }

    @Test
    public void configuresNothingWhenNeitherIsSet() {
        JettySSLUtils.JettySslConfig config = JettySSLUtils.getSSLConfig();

        assertNull(config.getKeystorePath());
        assertNull(config.getTruststorePath());
        assertEquals(Boolean.FALSE, config.getNeedClientAuth());
    }
}
