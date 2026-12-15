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

import static com.datastax.oss.driver.api.querybuilder.QueryBuilder.selectFrom;

import com.datastax.oss.driver.api.core.CqlIdentifier;
import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.DefaultConsistencyLevel;
import com.datastax.oss.driver.api.core.cql.BoundStatementBuilder;
import fj.data.Either;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import org.openecomp.sdc.common.log.wrappers.Logger;

public abstract class CassandraDao {

    private static final Logger LOGGER = Logger.getLogger(CassandraDao.class.getName());

    protected CqlSession session;
    protected final CassandraClient client;

    protected CassandraDao(CassandraClient client) {
        this.client = client;
    }

    protected CatalogMapper mapper() {
        return new CatalogMapperBuilder(session).build();
    }

    protected <T> Either<T, CassandraOperationStatus> getById(Object id,
        Function<UnaryOperator<BoundStatementBuilder>, T> read) {
        if (!client.isConnected()) {
            return Either.right(CassandraOperationStatus.CLUSTER_NOT_CONNECTED);
        }
        try {
            T result = read.apply(UnaryOperator.identity());
            if (result == null) {
                LOGGER.info("Failed to get by ID [{}], retrying with consistency ALL", id);
                result = read.apply(statement -> statement.setConsistencyLevel(DefaultConsistencyLevel.ALL));
            }
            return result == null ? Either.right(CassandraOperationStatus.NOT_FOUND) : Either.left(result);
        } catch (RuntimeException e) {
            LOGGER.debug("Failed to read Cassandra row with ID [{}]", id, e);
            return Either.right(CassandraOperationStatus.GENERAL_ERROR);
        }
    }

    protected CassandraOperationStatus write(Runnable write) {
        if (!client.isConnected()) {
            return CassandraOperationStatus.CLUSTER_NOT_CONNECTED;
        }
        try {
            write.run();
            return CassandraOperationStatus.OK;
        } catch (RuntimeException e) {
            LOGGER.error("Failed to write Cassandra row", e);
            return CassandraOperationStatus.GENERAL_ERROR;
        }
    }

    protected Either<Boolean, CassandraOperationStatus> isTableEmpty(String tableName) {
        if (tableName == null || tableName.isBlank()) {
            return Either.right(CassandraOperationStatus.GENERAL_ERROR);
        }
        try {
            var select = selectFrom(CqlIdentifier.fromCql(tableName)).countAll().limit(10).build();
            return Either.left(session.execute(select).one().getLong("count") == 0);
        } catch (RuntimeException e) {
            LOGGER.debug("Failed check if Cassandra table is empty", e);
            return Either.right(CassandraOperationStatus.GENERAL_ERROR);
        }
    }
}
