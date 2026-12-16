/*
 * Copyright © 2019 iconectiv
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
 * ============LICENSE_END=========================================================
 * Modifications copyright (c) 2019 Nokia
 * ================================================================================
 */

package org.openecomp.sdcrests.externaltesting.rest.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.inject.Named;
import jakarta.servlet.http.Part;
import jakarta.ws.rs.core.Response;
import org.apache.james.mime4j.MimeException;
import org.apache.james.mime4j.stream.EntityState;
import org.apache.james.mime4j.stream.MimeTokenStream;
import org.apache.james.mime4j.stream.RecursionMode;
import org.openecomp.core.externaltesting.api.ClientConfiguration;
import org.openecomp.core.externaltesting.api.ExternalTestingManager;
import org.openecomp.core.externaltesting.api.RemoteTestingEndpointDefinition;
import org.openecomp.core.externaltesting.api.TestErrorBody;
import org.openecomp.core.externaltesting.api.VtpTestExecutionOutput;
import org.openecomp.core.externaltesting.api.VtpTestExecutionRequest;
import org.openecomp.core.externaltesting.api.VtpTestExecutionResponse;
import org.openecomp.core.externaltesting.errors.ExternalTestingException;
import org.openecomp.sdc.logging.api.Logger;
import org.openecomp.sdc.logging.api.LoggerFactory;
import org.openecomp.sdc.vendorsoftwareproduct.VendorSoftwareProductManager;
import org.openecomp.sdc.vendorsoftwareproduct.VspManagerFactory;
import org.openecomp.sdcrests.externaltesting.rest.ExternalTesting;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;

@SuppressWarnings("unused")
@Named
@Service("externaltesting")
@Scope(value = "prototype")
public class ExternalTestingImpl implements ExternalTesting {

    private final ExternalTestingManager testingManager;
    private static final int REQUEST_ID_LENGTH = 8;
    private static final int MAX_ATTACHMENTS = 50;
    private static final String TESTING_INTERNAL_ERROR = "SDC-TEST-005";
    private final VendorSoftwareProductManager vendorSoftwareProductManager;

    private static final Logger logger = LoggerFactory.getLogger(ExternalTestingImpl.class);

    @Autowired
    public ExternalTestingImpl(ExternalTestingManager testingManager) {
        this.testingManager = testingManager;
        this.vendorSoftwareProductManager = VspManagerFactory.getInstance().createInterface();
    }

    public ExternalTestingImpl(ExternalTestingManager testingManager,
        VendorSoftwareProductManager vendorSoftwareProductManager) {
        this.testingManager = testingManager;
        this.vendorSoftwareProductManager = vendorSoftwareProductManager;
    }

    /**
     * Return the configuration of the feature to the client.
     *
     * @return JSON response content.
     */
    @Override
    public Response getConfig() {
        try {
            return Response.ok(testingManager.getConfig()).build();
        } catch (ExternalTestingException e) {
            return convertTestingException(e);
        }
    }

    /**
     * To enable automated functional testing, allow
     * a put for the client configuration.
     *
     * @return JSON response content.
     */
    @Override
    public Response setConfig(ClientConfiguration config) {
        try {
            return Response.ok(testingManager.setConfig(config)).build();
        } catch (ExternalTestingException e) {
            return convertTestingException(e);
        }
    }


    /**
     * Return the test tree structure created by the testing manager.
     *
     * @return JSON response content.
     */
    @Override
    public Response getTestCasesAsTree() {
        try {
            return Response.ok(testingManager.getTestCasesAsTree()).build();
        } catch (ExternalTestingException e) {
            return convertTestingException(e);
        }
    }

    @Override
    public Response getEndpoints() {
        try {
            return Response.ok(testingManager.getEndpoints()).build();
        } catch (ExternalTestingException e) {
            return convertTestingException(e);
        }
    }

    /**
     * To enable automated functional testing, allow a put of the endpoints.
     *
     * @return JSON response content.
     */
    @Override
    public Response setEndpoints(List<RemoteTestingEndpointDefinition> endpoints) {
        try {
            return Response.ok(testingManager.setEndpoints(endpoints)).build();
        } catch (ExternalTestingException e) {
            return convertTestingException(e);
        }
    }

    @Override
    public Response getScenarios(String endpoint) {
        try {
            return Response.ok(testingManager.getScenarios(endpoint)).build();
        } catch (ExternalTestingException e) {
            return convertTestingException(e);
        }

    }

    @Override
    public Response getTestsuites(String endpoint, String scenario) {
        try {
            return Response.ok(testingManager.getTestSuites(endpoint, scenario)).build();
        } catch (ExternalTestingException e) {
            return convertTestingException(e);
        }
    }

    @Override
    public Response getTestcases(String endpoint, String scenario) {
        try {
            return Response.ok(testingManager.getTestCases(endpoint, scenario)).build();
        } catch (ExternalTestingException e) {
            return convertTestingException(e);
        }
    }

    @Override
    public Response getTestcase(String endpoint, String scenario, String testsuite, String testcase) {
        try {
            return Response.ok(testingManager.getTestCase(endpoint, scenario, testsuite, testcase)).build();
        } catch (ExternalTestingException e) {
            return convertTestingException(e);
        }
    }

    @Override
    public Response execute(String vspId, String vspVersionId, String requestId, List<Part> files,
            String testDataString) {
        try {
            List<VtpTestExecutionRequest> req = getVtpTestExecutionRequestObj(testDataString);
            Map<String, byte[]> fileMap = getFileMap(files);
            List<VtpTestExecutionResponse> vtpTestExecutionResponses =
                    testingManager.execute(req, vspId, vspVersionId, requestId, fileMap);
            return Response.status(HttpStatus.OK.value()).entity(vtpTestExecutionResponses).build();
        } catch (ExternalTestingException e) {
            return convertTestingException(e);
        }

    }

