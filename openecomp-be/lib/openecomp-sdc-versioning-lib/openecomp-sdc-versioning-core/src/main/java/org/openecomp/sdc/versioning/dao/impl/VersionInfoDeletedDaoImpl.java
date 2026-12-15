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
package org.openecomp.sdc.versioning.dao.impl;

import com.datastax.oss.driver.api.core.CqlSession;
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
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.sdc.versioning.dao.VersionInfoDeletedDao;
import org.openecomp.sdc.versioning.dao.types.VersionInfoDeletedEntity;
import org.openecomp.sdc.versioning.dao.types.VersionStatus;

public class VersionInfoDeletedDaoImpl extends CassandraBaseDao<VersionInfoDeletedEntity> implements VersionInfoDeletedDao {

    private static NoSqlDb noSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static final VersionInfoAccessor accessor;

    static {
        CqlSession session = noSqlDb.getSession();
        ((MutableCodecRegistry) session.getContext().getCodecRegistry()).register(ExtraTypeCodecs.enumNamesOf(VersionStatus.class));
        accessor = new VersionInfoDeletedDaoImpl_VersionInfoAccessorMapperBuilder(session).build().dao();
    }

    @Override
    public Collection<VersionInfoDeletedEntity> list(VersionInfoDeletedEntity entity) {
        return accessor.getAll(entity.getEntityType()).all();
    }

    @Override
    protected void save(VersionInfoDeletedEntity entity) {
        accessor.save(entity);
    }

    @Override
    public VersionInfoDeletedEntity get(VersionInfoDeletedEntity entity) {
        return accessor.find(entity.getEntityType(), entity.getEntityId());
    }

    @Override
    public void delete(VersionInfoDeletedEntity entity) {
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
        void delete(VersionInfoDeletedEntity entity);

        @Insert(nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void save(VersionInfoDeletedEntity entity);

        @Select
        VersionInfoDeletedEntity find(String entityType, String entityId);

        @Query("select * from version_info_deleted where entity_type=:entityType")
        PagingIterable<VersionInfoDeletedEntity> getAll(String entityType);
    }
}
