/*
 * Copyright © 2016-2018 European Support Limited
 *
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
 */

package org.openecomp.sdcrests.vsp.rest.services;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.junit.WireMockRule;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.net.ssl.SSLPeerUnverifiedException;
import jakarta.ws.rs.core.Response;
import org.apache.hc.core5.ssl.SSLContexts;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.onap.config.api.JettySSLUtils;
import org.openecomp.core.utilities.orchestration.OnboardingTypesEnum;
import org.openecomp.sdc.vendorsoftwareproduct.OrchestrationTemplateCandidateManager;
import org.openecomp.sdc.vendorsoftwareproduct.OrchestrationTemplateCandidateManagerFactory;
import org.openecomp.sdc.vendorsoftwareproduct.types.OnboardPackageInfo;
import org.openecomp.sdc.vendorsoftwareproduct.types.UploadFileResponse;
import org.openecomp.sdc.versioning.VersioningManager;
import org.openecomp.sdc.versioning.VersioningManagerFactory;
import org.openecomp.sdc.versioning.dao.types.Version;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;

/**
 * Configuration testing.
 * WireMock testing of remote calls.
 *
 * @author evitaliy
 * @since 19 Jul 2018
 */
public class VnfPackageRepositoryImplTest {

    private static final String GET_PATH = "/get";
    private static final String DOWNLOAD_PATH = "/download";

    @ClassRule
    public static final WireMockRule wireMockRule = new WireMockRule(wireMockConfig().dynamicPort());

    @Rule
    public TemporaryFolder tlsDirectory = new TemporaryFolder();

    private static final String VSP = "anyVsp";
    private static final String VERSION = "anyVersion";
    private static final String USER = "anyUser";
    private static final String CSAR = "anyCsar";

    private static VnfPackageRepositoryImpl.Configuration config;

    @BeforeClass
    public static void initConfiguration() {
        config = new DynamicConfiguration(wireMockRule.port());
    }

    @Test
    public void versionFoundWhenInList() {
        VnfPackageRepositoryImpl vnfRepository = new VnfPackageRepositoryImpl();
        List<Version> versions = Arrays.asList(new Version("1243"), new Version("3434"), new Version("398"));
        assertTrue("Expected to find the version", vnfRepository.findVersion(versions, "3434").isPresent());
    }

    @Test
    public void versionNotFoundWhenInList() {
        VnfPackageRepositoryImpl vnfRepository = new VnfPackageRepositoryImpl();
        List<Version> versions = Collections.singletonList(new Version("1243"));
        assertFalse("Did not expect to find the version", vnfRepository.findVersion(versions, "3434").isPresent());
    }

    @Test
    public void listVnfsReturnsInternalServerErrorWhenRemoteClientError() {
        stubFor(get(GET_PATH).willReturn(aResponse().withStatus(403).withBody("Forbidden")));
        VnfPackageRepositoryImpl repository = new VnfPackageRepositoryImpl(config);
        Response response = repository.getVnfPackages(VSP, VERSION, USER);
        assertEquals(500, response.getStatus());
        verify(getRequestedFor(urlEqualTo(GET_PATH)));
    }

    @Test
    public void listVnfsReturnsInternalServerErrorWhenRemoteReturnsNotOk() {
        stubFor(get(GET_PATH).willReturn(aResponse().withStatus(201).withBody("Created")));
        VnfPackageRepositoryImpl repository = new VnfPackageRepositoryImpl(config);
        Response response = repository.getVnfPackages(VSP, VERSION, USER);
        assertEquals(500, response.getStatus());
        verify(getRequestedFor(urlEqualTo(GET_PATH)));
    }

    @Test
    public void listVnfsDoesNotRetryAnUnavailableRepository() {
        wireMockRule.resetRequests();
        stubFor(get(GET_PATH).willReturn(aResponse().withStatus(503)));
        VnfPackageRepositoryImpl repository = new VnfPackageRepositoryImpl(config);

        assertEquals(500, repository.getVnfPackages(VSP, VERSION, USER).getStatus());
        verify(1, getRequestedFor(urlEqualTo(GET_PATH)));
    }

