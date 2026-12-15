/*
 * Copyright © 2016-2018 European Support Limited
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.openecomp.sdc.versioning.dao.impl;

import com.datastax.oss.driver.api.core.PagingIterable;
import com.datastax.oss.driver.api.core.type.codec.ExtraTypeCodecs;
import com.datastax.oss.driver.api.core.type.codec.registry.MutableCodecRegistry;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Delete;
import com.datastax.oss.driver.api.mapper.annotations.Insert;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.annotations.Select;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import java.util.Collection;
import org.openecomp.core.dao.impl.CassandraBaseDao;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.sdc.versioning.dao.VersionInfoDao;
import org.openecomp.sdc.versioning.dao.types.VersionInfoEntity;
import org.openecomp.sdc.versioning.dao.types.VersionStatus;

public class VersionInfoDaoImpl extends CassandraBaseDao<VersionInfoEntity> implements VersionInfoDao {

    private final VersionInfoAccessor accessor;

    public VersionInfoDaoImpl(NoSqlDb noSqlDb) {
        ((MutableCodecRegistry) noSqlDb.getSession().getContext().getCodecRegistry())
            .register(ExtraTypeCodecs.enumNamesOf(VersionStatus.class));
        this.accessor = new VersionInfoDaoImpl_VersionInfoAccessorMapperBuilder(noSqlDb.getSession()).build().dao();
    }

    @Override
    public Collection<VersionInfoEntity> list(VersionInfoEntity entity) {
        return accessor.getAll(entity.getEntityType()).all();
    }

    @Override
    protected void save(VersionInfoEntity entity) {
        accessor.save(entity);
    }

    @Override
    public VersionInfoEntity get(VersionInfoEntity entity) {
        return accessor.find(entity.getEntityType(), entity.getEntityId());
    }

    @Override
    public void delete(VersionInfoEntity entity) {
        accessor.delete(entity);
    }

    @Mapper
    interface VersionInfoAccessorMapper {

        @DaoFactory
        VersionInfoAccessor dao();
    }

    @Dao
    interface VersionInfoAccessor {

        @Delete
        void delete(VersionInfoEntity entity);

        @Insert(nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void save(VersionInfoEntity entity);

        @Select
        VersionInfoEntity find(String entityType, String entityId);

        @Query("select * from version_info where entity_type=:entityType")
        PagingIterable<VersionInfoEntity> getAll(String entityType);
    }
}
