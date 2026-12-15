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

import com.datastax.oss.driver.api.core.PagingIterable;
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.sdc.itempermissions.type.ItemPermissionsEntity;

public class PermissionHandler {

    private static NoSqlDb noSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static PermissionAccessor accessor = new PermissionHandler_PermissionAccessorMapperBuilder(noSqlDb.getSession()).build().dao();

    public Optional<String> getItemUserPermission(String itemId, String user) {
        ResultSet resultSet = accessor.getItemUserPermission(itemId, user);
        Row row = resultSet.one();
        if (Objects.nonNull(row)) {
            return Optional.of(row.getString("permission"));
        } else {
            return Optional.empty();
        }
    }

    public void setItemUserPermission(String itemId, String user, String permission) {
        accessor.setItemUserPermission(itemId, user, permission);
    }

    public void addItem(Set<String> items, String userId, String permission) {
        accessor.addItem(items, userId, permission);
    }

    public List<ItemPermissionsEntity> getAll() {
        return accessor.getAll().all();
    }

    @Mapper
    interface PermissionAccessorMapper {

        @DaoFactory
        PermissionAccessor dao();
    }

    @Dao
    interface PermissionAccessor {

        @Query(value = "INSERT into dox.item_permissions (item_id,user_id,permission)  VALUES (:permission,:itemId,:userId)", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void setItemUserPermission(String permission, String itemId, String userId);

        @Query("SELECT permission FROM dox.item_permissions WHERE item_id=:itemId AND user_id=:userId")
        ResultSet getItemUserPermission(String itemId, String userId);

        @Query("SELECT * from dox.item_permissions")
        PagingIterable<ItemPermissionsEntity> getAll();

        @Query(value = "update dox.user_permission_items set item_list=item_list+:items WHERE user_id = :userId AND permission = :permission", nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void addItem(Set<String> items, String userId, String permission);
    }
}
