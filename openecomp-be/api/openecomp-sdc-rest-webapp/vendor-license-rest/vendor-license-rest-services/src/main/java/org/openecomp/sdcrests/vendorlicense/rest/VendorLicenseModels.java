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
package org.openecomp.sdcrests.vendorlicense.rest;

import static org.openecomp.sdcrests.common.RestConstants.USER_MISSING_ERROR_MSG;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.tags.Tags;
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
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.openecomp.sdcrests.common.RestConstants;
import org.openecomp.sdcrests.item.types.ItemCreationDto;
import org.openecomp.sdcrests.item.types.ItemDto;
import org.openecomp.sdcrests.vendorlicense.types.VendorLicenseModelActionRequestDto;
import org.openecomp.sdcrests.vendorlicense.types.VendorLicenseModelEntityDto;
import org.openecomp.sdcrests.vendorlicense.types.VendorLicenseModelRequestDto;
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
import jakarta.ws.rs.core.Context;
import jakarta.servlet.http.HttpServletRequest;

@RequestMapping(path = "/v1.0/vendor-license-models", produces = MediaType.APPLICATION_JSON)
@Path("/v1.0/vendor-license-models")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tags({@Tag(name = "SDCE-1 APIs"), @Tag(name = "Vendor License Models")})
@Validated
public interface VendorLicenseModels {

    @GetMapping
    @GET
    @Path("/")
    @Operation(description = "List vendor license models", responses = @ApiResponse(content = @Content(array = @ArraySchema(schema = @Schema(implementation = ItemDto.class)))))
    Response listLicenseModels(
        @Parameter(description = "Filter to return only Vendor License Models with at"
            + " least one version at this status. Currently supported values: 'Certified' , 'Draft'") @QueryParam("versionFilter")
        @RequestParam(name = "versionFilter", required = false) String versionStatus,
        @Parameter(description = "Filter to only return Vendor License Models at this status."
            + "Currently supported values: 'ACTIVE' , 'ARCHIVED'."
            + "Default value = 'ACTIVE'.") @QueryParam("Status") @RequestParam(name = "Status", required = false) String itemStatus,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(RestConstants.USER_ID_HEADER_PARAM)
        @RequestHeader(name = RestConstants.USER_ID_HEADER_PARAM, required = false) String user,
        @Context HttpServletRequest req);

    @PostMapping(consumes = MediaType.APPLICATION_JSON)
    @POST
    @Path("/")
    @Operation(description = "Create vendor license model",
        responses = {@ApiResponse(responseCode = "200", description = "Vendor license model created",
            content = @Content(schema = @Schema(implementation = ItemCreationDto.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token"),
            @ApiResponse(responseCode = "403", description = "Tenant not permitted")})
    Response createLicenseModel(
        @RequestBody(required = false) @Valid VendorLicenseModelRequestDto request,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(RestConstants.USER_ID_HEADER_PARAM)
        @RequestHeader(name = RestConstants.USER_ID_HEADER_PARAM, required = false) String user,
        @Context HttpServletRequest req);

    @DeleteMapping("/{vlmId}")
    @DELETE
    @Path("/{vlmId}")
    @Operation(description = "Delete vendor license model")
    Response deleteLicenseModel(
        @Parameter(description = "Vendor license model Id") @PathParam("vlmId") @PathVariable("vlmId") String vlmId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(RestConstants.USER_ID_HEADER_PARAM)
        @RequestHeader(name = RestConstants.USER_ID_HEADER_PARAM, required = false) String user);

    @PutMapping(path = "/{vlmId}/versions/{versionId}", consumes = MediaType.APPLICATION_JSON)
    @PUT
    @Path("/{vlmId}/versions/{versionId}")
    @Operation(description = "Update vendor license model")
    Response updateLicenseModel(
        @RequestBody(required = false) @Valid VendorLicenseModelRequestDto request,
        @Parameter(description = "Vendor license model Id") @PathParam("vlmId") @PathVariable("vlmId") String vlmId,
        @Parameter(description = "Vendor license model version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(RestConstants.USER_ID_HEADER_PARAM)
        @RequestHeader(name = RestConstants.USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping("/{vlmId}/versions/{versionId}")
    @GET
    @Path("/{vlmId}/versions/{versionId}")
    @Operation(description = "Get vendor license model", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = VendorLicenseModelEntityDto.class))))
    Response getLicenseModel(
        @Parameter(description = "Vendor license model Id") @PathParam("vlmId") @PathVariable("vlmId") String vlmId,
        @Parameter(description = "Vendor license model version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(RestConstants.USER_ID_HEADER_PARAM)
        @RequestHeader(name = RestConstants.USER_ID_HEADER_PARAM, required = false) String user);

    @PutMapping(path = "/{vlmId}/versions/{versionId}/actions", consumes = MediaType.APPLICATION_JSON)
    @PUT
    @Path("/{vlmId}/versions/{versionId}/actions")
    @Operation(description = "Update vendor license model")
    Response actOnLicenseModel(
        @RequestBody(required = false) @Valid VendorLicenseModelActionRequestDto request,
        @Parameter(description = "Vendor license model Id") @PathParam("vlmId") @PathVariable("vlmId") String vlmId,
        @Parameter(description = "Vendor license model version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(RestConstants.USER_ID_HEADER_PARAM)
        @RequestHeader(name = RestConstants.USER_ID_HEADER_PARAM, required = false) String user);
}
