/*
 * Copyright 2017 Huawei Technologies Co., Ltd.
 * Modifications Copyright 2018 European Support Limited
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.openecomp.sdcrests.vsp.rest.services;

import static jakarta.ws.rs.core.HttpHeaders.CONTENT_DISPOSITION;
import static org.openecomp.core.utilities.file.FileUtils.getFileExtension;
import static org.openecomp.core.utilities.file.FileUtils.getNetworkPackageName;

import java.io.IOException;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.inject.Named;
import jakarta.ws.rs.core.Response;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.DefaultHttpRequestRetryStrategy;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.ClientTlsStrategyBuilder;
import org.apache.hc.client5.http.ssl.HostnameVerificationPolicy;
import org.apache.hc.client5.http.ssl.HttpsSupport;
import org.apache.hc.core5.http.HttpResponse;
import org.apache.hc.core5.http.protocol.HttpContext;
import org.apache.hc.core5.util.TimeValue;
import org.apache.hc.core5.util.Timeout;
import org.onap.config.api.ConfigurationManager;
import org.onap.config.api.JettySSLUtils;
import org.openecomp.core.utilities.orchestration.OnboardingTypesEnum;
import org.openecomp.sdc.common.errors.CoreException;
import org.openecomp.sdc.common.errors.ErrorCode;
import org.openecomp.sdc.common.errors.ErrorCodeAndMessage;
import org.openecomp.sdc.common.errors.GeneralErrorBuilder;
import org.openecomp.sdc.logging.api.Logger;
import org.openecomp.sdc.logging.api.LoggerFactory;
import org.openecomp.sdc.vendorsoftwareproduct.OrchestrationTemplateCandidateManager;
import org.openecomp.sdc.vendorsoftwareproduct.OrchestrationTemplateCandidateManagerFactory;
import org.openecomp.sdc.vendorsoftwareproduct.dao.type.VspDetails;
import org.openecomp.sdc.vendorsoftwareproduct.types.OnboardPackageInfo;
import org.openecomp.sdc.vendorsoftwareproduct.types.UploadFileResponse;
import org.openecomp.sdc.versioning.VersioningManager;
import org.openecomp.sdc.versioning.VersioningManagerFactory;
import org.openecomp.sdc.versioning.dao.types.Version;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.UploadFileResponseDto;
import org.openecomp.sdcrests.vsp.rest.VnfPackageRepository;
import org.openecomp.sdcrests.vsp.rest.mapping.MapUploadFileResponseToUploadFileResponseDto;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.DefaultResponseErrorHandler;
import org.springframework.web.client.RestTemplate;

/**
 * Enables integration API interface with VNF Repository (VNFSDK).
 * <ol>
 *     <li>Get all the VNF Package Meta-data.</li>
 *     <li>Download a VNF Package.</li>
 *     <li>Import a VNF package to SDC catalog (Download & validate).</li>
 * </ol>
 *
 * @version Amsterdam release (ONAP 1.0)
 */