    @Override
    public Response getValidationResult(String requestId, MultiValueMap<String, String> parameters) {
        try {
            List<VtpTestExecutionResponse> resultsFromVtp = new ArrayList<>();
            for (String endPoint : parameters.getOrDefault("endPoint", List.of())) {
                List<VtpTestExecutionOutput> vtpTestExecutionOutput =
                        testingManager.getExecutionIds(endPoint, requestId);
                List<String> execIds = vtpTestExecutionOutput.stream().map(VtpTestExecutionOutput::getExecutionId)
                                               .collect(Collectors.toList());
                List<VtpTestExecutionResponse> resultFromVtp = getVtpResultbyExecutionId(execIds, endPoint);
                resultsFromVtp.addAll(resultFromVtp);
            }
            return Response.status(HttpStatus.OK.value()).entity(resultsFromVtp).build();
        } catch (ExternalTestingException e) {
            return convertTestingException(e);
        }
    }

    private List<VtpTestExecutionRequest> getVtpTestExecutionRequestObj(String testDataString) {
        try {
            return new ObjectMapper().configure(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY, true).reader()
                           .forType(new TypeReference<List<VtpTestExecutionRequest>>() { }).readValue(testDataString);
        } catch (IOException e) {
            throw new ExternalTestingException(TESTING_INTERNAL_ERROR, 500, e.getMessage(), e);

        }
    }

    private List<VtpTestExecutionResponse> getVtpResultbyExecutionId(List<String> executionIds, String endPoint) {
        List<VtpTestExecutionResponse> vtpTestExecutionResponses = new ArrayList<>();
        executionIds.stream().forEach(executionId -> {
            VtpTestExecutionResponse executionResult = testingManager.getExecution(endPoint, executionId);
            vtpTestExecutionResponses.add(executionResult);
        });
        return vtpTestExecutionResponses;
    }


    @Override
    public Response getExecution(String endpoint, String executionId) {
        try {
            return Response.ok(testingManager.getExecution(endpoint, executionId)).build();
        } catch (ExternalTestingException e) {
            return convertTestingException(e);
        }
    }

    private Map<String, byte[]> getFileMap(List<Part> files) {
        if (files == null || files.isEmpty()) {
            return null;
        }

        Map<String, byte[]> attachments = new LinkedHashMap<>();
        int attachmentCount = 0;
        for (Part file : files) {
            try (InputStream input = file.getInputStream()) {
                String contentType = file.getContentType();
                if (StringUtils.startsWithIgnoreCase(contentType, "multipart/")) {
                    attachmentCount = readMultipartFiles(input, contentType, file.getName(), attachments, attachmentCount);
                } else {
                    attachmentCount = countAttachment(attachmentCount);
                    addAttachment(attachments, attachmentName(file.getSubmittedFileName(), file.getName()), input);
                }
            } catch (IOException | MimeException e) {
                throw new ExternalTestingException(TESTING_INTERNAL_ERROR, 500, e.getMessage(), e);
            }
        }
        return attachments;
    }

    private static int readMultipartFiles(InputStream input, String contentType, String defaultName,
                                          Map<String, byte[]> attachments, int attachmentCount) throws IOException, MimeException {
        MimeTokenStream parser = new MimeTokenStream();
        parser.setRecursionMode(RecursionMode.M_NO_RECURSE);
        parser.parseHeadless(input, contentType);
        if (parser.getState() != EntityState.T_START_MULTIPART) {
            throw new IOException("Missing boundary for nested multipart attachment");
        }
        String disposition = null;
        for (EntityState state = parser.getState(); state != EntityState.T_END_OF_STREAM; state = parser.next()) {
            if (state == EntityState.T_START_BODYPART) {
                attachmentCount = countAttachment(attachmentCount);
                disposition = null;
            } else if (state == EntityState.T_FIELD && "Content-Disposition".equalsIgnoreCase(parser.getField().getName())) {
                disposition = parser.getField().getBody();
            } else if (state == EntityState.T_BODY) {
                String filename = disposition == null ? null : ContentDisposition.parse(disposition).getFilename();
                addAttachment(attachments, attachmentName(filename, defaultName), parser.getDecodedInputStream());
            }
        }
        return attachmentCount;
    }

    private static int countAttachment(int attachmentCount) throws IOException {
        if (attachmentCount >= MAX_ATTACHMENTS) {
            throw new IOException("Too many external testing attachments");
        }
        return attachmentCount + 1;
    }

    private static void addAttachment(Map<String, byte[]> attachments, String name, InputStream input) throws IOException {
        if (attachments.putIfAbsent(name, input.readAllBytes()) != null) {
            throw new IllegalStateException("Duplicate attachment name: " + name);
        }
    }

    private static String attachmentName(String filename, String defaultName) {
        return filename == null ? defaultName : StringUtils.getFilename(filename.replace('\\', '/'));
    }

    private Response convertTestingException(ExternalTestingException e) {
        if (logger.isErrorEnabled()) {
            logger.error("testing exception {} {} {}", e.getMessageCode(), e.getHttpStatus(), e.getDetail(), e);
        }
        TestErrorBody body = new TestErrorBody(e.getMessageCode(), e.getHttpStatus(), e.getDetail());
        return Response.status(e.getHttpStatus()).entity(body).build();
    }
}
