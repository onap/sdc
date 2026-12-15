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
 * Modifications copyright (c) 2018 Nokia
 * ================================================================================
 */
package org.openecomp.sdc.be.dao.cassandra.schema;

import static com.datastax.oss.driver.api.core.config.DefaultDriverOption.REQUEST_TIMEOUT;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.datastax.oss.driver.api.core.CqlIdentifier;
import java.time.Duration;
import org.junit.BeforeClass;
import org.junit.Test;
import org.openecomp.sdc.be.dao.cassandra.CassandraSessionFactory;
import org.openecomp.sdc.be.utils.CassandraTestHelper;

public class SdcSchemaUtilsTest {

    private static final String SELECT = "SELECT COUNT(*) FROM system.peers";

    @BeforeClass
    public static void startServer() {
        CassandraTestHelper.startServer();
    }

    @Test
    public void executesStatementsWithOneSession() {
        var schemaUtils = new SdcSchemaUtils();
        assertTrue(schemaUtils.executeStatements(CassandraTestHelper::createSession, SELECT, SELECT));
    }

    @Test
    public void reportsFailureWhenTheConnectionCannotBeOpened() {
        var schemaUtils = new SdcSchemaUtils();
        assertFalse(schemaUtils.executeStatements(() -> { throw new IllegalStateException("unavailable"); }, SELECT));
    }

    @Test
    public void reportsInvalidStatements() {
        var schemaUtils = new SdcSchemaUtils();
        assertFalse(schemaUtils.executeStatements(CassandraTestHelper::createSession, "INVALID CQL", SELECT));
    }

    @Test
    public void zeroReadTimeoutAllowsConnectionAndDisablesRequestDeadline() {
        var configuration = CassandraTestHelper.configuration();
        configuration.setSocketReadTimeout(0);
        var factory = new CassandraSessionFactory(configuration);
        try (var session = factory.createSession(CqlIdentifier.fromCql("system"))) {
            assertEquals(Duration.ZERO, session.getContext().getConfig().getDefaultProfile().getDuration(REQUEST_TIMEOUT));
            assertTrue(session.execute(SELECT).iterator().hasNext());
        }
    }

    @Test
    public void rejectsAnUnknownLocalDatacenter() {
        var configuration = CassandraTestHelper.configuration();
        configuration.setLocalDataCenter("invalid-datacenter");
        var factory = new CassandraSessionFactory(configuration);
        assertThrows(RuntimeException.class, factory::createSession);
    }

    @Test
    public void rejectsAnUnknownKeyspace() {
        var factory = new CassandraSessionFactory(CassandraTestHelper.configuration());
        assertThrows(RuntimeException.class, () -> factory.createSession(CqlIdentifier.fromCql("unknown_sdc_test_keyspace")));
    }
}