@Named
@Service("vnfPackageRepository")
@Scope(value = "prototype")
public class VnfPackageRepositoryImpl implements VnfPackageRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(VnfPackageRepositoryImpl.class);
    private static final int CONNECT_TIMEOUT_MS = 30_000;
    private static final int RESPONSE_TIMEOUT_MS = 60_000;

    private final Configuration config;
    private final RestTemplate restTemplate;

    public VnfPackageRepositoryImpl(Configuration config) {
        this(config, DefaultClient.INSTANCE);
    }

    VnfPackageRepositoryImpl(Configuration config, RestTemplate restTemplate) {
        this.config = config;
        this.restTemplate = restTemplate;
    }

    public VnfPackageRepositoryImpl() {
        this(new FileConfiguration());
    }

    static RestTemplate createRestTemplate() {
        var requestConfig = RequestConfig.custom()
            .setConnectionRequestTimeout(Timeout.ofMilliseconds(RESPONSE_TIMEOUT_MS))
            .setResponseTimeout(Timeout.ofMilliseconds(RESPONSE_TIMEOUT_MS))
            .setRedirectsEnabled(false)
            .setProtocolUpgradeEnabled(false)
            .build();
        var connectionManager = PoolingHttpClientConnectionManagerBuilder.create().useSystemProperties()
            .setDefaultConnectionConfig(ConnectionConfig.custom()
                .setConnectTimeout(Timeout.ofMilliseconds(CONNECT_TIMEOUT_MS)).build());
        try {
            var tls = ClientTlsStrategyBuilder.create().useSystemProperties()
                .setSslContext(JettySSLUtils.getSslContext())
                .setHostnameVerifier(HttpsSupport.getDefaultHostnameVerifier());
            tls.setHostnameVerificationPolicy(HostnameVerificationPolicy.CLIENT);
            connectionManager.setTlsSocketStrategy(tls.buildClassic());
        } catch (IOException | GeneralSecurityException e) {
            LOGGER.error("Failed to initialize SSL context", e);
        }

        var client = HttpClients.custom().useSystemProperties()
            .setConnectionManager(connectionManager.build())
            .setDefaultRequestConfig(requestConfig)
            .setRetryStrategy(new DefaultHttpRequestRetryStrategy(3, TimeValue.ZERO_MILLISECONDS) {
                @Override
                public boolean retryRequest(HttpResponse response, int executionCount, HttpContext context) {
                    // The repository maps each remote response itself, including 429 and 503.
                    return false;
                }
            })
            .build();
        var restTemplate = new RestTemplate(new HttpComponentsClientHttpRequestFactory(client));
        restTemplate.setErrorHandler(new DefaultResponseErrorHandler() {
            @Override
            public boolean hasError(ClientHttpResponse response) {
                return false;
            }
        });
        return restTemplate;
    }

    private static class DefaultClient {

        private static final RestTemplate INSTANCE = createRestTemplate();
    }

    @Override
    public Response getVnfPackages(String vspId, String versionId, String user) {
        LOGGER.debug("Get VNF Packages from Repository: {}", vspId);
        final String getVnfPackageUri = config.getGetUri();
        ResponseEntity<byte[]> remoteResponse = getRepositoryResponse(getVnfPackageUri);
        if (remoteResponse.getStatusCode().value() != Response.Status.OK.getStatusCode()) {
            return handleUnexpectedStatus("querying VNF package metadata", getVnfPackageUri, remoteResponse);
        }
        LOGGER.debug("Response from VNF Repository: {}", remoteResponse);
        return Response.ok(readText(remoteResponse)).build();
    }

    @Override
    public Response importVnfPackage(String vspId, String versionId, String csarId, String user) {
        LOGGER.debug("Import VNF Packages from Repository: {}", csarId);
        final String downloadPackageUri = String.format(config.getDownloadUri(), csarId);
        ResponseEntity<byte[]> remoteResponse = getRepositoryResponse(downloadPackageUri);
        if (remoteResponse.getStatusCode().value() != Response.Status.OK.getStatusCode()) {
            return handleUnexpectedStatus("downloading VNF package", downloadPackageUri, remoteResponse);
        }
        LOGGER.debug("Response from VNF Repository for download package is success. URI={}", downloadPackageUri);
        byte[] payload = readBytes(remoteResponse);
        return uploadVnfPackage(vspId, versionId, csarId, payload);
    }

    private Response uploadVnfPackage(final String vspId, final String versionId, final String csarId, final byte[] payload) {
        try {
            final OrchestrationTemplateCandidateManager candidateManager = OrchestrationTemplateCandidateManagerFactory.getInstance()
                .createInterface();
            final String filename = formatFilename(csarId);
            final String fileExtension = getFileExtension(filename);
            final OnboardPackageInfo onboardPackageInfo = new OnboardPackageInfo(getNetworkPackageName(filename), fileExtension,
                ByteBuffer.wrap(payload), OnboardingTypesEnum.getOnboardingTypesEnum(fileExtension));
            final VspDetails vspDetails = new VspDetails(vspId, getVersion(vspId, versionId));
            final UploadFileResponse response = candidateManager.upload(vspDetails, onboardPackageInfo);
            final UploadFileResponseDto uploadFileResponse = new MapUploadFileResponseToUploadFileResponseDto()
                .applyMapping(response, UploadFileResponseDto.class);
            return Response.ok(uploadFileResponse).build();
        } catch (final Exception e) {
            ErrorCode error = new GeneralErrorBuilder().build();
            LOGGER.error("Exception while uploading package received from VNF Repository", new CoreException(error, e));
            return generateInternalServerError(error);
        }
    }

    @Override
    public Response downloadVnfPackage(String vspId, String versionId, String csarId, String user) {
        LOGGER.debug("Download VNF package from repository: csarId={}", csarId);
        final String downloadPackageUri = String.format(config.getDownloadUri(), csarId);
        ResponseEntity<byte[]> remoteResponse = getRepositoryResponse(downloadPackageUri);
        if (remoteResponse.getStatusCode().value() != Response.Status.OK.getStatusCode()) {
            return handleUnexpectedStatus("downloading VNF package", downloadPackageUri, remoteResponse);
        }
        byte[] payload = readBytes(remoteResponse);
        Response.ResponseBuilder response = Response.ok(payload);
        response.header(CONTENT_DISPOSITION, "attachment; filename=" + formatFilename(csarId));
        LOGGER.debug("Response from VNF Repository for download package is success. URI={}", downloadPackageUri);
        return response.build();
    }

    private Version getVersion(String vspId, String versionId) {
        VersioningManager versioningManager = VersioningManagerFactory.getInstance().createInterface();
        return findVersion(versioningManager.list(vspId), versionId).orElse(new Version(versionId));
    }

    Optional<Version> findVersion(List<Version> versions, String requestedVersion) {
        return versions.stream().filter(ver -> Objects.equals(ver.getId(), requestedVersion)).findAny();
    }

    private ResponseEntity<byte[]> getRepositoryResponse(String uri) {
        var headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.ALL));
        return restTemplate.exchange(URI.create(uri), HttpMethod.GET, new HttpEntity<Void>(headers), byte[].class);
    }

    private static byte[] readBytes(ResponseEntity<byte[]> response) {
        byte[] body = response.getBody();
        return body == null ? new byte[0] : body;
    }

    private static String readText(ResponseEntity<byte[]> response) {
        var contentType = response.getHeaders().getContentType();
        var charset = contentType == null ? null : contentType.getCharset();
        return new String(readBytes(response), charset == null ? StandardCharsets.UTF_8 : charset);
    }

    private static Response handleUnexpectedStatus(String action, String uri, ResponseEntity<byte[]> response) {
        ErrorCode error = new GeneralErrorBuilder().build();
        if (LOGGER.isErrorEnabled()) {
            LOGGER.error("Unexpected response status while {}: URI={}, status={}, body={}", action, uri, response.getStatusCode().value(),
                readText(response), new CoreException(error));
        }
        return generateInternalServerError(error);
    }

    private static Response generateInternalServerError(ErrorCode error) {
        ErrorCodeAndMessage payload = new ErrorCodeAndMessage(Response.Status.INTERNAL_SERVER_ERROR, error);
        return Response.serverError().entity(payload).build();
    }

    private static String formatFilename(String csarId) {
        return "temp_" + csarId + ".csar";
    }

    interface Configuration {

        String getGetUri();

        String getDownloadUri();
    }

    static class FileConfiguration implements Configuration {

        @Override
        public String getGetUri() {
            return LazyFileConfiguration.INSTANCE.getGetUri();
        }

        @Override
        public String getDownloadUri() {
            return LazyFileConfiguration.INSTANCE.getDownloadUri();
        }

        private static class LazyFileConfiguration implements Configuration {

            private static final String CONFIG_NAMESPACE = "vnfrepo";
            private static final String DEFAULT_HOST = "localhost";
            private static final String DEFAULT_PORT = "8702";
            private static final String DEFAULT_URI_PREFIX = "/onapapi/vnfsdk-marketplace/v1/PackageResource/csars";
            private static final String DEFAULT_LIST_URI = DEFAULT_URI_PREFIX + "/";
            private static final String DEFAULT_DOWNLOAD_URI = DEFAULT_URI_PREFIX + "/%s/files";
            private static final LazyFileConfiguration INSTANCE = new LazyFileConfiguration();
            private final String getUri;
            private final String downloadUri;

            private LazyFileConfiguration() {
                org.onap.config.api.Configuration config = ConfigurationManager.lookup();
                String host = readConfig(config, "vnfRepoHost", DEFAULT_HOST);
                String port = readConfig(config, "vnfRepoPort", DEFAULT_PORT);
                String listPackagesUri = readConfig(config, "getVnfUri", DEFAULT_LIST_URI);
                String downloadPackageUri = readConfig(config, "downloadVnfUri", DEFAULT_DOWNLOAD_URI);
                this.getUri = formatUri(host, port, listPackagesUri);
                this.downloadUri = formatUri(host, port, downloadPackageUri);
            }

            private String readConfig(org.onap.config.api.Configuration config, String key, String defaultValue) {
                try {
                    String value = config.getAsString(CONFIG_NAMESPACE, key);
                    return (value == null) ? defaultValue : value;
                } catch (Exception e) {
                    LOGGER.error("Failed to read VNF repository configuration key '{}', default value '{}' will be used", key, defaultValue, e);
                    return defaultValue;
                }
            }

            private static String formatUri(String host, String port, String path) {
                return "https://" + host + ":" + port + (path.startsWith("/") ? path : "/" + path);
            }

            public String getGetUri() {
                return getUri;
            }

            public String getDownloadUri() {
                return downloadUri;
            }
        }
    }
}
