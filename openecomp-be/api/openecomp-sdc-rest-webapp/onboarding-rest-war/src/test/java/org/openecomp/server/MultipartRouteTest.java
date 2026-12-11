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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import javax.servlet.DispatcherType;
import javax.servlet.MultipartConfigElement;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.eclipse.jetty.server.LocalConnector;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.servlet.FilterHolder;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;
import org.junit.jupiter.api.Test;
import org.openecomp.core.externaltesting.api.ExternalTestingManager;
import org.openecomp.sdc.applicationconfig.ApplicationConfigManager;
import org.openecomp.sdc.validation.UploadValidationManager;
import org.openecomp.sdc.validation.types.ValidationFileResponse;
import org.openecomp.sdc.vendorsoftwareproduct.VendorSoftwareProductManager;
import org.openecomp.sdcrests.applicationconfig.rest.services.ApplicationConfigurationImpl;
import org.openecomp.sdcrests.externaltesting.rest.services.ExternalTestingImpl;
import org.openecomp.sdcrests.validation.rest.services.ValidationImpl;
import org.openecomp.server.http.OnboardingExceptionHandler;
import org.openecomp.server.http.OnboardingMultipartFilter;
import org.openecomp.server.http.OnboardingResponseHandler;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockPart;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.accept.ContentNegotiationManager;
import org.springframework.web.multipart.support.StandardServletMultipartResolver;

class MultipartRouteTest {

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
        servlet.getRegistration().setMultipartConfig(new MultipartConfigElement(""));

        server.start();
        try {
            String body = "--legacy-client\r\n"
                + "Content-Disposition: form-data; name=\"upload\"; filename=\"package.zip\"\r\n"
                + "Content-Type: application/octet-stream\r\n\r\n"
                + "archive bytes\r\n--legacy-client--\r\n";
            String response = connector.getResponse(multipartRequest(body));
            assertTrue(response.startsWith("HTTP/1.1 200"), response);
            assertTrue(response.contains("package.zip archive bytes test"), response);

            String malformed = connector.getResponse(multipartRequest("missing delimiter\r\n"));
            assertTrue(malformed.startsWith("HTTP/1.1 500"), malformed);
        } finally {
            server.stop();
        }
    }

    private static String multipartRequest(String body) {
        return "POST /upload?mode=test HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n"
            + "Content-Type: multipart/form-data\r\nContent-Length: " + body.getBytes(StandardCharsets.US_ASCII).length
            + "\r\n\r\n" + body;
    }

    @Test
    void externalTestingPassesRepeatedFilePartsToTheManager() throws Exception {
        byte[] first = {0, 41, (byte) 0xf5};
        byte[] second = {17, (byte) 0xe1};

        ExternalTestingManager testingManager = mock(ExternalTestingManager.class);
        when(testingManager.execute(eq(List.of()), eq("vsp"), eq("version"), eq("request"), anyMap())).thenAnswer(call -> {
            Map<String, byte[]> files = call.getArgument(4);
            assertArrayEquals(first, files.get("first.bin"));
            assertArrayEquals(second, files.get("second.bin"));
            return List.of();
        });
        MockMvc mvc = mvc(new ExternalTestingImpl(testingManager, mock(VendorSoftwareProductManager.class)));

        mvc.perform(multipart("/v1.0/externaltesting/executions?vspId=vsp&vspVersionId=version&requestId=request")
                .file(new MockMultipartFile("files", "first.bin", "application/octet-stream", first))
                .file(new MockMultipartFile("files", "second.bin", "application/octet-stream", second))
                .part(new MockPart("testdata", "[]".getBytes(UTF_8))))
            .andExpect(status().isOk()).andExpect(content().string("[]"));

        verify(testingManager).execute(eq(List.of()), eq("vsp"), eq("version"), eq("request"), anyMap());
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

    private MockMvc mvc(Object handler) {
        var converter = new MappingJackson2HttpMessageConverter();
        return MockMvcBuilders.standaloneSetup(handler)
            .setControllerAdvice(new OnboardingExceptionHandler())
            .setCustomReturnValueHandlers(new OnboardingResponseHandler(List.of(converter), new ContentNegotiationManager()))
            .build();
    }
}
