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

package org.openecomp.sdc.be.filters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.client.Invocation;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import org.glassfish.jersey.internal.inject.AbstractBinder;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.test.JerseyTest;
import org.glassfish.jersey.test.inmemory.InMemoryTestContainerFactory;
import org.glassfish.jersey.test.spi.TestContainerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.onap.logging.filter.base.AbstractAuditLogFilter;
import org.onap.logging.ref.slf4j.ONAPLogConstants.Headers;
import org.onap.logging.ref.slf4j.ONAPLogConstants.MDCs;
import org.onap.logging.ref.slf4j.ONAPLogConstants.Markers;
import org.onap.logging.ref.slf4j.ONAPLogConstants.ResponseStatus;
import org.openecomp.sdc.be.DummyConfigurationManager;
import org.openecomp.sdc.be.impl.WebAppContextWrapper;
import org.openecomp.sdc.common.api.Constants;
import org.openecomp.sdc.common.util.ThreadLocalsHolder;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.slf4j.Marker;
import org.springframework.context.support.StaticApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.context.WebApplicationContext;

class BeServletFilterAuditTest extends JerseyTest {

    private static final String REQUEST_ID = "cloud-request-123";
    private static final String PARTNER_NAME = "design-client";
    private static final String LEGACY_CLIENT_ID = "legacy-client";
    private static final String CALLER_INVOCATION_ID = "caller-invocation-id";

    private final Logger auditLogger = (Logger) LoggerFactory.getLogger(AbstractAuditLogFilter.class);
    private final ListAppender<ILoggingEvent> auditEvents = new ListAppender<>() {
        @Override
        protected void append(ILoggingEvent event) {
            event.prepareForDeferredProcessing();
            super.append(event);
        }
    };
    private Level previousLevel;
    private StaticApplicationContext jerseyContext;

    @Override
    protected ResourceConfig configure() {
        MockServletContext servletContext = new MockServletContext();
        WebAppContextWrapper contextWrapper = mock(WebAppContextWrapper.class);
        WebApplicationContext applicationContext = mock(WebApplicationContext.class);
        when(contextWrapper.getWebAppContext(servletContext)).thenReturn(applicationContext);
        servletContext.setAttribute(Constants.WEB_APPLICATION_CONTEXT_WRAPPER_ATTR, contextWrapper);
        MockHttpServletRequest servletRequest = new MockHttpServletRequest(servletContext);
        jerseyContext = new StaticApplicationContext();
        jerseyContext.refresh();
        return new ResourceConfig(AuditResource.class, BeServletFilter.class)
            .property("contextConfig", jerseyContext)
            .register(new AbstractBinder() {
                @Override
                protected void configure() {
                    bind(servletRequest).to(HttpServletRequest.class);
                }
            });
    }

    @Override
    protected TestContainerFactory getTestContainerFactory() {
        return new InMemoryTestContainerFactory();
    }

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        MDC.clear();
        ThreadLocalsHolder.cleanup();
        previousLevel = auditLogger.getLevel();
        new DummyConfigurationManager();
        super.setUp();
        auditLogger.setLevel(Level.INFO);
        auditEvents.start();
        auditLogger.addAppender(auditEvents);
    }

    @Override
    @AfterEach
    public void tearDown() throws Exception {
        auditLogger.detachAppender(auditEvents);
        auditEvents.stop();
        auditLogger.setLevel(previousLevel);
        try {
            super.tearDown();
        } finally {
            MDC.clear();
            ThreadLocalsHolder.cleanup();
            jerseyContext.close();
        }
    }

    @Test
    void matchedRouteLogsRequestAndResponseWithAuditContext() {
        try (Response response = request("matched")
            .header(Headers.PARTNER_NAME, PARTNER_NAME)
            .header("X-ClientID", LEGACY_CLIENT_ID)
            .get()) {
            assertEquals(200, response.getStatus());
            assertEquals(REQUEST_ID, response.getHeaderString(Constants.X_ECOMP_REQUEST_ID_HEADER));
        }

        assertEquals(2, auditEvents.list.size());
        ILoggingEvent entry = auditEvents.list.get(0);
        assertAuditEvent(entry, Markers.ENTRY, ResponseStatus.INPROGRESS);
        assertEquals(CALLER_INVOCATION_ID, entry.getMDCPropertyMap().get(MDCs.INVOCATION_ID));
        ILoggingEvent exit = auditEvents.list.get(1);
        assertAuditEvent(exit, Markers.EXIT, ResponseStatus.COMPLETE);
        assertEquals("200", exit.getMDCPropertyMap().get(MDCs.RESPONSE_CODE));
        assertNull(exit.getMDCPropertyMap().get(MDCs.INVOCATION_ID));
    }

    @Test
    void matchedRouteUsesClientIdWhenNoHigherPriorityPartnerHeaderIsPresent() {
        try (Response response = request("matched")
            .header(HttpHeaders.USER_AGENT, "")
            .header("X-ClientID", LEGACY_CLIENT_ID)
            .get()) {
            assertEquals(200, response.getStatus());
        }

        assertEquals(2, auditEvents.list.size());
        for (ILoggingEvent event : auditEvents.list) {
            assertEquals(LEGACY_CLIENT_ID, event.getMDCPropertyMap().get(MDCs.PARTNER_NAME));
        }
    }

    @Test
    void missingRouteLogsAnUnmatchedResponse() {
        try (Response response = request("missing").header(Headers.PARTNER_NAME, PARTNER_NAME).get()) {
            assertEquals(404, response.getStatus());
            assertNull(response.getHeaderString(Constants.X_ECOMP_REQUEST_ID_HEADER));
        }

        assertEquals(1, auditEvents.list.size());
        ILoggingEvent exit = auditEvents.list.get(0);
        assertEquals(Markers.EXIT, exit.getMarker());
        Map<String, String> mdc = exit.getMDCPropertyMap();
        assertEquals(ResponseStatus.ERROR.toString(), mdc.get(MDCs.RESPONSE_STATUS_CODE));
        assertEquals("404", mdc.get(MDCs.RESPONSE_CODE));
        assertNull(mdc.get(MDCs.REQUEST_ID));
        assertNull(mdc.get(MDCs.SERVICE_NAME));
        assertNull(mdc.get(MDCs.PARTNER_NAME));
    }

    private Invocation.Builder request(String path) {
        return target(path).request()
            .header(Headers.REQUEST_ID, REQUEST_ID)
            .header(Headers.INVOCATION_ID, CALLER_INVOCATION_ID);
    }

    private static void assertAuditEvent(ILoggingEvent event, Marker marker, ResponseStatus status) {
        assertEquals(marker, event.getMarker());
        Map<String, String> mdc = event.getMDCPropertyMap();
        assertEquals(REQUEST_ID, mdc.get(MDCs.REQUEST_ID));
        assertEquals("matched", mdc.get(MDCs.SERVICE_NAME));
        assertEquals(status.toString(), mdc.get(MDCs.RESPONSE_STATUS_CODE));
        assertEquals(PARTNER_NAME, mdc.get(MDCs.PARTNER_NAME));
    }

    @Path("matched")
    public static class AuditResource {

        @GET
        public String get() {
            MDC.remove(MDCs.SERVER_INVOCATION_ID);
            MDC.put(MDCs.INVOCATION_ID, "unrelated-invocation-id");
            return "ok";
        }
    }
}
