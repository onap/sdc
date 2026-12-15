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

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.PagingIterable;
import com.datastax.oss.driver.api.core.type.codec.ExtraTypeCodecs;
import com.datastax.oss.driver.api.core.type.codec.registry.MutableCodecRegistry;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.annotations.StatementAttributes;
import java.util.Collection;
import org.openecomp.core.nosqldb.api.NoSqlDb;
import org.openecomp.core.nosqldb.factory.NoSqlDbFactory;
import org.openecomp.sdc.versioning.dao.VersionInfoDao;
import org.openecomp.sdc.versioning.dao.VersionInfoDaoFactory;
import org.openecomp.sdc.versioning.dao.types.VersionInfoEntity;
import org.openecomp.sdc.versioning.dao.types.VersionStatus;

public class VersionInfoCassandraLoader {

    private static NoSqlDb noSqlDb = NoSqlDbFactory.getInstance().createInterface();
    private static final VersionInfoAccessor accessor;

    static {
        CqlSession session = noSqlDb.getSession();
        ((MutableCodecRegistry) session.getContext().getCodecRegistry()).register(ExtraTypeCodecs.enumNamesOf(VersionStatus.class));
        accessor = new VersionInfoCassandraLoader_VersionInfoAccessorMapperBuilder(session).build().dao();
    }
    private static VersionInfoDao versionInfoDao = VersionInfoDaoFactory.getInstance().createInterface();

    public void insertVersionInfo(VersionInfoEntity versionInfoEntity) {
        versionInfoDao.create(versionInfoEntity);
    }

    public Collection<VersionInfoEntity> list() {
        return accessor.getAll().all();
    }

    @Mapper
    interface VersionInfoAccessorMapper {

        @DaoFactory
        VersionInfoAccessor dao();
    }

    @Dao
    interface VersionInfoAccessor {

        @Query("select * from dox.version_info ")
        @StatementAttributes(pageSize = 400)
        PagingIterable<VersionInfoEntity> getAll();
    }
}
