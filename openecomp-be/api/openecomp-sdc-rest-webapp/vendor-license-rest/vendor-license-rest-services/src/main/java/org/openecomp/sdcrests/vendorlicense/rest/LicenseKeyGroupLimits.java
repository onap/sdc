/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2019 AT&T Intellectual Property. All rights reserved.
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
package org.openecomp.sdcrests.vendorlicense.rest;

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
import org.openecomp.sdcrests.vendorlicense.types.LimitEntityDto;
import org.openecomp.sdcrests.vendorlicense.types.LimitRequestDto;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping(path = "/v1.0/vendor-license-models/{vlmId}/versions/{versionId}/license-key-groups/{licenseKeyGroupId}/limits", produces = MediaType.APPLICATION_JSON)
@Path("/v1.0/vendor-license-models/{vlmId}/versions/{versionId}/license-key-groups/{licenseKeyGroupId}/limits")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tags({@Tag(name = "SDCE-1 APIs"), @Tag(name = "Vendor License Model - License Key Group Limits")})
@Validated
public interface LicenseKeyGroupLimits {

    @PostMapping(consumes = MediaType.APPLICATION_JSON)
    @POST
    @Path("/")
    @Operation(description = "Create vendor license key group limit")
    Response createLimit(
        @RequestBody(required = false) @Valid LimitRequestDto request,
        @Parameter(description = "Vendor license model Id") @PathParam("vlmId") @PathVariable("vlmId") String vlmId,
        @Parameter(description = "Vendor license model version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @Parameter(description = "Vendor license model License Key Group Id") @PathParam("licenseKeyGroupId") @PathVariable("licenseKeyGroupId")
        String licenseKeyGroupId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping
    @GET
    @Path("/")
    @Operation(description = "List vendor license key group limits", responses = @ApiResponse(content = @Content(array = @ArraySchema(schema = @Schema(implementation = LimitEntityDto.class)))))
    Response listLimits(
        @Parameter(description = "Vendor license model Id") @PathParam("vlmId") @PathVariable("vlmId") String vlmId,
        @Parameter(description = "Vendor license model version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @Parameter(description = "Vendor license model License Key Group Id") @PathParam("licenseKeyGroupId") @PathVariable("licenseKeyGroupId")
        String licenseKeyGroupId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @PutMapping(path = "/{limitId}", consumes = MediaType.APPLICATION_JSON)
    @PUT
    @Path("/{limitId}")
    @Operation(description = "Update vendor license key group limit")
    Response updateLimit(
        @RequestBody(required = false) @Valid LimitRequestDto request,
        @Parameter(description = "Vendor license model Id") @PathParam("vlmId") @PathVariable("vlmId") String vlmId,
        @Parameter(description = "Vendor license model version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @Parameter(description = "Vendor license model License Key Group Id") @PathParam("licenseKeyGroupId") @PathVariable("licenseKeyGroupId")
        String licenseKeyGroupId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @PathParam("limitId") @PathVariable("limitId") String limitId,
        @HeaderParam(USER_ID_HEADER_PARAM) @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping("/{limitId}")
    @GET
    @Path("/{limitId}")
    @Operation(description = "Get vendor entitlement pool limit", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = LimitEntityDto.class))))
    Response getLimit(
        @Parameter(description = "Vendor license model Id") @PathParam("vlmId") @PathVariable("vlmId") String vlmId,
        @Parameter(description = "Vendor license model version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @Parameter(description = "Vendor license model License Key Group") @PathParam("licenseKeyGroupId") @PathVariable("licenseKeyGroupId")
        String entitlementPoolId,
        @Parameter(description = "Vendor license model License Key Group Limit Id") @PathParam("limitId") @PathVariable("limitId") String limitId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @DeleteMapping("/{limitId}")
    @DELETE
    @Path("/{limitId}")
    @Operation(description = "Delete vendor license key group limit")
    Response deleteLimit(
        @Parameter(description = "Vendor license model Id") @PathParam("vlmId") @PathVariable("vlmId") String vlmId,
        @Parameter(description = "Vendor license model version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @Parameter(description = "Vendor license model license key group Id") @PathParam("licenseKeyGroupId") @PathVariable("licenseKeyGroupId")
        String licenseKeyGroupId,
        @PathParam("limitId") @PathVariable("limitId") String limitId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);
}
