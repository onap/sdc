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
package org.openecomp.sdcrests.vsp.rest;

import static org.openecomp.sdcrests.common.RestConstants.USER_ID_HEADER_PARAM;
import static org.openecomp.sdcrests.common.RestConstants.USER_MISSING_ERROR_MSG;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.tags.Tags;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import jakarta.servlet.http.Part;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.FileDataStructureDto;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.UploadFileResponseDto;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;

@RequestMapping(path = "/v1.0/vendor-software-products/{vspId}/versions/{versionId}/orchestration-template-candidate",
    produces = MediaType.APPLICATION_JSON)
@Path("/v1.0/vendor-software-products/{vspId}/versions/{versionId}/orchestration-template-candidate")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tags({@Tag(name = "SDCE-1 APIs"), @Tag(name = "Orchestration Template Candidate")})
@Validated
public interface OrchestrationTemplateCandidate extends VspEntities {

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA)
    @POST
    @Path("/")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    Response upload(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @Parameter(required = true, schema = @Schema(type = "string", format = "binary")) @FormParam("upload")
        @RequestPart("upload") Part fileToUpload,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping(produces = MediaType.APPLICATION_OCTET_STREAM)
    @GET
    @Path("/")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    @Operation(description = "Get uploaded Network Package file", summary = "Downloads in uploaded Network Package file", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = File.class))))
    Response get(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user) throws IOException;

    @DeleteMapping
    @DELETE
    @Path("/")
    @Operation(description = "Delete orchestration template candidate file and its files data structure")
    Response abort(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId)
        throws Exception;

    @PutMapping("/process")
    @PUT
    @Path("/process")
    @Operation(description = "process Orchestration Template Candidate", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = UploadFileResponseDto.class))))
    Response process(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user)
        throws InvocationTargetException, IllegalAccessException;

    @PutMapping(path = "/manifest", consumes = MediaType.APPLICATION_JSON)
    @PUT
    @Path("/manifest")
    @Operation(description = "Update an existing vendor software product")
    Response updateFilesDataStructure(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @RequestBody(required = false) @Valid FileDataStructureDto fileDataStructureDto,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user) throws Exception;

    @GetMapping("/manifest")
    @GET
    @Path("/manifest")
    @Operation(description = "Get uploaded HEAT file files data structure", summary = "Downloads the latest HEAT package", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = FileDataStructureDto.class))))
    Response getFilesDataStructure(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user) throws Exception;
}
