/*
 * Copyright © 2016-2018 European Support Limited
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
package org.openecomp.core.tools.store;

import com.datastax.oss.driver.api.core.PagingIterable;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.annotations.StatementAttributes;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import java.nio.ByteBuffer;
import java.util.Set;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.core.tools.store.zusammen.datatypes.ElementEntity;

public class ElementCassandraLoader {

    private static NoSqlDb noSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static ElementAccessor accessor = new ElementCassandraLoader_ElementAccessorMapperBuilder(noSqlDb.getSession()).build().dao();

    public void createEntity(ElementEntity elementEntity) {
        accessor.insertElement(elementEntity.getSpace(), elementEntity.getItemId(), elementEntity.getVersionId(), elementEntity.getElementId(),
            elementEntity.getData(), elementEntity.getInfo(), elementEntity.getNamespace(), elementEntity.getParentId(), elementEntity.getRelations(),
            elementEntity.getSearchableData(), elementEntity.getSubElementIds());
    }

    public PagingIterable<ElementEntity> list() {
        return accessor.getAll();
    }

    public PagingIterable<ElementEntity> getByPK(String space, String itemId, String versionId, String elementId, String revisionId) {
        return accessor.getByPK(space, itemId, versionId, elementId, revisionId);
    }

    @Mapper
    interface ElementAccessorMapper {

        @DaoFactory
        ElementAccessor dao();
    }

    @Dao
    interface ElementAccessor {

        @Query(value = "insert into  zusammen_dox.element (space,item_id,version_id,element_id,data,info, namespace,parent_id,relations,searchable_data,sub_element_ids) values (:space,:itemId,:versionId,:elementId,:data,:info,:namespaceStr,:parentId,:relations,:searchable,:subElementsIds)", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void insertElement(String space, String itemId, String versionId, String elementId, ByteBuffer data, String info, String namespaceStr,
                           String parentId, String relations, ByteBuffer searchable, Set<String> subElementsIds);

        @Query("select * from zusammen_dox.element ")
        @StatementAttributes(pageSize = 100)
        PagingIterable<ElementEntity> getAll();

        @Query("select * from zusammen_dox.element where space = :space and item_id = :itemId and version_id = :versionId and element_id = :elementId and revision_id = :revisionId")
        PagingIterable<ElementEntity> getByPK(String space, String itemId, String versionId, String elementId, String revisionId);
    }
}
