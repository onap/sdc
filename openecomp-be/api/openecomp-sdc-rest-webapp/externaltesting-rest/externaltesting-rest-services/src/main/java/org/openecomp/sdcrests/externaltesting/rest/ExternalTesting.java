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
 */

package org.openecomp.sdcrests.externaltesting.rest;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.tags.Tags;
import java.util.List;
import javax.servlet.http.Part;
import javax.ws.rs.Consumes;
import javax.ws.rs.FormParam;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import org.openecomp.core.externaltesting.api.ClientConfiguration;
import org.openecomp.core.externaltesting.api.RemoteTestingEndpointDefinition;
import org.springframework.util.MultiValueMap;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;

@RequestMapping(path = "/v1.0/externaltesting", produces = MediaType.APPLICATION_JSON)
@Path("/v1.0/externaltesting")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tags({@Tag(name = "SDCE-1 APIs"), @Tag(name = "External-Testing")})
@Validated

public interface ExternalTesting {

    @GetMapping("/config")
    @GET
    @Path("/config")
    Response getConfig();

    @PutMapping(path = "/config", consumes = MediaType.APPLICATION_JSON)
    @PUT
    @Path("/config")
    Response setConfig(@RequestBody(required = false) ClientConfiguration config);

    @GetMapping("/testcasetree")
    @GET
    @Path("/testcasetree")
    Response getTestCasesAsTree();

    @GetMapping("/endpoints")
    @GET
    @Path("/endpoints")
    Response getEndpoints();

    @PutMapping(path = "/endpoints", consumes = MediaType.APPLICATION_JSON)
    @PUT
    @Path("/endpoints")
    Response setEndpoints(@RequestBody(required = false) List<RemoteTestingEndpointDefinition> endpoints);

    @GetMapping("/endpoints/{endpointId}/scenarios")
    @GET
    @Path("/endpoints/{endpointId}/scenarios")
    Response getScenarios(@PathParam("endpointId") @PathVariable("endpointId") String endpointId);

    @GetMapping("/endpoints/{endpointId}/scenarios/{scenario}/testsuites")
    @GET
    @Path("/endpoints/{endpointId}/scenarios/{scenario}/testsuites")
    Response getTestsuites(
        @PathParam("endpointId") @PathVariable("endpointId") String endpointId,
        @PathParam("scenario") @PathVariable("scenario") String scenario);

    @GetMapping("/endpoints/{endpointId}/scenarios/{scenario}/testcases")
    @GET
    @Path("/endpoints/{endpointId}/scenarios/{scenario}/testcases")
    Response getTestcases(
        @PathParam("endpointId") @PathVariable("endpointId") String endpointId,
        @PathParam("scenario") @PathVariable("scenario") String scenario);

    @GetMapping("/endpoints/{endpointId}/scenarios/{scenario}/testsuites/{testsuite}/testcases/{testcase}")
    @GET
    @Path("/endpoints/{endpointId}/scenarios/{scenario}/testsuites/{testsuite}/testcases/{testcase}")
    Response getTestcase(
        @PathParam("endpointId") @PathVariable("endpointId") String endpointId,
        @PathParam("scenario") @PathVariable("scenario") String scenario,
        @PathParam("testsuite") @PathVariable("testsuite") String testsuite,
        @PathParam("testcase") @PathVariable("testcase") String testcase);

    @PostMapping("/endpoints/{endpointId}/executions/{executionId}")
    @POST
    @Path("/endpoints/{endpointId}/executions/{executionId}")
    Response getExecution(
        @PathParam("endpointId") @PathVariable("endpointId") String endpointId,
        @PathParam("executionId") @PathVariable("executionId") String executionId);

    @PostMapping(path = "/executions", consumes = MediaType.MULTIPART_FORM_DATA)
    @POST
    @Path("/executions")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    Response execute(
        @QueryParam("vspId") @RequestParam(name = "vspId", required = false) String vspId,
        @QueryParam("vspVersionId") @RequestParam(name = "vspVersionId", required = false) String vspVersionId,
        @QueryParam("requestId") @RequestParam(name = "requestId", required = false) String requestId,
        @Parameter(array = @ArraySchema(schema = @Schema(type = "string", format = "binary"))) @FormParam("files")
        @RequestPart(name = "files", required = false) List<Part> files,
        @FormParam("testdata") @RequestPart(name = "testdata", required = false) String testData);

    @GetMapping("/executions")
    @GET
    @Path("/executions")
    Response getValidationResult(
        @QueryParam("requestId") @RequestParam(name = "requestId", required = false) String requestId,
        @QueryParam("endPoint") @Parameter(array = @ArraySchema(schema = @Schema(type = "string")))
        @RequestParam MultiValueMap<String, String> parameters);
}
