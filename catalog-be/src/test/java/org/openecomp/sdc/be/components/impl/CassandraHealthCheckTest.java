/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright © 2026 Deutsche Telekom. All rights reserved.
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

package org.openecomp.sdc.be.components.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.datastax.oss.driver.api.core.CqlIdentifier;
import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.metadata.Metadata;
import com.datastax.oss.driver.api.core.metadata.Node;
import com.datastax.oss.driver.api.core.metadata.NodeState;
import com.datastax.oss.driver.api.core.metadata.schema.KeyspaceMetadata;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openecomp.sdc.be.dao.cassandra.schema.SdcSchemaUtils;
import org.springframework.test.util.ReflectionTestUtils;

class CassandraHealthCheckTest {

    private static final String LOCAL_DATA_CENTER = "dc1";

    private SdcSchemaUtils sdcSchemaUtils;
    private CqlSession session;
    private CassandraHealthCheck cassandraHealthCheck;

    @BeforeEach
    void setUp() {
        sdcSchemaUtils = mock(SdcSchemaUtils.class);
        session = mock(CqlSession.class);
        when(sdcSchemaUtils.connectAsync()).thenReturn(CompletableFuture.completedFuture(session));
        final Metadata metadata = metadataWithHosts(true, true, true);
        when(session.getMetadata()).thenReturn(metadata);
        cassandraHealthCheck = new CassandraHealthCheck(sdcSchemaUtils);
        ReflectionTestUtils.setField(cassandraHealthCheck, "localDataCenterName", LOCAL_DATA_CENTER);
        ReflectionTestUtils.setField(cassandraHealthCheck, "sdcKeyspaces", Set.of("sdcaudit"));
    }

    @Test
    void findsTheCurrentOrLegacyJanusGraphKeyspaceProperty() {
        var properties = new Properties();
        properties.setProperty("storage.cassandra.keyspace", "legacy");
        assertEquals("legacy", CassandraHealthCheck.graphKeyspace(properties));

        properties.setProperty("storage.cql.keyspace", "graph");
        assertEquals("graph", CassandraHealthCheck.graphKeyspace(properties));
    }

    @Test
    void sessionIsOpenedOnceAndReusedAcrossChecks() {
        assertTrue(cassandraHealthCheck.getCassandraStatus());
        assertTrue(cassandraHealthCheck.getCassandraStatus());
        assertTrue(cassandraHealthCheck.getCassandraStatus());

        verify(sdcSchemaUtils, times(1)).connectAsync();
        verify(session, never()).close();
    }

    @Test
    void sessionIsReopenedWhenItWasClosed() {
        assertTrue(cassandraHealthCheck.getCassandraStatus());
        var replacement = mock(CqlSession.class);
        var metadata = metadataWithHosts(true, true, true);
        when(replacement.getMetadata()).thenReturn(metadata);
        when(session.isClosed()).thenReturn(true);
        when(sdcSchemaUtils.connectAsync()).thenReturn(CompletableFuture.completedFuture(replacement));

        assertTrue(cassandraHealthCheck.getCassandraStatus());

        verify(sdcSchemaUtils, times(2)).connectAsync();
    }

    @Test
    void statusIsDownWhenSessionCannotBeOpened() {
        when(sdcSchemaUtils.connectAsync()).thenReturn(CompletableFuture.failedFuture(new IllegalStateException("no host available")));

        assertFalse(cassandraHealthCheck.getCassandraStatus());
    }

    @Test
    void aSessionThatNeverOpensTimesOutAndIsNotRequestedAgain() {
        when(sdcSchemaUtils.connectAsync()).thenReturn(new CompletableFuture<>());
        cassandraHealthCheck.sessionTimeoutMillis = 50;

        assertFalse(cassandraHealthCheck.getCassandraStatus());
        assertFalse(cassandraHealthCheck.getCassandraStatus());

        verify(sdcSchemaUtils, times(1)).connectAsync();
    }

    @Test
    void aSessionThatOpensLateIsPickedUpOnTheNextCheck() {
        final CompletableFuture<CqlSession> pending = new CompletableFuture<>();
        when(sdcSchemaUtils.connectAsync()).thenReturn(pending);
        cassandraHealthCheck.sessionTimeoutMillis = 50;
        assertFalse(cassandraHealthCheck.getCassandraStatus());

        pending.complete(session);

        assertTrue(cassandraHealthCheck.getCassandraStatus());
    }