    @Test
    public void listVnfsReturnsUnchangedResponse() {
        final String vnfList = "[{\"name\":\"VNF für Netzbetrieb\"}]";
        stubFor(get(GET_PATH).willReturn(aResponse().withStatus(200).withBody(vnfList)));
        VnfPackageRepositoryImpl repository = new VnfPackageRepositoryImpl(config);
        Response response = repository.getVnfPackages(VSP, VERSION, USER);
        assertEquals(200, response.getStatus());
        assertEquals(vnfList, response.getEntity());
        verify(getRequestedFor(urlEqualTo(GET_PATH)));
    }

    @Test
    public void downloadVnfsReturnsInternalServerErrorWhenRemoteClientError() {
        stubFor(get(DOWNLOAD_PATH).willReturn(aResponse().withStatus(403).withBody("{\"error\": \"Permissions\"}")));
        VnfPackageRepositoryImpl repository = new VnfPackageRepositoryImpl(config);
        Response response = repository.downloadVnfPackage(VSP, VERSION, CSAR, USER);
        assertEquals(500, response.getStatus());
        verify(getRequestedFor(urlEqualTo(DOWNLOAD_PATH)));
    }

    @Test
    public void downloadVnfsReturnsInternalServerErrorWhenRemoteReturnsNotOk() {
        stubFor(get(DOWNLOAD_PATH).willReturn(aResponse().withStatus(201).withBody(new byte[0])));
        VnfPackageRepositoryImpl repository = new VnfPackageRepositoryImpl(config);
        Response response = repository.downloadVnfPackage(VSP, VERSION, CSAR, USER);
        assertEquals(500, response.getStatus());
        verify(getRequestedFor(urlEqualTo(DOWNLOAD_PATH)));
    }

    @Test
    public void downloadVnfsReturnsUnchangedBytes() {
        final byte[] body = {0, 127, (byte) 0x80, (byte) 0xff};
        stubPackageDownload(body);
        VnfPackageRepositoryImpl repository = new VnfPackageRepositoryImpl(config);
        Response response = repository.downloadVnfPackage(VSP, VERSION, CSAR, USER);

        assertEquals(200, response.getStatus());
        assertArrayEquals(body, (byte[]) response.getEntity());
        assertEquals("attachment; filename=temp_anyCsar.csar", response.getHeaderString("Content-Disposition"));
        verify(getRequestedFor(urlEqualTo(DOWNLOAD_PATH)));
    }

    @Test
    public void importVnfsUploadsUnchangedArchive() throws IOException {
        final byte[] archive = createArchive();
        stubPackageDownload(archive);
        var candidateFactory = mock(OrchestrationTemplateCandidateManagerFactory.class);
        var candidateManager = mock(OrchestrationTemplateCandidateManager.class);
        when(candidateFactory.createInterface()).thenReturn(candidateManager);
        var packageInfo = ArgumentCaptor.forClass(OnboardPackageInfo.class);
        var uploaded = new UploadFileResponse();
        uploaded.setOnboardingType(OnboardingTypesEnum.CSAR);
        when(candidateManager.upload(any(), packageInfo.capture())).thenReturn(uploaded);
        var versioningFactory = mock(VersioningManagerFactory.class);
        var versioningManager = mock(VersioningManager.class);
        when(versioningFactory.createInterface()).thenReturn(versioningManager);
        when(versioningManager.list(VSP)).thenReturn(List.of(new Version(VERSION)));

        try (MockedStatic<OrchestrationTemplateCandidateManagerFactory> candidates =
                 mockStatic(OrchestrationTemplateCandidateManagerFactory.class);
             MockedStatic<VersioningManagerFactory> versions = mockStatic(VersioningManagerFactory.class)) {
            candidates.when(OrchestrationTemplateCandidateManagerFactory::getInstance).thenReturn(candidateFactory);
            versions.when(VersioningManagerFactory::getInstance).thenReturn(versioningFactory);
            var repository = new VnfPackageRepositoryImpl(config);
            var response = repository.importVnfPackage(VSP, VERSION, CSAR, USER);

            assertEquals(200, response.getStatus());
            assertArrayEquals(archive, packageInfo.getValue().getOriginalOnboardPackage().getFileContent().array());
        }
    }

