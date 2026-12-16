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

package org.openecomp.sdc.fe.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.stream.Collectors;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.eclipse.jetty.server.ServerConnector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.onap.logging.ref.slf4j.ONAPLogConstants.MDCs;
import org.openecomp.sdc.fe.wiring.WiringSnapshot;
import org.slf4j.MDC;

class FeServerWiringTest {

    @Test
    void serverIsWiredAsSnapshotted(@TempDir Path etc) throws Exception {
        Path keystore = Files.createFile(etc.resolve("keystore"));
        Properties properties = new Properties();
        properties.setProperty("jetty.sslContext.keyStorePath", keystore.toString());
        properties.setProperty("jetty.sslContext.trustStorePath", keystore.toString());

        WiringSnapshot.assertMatches(ServerSnapshot.render(FeServer.create(properties)), "server.txt");
    }

    @Test
    void tlsConnectorCanBeTurnedOff() {
        Properties properties = new Properties();
        properties.setProperty("jetty.ssl.enabled", "false");

        List<String> protocols = Arrays.stream(FeServer.create(properties).getConnectors())
            .map(connector -> String.join("+", ((ServerConnector) connector).getProtocols()))
            .collect(Collectors.toList());

        assertEquals(List.of("http/1.1"), protocols);
    }

    @Test
    void catalogContextIsWiredAsSnapshotted() throws Exception {
        WiringSnapshot.assertMatches(ServerSnapshot.render(FeServer.catalogContext()), "sdc1-context.txt");
    }

    @Test
    void catalogAuditFilterUsesClientIdWhenNoHigherPriorityPartnerHeaderIsPresent() throws Exception {
        Filter filter = FeServer.catalogContext().getServletHandler().getFilter("AuditLogServletFilter")
            .getHeldClass().getConstructor().newInstance();
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getHeader("X-ClientID")).thenReturn("legacy-client");
        when(request.getRequestURI()).thenReturn("/sdc1/test");
        when(response.getStatus()).thenReturn(200);

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
            assertEquals("legacy-client", MDC.get(MDCs.PARTNER_NAME)));
    }

    @Test
    void onboardingContextIsWiredAsSnapshotted() throws Exception {
        WiringSnapshot.assertMatches(ServerSnapshot.render(FeServer.onboardingContext()), "onboarding-context.txt");
    }
}
