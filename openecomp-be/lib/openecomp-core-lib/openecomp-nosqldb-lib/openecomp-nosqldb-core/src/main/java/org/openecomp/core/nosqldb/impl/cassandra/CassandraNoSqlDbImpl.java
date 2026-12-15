/*
 * Copyright © 2018 European Support Limited
 *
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
 */
package org.openecomp.core.nosqldb.impl.cassandra;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.BoundStatement;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.metadata.Node;
import java.util.stream.Collectors;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.util.CassandraUtils;
import org.openecomp.core.utilities.CommonMethods;
import org.openecomp.sdc.common.errors.CoreException;
import org.openecomp.sdc.common.errors.ErrorCategory;
import org.openecomp.sdc.common.errors.ErrorCode;
import org.openecomp.sdc.logging.api.Logger;
import org.openecomp.sdc.logging.api.LoggerFactory;

class CassandraNoSqlDbImpl implements NoSqlDb {

    private final CqlSession session;
    private final Logger log = LoggerFactory.getLogger(this.getClass().getName());

    public CassandraNoSqlDbImpl(CqlSession session) {
        this.session = session;
    }

    @Override
    public void insert(String tableName, String[] colNames, Object[] values) {
        if (colNames.length != values.length) {
            throw new CoreException((new ErrorCode.ErrorCodeBuilder())
                .withMessage("number of colmuns[" + colNames.length + "] is not equal to the number of values[" + values.length + "].")
                .withId("E0005").withCategory(ErrorCategory.APPLICATION).build());
        }
        StringBuilder sb = new StringBuilder();
        sb.append("insert into ").append(tableName).append(" (").append(CommonMethods.arrayToCommaSeparatedString(colNames)).append(") values (")
            .append(CommonMethods.duplicateStringWithDelimiter("?", ',', values.length)).append(")");
        log.info(sb.toString());
        PreparedStatement prepared = session.prepare(sb.toString());
        BoundStatement bound;
        bound = prepared.bind(values);
        session.execute(bound);
    }

    @Override
    public ResultSet execute(String statement) {
        return session.execute(statement);
    }

    @Override
    public ResultSet execute(String statementName, Object... values) {
        String statement = CassandraUtils.getStatement(statementName);
        if (statement == null) {
            statement = statementName;
        }
        if (values != null) {
            PreparedStatement prepared = session.prepare(statement);
            BoundStatement bound;
            bound = prepared.bind(values);
            return session.execute(bound);
        } else {
            return session.execute(statement);
        }
    }

    @Override
    public CqlSession getSession() {
        return session;
    }

    @Override
    public String getVersion() {
        try {
            return session.getMetadata().getNodes().values().stream().map(Node::getCassandraVersion)
                .map(Object::toString).distinct().collect(Collectors.joining(","));
        } catch (Exception e) {
            log.error("Failed to retrieve version", e);
            return "Failed to retrieve version";
        }
    }
}
