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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.openecomp.sdc.be.servlets.ConstraintViolationResponseAssert.assertSingleViolation;

import java.io.IOException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.glassfish.hk2.utilities.binding.AbstractBinder;
import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.media.multipart.FormDataMultiPart;
import org.glassfish.jersey.media.multipart.MultiPartFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.test.JerseyTest;
import org.glassfish.jersey.test.TestProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openecomp.sdc.be.components.impl.ComponentInstanceBusinessLogic;
import org.openecomp.sdc.be.components.impl.ElementBusinessLogic;
import org.openecomp.sdc.be.components.impl.ResourceBusinessLogic;
import org.openecomp.sdc.be.components.impl.ResourceImportManager;
import org.openecomp.sdc.be.components.impl.ServiceBusinessLogic;
import org.openecomp.sdc.be.config.SpringConfig;
import org.openecomp.sdc.be.impl.ComponentsUtils;
import org.openecomp.sdc.be.impl.ServletUtils;
import org.openecomp.sdc.be.servlets.exception.ConstraintViolationExceptionMapper;
import org.openecomp.sdc.be.user.UserBusinessLogic;
import org.openecomp.sdc.common.api.Constants;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class ServiceServletImportToscaModelTest extends JerseyTest {

    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final ServletUtils servletUtils = mock(ServletUtils.class);
    private final ServiceBusinessLogic serviceBusinessLogic = mock(ServiceBusinessLogic.class);

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
    }

    @Override
    @AfterEach
    public void tearDown() throws Exception {
        super.tearDown();
    }

    @Override
    protected ResourceConfig configure() {
        forceSet(TestProperties.CONTAINER_PORT, "0");
        final ServiceServlet servlet = new ServiceServlet(mock(ComponentInstanceBusinessLogic.class), mock(ComponentsUtils.class),
            servletUtils, mock(ResourceImportManager.class), serviceBusinessLogic, mock(ResourceBusinessLogic.class),
            mock(ElementBusinessLogic.class), mock(UserBusinessLogic.class));
        return new ResourceConfig()
            .register(servlet)
            .register(new AbstractBinder() {
                @Override
                protected void configure() {
                    bind(request).to(HttpServletRequest.class);
                }
            })
            .register(ConstraintViolationExceptionMapper.class)
            .register(MultiPartFeature.class)
            .property("contextConfig", new AnnotationConfigApplicationContext(SpringConfig.class));
    }

    @Override
    protected void configureClient(final ClientConfig config) {
        config.register(MultiPartFeature.class);
    }

    @Test
    void importToscaModelWithoutUploadIsRejectedBeforeTheServletRuns() throws IOException {
        final FormDataMultiPart formDataMultiPart = new FormDataMultiPart().field("unrelated", "value");
        final Response response = target("/v1/catalog/services/serviceId/toscaModel").request(MediaType.APPLICATION_JSON)
            .header(Constants.USER_ID_HEADER, "cs0008")
            .put(Entity.entity(formDataMultiPart, MediaType.MULTIPART_FORM_DATA));
        assertSingleViolation(response, "importToscaModel.fileToUpload", "must not be null",
            "{javax.validation.constraints.NotNull.message}");
        verifyNoInteractions(request, servletUtils, serviceBusinessLogic);
    }
}
