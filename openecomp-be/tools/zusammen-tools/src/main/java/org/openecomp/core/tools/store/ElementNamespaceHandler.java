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
package org.openecomp.core.tools.store;

import com.datastax.oss.driver.api.mapper.annotations.CqlName;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.core.tools.store.zusammen.datatypes.ElementEntity;

public class ElementNamespaceHandler {

    private static NoSqlDb nnoSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static ElementNamespaceAccessor accessor =
        new ElementNamespaceHandler_ElementNamespaceAccessorMapperBuilder(nnoSqlDb.getSession()).build().dao();

    public void createElementNamespace(ElementEntity elementEntity) {
        accessor.create(elementEntity.getSpace(), elementEntity.getItemId(), elementEntity.getElementId(), elementEntity.getNamespace());
    }

    @Mapper
    interface ElementNamespaceAccessorMapper {

        @DaoFactory
        ElementNamespaceAccessor dao();
    }

    @Dao
    interface ElementNamespaceAccessor {

        @Query(value = "UPDATE zusammen_dox.element_namespace SET namespace=:ns WHERE space=:space AND item_id=:item AND element_id=:id ", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void create(@CqlName("space") String space, @CqlName("item") String item, @CqlName("id") String id, @CqlName("ns") String ns);
    }
}
