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
package org.openecomp.sdcrests.action.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.tags.Tags;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.FormParam;
import javax.ws.rs.GET;
import javax.ws.rs.HeaderParam;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import org.openecomp.sdcrests.action.types.ActionResponseDto;
import org.openecomp.sdcrests.action.types.ListResponseWrapper;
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
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

/**
 * Defines various CRUD API that can be performed on Action.
 */
@RequestMapping(path = "/workflow/v1.0/actions", produces = MediaType.APPLICATION_JSON)
@Path("/workflow/v1.0/actions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tags({@Tag(name = "SDCE-1 APIs"), @Tag(name = "Actions")})
@Validated
public interface Actions {

    /**
     * List All Major, Last Minor and Candidate version if any for Given Action Invariant UuId
     *
     * @return List of All Major, Last Minor and Candidate version if any Of Action with given actionInvariantUuId. If actionUuId is provided then
     * only action with given actionInvariantUuId and actionUuId
     */
    @GetMapping("/{actionInvariantUuId}")
    @GET
    @Path("/{actionInvariantUuId}")
    @Operation(description = "List Actions For Given Action Invariant UuId", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = ListResponseWrapper.class))))
    Response getActionsByActionInvariantUuId(
        @PathParam("actionInvariantUuId") @PathVariable("actionInvariantUuId") String actionInvariantUuId,
        @QueryParam("version") @RequestParam(name = "version", required = false) String actionUuId,
        @Context HttpServletRequest servletRequest);

    /**
     * Get list of actions based on a filter criteria. If no filter is sent all actions will be returned
     *
     * @return List Of Last Major and Last Minor of All Actions based on filter criteria
     */
    @GetMapping
    @GET
    @Operation(description = "List Filtered Actions ", summary = "Get list of actions based on a filter criteria | If no filter is sent all actions "
        + "will be returned", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = ListResponseWrapper.class))))
    Response getFilteredActions(
        @QueryParam("vendor") @RequestParam(name = "vendor", required = false) String vendor,
        @QueryParam("category") @RequestParam(name = "category", required = false) String category,
        @QueryParam("name") @RequestParam(name = "name", required = false) String name,
        @QueryParam("modelId") @RequestParam(name = "modelId", required = false) String modelId,
        @QueryParam("componentId") @RequestParam(name = "componentId", required = false) String componentId,
        @Context HttpServletRequest servletRequest);

    /**
     * List OPENECOMP Components supported by Action Library.
     *
     * @return List of OPENECOMP Components supported by Action Library
     */
    @GetMapping("/components")
    @GET
    @Path("/components")
    @Operation(description = "List OPENECOMP Components supported by Action Library", responses = @ApiResponse(content = @Content(schema = @Schema(implementation = ListResponseWrapper.class))))
    Response getOpenEcompComponents(@Context HttpServletRequest servletRequest);

    /**
     * Create a new Action based on request JSON.
     *
     * @return Metadata object {@link ActionResponseDto ActionResponseDto} object for created Action
     */
    @PostMapping(consumes = MediaType.APPLICATION_JSON)
    @POST
    @Operation(description = "Create a new Action")
    Response createAction(
        @RequestBody(required = false) String requestJson,
        @Context HttpServletRequest servletRequest);

    /**
     * Update an existing action with parameters provided in requestJson.
     *
     * @return Metadata object {@link ActionResponseDto ActionResponseDto} object for created Action
     */
    @PutMapping(path = "/{actionInvariantUuId}", consumes = MediaType.APPLICATION_JSON)
    @PUT
    @Path("/{actionInvariantUuId}")
    @Operation(description = "Update an existing action")
    Response updateAction(
        @PathParam("actionInvariantUuId") @PathVariable("actionInvariantUuId") String actionInvariantUuId,
        @RequestBody(required = false) String requestJson,
        @Context HttpServletRequest servletRequest);

    /**
     * Delete an action.
     *
     * @param actionInvariantUuId Invariant UuId of the action to be deleted
     * @param servletRequest      Servlet request object
     * @return Empty response object
     */
    @DeleteMapping("/{actionInvariantUuId}")
    @DELETE
    @Path("/{actionInvariantUuId}")
    @Operation(description = "Delete Action")
    Response deleteAction(
        @PathParam("actionInvariantUuId") @PathVariable("actionInvariantUuId") String actionInvariantUuId,
        @Context HttpServletRequest servletRequest);

    /**
     * Performs Checkout/Undo_Checkout/Checkin/Submit Operation on Action.
     *
     * @return Metadata object {@link ActionResponseDto ActionResponseDto} object for created Action
     */
    @PostMapping(path = "/{actionInvariantUuId}", consumes = MediaType.APPLICATION_JSON)
    @POST
    @Path("/{actionInvariantUuId}")
    @Operation(description = "Actions on a action", summary = "Performs one of the following actions on a action: |"
        + "Checkout: Locks it for edits by other users. Only the locking user sees the edited " + "version.|"
        + "Undo_Checkout: Unlocks it and deletes the edits that were done.|" + "Checkin: Unlocks it and activates the edited version to all users.| "
        + "Submit: Finalize its active version.|")
    Response actOnAction(
        @PathParam("actionInvariantUuId") @PathVariable("actionInvariantUuId") String actionInvariantUuId,
        @RequestBody(required = false) String requestJson,
        @Context HttpServletRequest servletRequest);

    /**
     * Upload an artifact to an action.
     *
     * @param actionInvariantUuId Invariant UuId of the action to which the artifact is uploaded
     * @param artifactName        Name of the artifact
     * @param artifactLabel       Label of the artifact
     * @param artifactCategory    Category of the artifact
     * @param artifactDescription Description  of the artifact
     * @param artifactProtection  Artifact protection mode
     * @param checksum            Checksum of the artifact
     * @param artifactToUpload    Artifact content object
     * @param servletRequest      Servlet request object
     * @return Generated UuId of the uploaded artifact
     */
    @PostMapping(path = "/{actionInvariantUuId}/artifacts", consumes = MediaType.MULTIPART_FORM_DATA)
    @POST
    @Path("/{actionInvariantUuId}/artifacts")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    Response uploadArtifact(
        @PathParam("actionInvariantUuId") @PathVariable("actionInvariantUuId") String actionInvariantUuId,
        @FormParam("artifactName") @RequestPart(name = "artifactName", required = false) String artifactName,
        @FormParam("artifactLabel") @RequestPart(name = "artifactLabel", required = false) String artifactLabel,
        @FormParam("artifactCategory") @RequestPart(name = "artifactCategory", required = false) String artifactCategory,
        @FormParam("artifactDescription") @RequestPart(name = "artifactDescription", required = false) String artifactDescription,
        @FormParam("artifactProtection") @RequestPart(name = "artifactProtection", required = false) String artifactProtection,
        @HeaderParam("Content-MD5") @RequestHeader(name = "Content-MD5", required = false) String checksum,
        @Parameter(schema = @Schema(type = "string", format = "binary")) @FormParam("uploadArtifact")
        @RequestPart(name = "uploadArtifact", required = false) MultipartFile artifactToUpload,
        @Context HttpServletRequest servletRequest);

    @GetMapping(path = "/{actionUuId}/artifacts/{artifactUuId}", produces = MediaType.APPLICATION_OCTET_STREAM)
    @GET
    @Path("/{actionUuId}/artifacts/{artifactUuId}")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    @Operation(description = "Downloads artifact for action")
    Response downloadArtifact(
        @PathParam("actionUuId") @PathVariable("actionUuId") String actionUuId,
        @PathParam("artifactUuId") @PathVariable("artifactUuId") String artifactUuId,
        @Context HttpServletRequest servletRequest);

    @DeleteMapping("/{actionInvariantUuId}/artifacts/{artifactUuId}")
    @DELETE
    @Path("/{actionInvariantUuId}/artifacts/{artifactUuId}")
    @Operation(description = "Delete Artifact")
    Response deleteArtifact(
        @PathParam("actionInvariantUuId") @PathVariable("actionInvariantUuId") String actionInvariantUuId,
        @PathParam("artifactUuId") @PathVariable("artifactUuId") String artifactUuId,
        @Context HttpServletRequest servletRequest);

    @PutMapping(path = "/{actionInvariantUuId}/artifacts/{artifactUuId}", consumes = MediaType.MULTIPART_FORM_DATA)
    @PUT
    @Path("/{actionInvariantUuId}/artifacts/{artifactUuId}")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    Response updateArtifact(
        @PathParam("actionInvariantUuId") @PathVariable("actionInvariantUuId") String actionInvariantUuId,
        @PathParam("artifactUuId") @PathVariable("artifactUuId") String artifactUuId,
        @FormParam("artifactName") @RequestPart(name = "artifactName", required = false) String artifactName,
        @FormParam("artifactLabel") @RequestPart(name = "artifactLabel", required = false) String artifactLabel,
        @FormParam("artifactCategory") @RequestPart(name = "artifactCategory", required = false) String artifactCategory,
        @FormParam("artifactDescription") @RequestPart(name = "artifactDescription", required = false) String artifactDescription,
        @FormParam("artifactProtection") @RequestPart(name = "artifactProtection", required = false) String artifactProtection,
        @HeaderParam("Content-MD5") @RequestHeader(name = "Content-MD5", required = false) String checksum,
        @Parameter(schema = @Schema(type = "string", format = "binary")) @FormParam("updateArtifact")
        @RequestPart(name = "updateArtifact", required = false) MultipartFile artifactToUpdate,
        @Context HttpServletRequest servletRequest);
}
