/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2017 - 2019 European Support Limited. All rights reserved.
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
package org.openecomp.core.tools.exportinfo;

import static org.openecomp.core.tools.exportinfo.ExportDataCommand.NULL_REPRESENTATION;

import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.openecomp.core.tools.importinfo.ImportProperties;
import org.openecomp.core.tools.model.ColumnDefinition;
import org.openecomp.core.tools.model.TableData;
import org.openecomp.core.tools.util.Utils;
import org.openecomp.sdc.logging.api.Logger;
import org.openecomp.sdc.logging.api.LoggerFactory;

public class ExportSerializer {

    private static final Logger logger = LoggerFactory.getLogger(ExportSerializer.class);
    private static final String ELEMENT_TABLE_NAME = "element";
    private static final String ELEMENT_INFO_COLUMN_NAME = "info";

    public void serializeResult(final ResultSet resultSet, final Set<String> filteredItems, final String filteredColumn, Set<String> vlms) {
        try {
            TableData tableData = new TableData();
            resultSet.getColumnDefinitions().forEach(definition -> tableData.getDefinitions().add(new ColumnDefinition(definition)));
            String table = tableData.getDefinitions().iterator().next().getTable();
            boolean isElementTable = table.equals(ELEMENT_TABLE_NAME);
            Iterator<Row> iterator = resultSet.iterator();
            iterator.forEachRemaining(row -> {
                if (!filteredItems.contains(row.getString(filteredColumn))) {
                    return;
                }
                List<String> rowData = new ArrayList<>();
                for (int i = 0; i < tableData.getDefinitions().size(); i++) {
                    ColumnDefinition columnDefinition = tableData.getDefinitions().get(i);
                    boolean checkForVLM = isElementTable && columnDefinition.getName().equals(ELEMENT_INFO_COLUMN_NAME);
                    Object data = convertByType(vlms, row, i, columnDefinition.getType(), checkForVLM);
                    rowData.add(data.toString());
                }
                tableData.getRows().add(rowData);
            });
            ObjectMapper objectMapper = new ObjectMapper();
            String fileName = ImportProperties.ROOT_DIRECTORY + File.separator + table + "_" + System.currentTimeMillis() + ".json";
            objectMapper.writeValue(Paths.get(fileName).toFile(), tableData);
            Utils.printMessage(logger, "File exported is :" + fileName);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write Cassandra table export", e);
        }
    }

    private Object convertByType(Set<String> vlms, Row row, int i, String type, boolean checkForVLM) {
        Object data;
        switch (type) {
            case "varchar":
            case "text":
            case "ascii":
                String string = row.getString(i);
                if (string == null) {
                    string = NULL_REPRESENTATION;
                }
                if (checkForVLM && vlms != null) {
                    String vlm = extractVlm(string);
                    if (vlm != null) {
                        vlms.add(vlm);
                    }
                }
                data = Base64.getEncoder().encodeToString(string.getBytes());
                break;
            case "blob":
                ByteBuffer bytes = row.getByteBuffer(i);
                ByteBuffer encoded = bytes == null ? ByteBuffer.allocate(0) : Base64.getEncoder().encode(bytes.duplicate());
                data = StandardCharsets.US_ASCII.decode(encoded).toString();
                break;
            case "timestamp":
                Instant rowDate = row.getInstant(i);
                if (rowDate != null) {
                    data = rowDate.toEpochMilli();
                } else {
                    data = "";
                }
                break;
            case "boolean":
                data = row.getBoolean(i);
                break;
            case "counter":
                data = row.getLong(i);
                break;
            case "int":
                data = row.getInt(i);
                break;
            case "float":
                data = row.getFloat(i);
                break;
            case "set":
                Set<String> set = row.getSet(i, String.class);
                String joined = String.join(ExportDataCommand.JOIN_DELIMITER, set);
                data = Base64.getEncoder().encodeToString(joined.getBytes());
                break;
            case "map":
                Map<String, String> map = row.getMap(i, String.class, String.class);
                String mapAsString = map.entrySet().stream()
                    .map(entry -> entry.getKey() + ExportDataCommand.MAP_DELIMITER + entry.getValue())
                    .collect(Collectors.joining(ExportDataCommand.JOIN_DELIMITER));
                data = Base64.getEncoder().encodeToString(mapAsString.getBytes());
                break;
            default:
                throw new UnsupportedOperationException("Unsupported Cassandra export column type: " + type);
        }
        return data;
    }

    protected String extractVlm(String inJson) {
        if (StringUtils.isEmpty(inJson.trim())) {
            return null;
        }
        JsonElement root;
        try {
            root = new JsonParser().parse(inJson);
        } catch (JsonSyntaxException e) {
            Utils.logError(logger, "Failed to parse json " + inJson, e);
            return null;
        }
        if (root == null) {
            return null;
        }
        JsonElement properties = root.getAsJsonObject().get("properties");
        if (properties == null) {
            return null;
        }
        JsonElement vendorId = properties.getAsJsonObject().get("vendorId");
        if (vendorId == null) {
            return null;
        }
        return vendorId.getAsString();
    }
}
