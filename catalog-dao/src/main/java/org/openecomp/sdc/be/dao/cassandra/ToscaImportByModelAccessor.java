/*
 * ============LICENSE_START=======================================================
 *  Copyright (C) 2021 Nordix Foundation
 *  ================================================================================
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 *  SPDX-License-Identifier: Apache-2.0
 *  ============LICENSE_END=========================================================
 */

package org.openecomp.sdc.be.dao.cassandra;

import com.datastax.oss.driver.api.core.PagingIterable;
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.Delete;
import com.datastax.oss.driver.api.mapper.annotations.Insert;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import org.openecomp.sdc.be.data.model.ToscaImportByModel;

@Dao
public interface ToscaImportByModelAccessor {

    @Query("SELECT * FROM sdcartifact.tosca_import_by_model WHERE model_id = :modelid")
    PagingIterable<ToscaImportByModel> findAllByModel(String modelid);

    @Insert(nullSavingStrategy = NullSavingStrategy.SET_TO_NULL)
    void save(ToscaImportByModel value);

    @Delete(entityClass = ToscaImportByModel.class)
    void delete(String modelId, String fullPath);
}
