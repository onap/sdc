/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2026 Deutsche Telekom AG. All rights reserved.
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
package org.openecomp.sdc.be.servlets;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import jakarta.ws.rs.core.Response;
import org.openecomp.sdc.be.servlets.exception.ConstraintViolationExceptionMapper;

/**
 * Asserts the 400 that {@link ConstraintViolationExceptionMapper} builds when Jersey's bean validation rejects a resource method
 * parameter.
 */
final class ConstraintViolationResponseAssert {

    private ConstraintViolationResponseAssert() {
    }

    static void assertSingleViolation(final Response response, final String propertyPath, final String message, final String messageTemplate)
        throws IOException {
        assertThat(response.getStatus()).isEqualTo(Response.Status.BAD_REQUEST.getStatusCode());
        final JsonNode body = new ObjectMapper().readTree(response.readEntity(String.class));
        assertThat(body.get("code").asInt()).isEqualTo(500);
        assertThat(body.get("message").asText())
            .startsWith("[ConstraintViolationImpl{")
            .endsWith("}]")
            .contains("interpolatedMessage='" + message + "'", "propertyPath=" + propertyPath + ",")
            .contains("messageTemplate='" + messageTemplate + "'")
            .containsOnlyOnce("ConstraintViolationImpl{");
    }
}
