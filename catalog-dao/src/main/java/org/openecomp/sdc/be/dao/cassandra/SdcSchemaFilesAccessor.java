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
package org.openecomp.sdc.be.dao.cassandra;

import com.datastax.oss.driver.api.core.PagingIterable;
import com.datastax.oss.driver.api.core.cql.BoundStatementBuilder;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.Delete;
import com.datastax.oss.driver.api.mapper.annotations.Insert;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.annotations.Select;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import java.util.Date;
import java.util.function.UnaryOperator;
import org.openecomp.sdc.be.resources.data.SdcSchemaFilesData;

@Dao
public interface SdcSchemaFilesAccessor {

    @Query("SELECT * FROM sdcartifact.sdcschemafiles WHERE SDCRELEASENUM = :sdcreleasenum AND CONFORMANCELEVEL = :conformancelevel ORDER BY timestamp DESC")
    PagingIterable<SdcSchemaFilesData> getSpecificSdcSchemaFiles(String sdcreleasenum,
                                                         String conformancelevel);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(SdcSchemaFilesData value);

    @Select
    SdcSchemaFilesData get(String sdcReleaseNum, String conformanceLevel, Date timestamp, UnaryOperator<BoundStatementBuilder> attributes);

    @Delete(entityClass = SdcSchemaFilesData.class)
    void delete(String sdcReleaseNum, String conformanceLevel, Date timestamp);
}
