/*
 * -
 *  ============LICENSE_START=======================================================
 *  Copyright (C) 2022 Nordix Foundation.
 *  ================================================================================
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 *  SPDX-License-Identifier: Apache-2.0
 *  ============LICENSE_END=========================================================
 */

package org.openecomp.sdc.vendorsoftwareproduct.dao;

import com.datastax.oss.driver.api.core.PagingIterable;
import com.datastax.oss.driver.api.mapper.annotations.CqlName;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.Insert;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import java.util.UUID;
import org.openecomp.sdc.vendorsoftwareproduct.dao.type.VspUploadStatusRecord;

/**
 * Cassandra accessor for the {@link VspUploadStatusRecord}
 */
@Dao
public interface VspUploadStatusRecordAccessor {

    @Query("SELECT * FROM vsp_upload_status WHERE vsp_id = :vsp_id AND vsp_version_id = :vsp_version_id")
    PagingIterable<VspUploadStatusRecord> findAllByVspIdAndVspVersionId(@CqlName("vsp_id") final String vspId, @CqlName("vsp_version_id") final String vspVersionId);
    @Query("SELECT * FROM vsp_upload_status WHERE vsp_id = :vsp_id AND vsp_version_id = :vsp_version_id AND is_complete = FALSE")
    PagingIterable<VspUploadStatusRecord> findAllIncomplete(@CqlName("vsp_id") final String vspId, @CqlName("vsp_version_id") final String vspVersionId);
    @Query("SELECT * FROM vsp_upload_status WHERE vsp_id = :vsp_id AND vsp_version_id = :vsp_version_id AND lock_id = :lock_id")
    PagingIterable<VspUploadStatusRecord> findByVspIdAndVersionIdAndLockId(@CqlName("vsp_id") final String vspId, @CqlName("vsp_version_id") final String vspVersionId, @CqlName("lock_id") final UUID lockId);
    @Insert(nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
    void save(VspUploadStatusRecord record);

    @Mapper(builderName = "org.openecomp.sdc.vendorsoftwareproduct.dao.VspUploadStatusRecordAccessorMapperBuilder")
    interface VspUploadStatusRecordAccessorMapper {

        @DaoFactory
        VspUploadStatusRecordAccessor dao();
    }

}
