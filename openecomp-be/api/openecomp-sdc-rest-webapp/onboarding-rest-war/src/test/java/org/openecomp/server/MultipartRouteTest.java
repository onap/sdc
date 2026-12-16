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

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.openecomp.sdc.action.ActionConstants.X_OPEN_ECOMP_INSTANCE_ID_HEADER_PARAM;
import static org.openecomp.sdc.action.ActionConstants.X_OPEN_ECOMP_REQUEST_ID_HEADER_PARAM;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.codec.digest.DigestUtils;
import org.eclipse.jetty.server.LocalConnector;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.ee10.servlet.FilterHolder;
import org.eclipse.jetty.ee10.servlet.ServletContextHandler;
import org.eclipse.jetty.ee10.servlet.ServletHolder;
import org.eclipse.jetty.ee10.webapp.WebAppContext;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.openecomp.core.enrichment.types.MonitoringUploadType;
import org.openecomp.core.externaltesting.api.ExternalTestingManager;
import org.openecomp.sdc.action.ActionManager;
import org.openecomp.sdc.action.types.ActionArtifact;
import org.openecomp.sdc.activitylog.ActivityLogManager;
import org.openecomp.sdc.applicationconfig.ApplicationConfigManager;
import org.openecomp.sdc.be.csar.storage.ArtifactStorageManager;
import org.openecomp.sdc.be.csar.storage.StorageFactory;
import org.openecomp.sdc.common.filters.DataValidatorFilter;
import org.openecomp.sdc.validation.UploadValidationManager;
import org.openecomp.sdc.validation.types.ValidationFileResponse;
import org.openecomp.sdc.vendorsoftwareproduct.ComponentManager;
import org.openecomp.sdc.vendorsoftwareproduct.MonitoringUploadsManager;
import org.openecomp.sdc.vendorsoftwareproduct.OrchestrationTemplateCandidateManager;
import org.openecomp.sdc.vendorsoftwareproduct.ProcessManager;
import org.openecomp.sdc.vendorsoftwareproduct.dao.type.VspUploadStatus;
import org.openecomp.sdc.vendorsoftwareproduct.VendorSoftwareProductManager;
import org.openecomp.sdcrests.action.rest.services.ActionsImpl;
import org.openecomp.sdcrests.applicationconfig.rest.services.ApplicationConfigurationImpl;
import org.openecomp.sdcrests.externaltesting.rest.services.ExternalTestingImpl;
import org.openecomp.sdcrests.validation.rest.services.ValidationImpl;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.VspUploadStatusDto;
import org.openecomp.sdcrests.vsp.rest.services.ComponentMonitoringUploadsImpl;
import org.openecomp.sdcrests.vsp.rest.services.ComponentProcessesImpl;
import org.openecomp.sdcrests.vsp.rest.services.OrchestrationTemplateCandidateImpl;
import org.openecomp.sdcrests.vsp.rest.services.OrchestrationTemplateCandidateUploadManager;
import org.openecomp.sdcrests.vsp.rest.services.ProcessesImpl;
import org.openecomp.server.http.OnboardingExceptionHandler;
import org.openecomp.server.http.OnboardingMultipartBodyAdvice;
import org.openecomp.server.http.OnboardingMultipartFilter;
import org.openecomp.server.http.OnboardingResponseHandler;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.web.MockPart;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.accept.ContentNegotiationManager;
import org.springframework.web.multipart.support.StandardServletMultipartResolver;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

class MultipartRouteTest {

    private static final String ACTION_ARTIFACTS = "/workflow/v1.0/actions/action/artifacts";
    private static final String EXTERNAL_TESTING = "/v1.0/externaltesting";

    @Test
    void acceptsLegacyUploadWithoutBoundaryInTheContentType() throws Exception {
        Server server = new Server();
        LocalConnector connector = new LocalConnector(server);
        server.addConnector(connector);
        ServletContextHandler context = new ServletContextHandler();
        server.setHandler(context);
        context.addFilter(new FilterHolder(new OnboardingMultipartFilter()), "/*", EnumSet.of(DispatcherType.REQUEST));
        context.addFilter(new FilterHolder((request, response, chain) -> {
            request.getParameterNames();
            chain.doFilter(request, response);
        }), "/*", EnumSet.of(DispatcherType.REQUEST));
        StandardServletMultipartResolver resolver = new StandardServletMultipartResolver();
        ServletHolder servlet = new ServletHolder(new HttpServlet() {
            @Override
            protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
                var multipart = resolver.resolveMultipart(request);
                try {
                    var upload = multipart.getPart("upload");
                    response.getWriter().write(upload.getSubmittedFileName() + " "
                        + new String(upload.getInputStream().readAllBytes(), StandardCharsets.US_ASCII)
                        + " " + multipart.getParameter("mode"));
                } finally {
                    resolver.cleanupMultipart(multipart);
                }
            }
        });
        context.addServlet(servlet, "/*");