    @Test
    void aFailedSessionIsRequestedAgainOnTheNextCheck() {
        final CompletableFuture<CqlSession> failed = new CompletableFuture<>();
        failed.completeExceptionally(new IllegalStateException("no host available"));
        when(sdcSchemaUtils.connectAsync()).thenReturn(failed, CompletableFuture.completedFuture(session));

        assertFalse(cassandraHealthCheck.getCassandraStatus());
        assertTrue(cassandraHealthCheck.getCassandraStatus());
    }

    @Test
    void statusIsDownWhenMoreLocalNodesAreDownThanTheFormulaAllows() {
        final Metadata metadata = metadataWithHosts(true, false, false);
        when(session.getMetadata()).thenReturn(metadata);

        assertFalse(cassandraHealthCheck.getCassandraStatus());
    }

    @Test
    void statusIsUpWhenFewerLocalNodesAreDownThanTheFormulaAllows() {
        final Metadata metadata = metadataWithHosts(true, true, false);
        when(session.getMetadata()).thenReturn(metadata);

        assertTrue(cassandraHealthCheck.getCassandraStatus());
    }

    @Test
    void statusIsDownWhenTheLeastReplicatedKeyspaceCannotReachQuorum() {
        var metadata = metadataWithHosts(true, true, false);
        var audit = keyspace("sdcaudit", "1");
        var graph = keyspace("sdctitan", "3");
        var keyspaces = Map.of(audit.getName(), audit, graph.getName(), graph);
        when(metadata.getKeyspaces()).thenReturn(keyspaces);
        when(session.getMetadata()).thenReturn(metadata);
        ReflectionTestUtils.setField(cassandraHealthCheck, "sdcKeyspaces", Set.of("sdcaudit", "sdctitan"));

        assertFalse(cassandraHealthCheck.getCassandraStatus());
    }

    @Test
    void statusIsDownWhenLocalDataCenterIsNotConfigured() {
        ReflectionTestUtils.setField(cassandraHealthCheck, "localDataCenterName", "");

        assertFalse(cassandraHealthCheck.getCassandraStatus());
        verify(sdcSchemaUtils, never()).connectAsync();
    }

    @Test
    void sessionIsClosedOnShutdown() {
        cassandraHealthCheck.getCassandraStatus();

        cassandraHealthCheck.closeClient();

        verify(session).close();
    }

    @Test
    void closesASessionThatCompletesAfterShutdown() {
        var pending = new CompletableFuture<CqlSession>();
        when(sdcSchemaUtils.connectAsync()).thenReturn(pending);
        cassandraHealthCheck.sessionTimeoutMillis = 50;
        assertFalse(cassandraHealthCheck.getCassandraStatus());

        cassandraHealthCheck.closeClient();
        pending.complete(session);

        verify(session).closeAsync();
        assertFalse(cassandraHealthCheck.getCassandraStatus());
    }

    private Metadata metadataWithHosts(final boolean... hostsUp) {
        var hosts = new HashMap<UUID, Node>();
        for (boolean up : hostsUp) {
            var host = mock(Node.class);
            when(host.getDatacenter()).thenReturn(LOCAL_DATA_CENTER);
            when(host.getState()).thenReturn(up ? NodeState.UP : NodeState.DOWN);
            hosts.put(UUID.randomUUID(), host);
        }
        var keyspace = keyspace("sdcaudit", "3");
        var keyspaces = Map.of(keyspace.getName(), keyspace);
        var metadata = mock(Metadata.class);
        when(metadata.getNodes()).thenReturn(hosts);
        when(metadata.getKeyspaces()).thenReturn(keyspaces);
        return metadata;
    }

    private KeyspaceMetadata keyspace(String name, String replicationFactor) {
        var keyspace = mock(KeyspaceMetadata.class);
        var identifier = CqlIdentifier.fromCql(name);
        when(keyspace.getName()).thenReturn(identifier);
        when(keyspace.getReplication()).thenReturn(Map.of(LOCAL_DATA_CENTER, replicationFactor));
        return keyspace;
    }
}
