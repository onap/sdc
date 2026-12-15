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

import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import java.util.List;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.core.tools.store.zusammen.datatypes.HealingEntity;

/**
 * Created by ayalaben on 10/15/2017
 */
public class HealingHandler {

    private static NoSqlDb nnoSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static HealingAccessor accessor = new HealingHandler_HealingAccessorMapperBuilder(nnoSqlDb.getSession()).build().dao();

    public void populateHealingTable(List<HealingEntity> healingEntities) {
        healingEntities.forEach(healingEntity -> {
            if (isHealingRecordExist(healingEntity)) {
                accessor.updateFlag(healingEntity.isHealingFlag(), healingEntity.getSpace(), healingEntity.getItemId(), healingEntity.getVersionId());
            } else {
                accessor.create(healingEntity.getSpace(), healingEntity.getItemId(), healingEntity.getVersionId(), healingEntity.isHealingFlag(),
                    healingEntity.getOldVersion());
            }
        });
    }

    private boolean isHealingRecordExist(HealingEntity healingEntity) {
        return accessor.getFlag(healingEntity.getSpace(), healingEntity.getItemId(), healingEntity.getVersionId()).one() != null;
    }

    @Mapper
    interface HealingAccessorMapper {

        @DaoFactory
        HealingAccessor dao();
    }

    @Dao
    interface HealingAccessor {

        @Query("SELECT healing_needed FROM healing WHERE space=:space AND item_id=:itemId AND version_id=:versionId")
        ResultSet getFlag(String space, String itemId, String versionId);

        @Query(value = "Insert into healing (space, item_id, version_id, healing_needed, old_version) " + "values (:space,:itemId,:versionId,:flag,:oldVersion)", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void create(String space, String itemId, String versionId, boolean flag, String oldVersion);

        @Query(value = "UPDATE healing SET healing_needed=:flag WHERE space=:space AND item_id=:itemId AND version_id=:versionId", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void updateFlag(boolean flag, String space, String itemId, String versionId);
    }
}