        server.start();
        try {
            String body = "--legacy-client\r\n"
                + "Content-Disposition: form-data; name=\"upload\"; filename=\"package.zip\"\r\n"
                + "Content-Type: application/octet-stream\r\n\r\n"
                + "archive bytes\r\n--legacy-client--\r\n";
            String response = connector.getResponse(multipartRequest(body));
            assertTrue(response.startsWith("HTTP/1.1 200"), response);
            assertTrue(response.contains("package.zip archive bytes test"), response);

            String encoded = body.replace("Content-Type: application/octet-stream\r\n",
                    "Content-Transfer-Encoding: base64\r\nContent-Type: application/octet-stream\r\n")
                .replace("archive bytes", "YXJjaGl2ZSBieXRlcw==");
            String encodedResponse = connector.getResponse(multipartRequest(encoded));
            assertTrue(encodedResponse.startsWith("HTTP/1.1 200"), encodedResponse);
            assertTrue(encodedResponse.contains("package.zip archive bytes test"), encodedResponse);

            String contentId = body.replace("name=\"upload\"", "name=\"document\"")
                .replace("Content-Type: application/octet-stream\r\n",
                    "Content-ID: <upload>\r\nContent-Type: application/octet-stream\r\n");
            String contentIdResponse = connector.getResponse(multipartRequest(contentId));
            assertTrue(contentIdResponse.startsWith("HTTP/1.1 200"), contentIdResponse);
            assertTrue(contentIdResponse.contains("package.zip archive bytes test"), contentIdResponse);

            String field = "--legacy-client\r\nContent-Disposition: form-data; name=\"field\"\r\n\r\nx\r\n";
            String atLimit = connector.getResponse(multipartRequest(field.repeat(50) + body));
            assertTrue(atLimit.startsWith("HTTP/1.1 200"), atLimit);
            String overLimit = connector.getResponse(multipartRequest(field.repeat(51) + body));
            assertTrue(overLimit.startsWith("HTTP/1.1 500"), overLimit);

            String malformed = connector.getResponse(multipartRequest("missing delimiter\r\n"));
            assertTrue(malformed.startsWith("HTTP/1.1 500"), malformed);
            assertTrue(malformed.contains("Content-Type: application/json"), malformed);
            assertTrue(malformed.contains("\"errorCode\":\"GENERAL_ERROR_REST_ID\""), malformed);
        } finally {
            server.stop();
        }
    }

    @Test
    void candidateUploadWithoutFilenameFinishesExistingLock() throws Exception {
        var uploads = mock(OrchestrationTemplateCandidateUploadManager.class);
        var existing = new VspUploadStatusDto();
        UUID lock = UUID.randomUUID();
        existing.setLockId(lock);
        existing.setStatus(VspUploadStatus.UPLOADING);
        when(uploads.findLatestStatus("vsp", "version", "user")).thenReturn(Optional.of(existing));
        when(uploads.putUploadInValidation("vsp", "version", "user")).thenReturn(existing);
        var storage = mock(StorageFactory.class);
        when(storage.createArtifactStorageManager()).thenReturn(mock(ArtifactStorageManager.class));
        var candidate = new OrchestrationTemplateCandidateImpl(mock(OrchestrationTemplateCandidateManager.class),
            mock(VendorSoftwareProductManager.class), mock(ActivityLogManager.class), uploads, storage);

        mvc(candidate).perform(multipart("/v1.0/vendor-software-products/vsp/versions/version/orchestration-template-candidate")
                .part(new MockPart("upload", new byte[]{1})).header("USER_ID", "user"))
            .andExpect(status().isNotAcceptable());
        verify(uploads).putUploadAsFinished("vsp", "version", lock, VspUploadStatus.ERROR, "user");
    }

    private static String multipartRequest(String body) {
        return "POST /upload?mode=test HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n"
            + "Content-Type: multipart/form-data\r\nContent-Length: " + body.getBytes(StandardCharsets.US_ASCII).length
            + "\r\n\r\n" + body;
    }

    @Test
    void acceptsLargeFilenameLessPartThroughJettyAndDataValidator() throws Exception {
        WebAppContext configuredContext = new WebAppContext();
        new OnboardingBeWebApp().configure(configuredContext);

        Server server = new Server();
        LocalConnector connector = new LocalConnector(server);
        server.addConnector(connector);
        ServletContextHandler context = new ServletContextHandler();
        context.setMaxFormContentSize(configuredContext.getMaxFormContentSize());
        server.setHandler(context);
        context.addFilter(new FilterHolder(new OnboardingMultipartFilter()), "/*", EnumSet.of(DispatcherType.REQUEST));
        context.addFilter(new FilterHolder(new DataValidatorFilter()), "/v1.0/*", EnumSet.of(DispatcherType.REQUEST));
        ServletHolder servlet = new ServletHolder(new HttpServlet() {
            @Override
            protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
                if (request.getContentType().startsWith("multipart/")) {
                    response.getWriter().write(DigestUtils.sha256Hex(request.getPart("description").getInputStream()));
                } else {
                    response.getWriter().write(request.getParameter("description"));
                }
            }
        });
        context.addServlet(servlet, "/*");

        String description = "{\"description\":\"<b>name</b>" + "a".repeat(220_000) + "\"}";
        String body = "--upload\r\nContent-Disposition: form-data; name=\"description\"\r\n\r\n"
            + description + "\r\n--upload--\r\n";
        server.start();
        try {
            String response = connector.getResponse("POST /v1.0/application-configuration HTTP/1.1\r\n"
                + "Host: localhost\r\nConnection: close\r\nContent-Type: multipart/form-data; boundary=upload\r\n"
                + "Content-Length: " + body.length() + "\r\n\r\n" + body);
            assertTrue(response.startsWith("HTTP/1.1 200"), response);
            assertTrue(response.endsWith(DigestUtils.sha256Hex(description)), response);

            String invalidQuery = connector.getResponse("POST /v1.0/application-configuration?key=%3Cb%3Ex%3C%2Fb%3E HTTP/1.1\r\n"
                + "Host: localhost\r\nConnection: close\r\nContent-Type: multipart/form-data; boundary=upload\r\n"
                + "Content-Length: " + body.length() + "\r\n\r\n" + body);
            assertTrue(invalidQuery.startsWith("HTTP/1.1 400"), invalidQuery);

            String form = "description=" + "a".repeat(220_000);
            String oversizedForm = connector.getResponse("POST /form HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n"
                + "Content-Type: application/x-www-form-urlencoded\r\nContent-Length: " + form.length() + "\r\n\r\n" + form);
            assertTrue(oversizedForm.startsWith("HTTP/1.1 400"), oversizedForm);
        } finally {
            server.stop();
        }
    }

    @Test
    void uploadsMonitoringArtifactWithoutFilename() throws Exception {
        byte[] payload = {5, 0, (byte) 0xeb};
        MonitoringUploadsManager manager = mock(MonitoringUploadsManager.class);
        doAnswer(call -> {
            InputStream input = call.getArgument(0);
            assertArrayEquals(payload, input.readAllBytes());
            return null;
        }).when(manager).upload(any(), isNull(), eq("vsp"), any(), eq("component"), eq(MonitoringUploadType.SNMP_TRAP));
        MockMvc mvc = mvc(new ComponentMonitoringUploadsImpl(manager, mock(ComponentManager.class)));

        mvc.perform(multipart("/v1.0/vendor-software-products/vsp/versions/version/components/component/uploads/types/SNMP_TRAP")
                .part(new MockPart("upload", payload)).header("USER_ID", "user"))
            .andExpect(status().isOk());

        verify(manager).upload(any(), isNull(), eq("vsp"), any(), eq("component"), eq(MonitoringUploadType.SNMP_TRAP));
    }

    @Test
    void uploadsProcessArtifactsWithoutFilename() throws Exception {
        byte[] payload = {0, 23, (byte) 0xf5};
        ProcessManager manager = mock(ProcessManager.class);
        doAnswer(call -> {
            InputStream input = call.getArgument(0);
            assertArrayEquals(payload, input.readAllBytes());
            return null;
        }).when(manager).uploadProcessArtifact(any(), isNull(), eq("vsp"), any(), any(), eq("process"));
        ComponentProcessesImpl component = new ComponentProcessesImpl(manager, mock(ComponentManager.class), mock(ActivityLogManager.class));
        MockMvc mvc = mvc(component, new ProcessesImpl(component));
        String root = "/v1.0/vendor-software-products/vsp/versions/version";

        for (String componentPath : List.of("", "/components/component")) {
            mvc.perform(multipart(root + componentPath + "/processes/process/upload")
                    .part(new MockPart("upload", payload)).header("USER_ID", "user"))
                .andExpect(status().isOk());

            verify(manager).uploadProcessArtifact(any(), isNull(), eq("vsp"), any(),
                eq(componentPath.isEmpty() ? null : "component"), eq("process"));
        }
    }

    @Test
    void uploadsActionArtifactWithoutFilename() throws Exception {
        byte[] payload = {0, 35, (byte) 0xf5};
        ActionManager actionManager = mock(ActionManager.class);
        when(actionManager.uploadArtifact(any(ActionArtifact.class), eq("action"), isNull())).thenReturn(new ActionArtifact());
        MockMvc mvc = mvc(new ActionsImpl(actionManager));

        mvc.perform(multipart(ACTION_ARTIFACTS)
                .part(new MockPart("artifactName", "artifact.bin".getBytes(UTF_8)), new MockPart("uploadArtifact", payload))
                .header("Content-MD5", DigestUtils.md5Hex(payload))
                .header(X_OPEN_ECOMP_INSTANCE_ID_HEADER_PARAM, "instance")
                .header(X_OPEN_ECOMP_REQUEST_ID_HEADER_PARAM, "request"))
            .andExpect(status().isOk());

        ArgumentCaptor<ActionArtifact> artifact = ArgumentCaptor.forClass(ActionArtifact.class);
        verify(actionManager).uploadArtifact(artifact.capture(), eq("action"), isNull());
        assertArrayEquals(payload, artifact.getValue().getArtifact());
    }

    @Test
    void updatesActionArtifactWithoutFilename() throws Exception {
        byte[] payload = {0, 37, (byte) 0xe1};
        ActionManager actionManager = mock(ActionManager.class);
        MockMvc mvc = mvc(new ActionsImpl(actionManager));

        mvc.perform(multipart(HttpMethod.PUT, ACTION_ARTIFACTS + "/artifact")
                .part(new MockPart("updateArtifact", payload), new MockPart("artifactDescription", new byte[0]),
                    new MockPart("artifactLabel", new byte[0]), new MockPart("artifactCategory", new byte[0]))
                .header("Content-MD5", DigestUtils.md5Hex(payload))
                .header(X_OPEN_ECOMP_INSTANCE_ID_HEADER_PARAM, "instance")
                .header(X_OPEN_ECOMP_REQUEST_ID_HEADER_PARAM, "request"))
            .andExpect(status().isOk());

        ArgumentCaptor<ActionArtifact> artifact = ArgumentCaptor.forClass(ActionArtifact.class);
        verify(actionManager).updateArtifact(artifact.capture(), eq("action"), isNull());
        assertEquals("artifact", artifact.getValue().getArtifactUuId());
        assertEquals("", artifact.getValue().getArtifactDescription());
        assertEquals("", artifact.getValue().getArtifactLabel());
        assertEquals("", artifact.getValue().getArtifactCategory());
        assertNull(artifact.getValue().getArtifactName());
        assertArrayEquals(payload, artifact.getValue().getArtifact());
    }

    @Test
    void externalTestingReturnsNoExecutionsWhenEndpointsAreOmitted() throws Exception {
        MockMvc mvc = mvc(new ExternalTestingImpl(mock(ExternalTestingManager.class), mock(VendorSoftwareProductManager.class)));

        mvc.perform(get(EXTERNAL_TESTING + "/executions?requestId=request"))
            .andExpect(status().isOk()).andExpect(content().string("[]"));
    }

    @Test
    void externalTestingKeepsEachEndpointQueryValueIntact() throws Exception {
        ExternalTestingManager manager = mock(ExternalTestingManager.class);
        MockMvc mvc = mvc(new ExternalTestingImpl(manager, mock(VendorSoftwareProductManager.class)));
        String path = EXTERNAL_TESTING + "/executions?requestId=request&endPoint=lab%2Cwest";

        mvc.perform(get(URI.create(path))).andExpect(status().isOk());
        verify(manager).getExecutionIds("lab,west", "request");

        mvc.perform(get(URI.create(path + "&endPoint=east"))).andExpect(status().isOk());
        verify(manager, times(2)).getExecutionIds("lab,west", "request");
        verify(manager).getExecutionIds("east", "request");
    }

    @Test
    void externalTestingReturnsMappingErrorForWrongJsonShape() throws Exception {
        MockMvc mvc = mvc(new ExternalTestingImpl(mock(ExternalTestingManager.class), mock(VendorSoftwareProductManager.class)));
        ObjectMapper mapper = new ObjectMapper();

        mvc.perform(put(EXTERNAL_TESTING + "/config").contentType(MediaType.APPLICATION_JSON).content("[]"))
            .andExpect(status().isExpectationFailed())
            .andExpect(result -> assertEquals("JSON_MAPPING_ERROR_ERR_ID",
                mapper.readTree(result.getResponse().getContentAsByteArray()).path("errorCode").asText()));
        mvc.perform(put(EXTERNAL_TESTING + "/config").contentType(MediaType.APPLICATION_JSON).content("{"))
            .andExpect(status().isInternalServerError())
            .andExpect(result -> assertEquals("GENERAL_ERROR_REST_ID",
                mapper.readTree(result.getResponse().getContentAsByteArray()).path("errorCode").asText()));
    }

    @Test
    void externalTestingPassesRepeatedFilePartsToTheManager() throws Exception {
        byte[] first = {0, 41, (byte) 0xf5};
        byte[] second = {17, (byte) 0xe1};

        ExternalTestingManager testingManager = mock(ExternalTestingManager.class);
        when(testingManager.execute(eq(List.of()), eq("vsp"), eq("version"), eq("request"), anyMap())).thenAnswer(call -> {
            Map<String, byte[]> files = call.getArgument(4);
            assertArrayEquals(first, files.get("first.bin"));
            assertArrayEquals(second, files.get("files"));
            assertArrayEquals(first, files.get("windows.bin"));
            assertEquals(3, files.size());
            return List.of();
        });
        MockMvc mvc = mvc(new ExternalTestingImpl(testingManager, mock(VendorSoftwareProductManager.class)));

        mvc.perform(multipart("/v1.0/externaltesting/executions?vspId=vsp&vspVersionId=version&requestId=request")
                .part(new MockPart("files", "/tmp/uploads/first.bin", first))
                .part(new MockPart("files", "C:\\uploads\\windows.bin", first))
                .part(new MockPart("files", second))
                .part(new MockPart("testdata", "[]".getBytes(UTF_8))))
            .andExpect(status().isOk()).andExpect(content().string("[]"));

        verify(testingManager).execute(eq(List.of()), eq("vsp"), eq("version"), eq("request"), anyMap());
    }

    @Test
    void externalTestingExpandsMixedAttachmentsAlongsideRepeatedFileParts() throws Exception {
        String mixed = "--bundle\r\nContent-Disposition: attachment; filename=\"first.txt\"\r\n\r\nfirst\r\n"
            + "--bundle\r\nContent-Disposition: attachment; filename=\"second.txt\"\r\n"
            + "Content-Transfer-Encoding: quoted-printable\r\n\r\nsecond=21\r\n--bundle--\r\n";
        MockPart bundle = new MockPart("files", mixed.getBytes(UTF_8));
        bundle.getHeaders().setContentType(MediaType.parseMediaType("multipart/mixed; boundary=bundle"));

        ExternalTestingManager testingManager = mock(ExternalTestingManager.class);
        when(testingManager.execute(eq(List.of()), isNull(), isNull(), isNull(), anyMap())).thenAnswer(call -> {
            Map<String, byte[]> files = call.getArgument(4);
            assertEquals(3, files.size());
            assertArrayEquals("first".getBytes(UTF_8), files.get("first.txt"));
            assertArrayEquals("second!".getBytes(UTF_8), files.get("second.txt"));
            assertArrayEquals("third".getBytes(UTF_8), files.get("third.txt"));
            return List.of();
        });
        MockMvc mvc = mvc(new ExternalTestingImpl(testingManager, mock(VendorSoftwareProductManager.class)));

        mvc.perform(multipart(EXTERNAL_TESTING + "/executions")
                .part(bundle, new MockPart("files", "third.txt", "third".getBytes(UTF_8)),
                    new MockPart("testdata", "[]".getBytes(UTF_8))))
            .andExpect(status().isOk()).andExpect(content().string("[]"));

        verify(testingManager).execute(eq(List.of()), isNull(), isNull(), isNull(), anyMap());
    }

    @Test
    void externalTestingLimitsAttachmentsAcrossMixedAndRepeatedFileParts() throws Exception {
        StringBuilder mixed = new StringBuilder();
        for (int i = 0; i < 50; i++) {
            mixed.append("--bundle\r\nContent-Disposition: attachment; filename=\"").append(i).append(".txt\"\r\n\r\nx\r\n");
        }
        mixed.append("--bundle--\r\n");
        MockPart bundle = new MockPart("files", mixed.toString().getBytes(UTF_8));
        bundle.getHeaders().setContentType(MediaType.parseMediaType("multipart/mixed; boundary=bundle"));
        ExternalTestingManager testingManager = mock(ExternalTestingManager.class);
        MockMvc mvc = mvc(new ExternalTestingImpl(testingManager, mock(VendorSoftwareProductManager.class)));

        mvc.perform(multipart(EXTERNAL_TESTING + "/executions")
                .part(bundle, new MockPart("files", "extra.txt", new byte[0]), new MockPart("testdata", "[]".getBytes(UTF_8))))
            .andExpect(status().isInternalServerError())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Too many external testing attachments")));

        verifyNoInteractions(testingManager);
    }

    @Test
    void externalTestingAcceptsRequestsWithoutFileParts() throws Exception {
        ExternalTestingManager testingManager = mock(ExternalTestingManager.class);
        when(testingManager.execute(eq(List.of()), isNull(), isNull(), isNull(), isNull())).thenReturn(List.of());
        MockMvc mvc = mvc(new ExternalTestingImpl(testingManager, mock(VendorSoftwareProductManager.class)));

        mvc.perform(multipart("/v1.0/externaltesting/executions")
                .part(new MockPart("testdata", "[]".getBytes(UTF_8))))
            .andExpect(status().isOk()).andExpect(content().string("[]"));

        verify(testingManager).execute(eq(List.of()), isNull(), isNull(), isNull(), isNull());
    }

    @Test
    void applicationConfigurationAcceptsDescriptionWithoutFilename() throws Exception {
        ApplicationConfigManager configManager = mock(ApplicationConfigManager.class);
        MockMvc mvc = mvc(new ApplicationConfigurationImpl(configManager));

        mvc.perform(multipart("/v1.0/application-configuration?namespace=example&key=schema")
                .part(new MockPart("description", "value".getBytes(UTF_8))))
            .andExpect(status().isOk());

        verify(configManager).insertIntoTable("example", "schema", "value");
    }

    @Test
    void validationRequiresTheNamedPart() throws Exception {
        UploadValidationManager validationManager = mock(UploadValidationManager.class);
        when(validationManager.validateFile(eq("txt"), any())).thenReturn(new ValidationFileResponse());
        MockMvc mvc = mvc(new ValidationImpl(validationManager));
        String path = "/v1.0/validation/txt/validate";

        mvc.perform(multipart(path).part(new MockPart("other", new byte[0])))
            .andExpect(status().isInternalServerError())
            .andExpect(result -> assertEquals("GENERAL_ERROR_REST_ID",
                new ObjectMapper().readTree(result.getResponse().getContentAsByteArray()).path("errorCode").asText()));
        mvc.perform(multipart(path).part(new MockPart("validate", new byte[0]))).andExpect(status().isOk());

        verify(validationManager).validateFile(eq("txt"), any());
    }

    private MockMvc mvc(Object... handlers) {
        var converter = new MappingJackson2HttpMessageConverter();
        return MockMvcBuilders.standaloneSetup(handlers)
            .setCustomHandlerMapping(() -> new RequestMappingHandlerMapping() {
                @Override
                protected boolean isHandler(Class<?> beanType) {
                    // The production dispatcher explicitly registers these services even without @Controller.
                    return true;
                }
            })
            .setControllerAdvice(new OnboardingExceptionHandler(), new OnboardingMultipartBodyAdvice())
            .setCustomReturnValueHandlers(new OnboardingResponseHandler(List.of(converter), new ContentNegotiationManager()))
            .build();
    }
}
