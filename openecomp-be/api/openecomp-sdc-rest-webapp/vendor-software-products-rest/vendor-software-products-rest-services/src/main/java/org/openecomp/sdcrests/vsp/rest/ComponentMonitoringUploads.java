/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2017 AT&T Intellectual Property. All rights reserved.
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
package org.openecomp.sdcrests.vsp.rest;

import static org.openecomp.sdcrests.common.RestConstants.USER_ID_HEADER_PARAM;
import static org.openecomp.sdcrests.common.RestConstants.USER_MISSING_ERROR_MSG;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.tags.Tags;
import javax.validation.constraints.NotNull;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.FormParam;
import javax.ws.rs.GET;
import javax.ws.rs.HeaderParam;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.MonitoringUploadStatusDto;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

@RequestMapping(path = "/v1.0/vendor-software-products/{vspId}/versions/{versionId}/components/{componentId}/uploads",
    produces = MediaType.APPLICATION_JSON)
@Path("/v1.0/vendor-software-products/{vspId}/versions/{versionId}/components/{componentId}/uploads/")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tags({@Tag(name = "SDCE-1 APIs"), @Tag(name = "Vendor Software Product Component Uploads")})
@Validated
public interface ComponentMonitoringUploads extends VspEntities {

    @PostMapping(path = "/types/{type}", consumes = MediaType.MULTIPART_FORM_DATA)
    @POST
    @Path("types/{type}/")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Operation(description = "Upload file for component by type")
    Response upload(
        @Parameter(required = true, schema = @Schema(type = "string", format = "binary")) @FormParam("upload")
        @RequestPart("upload") MultipartFile attachment,
        @Parameter(description = "Vendor software product Id") @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Vendor software product version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @Parameter(description = "Component Id") @PathParam("componentId") @PathVariable("componentId") String componentId,
        @Parameter(description = "Upload Type") @PathParam("type") @PathVariable("type") String type,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user) throws Exception;

    @DeleteMapping("/types/{type}")
    @DELETE
    @Path("types/{type}")
    @Operation(description = "Delete file uploaded for component")
    Response delete(
        @Parameter(description = "Vendor software product Id") @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Vendor software product version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @Parameter(description = "Component Id") @PathParam("componentId") @PathVariable("componentId") String componentId,
        @Parameter(description = "Upload Type") @PathParam("type") @PathVariable("type") String type,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user) throws Exception;

    @GetMapping
    @GET
    @Path("")
    @Operation(description = "Get the filenames of uploaded files by type", responses = @ApiResponse(content = @Content(array = @ArraySchema(schema = @Schema(implementation = MonitoringUploadStatusDto.class)))))
    Response list(
        @Parameter(description = "Vendor software product Id") @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Vendor software product version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @Parameter(description = "Vendor software product component Id") @PathParam("componentId") @PathVariable("componentId")
        String componentId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);
}
