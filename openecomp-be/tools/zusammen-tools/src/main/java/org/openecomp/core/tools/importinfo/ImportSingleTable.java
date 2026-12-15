/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2017 - 2019 AT&T Intellectual Property. All rights reserved.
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
package org.openecomp.core.tools.importinfo;

import static org.openecomp.core.tools.exportinfo.ExportDataCommand.NULL_REPRESENTATION;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.BoundStatementBuilder;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Sets;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.openecomp.core.nosqldb.impl.cassandra.CassandraSessionFactory;
import org.openecomp.core.tools.exportinfo.ExportDataCommand;
import org.openecomp.core.tools.model.ColumnDefinition;
import org.openecomp.core.tools.model.TableData;
import org.openecomp.core.tools.util.Utils;
import org.openecomp.sdc.logging.api.Logger;
import org.openecomp.sdc.logging.api.LoggerFactory;

public class ImportSingleTable {

    private static final Logger logger = LoggerFactory.getLogger(ImportSingleTable.class);
    private static final String INSERT_INTO = "INSERT INTO ";
    private static final String VALUES = " VALUES ";
    public void importFile(Path file) {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            TableData tableData = objectMapper.readValue(file.toFile(), TableData.class);
            CqlSession session = CassandraSessionFactory.getSession();
            PreparedStatement ps = session.prepare(createQuery(tableData));
            tableData.getRows().forEach(row -> executeQuery(session, ps, tableData.getDefinitions(), row));
        } catch (IOException e) {
            Utils.logError(logger, e);
        }
    }

    private void executeQuery(CqlSession session, PreparedStatement ps, List<ColumnDefinition> definitions, List<String> rows) {
        BoundStatementBuilder bind = ps.boundStatementBuilder();
        for (int i = 0; i < definitions.size(); i++) {
            ColumnDefinition columnDefinition = definitions.get(i);
            String rowData = rows.get(i);
            handleByType(bind, i, rowData, columnDefinition.getType());
        }
        session.execute(bind.build());
    }

    private void handleByType(BoundStatementBuilder bind, int i, String rowData, String type) {
        switch (type) {
            case "varchar":
            case "text":
            case "ascii":
                String string = new String(Base64.getDecoder().decode(rowData));
                bind.setString(i, NULL_REPRESENTATION.equals(string) ? null : string);
                break;
            case "blob":
                bind.setByteBuffer(i, ByteBuffer.wrap(Base64.getDecoder().decode(rowData.getBytes())));
                break;
            case "timestamp":
                if (StringUtils.isEmpty(rowData)) {
                    bind.setInstant(i, null);
                } else {
                    bind.setInstant(i, Instant.ofEpochMilli(Long.parseLong(rowData)));
                }
                break;
            case "boolean":
                bind.setBoolean(i, Boolean.parseBoolean(rowData));
                break;
            case "counter":
                bind.setLong(i, Long.parseLong(rowData));
                break;
            case "int":
                bind.setInt(i, Integer.parseInt(rowData));
                break;
            case "float":
                bind.setFloat(i, Float.parseFloat(rowData));
                break;
            case "set":
                byte[] decoded = Base64.getDecoder().decode(rowData);
                String decodedStr = new String(decoded);
                if (!StringUtils.isEmpty(decodedStr)) {
                    String[] splitted = decodedStr.split(ExportDataCommand.JOIN_DELIMITER_SPLITTER);
                    Set<String> set = Sets.newHashSet(splitted);
                    set.remove("");
                    bind.setSet(i, set, String.class);
                } else {
                    bind.setToNull(i);
                }
                break;
            case "map":
                byte[] decodedMap = Base64.getDecoder().decode(rowData);
                String mapStr = new String(decodedMap);
                if (!StringUtils.isEmpty(mapStr)) {
                    String[] splittedMap = mapStr.split(ExportDataCommand.JOIN_DELIMITER_SPLITTER);
                    Map<String, String> map = new HashMap<>();
                    for (String keyValue : splittedMap) {
                        String[] split = keyValue.split(ExportDataCommand.MAP_DELIMITER_SPLITTER);
                        map.put(split[0], split[1]);
                    }
                    bind.setMap(i, map, String.class, String.class);
                } else {
                    bind.setToNull(i);
                }
                break;
            default:
                throw new UnsupportedOperationException("Unsupported Cassandra export column type: " + type);
        }
    }

    private String createQuery(TableData tableData) {
        ColumnDefinition def = tableData.getDefinitions().iterator().next();
        StringBuilder sb = new StringBuilder(1024);
        sb.append(INSERT_INTO).append(def.getKeyspace()).append(".").append(def.getTable());
        sb.append(tableData.getDefinitions().stream().map(ColumnDefinition::getName).collect(Collectors.joining(" , ", " ( ", " ) ")));
        sb.append(VALUES).append(tableData.getDefinitions().stream().map(definition -> "?").collect(Collectors.joining(" , ", " ( ", " ) ")))
            .append(";");
        return sb.toString();
    }
}
