/*
 * -
 *  ============LICENSE_START=======================================================
 *  Copyright (C) 2022 Nordix Foundation.
 *  ================================================================================
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 *  SPDX-License-Identifier: Apache-2.0
 *  ============LICENSE_END=========================================================
 */

package org.openecomp.sdc.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import org.junit.jupiter.api.Test;
import org.openecomp.sdc.be.servlets.PrometheusMetricsServlet;

class MicrometerSpringConfigTest {

    @Test
    void servesPrometheusTextUnlessOpenMetricsIsRequested() {
        PrometheusMeterRegistry registry = new MicrometerSpringConfig().prometheusRegistry();
        try {
            PrometheusMetricsServlet servlet = new PrometheusMetricsServlet(registry);
            assertThat(servlet.prometheus(null)).contains("jvm_threads_live_threads").doesNotContain("# EOF");
            assertThat(servlet.prometheus("application/vnd.google.protobuf")).contains("jvm_threads_live_threads")
                .doesNotContain("# EOF");
            assertThat(servlet.prometheus("text/plain, application/openmetrics-text; version=1.0.0"))
                .contains("jvm_threads_live_threads").endsWith("# EOF\n");
        } finally {
            registry.close();
        }
    }

}
