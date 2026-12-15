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
 */
package org.openecomp.sdc.be.dao.cassandra;

import com.datastax.oss.driver.api.core.CqlIdentifier;
import com.datastax.oss.driver.api.core.CqlSession;
import fj.data.Either;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.PreDestroy;
import org.openecomp.sdc.common.log.wrappers.Logger;
import org.springframework.stereotype.Component;

@Component("cassandra-client")
public class CassandraClient {

    private static final Logger LOGGER = Logger.getLogger(CassandraClient.class.getName());

    private final Map<CqlIdentifier, CqlSession> sessions = new HashMap<>();
    private final CassandraSessionFactory sessionFactory;
    private volatile boolean closed;

    public CassandraClient() {
        this(configuredFactory());
    }

    CassandraClient(CassandraSessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    private static CassandraSessionFactory configuredFactory() {
        try {
            return CassandraSessionFactory.fromConfiguration();
        } catch (RuntimeException e) {
            LOGGER.warn("Could not configure the Cassandra client", e);
            return null;
        }
    }

    public synchronized Either<CqlSession, CassandraOperationStatus> connect(String keyspace) {
        if (!isConnected()) {
            return Either.right(CassandraOperationStatus.CLUSTER_NOT_CONNECTED);
        }
        if (keyspace == null || keyspace.isBlank()) {
            return Either.right(CassandraOperationStatus.KEYSPACE_NOT_CONNECTED);
        }
        try {
            var identifier = CqlIdentifier.fromCql(keyspace);
            var session = sessions.get(identifier);
            if (session == null || session.isClosed()) {
                session = sessionFactory.createSession(identifier);
                sessions.put(identifier, session);
            }
            return Either.left(session);
        } catch (RuntimeException e) {
            LOGGER.debug("Failed to connect to Cassandra keyspace [{}]", keyspace, e);
            return Either.right(CassandraOperationStatus.KEYSPACE_NOT_CONNECTED);
        }
    }

    public boolean isConnected() {
        return sessionFactory != null && !closed;
    }

    @PreDestroy
    public synchronized void closeClient() {
        closed = true;
        for (var session : sessions.values()) {
            try {
                session.close();
            } catch (RuntimeException e) {
                LOGGER.warn("Failed to close Cassandra session", e);
            }
        }
        sessions.clear();
    }
}
