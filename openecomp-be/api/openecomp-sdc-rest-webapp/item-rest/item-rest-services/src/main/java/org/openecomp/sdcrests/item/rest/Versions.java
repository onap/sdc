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
package org.openecomp.sdcrests.item.rest;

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
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.openecomp.sdcrests.item.types.ActivityLogDto;
import org.openecomp.sdcrests.item.types.VersionActionRequestDto;
import org.openecomp.sdcrests.item.types.VersionDto;
import org.openecomp.sdcrests.item.types.VersionRequestDto;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping(path = "/v1.0/items/{itemId}/versions", produces = MediaType.APPLICATION_JSON)
@Path("/v1.0/items/{itemId}/versions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tags({@Tag(name = "SDCE-1 APIs"), @Tag(name = "Item Versions")})
@Validated
public interface Versions {

    @GetMapping
    @GET
    @Path("/")
    @Operation(description = "Lists item versions", responses = @ApiResponse(content = @Content(array = @ArraySchema(schema = @Schema(implementation = VersionDto.class)))))
    Response list(
        @PathParam("itemId") @PathVariable("itemId") String itemId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @PostMapping(path = "/{versionId}", consumes = MediaType.APPLICATION_JSON)
    @POST
    @Path("/{versionId}")
    @Operation(description = "Creates a new item version")
    Response create(
        @RequestBody(required = false) VersionRequestDto request,
        @PathParam("itemId") @PathVariable("itemId") String itemId,
        @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping("/{versionId}")
    @GET
    @Path("/{versionId}")
    @Operation(description = "Gets item version", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = VersionDto.class))))
    Response get(
        @PathParam("itemId") @PathVariable("itemId") String itemId,
        @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping("/{versionId}/activity-logs")
    @GET
    @Path("/{versionId}/activity-logs")
    @Operation(description = "Gets item version activity log", responses = @ApiResponse(content = @Content(array = @ArraySchema(schema = @Schema(implementation = ActivityLogDto.class)))))
    Response getActivityLog(
        @Parameter(description = "Item Id") @PathParam("itemId") @PathVariable("itemId") String itemId,
        @Parameter(description = "Version Id") @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @GetMapping("/{versionId}/revisions")
    @GET
    @Path("/{versionId}/revisions")
    @Operation(description = "Gets item version revisions", responses = @ApiResponse(content = @Content(array = @ArraySchema(schema = @Schema(implementation = ActivityLogDto.class)))))
    Response listRevisions(
        @PathParam("itemId") @PathVariable("itemId") String itemId,
        @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);

    @PutMapping(path = "/{versionId}/actions", consumes = MediaType.APPLICATION_JSON)
    @PUT
    @Path("/{versionId}/actions")
    @Operation(description = "Acts on item version")
    Response actOn(
        @RequestBody(required = false) VersionActionRequestDto request,
        @PathParam("itemId") @PathVariable("itemId") String itemId,
        @PathParam("versionId") @PathVariable("versionId") String versionId,
        @NotNull(message = USER_MISSING_ERROR_MSG) @HeaderParam(USER_ID_HEADER_PARAM)
        @RequestHeader(name = USER_ID_HEADER_PARAM, required = false) String user);
}
