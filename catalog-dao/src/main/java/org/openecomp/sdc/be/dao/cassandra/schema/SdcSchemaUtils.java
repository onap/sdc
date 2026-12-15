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

import com.datastax.oss.driver.api.core.CqlSession;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;
import org.openecomp.sdc.be.dao.cassandra.CassandraSessionFactory;
import org.openecomp.sdc.common.log.wrappers.Logger;

public class SdcSchemaUtils {

    private static final Logger LOGGER = Logger.getLogger(SdcSchemaUtils.class.getName());

    public CqlSession createSession() {
        return CassandraSessionFactory.fromConfiguration().createSession();
    }

    public CompletableFuture<CqlSession> connectAsync() {
        // Session construction resolves the configured hostnames before the driver starts connecting.
        return CompletableFuture.supplyAsync(() -> CassandraSessionFactory.fromConfiguration().createSessionAsync())
            .thenCompose(Function.identity());
    }

    public boolean executeStatement(String statement) {
        return executeStatements(statement);
    }

    public boolean executeStatements(String... statements) {
        return executeStatements(this::createSession, statements);
    }

    boolean executeStatements(Supplier<CqlSession> sessionSupplier, String... statements) {
        try (CqlSession session = sessionSupplier.get()) {
            for (String statement : statements) {
                session.execute(statement);
            }
            return true;
        } catch (RuntimeException e) {
            LOGGER.error("Could not execute Cassandra schema statements", e);
            return false;
        }
    }
}
