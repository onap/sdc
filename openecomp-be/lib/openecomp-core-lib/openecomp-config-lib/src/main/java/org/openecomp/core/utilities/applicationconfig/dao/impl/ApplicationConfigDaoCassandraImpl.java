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
package org.openecomp.core.utilities.applicationconfig.dao.impl;

import com.datastax.oss.driver.api.core.PagingIterable;
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Delete;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import java.util.Collection;
import java.util.Objects;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.core.utilities.applicationconfig.dao.ApplicationConfigDao;
import org.openecomp.core.utilities.applicationconfig.dao.type.ApplicationConfigEntity;
import org.openecomp.core.utilities.applicationconfig.type.ConfigurationData;

public class ApplicationConfigDaoCassandraImpl implements ApplicationConfigDao {

    private static final NoSqlDb noSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static final ApplicationConfigAccessor accessor =
        new ApplicationConfigDaoCassandraImpl_ApplicationConfigAccessorMapperBuilder(noSqlDb.getSession()).build().dao();

    @Override
    public void create(ApplicationConfigEntity entity) {
        accessor.updateApplicationConfigData(entity.getNamespace(), entity.getKey(), entity.getValue());
    }

    @Override
    public void update(ApplicationConfigEntity entity) {
        accessor.updateApplicationConfigData(entity.getNamespace(), entity.getKey(), entity.getValue());
    }

    @Override
    public ApplicationConfigEntity get(ApplicationConfigEntity entity) {
        return accessor.get(entity.getNamespace(), entity.getKey());
    }

    @Override
    public Collection<ApplicationConfigEntity> list(ApplicationConfigEntity entity) {
        return accessor.list(entity.getNamespace()).all();
    }

    @Override
    public long getValueTimestamp(String namespace, String key) {
        ResultSet resultSet = accessor.getValueAndTimestampOfConfigurationValue(namespace, key);
        return resultSet.one().getLong("writetime(value)");
    }

    @Override
    public ConfigurationData getConfigurationData(String namespace, String key) {
        //String value = accessor.getValue(namespace, key).one().getString("value");
        ResultSet resultSet = accessor.getValueAndTimestampOfConfigurationValue(namespace, key);
        Row one = resultSet.one();
        if (Objects.nonNull(one)) {
            return new ConfigurationData(one.getString("value"), one.getLong("writetime(value)"));
        }
        return null;
    }

    @Override
    public void delete(ApplicationConfigEntity entity) {
        accessor.delete(entity);
    }

    @Mapper
    interface ApplicationConfigAccessorMapper {

        @DaoFactory
        ApplicationConfigAccessor dao();
    }

    @Dao
    interface ApplicationConfigAccessor {

        @Delete
        void delete(ApplicationConfigEntity entity);

        @Query("select namespace, key, value from application_config where namespace=:namespace")
        PagingIterable<ApplicationConfigEntity> list(String namespace);

        @Query(value = "insert into application_config (namespace, key, value) values (:namespace,:key,:value)", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        ResultSet updateApplicationConfigData(String namespace, String key, String value);

        @Query("select namespace, key, value from application_config where namespace=:namespace and key=:key")
        ApplicationConfigEntity get(String namespace, String key);

        @Query("select value, writetime(value) from application_config where namespace=:namespace and key=:key")
        ResultSet getValueAndTimestampOfConfigurationValue(String namespace, String key);
    }
}