    @Test
    public void listVnfsUsesConfiguredTrustAndVerifiesHostname() throws Exception {
        final String password = "password";
        final Path keyStorePath = tlsDirectory.getRoot().toPath().resolve("vnf.jks");
        final Path keytool = Path.of(System.getProperty("java.home"), "bin", "keytool");
        var process = new ProcessBuilder(keytool.toString(), "-genkeypair", "-alias", "vnf",
            "-keyalg", "RSA", "-dname", "CN=localhost", "-ext", "SAN=dns:localhost", "-validity", "2",
            "-storetype", "JKS", "-keystore", keyStorePath.toString(), "-storepass", password, "-keypass", password, "-noprompt")
            .redirectErrorStream(true)
            .start();
        try (var output = process.getInputStream()) {
            String keytoolOutput = new String(output.readAllBytes(), StandardCharsets.UTF_8);
            assertEquals(keytoolOutput, 0, process.waitFor());
        }

        KeyStore trustStore = KeyStore.getInstance("JKS");
        try (var input = Files.newInputStream(keyStorePath)) {
            trustStore.load(input, password.toCharArray());
        }
        var sslContext = SSLContexts.custom().loadTrustMaterial(trustStore, null).build();
        var server = new WireMockServer(wireMockConfig().dynamicPort().dynamicHttpsPort()
            .keystorePath(keyStorePath.toString()).keystoreType("JKS").keystorePassword(password));
        server.start();
        try (var sslConfig = mockStatic(JettySSLUtils.class)) {
            sslConfig.when(JettySSLUtils::getSslContext).thenReturn(sslContext);
            var client = VnfPackageRepositoryImpl.createRestTemplate();
            try {
                server.stubFor(get(GET_PATH).willReturn(aResponse().withStatus(200).withBody("[]")));
                var trusted = new DynamicConfiguration("https://localhost:" + server.httpsPort());
                var trustedRepository = new VnfPackageRepositoryImpl(trusted, client);
                assertEquals("[]", trustedRepository.getVnfPackages(VSP, VERSION, USER).getEntity());

                var wrongHost = new DynamicConfiguration("https://127.0.0.1:" + server.httpsPort());
                var wrongHostRepository = new VnfPackageRepositoryImpl(wrongHost, client);
                var error = assertThrows(ResourceAccessException.class, () -> wrongHostRepository.getVnfPackages(VSP, VERSION, USER));
                assertTrue(error.getCause() instanceof SSLPeerUnverifiedException);
            } finally {
                ((HttpComponentsClientHttpRequestFactory) client.getRequestFactory()).destroy();
            }
        } finally {
            server.stop();
        }
    }

    private static void stubPackageDownload(byte[] body) {
        stubFor(get(DOWNLOAD_PATH).willReturn(aResponse().withStatus(200)
            .withHeader("Content-Type", "application/octet-stream; charset=UTF-8").withBody(body)));
    }

    private static byte[] createArchive() throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("Definitions/test.yaml"));
            zip.write(new byte[]{0, 127, (byte) 0x80, (byte) 0xff});
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }

    private static class DynamicConfiguration implements VnfPackageRepositoryImpl.Configuration {

        private final String baseUrl;

        private DynamicConfiguration(int port) {
            this("http://localhost:" + port);
        }

        private DynamicConfiguration(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        @Override
        public String getGetUri() {
            return toUri(GET_PATH);
        }

        @Override
        public String getDownloadUri() {
            return toUri(DOWNLOAD_PATH);
        }

        private String toUri(String path) {
            return baseUrl + path;
        }
    }

}
