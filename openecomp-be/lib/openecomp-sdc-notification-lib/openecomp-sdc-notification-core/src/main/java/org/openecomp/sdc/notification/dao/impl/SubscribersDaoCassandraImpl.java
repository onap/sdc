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

import static java.util.Objects.isNull;

import com.datastax.oss.driver.api.core.PagingIterable;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Delete;
import com.datastax.oss.driver.api.mapper.annotations.Insert;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.annotations.Select;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import com.google.common.collect.Sets;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import org.openecomp.core.dao.impl.CassandraBaseDao;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.sdc.notification.dao.SubscribersDao;
import org.openecomp.sdc.notification.dao.types.SubscribersEntity;

public class SubscribersDaoCassandraImpl extends CassandraBaseDao<SubscribersEntity> implements SubscribersDao {

    private static final NoSqlDb noSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static final SubscribersAccessor accessor =
        new SubscribersDaoCassandraImpl_SubscribersAccessorMapperBuilder(noSqlDb.getSession()).build().dao();

    @Override
    public void subscribe(String ownerId, String entityId) {
        Objects.requireNonNull(ownerId);
        Objects.requireNonNull(entityId);
        accessor.subscribe(Sets.newHashSet(ownerId), entityId);
    }

    @Override
    @Deprecated
    public Collection<SubscribersEntity> list(SubscribersEntity entity) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void unsubscribe(String ownerId, String entityId) {
        Objects.requireNonNull(ownerId);
        Objects.requireNonNull(entityId);
        accessor.unsubscribe(Sets.newHashSet(ownerId), entityId);
    }

    @Override
    public Set<String> getSubscribers(String entityId) {
        Objects.requireNonNull(entityId);
        SubscribersEntity subscribersEntity = accessor.getSubscribers(entityId).one();
        if (isNull(subscribersEntity)) {
            return Collections.emptySet();
        }
        return subscribersEntity.getSubscribers();
    }

    @Override
    protected void save(SubscribersEntity entity) {
        accessor.save(entity);
    }

    @Override
    public SubscribersEntity get(SubscribersEntity entity) {
        return accessor.find(entity.getEntityId());
    }

    @Override
    public void delete(SubscribersEntity entity) {
        accessor.delete(entity);
    }

    @Mapper
    interface SubscribersAccessorMapper {

        @DaoFactory
        SubscribersAccessor dao();
    }

    @Dao
    interface SubscribersAccessor {

        @Delete
        void delete(SubscribersEntity entity);

        @Insert(nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void save(SubscribersEntity entity);

        @Select
        SubscribersEntity find(String entityId);

        @Query("select * from notification_subscribers where entity_id=:entityId")
        PagingIterable<SubscribersEntity> getSubscribers(String entityId);

        @Query(value = "update notification_subscribers set subscribers=subscribers+:ownerId WHERE entity_id=:entityId", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void subscribe(Set<String> ownerId, String entityId);

        @Query(value = "update notification_subscribers set subscribers=subscribers-:ownerId WHERE entity_id=:entityId", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void unsubscribe(Set<String> ownerId, String entityId);
    }
}
