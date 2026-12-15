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

import com.datastax.oss.driver.api.core.PagingIterable;
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.annotations.StatementAttributes;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import com.google.common.collect.Sets;
import java.util.Date;
import java.util.Set;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.core.tools.store.zusammen.datatypes.ElementEntity;
import org.openecomp.core.tools.store.zusammen.datatypes.VersionEntity;

public class VersionCassandraLoader {

    private static NoSqlDb noSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static VersionAccessor accessor = new VersionCassandraLoader_VersionAccessorMapperBuilder(noSqlDb.getSession()).build().dao();

    public void insertElementToVersion(ElementEntity elementEntity) {
        accessor.addElements(Sets.newHashSet(elementEntity.getElementId()), elementEntity.getSpace(), elementEntity.getItemId(),
            elementEntity.getVersionId());
    }

    public void insertVersion(VersionEntity versionEntity) {
        accessor.insertVersion(versionEntity.getSpace(), versionEntity.getItemId(), versionEntity.getVersionId(), versionEntity.getBaseVersionId(),
            versionEntity.getCreationTime(), versionEntity.getInfo(), versionEntity.getModificationTime(), versionEntity.getRelations());
    }

    public PagingIterable<VersionEntity> list() {
        return accessor.getAll();
    }

    public ResultSet listItemVersion() {
        return accessor.getAllItemVersion();
    }

    @Mapper
    interface VersionAccessorMapper {

        @DaoFactory
        VersionAccessor dao();
    }

    @Dao
    interface VersionAccessor {

        @Query(value = "UPDATE zusammen_dox.version_elements SET element_ids=element_ids+:elementIds " + "WHERE space=:space AND item_id=:itemId AND version_id=:versionId", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void addElements(Set<String> elementIds, String space, String itemId, String versionId);

        @Query(value = "insert into zusammen_dox.version (space,item_id,version_id,base_version_id,creation_time,info,modification_time,relations) values (:space,:itemId,:versionId,:baseVersionId,:createTime,:info,:modificationTime,:relations)", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void insertVersion(String space, String itemId, String versionId, String baseVersionId, Date createTime, String info, Date modificationTime,
                           String relations);

        @Query("select * from zusammen_dox.version ")
        @StatementAttributes(pageSize = 400)
        PagingIterable<VersionEntity> getAll();

        @Query("select space,item_id,version_id from zusammen_dox.version ")
        ResultSet getAllItemVersion();
    }
}
