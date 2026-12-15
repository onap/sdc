/*
 * Copyright © 2016-2017 European Support Limited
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
package org.openecomp.sdc.activitylog.dao.impl;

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
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.sdc.activitylog.dao.ActivityLogDao;
import org.openecomp.sdc.activitylog.dao.type.ActivityLogEntity;
import org.openecomp.sdc.activitylog.dao.type.ActivityType;

public class ActivityLogDaoCassandraImpl extends CassandraBaseDao<ActivityLogEntity> implements ActivityLogDao {

    private static final ActivityLogAccessor accessor;

    static {
        CqlSession session = NoSqlDbFactory.getInstance().createInterface().getSession();
        ((MutableCodecRegistry) session.getContext().getCodecRegistry()).register(ExtraTypeCodecs.enumNamesOf(ActivityType.class));
        accessor = new ActivityLogDaoCassandraImpl_ActivityLogAccessorMapperBuilder(session).build().dao();
    }

    @Override
    public Collection<ActivityLogEntity> list(ActivityLogEntity entity) {
        return accessor.listByItemVersion(entity.getItemId(), entity.getVersionId()).all();
    }

    @Override
    protected void save(ActivityLogEntity entity) {
        accessor.save(entity);
    }

    @Override
    public ActivityLogEntity get(ActivityLogEntity entity) {
        return accessor.find(entity.getItemId(), entity.getVersionId(), entity.getId());
    }

    @Override
    public void delete(ActivityLogEntity entity) {
        accessor.delete(entity);
    }

    @Mapper
    interface ActivityLogAccessorMapper {

        @DaoFactory
        ActivityLogAccessor dao();
    }

    @Dao
    interface ActivityLogAccessor {

        @Delete
        void delete(ActivityLogEntity entity);

        @Insert(nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void save(ActivityLogEntity entity);

        @Select
        ActivityLogEntity find(String itemId, String versionId, String id);

        @Query("select * from activity_log where item_id=:itemId and version_id=:versionId")
        PagingIterable<ActivityLogEntity> listByItemVersion(String itemId, String versionId);
    }
}
