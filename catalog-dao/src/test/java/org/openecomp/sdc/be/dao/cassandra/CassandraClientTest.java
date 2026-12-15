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

package org.openecomp.sdc.be.dao.cassandra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.datastax.oss.driver.api.core.CqlIdentifier;
import com.datastax.oss.driver.api.core.CqlSession;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.openecomp.sdc.be.config.Configuration.CassandrConfig;

class CassandraClientTest {

    @Test
    void reusesOneSessionPerKeyspaceAndClosesBoth() {
        var factory = mock(CassandraSessionFactory.class);
        var artifacts = mock(CqlSession.class);
        var audit = mock(CqlSession.class);
        when(factory.createSession(CqlIdentifier.fromCql("sdcartifact"))).thenReturn(artifacts);
        when(factory.createSession(CqlIdentifier.fromCql("sdcaudit"))).thenReturn(audit);
        var client = new CassandraClient(factory);

        assertSame(artifacts, client.connect("sdcartifact").left().value());
        assertSame(audit, client.connect("sdcaudit").left().value());
        assertSame(artifacts, client.connect("SDCARTIFACT").left().value());
        verify(factory, times(1)).createSession(CqlIdentifier.fromCql("sdcartifact"));

        client.closeClient();

        verify(artifacts).close();
        verify(audit).close();
        assertEquals(CassandraOperationStatus.CLUSTER_NOT_CONNECTED, client.connect("sdcartifact").right().value());
    }

    @Test
    void failedKeyspaceConnectionCanBeRetried() {
        var factory = mock(CassandraSessionFactory.class);
        var session = mock(CqlSession.class);
        when(factory.createSession(CqlIdentifier.fromCql("sdcaudit"))).thenThrow(new IllegalStateException()).thenReturn(session);
        var client = new CassandraClient(factory);

        assertEquals(CassandraOperationStatus.KEYSPACE_NOT_CONNECTED, client.connect("sdcaudit").right().value());
        assertSame(session, client.connect("sdcaudit").left().value());
    }

    @Test
    void requiresExplicitDatacenterCredentialsAndTruststoreWhenEnabled() {
        var config = new CassandrConfig();
        config.setCassandraHosts(List.of("localhost"));
        assertThrows(IllegalArgumentException.class, () -> new CassandraSessionFactory(config));

        config.setLocalDataCenter("datacenter1");
        config.setAuthenticate(true);
        assertThrows(IllegalArgumentException.class, () -> new CassandraSessionFactory(config));

        config.setAuthenticate(false);
        config.setSsl(true);
        assertThrows(IllegalArgumentException.class, () -> new CassandraSessionFactory(config));
    }
}
