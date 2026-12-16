/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2017 AT&T Intellectual Property. All rights reserved.
 * Modifications Copyright (C) 2026 Deutsche Telekom AG. All rights reserved.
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
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.tags.Tags;
import java.io.InputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.validation.annotation.Validated;

@Path("/workflow/v1.0/actions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tags({@Tag(name = "SDCE-1 APIs"), @Tag(name = "Actions")})
@Validated
public interface ActionsForSwaggerFileUpload {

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
    @POST
    @Path("/{actionInvariantUuId}/artifacts")
    @Operation(description = "Upload new Artifact")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    Response uploadArtifact(
        @PathParam("actionInvariantUuId") String actionInvariantUuId,
        @FormParam("artifactName") String artifactName,
        @FormParam("artifactLabel") String artifactLabel,
        @FormParam("artifactCategory") String artifactCategory,
        @FormParam("artifactDescription") String artifactDescription,
        @FormParam("artifactProtection") String artifactProtection,
        @HeaderParam("Content-MD5") String checksum,
        @Parameter(schema = @Schema(type = "string", format = "binary")) @FormParam("uploadArtifact") InputStream artifactToUpload,
        @Context HttpServletRequest servletRequest);

    @PUT
    @Path("/{actionInvariantUuId}/artifacts/{artifactUuId}")
    @Operation(description = "Update an existing artifact")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    Response updateArtifact(
        @PathParam("actionInvariantUuId") String actionInvariantUuId,
        @PathParam("artifactUuId") String artifactUuId,
        @FormParam("artifactName") String artifactName,
        @FormParam("artifactLabel") String artifactLabel,
        @FormParam("artifactCategory") String artifactCategory,
        @FormParam("artifactDescription") String artifactDescription,
        @FormParam("artifactProtection") String artifactProtection,
        @HeaderParam("Content-MD5") String checksum,
        @Parameter(schema = @Schema(type = "string", format = "binary")) @FormParam("updateArtifact") InputStream artifactToUpdate,
        @Context HttpServletRequest servletRequest);
}
