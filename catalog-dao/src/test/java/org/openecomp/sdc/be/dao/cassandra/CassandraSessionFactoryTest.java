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
package org.openecomp.sdc.be.dao.cassandra;

import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.SSL_ENGINE_FACTORY_CLASS;
import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.SSL_HOSTNAME_VALIDATION;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.datastax.oss.driver.api.core.config.DriverConfigLoader;
import com.datastax.oss.driver.api.core.config.DriverExecutionProfile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openecomp.sdc.be.config.Configuration.CassandrConfig;

class CassandraSessionFactoryTest {

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void tlsHostnameValidationFollowsConfiguration(boolean validate) {
        var config = tlsConfig();
        config.setSslHostnameValidation(validate);

        var profile = tlsProfile(config);

        assertEquals("DefaultSslEngineFactory", profile.getString(SSL_ENGINE_FACTORY_CLASS));
        assertEquals(validate, profile.getBoolean(SSL_HOSTNAME_VALIDATION));
    }

    @Test
    void tlsHostnameValidationIsOffByDefault() {
        assertFalse(tlsProfile(tlsConfig()).getBoolean(SSL_HOSTNAME_VALIDATION));
    }

    private static CassandrConfig tlsConfig() {
        var config = new CassandrConfig();
        config.setSsl(true);
        config.setTruststorePath("/config/.truststore");
        config.setTruststorePassword("changeme");
        return config;
    }

    private static DriverExecutionProfile tlsProfile(CassandrConfig config) {
        var options = DriverConfigLoader.programmaticBuilder(CassandraSessionFactoryTest.class.getClassLoader());
        CassandraSessionFactory.configureTls(options, config);
        try (var loader = options.build()) {
            return loader.getInitialConfig().getDefaultProfile();
        }
    }
}
