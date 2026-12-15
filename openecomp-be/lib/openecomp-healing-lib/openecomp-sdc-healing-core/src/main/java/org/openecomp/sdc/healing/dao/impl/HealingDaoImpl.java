/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2019 AT&T Intellectual Property. All rights reserved.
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
package org.openecomp.sdc.healing.dao.impl;

import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import java.util.Optional;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.sdc.healing.dao.HealingDao;

/**
 * Created by ayalaben on 10/17/2017
 */
public class HealingDaoImpl implements HealingDao {

    private static final NoSqlDb noSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static HealingAccessor accessor = new HealingDaoImpl_HealingAccessorMapperBuilder(noSqlDb.getSession()).build().dao();

    @Override
    public Optional<Boolean> getItemHealingFlag(String space, String itemId, String versionId) {
        Row row = accessor.getItemHealingFlag(space, itemId, versionId).one();
        return row == null ? Optional.empty() : Optional.of(row.getBoolean("healing_needed"));
    }

    @Override
    public void setItemHealingFlag(boolean healingNeededFlag, String space, String itemId, String versionId) {
        accessor.setItemHealingFlag(healingNeededFlag, space, itemId, versionId);
    }

    @Mapper
    interface HealingAccessorMapper {

        @DaoFactory
        HealingAccessor dao();
    }

    @Dao
    interface HealingAccessor {

        @Query("SELECT healing_needed FROM healing WHERE space=:space AND item_id=:itemId AND version_id=:versionId")
        ResultSet getItemHealingFlag(String space, String itemId, String versionId);

        @Query(value = "UPDATE healing SET healing_needed=:flag WHERE space=:space AND item_id=:itemId AND version_id=:versionId", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void setItemHealingFlag(boolean flag, String space, String itemId, String versionId);
    }
}
