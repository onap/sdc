/*
 * Copyright © 2018 European Support Limited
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
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.tags.Tags;
import java.io.File;
import java.io.IOException;
import jakarta.servlet.http.HttpServletRequest;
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
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.openecomp.sdcrests.item.types.ItemCreationDto;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.PackageInfoDto;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.QuestionnaireResponseDto;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.VersionSoftwareProductActionRequestDto;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.VspComputeDto;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.VspDescriptionDto;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.VspDetailsDto;
import org.openecomp.sdcrests.vendorsoftwareproducts.types.VspRequestDto;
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
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping(path = "/v1.0/vendor-software-products", produces = MediaType.APPLICATION_JSON)
@Path("/v1.0/vendor-software-products")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tags({@Tag(name = "SDCE-1 APIs"), @Tag(name = "Vendor Software Products")})
@Validated
public interface VendorSoftwareProducts extends VspEntities {

    @PostMapping(consumes = MediaType.APPLICATION_JSON)
    @POST
    @Path("/")
    @Operation(description = "Create a new vendor software product", responses = {@ApiResponse(content = @Content(schema = @Schema(implementation = ItemCreationDto.class)))
            , @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token"),
            @ApiResponse(responseCode = "403", description = "Tenant not permitted")})
    Response createVsp(
        @RequestBody(required = false) @Valid VspRequestDto vspRequestDto,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user,
        @Context HttpServletRequest req);

    @GetMapping
    @GET
    @Path("/")
    @Operation(description = "Get list of vendor software products and their description", responses = @ApiResponse(content = @Content(array = @ArraySchema(schema = @Schema(implementation = VspDetailsDto.class)))))
    Response listVsps(
        @Parameter(description = "Filter to return only Vendor Software Products with at"
            + " least one version at this status. Currently supported values: 'Certified' , 'Draft'") @QueryParam("versionFilter")
        @RequestParam(name = "versionFilter", required = false) String versionStatus,
        @Parameter(description = "Filter to only return Vendor Software Products at this status."
            + "Currently supported values: 'ACTIVE' , 'ARCHIVED'."
            + "Default value = 'ACTIVE'.") @QueryParam("Status") @RequestParam(name = "Status", required = false) String itemStatus,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user,
        @Context HttpServletRequest req);

    @GetMapping("/{vspId}")
    @GET
    @Path("/{vspId}")
    @Parameter(description = "Get details of the latest certified vendor software product")
    Response getLatestVsp(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping("/{vspId}/versions/{versionId}")
    @GET
    @Path("/{vspId}/versions/{versionId}")
    @Parameter(description = "Get details of a vendor software product")
    Response getVsp(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @PutMapping(path = "/{vspId}/versions/{versionId}", consumes = MediaType.APPLICATION_JSON)
    @PUT
    @Path("/{vspId}/versions/{versionId}")
    @Parameter(description = "Update an existing vendor software product")
    Response updateVsp(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @PathParam("versionId") @PathVariable("versionId") String versionId,
        @RequestBody(required = false) @Valid VspDescriptionDto vspDescriptionDto,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @DeleteMapping("/{vspId}")
    @DELETE
    @Path("/{vspId}")
    @Parameter(description = "Deletes vendor software product by given id")
    Response deleteVsp(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping("/packages")
    @GET
    @Path("/packages")
    @Operation(description = "Get list of translated CSAR files details", responses = @ApiResponse(content = @Content(array = @ArraySchema(schema = @Schema(implementation = PackageInfoDto.class)))))
    Response listPackages(
        @Parameter(description = "Vendor Software Product status filter. "
            + "Currently supported values: 'ACTIVE', 'ARCHIVED'") @QueryParam("Status") @RequestParam(name = "Status", required = false)
        String status,
        @Parameter(description = "Category") @QueryParam("category") @RequestParam(name = "category", required = false) String category,
        @Parameter(description = "Sub-category") @QueryParam("subCategory") @RequestParam(name = "subCategory", required = false)
        String subCategory,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping(path = "/{vspId}/versions/{versionId}/orchestration-template", produces = MediaType.APPLICATION_OCTET_STREAM)
    @GET
    @Path("/{vspId}/versions/{versionId}/orchestration-template")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    @Operation(description = "Get Orchestration Template (HEAT) file", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = File.class))))
    Response getOrchestrationTemplate(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @PathParam("versionId") @PathVariable("versionId") String versionId,
        @HeaderParam(USER_ID_HEADER_PARAM) @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping("/validation-vsp")
    @GET
    @Path("/validation-vsp")
    Response getValidationVsp(
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user) throws Exception;

    @PutMapping(path = "/{vspId}/versions/{versionId}/actions", consumes = MediaType.APPLICATION_JSON)
    @PUT
    @Path("/{vspId}/versions/{versionId}/actions")
    @Operation(description = "Actions on a vendor software product", summary = "Performs one of the following actions on a vendor software product: |"
        + "Checkout: Locks it for edits by other users. Only the locking user sees the edited " + "version.|"
        + "Undo_Checkout: Unlocks it and deletes the edits that were done.|" + "Checkin: Unlocks it and activates the edited version to all users.| "
        + "Submit: Finalize its active version.|" + "Create_Package: Creates a CSAR zip file.|")
    Response actOnVendorSoftwareProduct(
        @RequestBody(required = false) VersionSoftwareProductActionRequestDto request,
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user) throws IOException;

    @GetMapping(path = "/packages/{vspId}", produces = MediaType.APPLICATION_OCTET_STREAM)
    @GET
    @Path("/packages/{vspId}")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    @Operation(description = "Get translated CSAR file", summary = "Exports translated file to a zip file", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = File.class))))
    Response getTranslatedFile(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @QueryParam("versionId") @RequestParam(name = "versionId", required = false) String versionId,
        @HeaderParam(USER_ID_HEADER_PARAM) @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping("/{vspId}/versions/{versionId}/questionnaire")
    @GET
    @Path("/{vspId}/versions/{versionId}/questionnaire")
    @Operation(description = "Get vendor software product questionnaire", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = QuestionnaireResponseDto.class))))
    Response getQuestionnaire(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @PutMapping(path = "/{vspId}/versions/{versionId}/questionnaire", consumes = MediaType.APPLICATION_JSON)
    @PUT
    @Path("/{vspId}/versions/{versionId}/questionnaire")
    @Operation(description = "Update vendor software product questionnaire")
    Response updateQuestionnaire(
        @RequestBody(required = false) @NotNull @IsValidJson String questionnaireData,
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @PutMapping("/{vspId}/versions/{versionId}/heal")
    @PUT
    @Path("/{vspId}/versions/{versionId}/heal")
    @Operation(description = "Checkout and heal vendor software product questionnaire", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = QuestionnaireResponseDto.class))))
    Response heal(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping(path = "/{vspId}/versions/{versionId}/vspInformationArtifact", produces = MediaType.TEXT_PLAIN)
    @GET
    @Path("/{vspId}/versions/{versionId}/vspInformationArtifact")
    @Produces(MediaType.TEXT_PLAIN)
    @Operation(description = "Get vendor software product information artifact for specified version", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = File.class))))
    Response getVspInformationArtifact(
        @PathParam("vspId") @PathVariable("vspId") String vspId,
        @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping("/{vspId}/versions/{versionId}/compute-flavors")
    @GET
    @Path("/{vspId}/versions/{versionId}/compute-flavors")
    @Operation(description = "Get list of vendor software product compute-flavors", responses = @ApiResponse(content = @Content(array = @ArraySchema(schema = @Schema(implementation = VspComputeDto.class)))))
    Response listComputes(
        @Parameter(description = "Vendor software product Id") @PathParam("vspId") @PathVariable("vspId") String vspId,
        @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);
}
