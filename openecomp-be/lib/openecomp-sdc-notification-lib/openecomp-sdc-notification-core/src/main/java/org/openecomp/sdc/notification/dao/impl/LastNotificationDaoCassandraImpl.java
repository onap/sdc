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
package org.openecomp.sdc.notification.dao.impl;

import com.datastax.oss.driver.api.core.PagingIterable;
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Delete;
import com.datastax.oss.driver.api.mapper.annotations.Insert;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.annotations.Select;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import java.util.Collection;
import java.util.UUID;
import org.openecomp.core.dao.impl.CassandraBaseDao;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.sdc.notification.dao.LastNotificationDao;
import org.openecomp.sdc.notification.dao.types.LastSeenNotificationEntity;

public class LastNotificationDaoCassandraImpl extends CassandraBaseDao<LastSeenNotificationEntity> implements LastNotificationDao {

    private static final NoSqlDb noSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static final LastNotificationAccessor accessor =
        new LastNotificationDaoCassandraImpl_LastNotificationAccessorMapperBuilder(noSqlDb.getSession()).build().dao();

    @Override
    public Collection<LastSeenNotificationEntity> list(LastSeenNotificationEntity entity) {
        return accessor.list(entity.getOwnerId()).all();
    }

    @Override
    public UUID getOwnerLastEventId(String ownerId) {
        ResultSet ownerLastEventId = accessor.getOwnerLastEventId(ownerId);
        Row one = ownerLastEventId.one();
        return one != null ? one.getUuid("event_id") : null;
    }

    @Override
    public void persistOwnerLastEventId(String ownerId, UUID eventId) {
        accessor.updateOwnerLastEventId(eventId, ownerId);
    }

    @Override
    protected void save(LastSeenNotificationEntity entity) {
        accessor.save(entity);
    }

    @Override
    public LastSeenNotificationEntity get(LastSeenNotificationEntity entity) {
        return accessor.find(entity.getOwnerId());
    }

    @Override
    public void delete(LastSeenNotificationEntity entity) {
        accessor.delete(entity);
    }

    @Mapper
    interface LastNotificationAccessorMapper {

        @DaoFactory
        LastNotificationAccessor dao();
    }

    @Dao
    interface LastNotificationAccessor {

        @Delete
        void delete(LastSeenNotificationEntity entity);

        @Insert(nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void save(LastSeenNotificationEntity entity);

        @Select
        LastSeenNotificationEntity find(String ownerId);

        @Query("select * from last_notification where owner_id=:ownerId")
        PagingIterable<LastSeenNotificationEntity> list(String ownerId);

        @Query("select event_id from last_notification where owner_id=:ownerId")
        ResultSet getOwnerLastEventId(String ownerId);

        @Query(value = "update last_notification set event_id=:eventId where owner_id=:ownerId", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        ResultSet updateOwnerLastEventId(UUID eventId, String ownerId);
    }
}
