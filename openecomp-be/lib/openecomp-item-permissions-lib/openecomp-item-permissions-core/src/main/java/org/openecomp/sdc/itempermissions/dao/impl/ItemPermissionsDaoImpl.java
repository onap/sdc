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

import com.datastax.oss.driver.api.core.PagingIterable;
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.sdc.itempermissions.dao.ItemPermissionsDao;
import org.openecomp.sdc.itempermissions.type.ItemPermissionsEntity;

/**
 * Created by ayalaben on 6/20/2017.
 */
public class ItemPermissionsDaoImpl implements ItemPermissionsDao {

    private static final NoSqlDb noSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static ItemPermissionsAccessor accessor =
        new ItemPermissionsDaoImpl_ItemPermissionsAccessorMapperBuilder(noSqlDb.getSession()).build().dao();

    @Override
    public Collection<ItemPermissionsEntity> listItemPermissions(String itemId) {
        return accessor.getItemPermissions(itemId).all();
    }

    @Override
    public void updateItemPermissions(String itemId, String permission, Set<String> addedUsersIds, Set<String> removedUsersIds) {
        addedUsersIds.forEach(userId -> accessor.addPermission(itemId, userId, permission));
        removedUsersIds.stream().filter(
            userId -> getUserItemPermission(itemId, userId).map(userPermissionOnItem -> userPermissionOnItem.equals(permission)).orElse(false))
            .forEach(userId -> accessor.deletePermission(itemId, userId));
    }

    @Override
    public Optional<String> getUserItemPermission(String itemId, String userId) {
        Row row = accessor.getUserItemPermission(itemId, userId).one();
        return row == null ? Optional.empty() : Optional.of(row.getString(0));
    }

    @Override
    public void deleteItemPermissions(String itemId) {
        accessor.deleteItemPermissions(itemId);
    }

    @Mapper
    interface ItemPermissionsAccessorMapper {

        @DaoFactory
        ItemPermissionsAccessor dao();
    }

    @Dao
    interface ItemPermissionsAccessor {

        @Query("select * from dox.item_permissions WHERE item_id = :itemId")
        PagingIterable<ItemPermissionsEntity> getItemPermissions(String itemId);

        @Query("select permission from dox.item_permissions WHERE item_id = :itemId AND user_id=:userId")
        ResultSet getUserItemPermission(String itemId, String userId);

        @Query("delete from dox.item_permissions where item_id = :itemId and user_id = :userId")
        void deletePermission(String itemId, String userId);

        @Query(value = "insert into dox.item_permissions (item_id,user_id,permission) values (:itemId,:userId,:permission)", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void addPermission(String itemId, String userId, String permission);

        @Query("delete from dox.item_permissions where item_id=:itemId")
        void deleteItemPermissions(String itemId);
    }
}
