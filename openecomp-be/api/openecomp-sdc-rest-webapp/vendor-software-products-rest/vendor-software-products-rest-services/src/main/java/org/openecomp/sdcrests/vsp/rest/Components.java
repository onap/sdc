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
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.openecomp.sdc.vendorsoftwareproduct.types.composition.ComponentData;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.ComponentDto;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.ComponentRequestDto;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.QuestionnaireResponseDto;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.validation.IsValidJson;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping(path = "/v1.0/vendor-software-products/{vspId}/versions/{versionId}/components", produces = MediaType.APPLICATION_JSON)
@Path("/v1.0/vendor-software-products/{vspId}/versions/{versionId}/components")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tags({@Tag(name = "SDCE-1 APIs"), @Tag(name = "Vendor Software Product Components")})
@Validated
public interface Components extends VspEntities {

    @GetMapping
    @GET
    @Path("/")
    @Operation(description = "List vendor software product components", responses = @ApiResponse(content = @Content(array = @ArraySchema(schema = @Schema(implementation = ComponentDto.class)))))
    Response list(
        @Parameter(description = "Vendor software product Id") @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @DeleteMapping
    @DELETE
    @Path("/")
    @Operation(description = "Delete vendor software product components", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = List.class))))
    Response deleteList(
        @Parameter(description = "Vendor software product Id") @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @PostMapping(consumes = MediaType.APPLICATION_JSON)
    @POST
    @Path("/")
    @Operation(description = "Create a vendor software product component")
    Response create(
        @RequestBody(required = false) @Valid ComponentRequestDto request,
        @Parameter(description = "Vendor software product Id") @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping("/{componentId}")
    @GET
    @Path("/{componentId}")
    @Operation(description = "Get vendor software product component", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = ComponentData.class))))
    Response get(
        @Parameter(description = "Vendor software product Id") @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @Parameter(description = "Vendor software product component Id") @PathParam("componentId") @PathVariable("componentId")
        String componentId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @DeleteMapping("/{componentId}")
    @DELETE
    @Path("/{componentId}")
    @Operation(description = "Delete vendor software product component")
    Response delete(
        @Parameter(description = "Vendor software product Id") @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @Parameter(description = "Vendor software product component Id") @PathParam("componentId") @PathVariable("componentId")
        String componentId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @PutMapping(path = "/{componentId}", consumes = MediaType.APPLICATION_JSON)
    @PUT
    @Path("/{componentId}")
    @Operation(description = "Update vendor software product component")
    Response update(
        @RequestBody(required = false) @Valid ComponentRequestDto request,
        @Parameter(description = "Vendor software product Id") @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @Parameter(description = "Vendor software product component Id") @PathParam("componentId") @PathVariable("componentId")
        String componentId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping("/{componentId}/questionnaire")
    @GET
    @Path("/{componentId}/questionnaire")
    @Operation(description = "Get vendor software product component questionnaire", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = QuestionnaireResponseDto.class))))
    Response getQuestionnaire(
        @Parameter(description = "Vendor software product Id") @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @Parameter(description = "Vendor software product component Id") @PathParam("componentId") @PathVariable("componentId")
        String componentId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @PutMapping(path = "/{componentId}/questionnaire", consumes = MediaType.APPLICATION_JSON)
    @PUT
    @Path("/{componentId}/questionnaire")
    @Operation(description = "Update vendor software product component questionnaire")
    Response updateQuestionnaire(
        @RequestBody(required = false) @NotNull @IsValidJson String questionnaireData,
        @Parameter(description = "Vendor software product Id") @PathParam("vspId") @PathVariable("vspId") String vspId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @Parameter(description = "Vendor software product component Id") @PathParam("componentId") @PathVariable("componentId")
        String componentId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);
}
