/*
 * Copyright © 2016-2018 European Support Limited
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
package org.openecomp.sdc.itempermissions.dao.impl;

import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.sdc.itempermissions.dao.UserPermissionsDao;

public class UserPermissionsDaoImpl implements UserPermissionsDao {

    private static final NoSqlDb noSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static UserPermissionsAccessor accessor =
        new UserPermissionsDaoImpl_UserPermissionsAccessorMapperBuilder(noSqlDb.getSession()).build().dao();

    @Override
    public Set<String> listUserPermittedItems(String userId, String permission) {
        Row row = accessor.getUserPermissionItems(userId, permission).one();
        return row == null ? new HashSet<>() : row.getSet(0, String.class);
    }

    @Override
    public void updatePermissions(String itemId, String permission, Set<String> addedUsersIds, Set<String> removedUsersIds) {
        Set<String> itemSet = Collections.singleton(itemId);
        addedUsersIds.forEach(userId -> accessor.addItem(itemSet, userId, permission));
        removedUsersIds.forEach(userId -> accessor.removeItem(itemSet, userId, permission));
    }

    @Mapper
    interface UserPermissionsAccessorMapper {

        @DaoFactory
        UserPermissionsAccessor dao();
    }

    @Dao
    interface UserPermissionsAccessor {

        @Query("select item_list from dox.user_permission_items WHERE user_id = :userId AND permission = :permission")
        ResultSet getUserPermissionItems(String userId, String permission);

        @Query(value = "update dox.user_permission_items set item_list=item_list+:items WHERE user_id = :userId AND permission = :permission", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void addItem(Set<String> items, String userId, String permission);

        @Query(value = "update dox.user_permission_items set item_list=item_list-:items WHERE user_id = :userId AND permission = :permission", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void removeItem(Set<String> items, String userId, String permission);
    }
}
