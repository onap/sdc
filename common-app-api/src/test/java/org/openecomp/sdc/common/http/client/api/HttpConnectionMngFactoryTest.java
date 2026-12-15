/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2019 Nokia. All rights reserved.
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

package org.openecomp.sdc.common.http.client.api;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import org.apache.http.conn.HttpClientConnectionManager;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.onap.sdc.security.SecurityUtil;
import org.openecomp.sdc.common.http.config.ClientCertificate;
import org.openecomp.sdc.common.http.config.HttpClientConfig;
import org.openecomp.sdc.common.http.config.Timeouts;

import static org.junit.Assert.assertNotNull;

public class HttpConnectionMngFactoryTest {

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void validateFactoryCreatesValidHttpClientConnectionManager() {
        final String testKeyStore = "testKeyStore ";
        final String testKeyStorePassword = SecurityUtil.encrypt("testKeyStorePassword").left().value();

        ClientCertificate clientCertificate = new ClientCertificate();
        clientCertificate.setKeyStore(testKeyStore);
        clientCertificate.setKeyStorePassword(testKeyStorePassword);
        HttpClientConnectionManager httpClientConnectionManager = new HttpConnectionMngFactory().getOrCreate(clientCertificate);

        assertNotNull(httpClientConnectionManager);

        httpClientConnectionManager.shutdown();
    }

    @Test
    public void acceptsTrustStoreWithoutClientKeyStoreOrPassword() throws Exception {
        Path path = temp.newFile("truststore").toPath();
        KeyStore trustStore = KeyStore.getInstance("JKS");
        trustStore.load(null, null);
        try (OutputStream output = Files.newOutputStream(path)) {
            trustStore.store(output, "storepwd".toCharArray());
        }
        ClientCertificate certificate = new ClientCertificate();
        certificate.setTrustStore(path.toString());
        certificate.setTrustStoreType("JKS");
        HttpClientConfig config = new HttpClientConfig(Timeouts.DEFAULT, certificate);

        HttpClientConnectionManager manager = new HttpConnectionMngFactory()
            .getOrCreate(new HttpClientConfigImmutable(config).getClientCertificate());

        assertNotNull(manager);
        manager.shutdown();
    }
}
