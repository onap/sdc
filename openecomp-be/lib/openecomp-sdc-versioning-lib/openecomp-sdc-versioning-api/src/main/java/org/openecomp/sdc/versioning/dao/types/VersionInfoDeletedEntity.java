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
package org.openecomp.sdc.versioning.dao.types;

import com.datastax.oss.driver.api.mapper.annotations.ClusteringColumn;
import com.datastax.oss.driver.api.mapper.annotations.CqlName;
import com.datastax.oss.driver.api.mapper.annotations.Entity;
import com.datastax.oss.driver.api.mapper.annotations.NamingStrategy;
import com.datastax.oss.driver.api.mapper.annotations.PartitionKey;
import com.datastax.oss.driver.api.mapper.entity.naming.NamingConvention;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity(defaultKeyspace = "dox")
@NamingStrategy(convention = NamingConvention.CASE_INSENSITIVE)
@CqlName("version_info_deleted")
@Getter
@Setter
@NoArgsConstructor
public class VersionInfoDeletedEntity {

    @PartitionKey
    @CqlName("entity_type")
    private String entityType;
    @ClusteringColumn
    @CqlName("entity_id")
    private String entityId;
    @CqlName("active_version")
    private Version activeVersion;
    private VersionStatus status;

    private UserCandidateVersion candidate;
    @CqlName("viewable_versions")
    private Set<Version> viewableVersions = new HashSet<>();
    @CqlName("latest_final_version")
    private Version latestFinalVersion;

    public VersionInfoDeletedEntity(String entityType, String entityId) {
        this.entityType = entityType;
        this.entityId = entityId;
    }
}
