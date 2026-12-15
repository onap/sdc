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
package org.openecomp.core.dao.impl;

import com.datastax.oss.driver.api.core.PagingIterable;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Delete;
import com.datastax.oss.driver.api.mapper.annotations.Insert;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.annotations.Select;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import java.util.Collection;
import org.openecomp.core.dao.UniqueValueDao;
import org.openecomp.core.dao.types.UniqueValueEntity;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;

public class UniqueValueCassandraDaoImpl extends CassandraBaseDao<UniqueValueEntity> implements UniqueValueDao {

    private static NoSqlDb noSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static UniqueValueAccessor accessor =
        new UniqueValueCassandraDaoImpl_UniqueValueAccessorMapperBuilder(noSqlDb.getSession()).build().dao();

    @Override
    public Collection<UniqueValueEntity> list(UniqueValueEntity entity) {
        return accessor.listAll().all();
    }

    @Override
    protected void save(UniqueValueEntity entity) {
        accessor.save(entity);
    }

    @Override
    public UniqueValueEntity get(UniqueValueEntity entity) {
        return accessor.find(entity.getType(), entity.getValue());
    }

    @Override
    public void delete(UniqueValueEntity entity) {
        accessor.delete(entity);
    }

    @Mapper
    interface UniqueValueAccessorMapper {

        @DaoFactory
        UniqueValueAccessor dao();
    }

    @Dao
    interface UniqueValueAccessor {

        @Delete
        void delete(UniqueValueEntity entity);

        @Insert(nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void save(UniqueValueEntity entity);

        @Select
        UniqueValueEntity find(String type, String value);

        @Query("select * from unique_value")
        PagingIterable<UniqueValueEntity> listAll();
    }
}
