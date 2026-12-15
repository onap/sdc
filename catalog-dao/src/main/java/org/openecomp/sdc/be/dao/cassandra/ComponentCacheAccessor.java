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
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.datastax.oss.driver.api.mapper.annotations.CqlName;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.GetEntity;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import java.util.List;
import org.openecomp.sdc.be.resources.data.ComponentCacheData;

@Dao
public interface ComponentCacheAccessor {

    @Query("SELECT * FROM sdccomponent.componentcache WHERE id IN :ids ALLOW FILTERING")
    PagingIterable<ComponentCacheData> getComponents(@CqlName("ids") List<String> ids);

    @Query("SELECT * FROM sdccomponent.componentcache WHERE id = :id ALLOW FILTERING")
    PagingIterable<ComponentCacheData> getComponent(@CqlName("id") String id);

    @Query("SELECT id,modification_time,type FROM sdccomponent.componentcache ALLOW FILTERING")
    ResultSet selectComponentIdTimeAndType();

    @GetEntity(lenient = true)
    ComponentCacheData mapComponentSummary(Row row);

    default PagingIterable<ComponentCacheData> getAllComponentIdTimeAndType() {
        return selectComponentIdTimeAndType().map(this::mapComponentSummary);
    }

    // @Query("SELECT * FROM sdcartifact.resources LIMIT 2000")

    // PagingIterable<DAOArtifactData> getListOfResources();

    // PagingIterable<DAOArtifactData> getListOfResources(List<String> dids);
}
