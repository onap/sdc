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

import com.datastax.oss.driver.api.core.CqlIdentifier;
import com.datastax.oss.driver.api.mapper.annotations.DaoFactory;
import com.datastax.oss.driver.api.mapper.annotations.DaoKeyspace;
import com.datastax.oss.driver.api.mapper.annotations.Mapper;

@Mapper
public interface CatalogMapper {

    @DaoFactory
    ArtifactAccessor artifacts(@DaoKeyspace CqlIdentifier keyspace);

    @DaoFactory
    AuditAccessor audit(@DaoKeyspace CqlIdentifier keyspace);

    @DaoFactory
    ConsumerEventAccessor consumerEvents(@DaoKeyspace CqlIdentifier keyspace);

    @DaoFactory
    FeatureToggleAccessor featureToggles(@DaoKeyspace CqlIdentifier keyspace);

    @DaoFactory
    OperationalEnvironmentsAccessor operationalEnvironments(@DaoKeyspace CqlIdentifier keyspace);

    @DaoFactory
    SdcSchemaFilesAccessor schemaFiles(@DaoKeyspace CqlIdentifier keyspace);

    @DaoFactory
    ToscaImportByModelAccessor toscaImports(@DaoKeyspace CqlIdentifier keyspace);

    @DaoFactory
    MigrationTasksAccessor migrationTasks(@DaoKeyspace CqlIdentifier keyspace);
}
