/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2019 Nokia. All rights reserved.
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
package org.openecomp.core.tools.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.datastax.oss.driver.api.core.type.DataTypes;
import org.junit.jupiter.api.Test;

public class ColumnDefinitionTest {

    private static final String KEYSPACE = "keyspace";
    private static final String TABLE = "table";
    private static final String NAME = "name";

    @Test
    public void hasValidGettersAndSettersTest() {
        ColumnDefinition columnDefinition = new ColumnDefinition(KEYSPACE, TABLE, NAME, DataTypes.BLOB);

        assertEquals(columnDefinition.getKeyspace(), KEYSPACE);
        assertEquals(columnDefinition.getName(), NAME);
        assertEquals(columnDefinition.getTable(), TABLE);
        assertEquals(columnDefinition.getType(), "blob");
    }
    @Test
    void usesLegacyTypeNames() {
        assertEquals("varchar", new ColumnDefinition(KEYSPACE, TABLE, NAME, DataTypes.TEXT).getType());
        assertEquals("set", new ColumnDefinition(KEYSPACE, TABLE, NAME, DataTypes.frozenSetOf(DataTypes.TEXT)).getType());
        assertEquals("map", new ColumnDefinition(KEYSPACE, TABLE, NAME, DataTypes.mapOf(DataTypes.TEXT, DataTypes.TEXT)).getType());
    }
}