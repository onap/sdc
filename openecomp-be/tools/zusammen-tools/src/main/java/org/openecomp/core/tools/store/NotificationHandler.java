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

import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import java.util.HashSet;
import java.util.Set;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;

public class NotificationHandler {

    public void registerNotificationForUserOnEntity(String user, String entityId) {
        Set<String> userSet = new HashSet<>();
        userSet.add(user);
        new NotificationHandler_NotificationAccessorMapperBuilder(NoSqlDbFactory.getInstance().createInterface().getSession()).build().dao()
            .updateNotificationSubscription(userSet, entityId);
    }

    @Mapper
    interface NotificationAccessorMapper {

        @DaoFactory
        NotificationAccessor dao();
    }

    @Dao
    interface NotificationAccessor {

        @Query(value = "UPDATE dox.notification_subscribers SET subscribers = subscribers + :users where " + "entity_id = :entityId", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void updateNotificationSubscription(Set<String> users, String entityId);
    }
}
