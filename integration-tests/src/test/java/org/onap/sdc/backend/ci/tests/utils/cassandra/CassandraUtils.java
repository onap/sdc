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

package org.onap.sdc.backend.ci.tests.utils.cassandra;

import static com.datastax.oss.driver.api.querybuilder.QueryBuilder.literal;
import static com.datastax.oss.driver.api.querybuilder.QueryBuilder.selectFrom;
import static com.datastax.oss.driver.api.querybuilder.QueryBuilder.truncate;

import com.datastax.oss.driver.api.core.CqlIdentifier;
import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.Row;
import java.io.FileNotFoundException;
import java.util.List;
import org.javatuples.Pair;
import org.onap.sdc.backend.ci.tests.utils.Utils;
import org.openecomp.sdc.be.config.Configuration.CassandrConfig;
import org.openecomp.sdc.be.dao.cassandra.CassandraSessionFactory;
import org.openecomp.sdc.be.resources.data.auditing.AuditingTypesConstants;
import org.openecomp.sdc.common.datastructure.AuditingFieldsKey;

public final class CassandraUtils {

    private CassandraUtils() {
    }

    private static CqlSession connect(String keyspace) throws FileNotFoundException {
        var fixture = Utils.getConfig();
        var configuration = new CassandrConfig();
        configuration.setCassandraHosts(List.of(fixture.getCassandraHost()));
        configuration.setLocalDataCenter(fixture.getLocalDataCenter());
        configuration.setReconnectTimeout(30_000L);
        configuration.setAuthenticate(fixture.isCassandraAuthenticate());
        configuration.setUsername(fixture.getCassandraUsername());
        configuration.setPassword(fixture.getCassandraPassword());
        configuration.setSsl(fixture.isCassandraSsl());
        configuration.setTruststorePath(fixture.getCassandraTruststorePath());
        configuration.setTruststorePassword(fixture.getCassandraTruststorePassword());
        return new CassandraSessionFactory(configuration).createSession(CqlIdentifier.fromCql(keyspace));
    }

    public static void truncateTable(String keyspace, String tableName) throws FileNotFoundException {
        try (CqlSession session = connect(keyspace)) {
            session.execute(truncate(keyspace, tableName).build());
        }
    }

    public static void truncateAllKeyspaces() throws FileNotFoundException {
        truncateAllTables(AuditingTypesConstants.AUDIT_KEYSPACE);
    }

    public static void truncateAllTables(String keyspace) throws FileNotFoundException {
        CqlIdentifier identifier = CqlIdentifier.fromCql(keyspace);
        try (CqlSession session = connect(keyspace)) {
            session.getMetadata().getKeyspace(identifier).ifPresent(metadata ->
                metadata.getTables().keySet().forEach(table -> session.execute(truncate(identifier, table).build())));
        }
    }

    public static List<Row> fetchFromTable(String keyspace, String tableName, List<Pair<AuditingFieldsKey, String>> fields)
        throws FileNotFoundException {
        var converted = fields.stream().map(pair -> {
            var field = pair.getValue0();
            String column = field == AuditingFieldsKey.AUDIT_DISTRIBUTION_RESOURCE_URL ? "RESOURE_URL" : field.getDisplayName();
            return Pair.with(column, pair.getValue1());
        }).toList();
        return fetchFromTableQuery(keyspace, tableName, converted);
    }

    public static List<Row> fetchFromTableQuery(String keyspace, String tableName, List<Pair<String, String>> fields)
        throws FileNotFoundException {
        var select = selectFrom(keyspace, tableName).all();
        if (fields != null) {
            for (Pair<String, String> pair : fields) {
                select = select.whereColumn(pair.getValue0()).isEqualTo(literal(pair.getValue1()));
            }
            if (fields.size() > 1) {
                select = select.allowFiltering();
            }
        }
        try (CqlSession session = connect(keyspace)) {
            return session.execute(select.build()).all();
        }
    }
}
