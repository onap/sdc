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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.DefaultConsistencyLevel;
import com.datastax.oss.driver.api.core.cql.BoundStatementBuilder;
import fj.data.Either;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;
import org.openecomp.sdc.be.resources.data.DAOArtifactData;
import org.openecomp.sdc.be.resources.data.auditing.AuditingTypesConstants;

class ArtifactCassandraDaoTest {

    @Test
    void retriesAMissingArtifactAtAllConsistency() {
        var client = mock(CassandraClient.class);
        var accessor = mock(ArtifactAccessor.class);
        var mapper = mock(CatalogMapper.class);
        var dao = spy(new ArtifactCassandraDao(client));
        var statement = mock(BoundStatementBuilder.class);
        var artifact = new DAOArtifactData("id");

        when(client.isConnected()).thenReturn(true);
        when(client.connect(AuditingTypesConstants.ARTIFACT_KEYSPACE)).thenReturn(Either.left(mock(CqlSession.class)));
        doReturn(mapper).when(dao).mapper();
        when(mapper.artifacts(any())).thenReturn(accessor);
        when(accessor.get(eq("id"), any())).thenReturn(null).thenAnswer(invocation -> {
            UnaryOperator<BoundStatementBuilder> attributes = invocation.getArgument(1);
            attributes.apply(statement);
            return artifact;
        });

        dao.init();

        assertSame(artifact, dao.getArtifact("id").left().value());
        verify(statement).setConsistencyLevel(DefaultConsistencyLevel.ALL);
        assertEquals(CassandraOperationStatus.NOT_FOUND, dao.getArtifact("missing").right().value());
    }

    @Test
    void reportsDisconnectedAndKeyspaceFailure() {
        var client = mock(CassandraClient.class);
        var dao = new ArtifactCassandraDao(client);
        assertEquals(CassandraOperationStatus.CLUSTER_NOT_CONNECTED, dao.saveArtifact(new DAOArtifactData("id")));

        when(client.isConnected()).thenReturn(true);
        when(client.connect(AuditingTypesConstants.ARTIFACT_KEYSPACE)).thenReturn(Either.right(CassandraOperationStatus.KEYSPACE_NOT_CONNECTED));
        assertThrows(RuntimeException.class, dao::init);
    }
}
