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
import com.datastax.oss.driver.api.mapper.annotations.Dao;
import com.datastax.oss.driver.api.mapper.annotations.Insert;
import com.datastax.oss.driver.api.mapper.annotations.Query;
import com.datastax.oss.driver.api.mapper.entity.saving.NullSavingStrategy;
import org.openecomp.sdc.be.resources.data.auditing.AuditingGetUebClusterEvent;
import org.openecomp.sdc.be.resources.data.auditing.AuthEvent;
import org.openecomp.sdc.be.resources.data.auditing.CategoryEvent;
import org.openecomp.sdc.be.resources.data.auditing.DistributionDeployEvent;
import org.openecomp.sdc.be.resources.data.auditing.DistributionDownloadEvent;
import org.openecomp.sdc.be.resources.data.auditing.DistributionEngineEvent;
import org.openecomp.sdc.be.resources.data.auditing.DistributionNotificationEvent;
import org.openecomp.sdc.be.resources.data.auditing.DistributionStatusEvent;
import org.openecomp.sdc.be.resources.data.auditing.EcompOperationalEnvironmentEvent;
import org.openecomp.sdc.be.resources.data.auditing.ExternalApiEvent;
import org.openecomp.sdc.be.resources.data.auditing.GetCategoryHierarchyEvent;
import org.openecomp.sdc.be.resources.data.auditing.GetUsersListEvent;
import org.openecomp.sdc.be.resources.data.auditing.ResourceAdminEvent;
import org.openecomp.sdc.be.resources.data.auditing.UserAccessEvent;
import org.openecomp.sdc.be.resources.data.auditing.UserAdminEvent;

@Dao
public interface AuditAccessor {

    // ***** distributionstatusevent table
    @Query("SELECT * FROM sdcaudit.distributionstatusevent WHERE DID = :did")
    PagingIterable<DistributionStatusEvent> getListOfDistributionStatuses(String did);

    // ***** resourceadminevent table
    @Query("SELECT * FROM sdcaudit.resourceadminevent WHERE SERVICE_INSTANCE_ID = :serviceinstanceid AND ACTION = 'DRequest' ALLOW FILTERING")
    PagingIterable<ResourceAdminEvent> getServiceDistributionStatus(String serviceinstanceid);

    @Query("SELECT * FROM sdcaudit.resourceadminevent WHERE SERVICE_INSTANCE_ID = :serviceinstanceid ")
    PagingIterable<ResourceAdminEvent> getByServiceInstanceId(String serviceinstanceid);

    @Query("SELECT * FROM sdcaudit.resourceadminevent WHERE SERVICE_INSTANCE_ID = :serviceinstanceid AND PREV_VERSION = :prevversion ALLOW FILTERING")
    PagingIterable<ResourceAdminEvent> getAuditByServiceIdAndPrevVersion(String serviceinstanceid,
                                                                 String prevversion);

    @Query("SELECT * FROM sdcaudit.resourceadminevent WHERE DID = :did AND ACTION = :action ALLOW FILTERING")
    PagingIterable<ResourceAdminEvent> getDistributionRequest(String did, String action);

    @Query("SELECT * FROM sdcaudit.resourceadminevent WHERE SERVICE_INSTANCE_ID = :serviceinstanceid AND CURR_VERSION = :currversion ALLOW FILTERING")
    PagingIterable<ResourceAdminEvent> getAuditByServiceIdAndCurrVersion(String serviceinstanceid,
                                                                 String currversion);

    @Query("SELECT * FROM sdcaudit.resourceadminevent WHERE SERVICE_INSTANCE_ID = :serviceinstanceid AND ACTION = 'ArchiveComponent' ALLOW FILTERING")
    PagingIterable<ResourceAdminEvent> getArchiveAuditByServiceInstanceId(String serviceinstanceid);

    @Query("SELECT * FROM sdcaudit.resourceadminevent WHERE SERVICE_INSTANCE_ID = :serviceinstanceid AND ACTION = 'RestoreComponent' ALLOW FILTERING")
    PagingIterable<ResourceAdminEvent> getRestoreAuditByServiceInstanceId(String serviceinstanceid);

    // ***** distributiondeployevent table
    @Query("SELECT * FROM sdcaudit.distributiondeployevent WHERE SERVICE_INSTANCE_ID = :serviceinstanceid AND ACTION = 'DResult' ALLOW FILTERING")
    PagingIterable<DistributionDeployEvent> getServiceDistributionDeploy(String serviceinstanceid);

    @Query("SELECT * FROM sdcaudit.distributiondeployevent WHERE DID = :did AND ACTION = :action AND STATUS = :status ALLOW FILTERING")
    PagingIterable<DistributionDeployEvent> getDistributionDeployByStatus(String did, String action,
                                                                  String status);

    // ***** distributionnotificationevent table
    @Query("SELECT * FROM sdcaudit.distributionnotificationevent WHERE SERVICE_INSTANCE_ID = :serviceinstanceid AND ACTION = 'DNotify' ALLOW FILTERING")
    PagingIterable<DistributionNotificationEvent> getServiceDistributionNotify(String serviceinstanceid);

    @Query("SELECT * FROM sdcaudit.distributionnotificationevent WHERE DID = :did AND ACTION = :action ALLOW FILTERING")
    PagingIterable<DistributionNotificationEvent> getDistributionNotify(String did, String action);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(AuditingGetUebClusterEvent event);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(AuthEvent event);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(CategoryEvent event);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(DistributionDeployEvent event);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(DistributionDownloadEvent event);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(DistributionEngineEvent event);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(DistributionNotificationEvent event);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(DistributionStatusEvent event);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(EcompOperationalEnvironmentEvent event);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(ExternalApiEvent event);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(GetCategoryHierarchyEvent event);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(GetUsersListEvent event);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(ResourceAdminEvent event);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(UserAccessEvent event);

    @Insert(nullSavingStrategy = NullSavingStrategy.DO_NOT_SET)
    void save(UserAdminEvent event);
}
