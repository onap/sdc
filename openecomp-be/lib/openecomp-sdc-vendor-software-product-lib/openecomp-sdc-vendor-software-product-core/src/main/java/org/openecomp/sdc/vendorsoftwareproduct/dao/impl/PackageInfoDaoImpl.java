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
package org.openecomp.sdc.vendorsoftwareproduct.dao.impl;

import com.datastax.oss.driver.api.core.PagingIterable;
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Delete;
import com.datastax.oss.driver.api.mapper.annotations.GetEntity;
import com.datastax.oss.driver.api.mapper.annotations.Insert;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.annotations.Select;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.openecomp.core.dao.impl.CassandraBaseDao;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.sdc.be.datatypes.enums.ResourceTypeEnum;
import org.openecomp.sdc.vendorsoftwareproduct.dao.PackageInfoDao;
import org.openecomp.sdc.vendorsoftwareproduct.dao.type.PackageInfo;

public class PackageInfoDaoImpl extends CassandraBaseDao<PackageInfo> implements PackageInfoDao {

    private static final NoSqlDb noSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static final PackageInfoAccessor accessor =
        new PackageInfoDaoImpl_PackageInfoAccessorMapperBuilder(noSqlDb.getSession()).build().dao();

    @Override
    public Collection<PackageInfo> list(PackageInfo entity) {
        return accessor.listInfo().all();
    }

    @Override
    public List<PackageInfo> listByCategory(String category, String subCategory) {
        PagingIterable<PackageInfo> packages = accessor.listInfo();
        List<PackageInfo> filteredPackages = new ArrayList<>();
        for (PackageInfo packageInfo : packages) {
            if (category != null) {
                if (category.equals(packageInfo.getCategory())) {
                    filteredPackages.add(packageInfo);
                }
            } else if (subCategory != null) {
                if (subCategory.equals(packageInfo.getSubCategory())) {
                    filteredPackages.add(packageInfo);
                }
            } else {
                filteredPackages.add(packageInfo);
            }
        }
        return filteredPackages;
    }

    @Override
    protected void save(PackageInfo entity) {
        accessor.save(entity);
    }

    @Override
    public PackageInfo get(PackageInfo entity) {
        return withDefaultResourceType(accessor.find(entity.getVspId(), entity.getVersion()));
    }

    @Override
    public void delete(PackageInfo entity) {
        accessor.delete(entity);
    }

    private static PackageInfo withDefaultResourceType(PackageInfo info) {
        if (info != null && info.getResourceType() == null) {
            info.setResourceType(ResourceTypeEnum.VF.name());
        }
        return info;
    }

    @Mapper
    interface PackageInfoAccessorMapper {

        @DaoFactory
        PackageInfoAccessor dao();
    }

    @Dao
    interface PackageInfoAccessor {

        @Delete
        void delete(PackageInfo entity);

        @Insert(nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
        void save(PackageInfo entity);

        @Select
        PackageInfo find(String vspId, String version);

        @Query("SELECT vsp_id, version, version_id, display_name, vsp_name, vsp_description, vendor_name, category"
            + " , sub_category, vendor_release, package_checksum, package_type, resource_type, models FROM package_details")
        ResultSet listSummaryRows();

        @GetEntity(lenient = true)
        PackageInfo readSummary(Row row);

        default PagingIterable<PackageInfo> listInfo() {
            return listSummaryRows().map(this::readSummary).map(PackageInfoDaoImpl::withDefaultResourceType);
        }
    }
}
