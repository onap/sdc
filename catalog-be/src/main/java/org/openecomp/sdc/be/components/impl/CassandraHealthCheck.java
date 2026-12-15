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
package org.openecomp.sdc.be.components.impl;

import com.datastax.oss.driver.api.core.CqlIdentifier;
import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.metadata.NodeState;
import com.datastax.oss.driver.api.core.metadata.schema.KeyspaceMetadata;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import org.openecomp.sdc.be.config.ConfigurationManager;
import org.openecomp.sdc.be.dao.cassandra.schema.SdcSchemaUtils;
import org.openecomp.sdc.be.dao.cassandra.schema.Table;
import org.openecomp.sdc.common.log.wrappers.Logger;
import org.openecomp.sdc.common.util.GeneralUtility;
import org.springframework.stereotype.Component;

@Component("cassandra-health-check")
public class CassandraHealthCheck {

    private static final Logger log = Logger.getLogger(CassandraHealthCheck.class);
    private final Set<String> sdcKeyspaces = new HashSet<>();
    private String localDataCenterName;
    private final SdcSchemaUtils sdcSchemaUtils;
    private CqlSession session;
    private CompletableFuture<CqlSession> pendingSession;
    private boolean closed;
    long sessionTimeoutMillis = TimeUnit.SECONDS.toMillis(10);

    public CassandraHealthCheck() {
        this(new SdcSchemaUtils());
    }

    CassandraHealthCheck(SdcSchemaUtils sdcSchemaUtils) {
        this.sdcSchemaUtils = sdcSchemaUtils;
    }

    @PostConstruct
    private void init() {
        localDataCenterName = ConfigurationManager.getConfigurationManager().getConfiguration().getCassandraConfig().getLocalDataCenter();
        if (GeneralUtility.isEmptyString(localDataCenterName)) {
            log.error("localDataCenter Name in configuration.yaml is missing.");
            return;
        }
        for (Table table : Table.values()) {
            sdcKeyspaces.add(CqlIdentifier.fromCql(table.getTableDescription().getKeyspace()).asInternal());
        }
        String janusGraphCfgFile = ConfigurationManager.getConfigurationManager().getConfiguration().getJanusGraphCfgFile();
        Properties prop = new Properties();
        try (final InputStream janusGraphProp = new FileInputStream(janusGraphCfgFile)) {
            prop.load(janusGraphProp);
            String janusGraphKeyspace = graphKeyspace(prop);
            if (!GeneralUtility.isEmptyString(janusGraphKeyspace)) {
                sdcKeyspaces.add(CqlIdentifier.fromCql(janusGraphKeyspace).asInternal());
            }
        } catch (Exception e) {
            log.error("Failed to open janusGraph.properties file , url is : {}", janusGraphCfgFile, e);
        }
        log.info("All sdc keyspaces are : {}", sdcKeyspaces);
    }

    static String graphKeyspace(Properties properties) {
        return properties.getProperty("storage.cql.keyspace", properties.getProperty("storage.cassandra.keyspace"));
    }

    public boolean getCassandraStatus() {
        if (GeneralUtility.isEmptyString(localDataCenterName)) {
            return false;
        }
        try {
            CqlSession connected = sessionAttempt().get(sessionTimeoutMillis, TimeUnit.MILLISECONDS);
            if (connected == null || connected.isClosed()) {
                return false;
            }
            var metadata = connected.getMetadata();
            int replicationFactor = metadata.getKeyspaces().values().stream()
                .filter(keyspace -> sdcKeyspaces.contains(keyspace.getName().asInternal()))
                .mapToInt(this::getReplicationFactor)
                .min()
                .orElse(0);
            if (replicationFactor == 0) {
                log.error("Missing replication for SDC keyspace metadata in datacenter {}", localDataCenterName);
                return false;
            }
            int localQuorum = replicationFactor / 2 + 1;
            long downNodes = metadata.getNodes().values().stream()
                .filter(node -> localDataCenterName.equals(node.getDatacenter()) && node.getState() != NodeState.UP)
                .count();
            if (downNodes > 0) {
                log.warn("{} Cassandra nodes are down in datacenter {}", downNodes, localDataCenterName);
            }
            return downNodes <= replicationFactor - localQuorum;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (TimeoutException e) {
            log.error("Cassandra session not established within {} ms", sessionTimeoutMillis);
        } catch (ExecutionException e) {
            log.error("Failed to connect to Cassandra", e.getCause());
        } catch (RuntimeException e) {
            log.error("Failed to check Cassandra health", e);
        }
        return false;
    }

    private int getReplicationFactor(KeyspaceMetadata keyspace) {
        Map<String, String> replication = keyspace.getReplication();
        return Integer.parseInt(replication.getOrDefault("replication_factor", replication.getOrDefault(localDataCenterName, "0")));
    }

    private synchronized CompletableFuture<CqlSession> sessionAttempt() {
        if (closed) {
            return CompletableFuture.completedFuture(null);
        }
        if (session != null && !session.isClosed()) {
            return CompletableFuture.completedFuture(session);
        }
        if (pendingSession == null) {
            var attempt = sdcSchemaUtils.connectAsync();
            pendingSession = attempt;
            attempt.whenComplete(this::recordSession);
            return attempt;
        }
        return pendingSession;
    }

    private synchronized void recordSession(CqlSession established, Throwable failure) {
        pendingSession = null;
        if (established != null) {
            if (closed) {
                established.closeAsync();
            } else {
                session = established;
            }
        }
    }

    @PreDestroy
    public void closeClient() {
        CqlSession toClose;
        synchronized (this) {
            closed = true;
            toClose = session;
            session = null;
        }
        if (toClose != null) {
            toClose.close();
        }
    }
}
