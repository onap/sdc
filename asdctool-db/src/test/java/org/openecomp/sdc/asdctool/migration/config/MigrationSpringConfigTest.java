/*-
 * ============LICENSE_START=======================================================
 * SDC
 * ================================================================================
 * Copyright (C) 2019 AT&T Intellectual Property. All rights reserved.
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

package org.openecomp.sdc.asdctool.migration.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.datastax.driver.core.ResultSet;
import com.datastax.driver.core.Row;
import com.datastax.driver.core.Session;
import com.datastax.driver.mapping.Mapper;
import com.datastax.driver.mapping.MappingManager;
import fj.data.Either;
import java.util.List;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.junit.jupiter.api.Test;
import org.openecomp.sdc.asdctool.migration.dao.MigrationTasksAccessor;
import org.openecomp.sdc.asdctool.migration.resolver.MigrationResolver;
import org.openecomp.sdc.asdctool.migration.tasks.TestMigrationStages;
import org.openecomp.sdc.be.dao.cassandra.CassandraClient;
import org.openecomp.sdc.be.resources.data.MigrationTaskEntry;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class MigrationSpringConfigTest {

    @Test
    void discoversMigrationStagesInExecutionOrder() {
        var cassandraClient = mock(CassandraClient.class);
        var mappingManager = mock(MappingManager.class);
        var accessor = mock(MigrationTasksAccessor.class);
        @SuppressWarnings("unchecked")
        Mapper<MigrationTaskEntry> mapper = mock(Mapper.class);
        var majorVersion = mock(Row.class);
        var majorVersions = mock(ResultSet.class);

        when(majorVersion.getLong(0)).thenReturn(1708L);
        when(majorVersions.all()).thenReturn(List.of(majorVersion));
        when(accessor.getLatestMajorVersion()).thenReturn(majorVersions);
        when(accessor.getLatestMinorVersion(1708L)).thenReturn(mock(ResultSet.class));
        when(mappingManager.createAccessor(MigrationTasksAccessor.class)).thenReturn(accessor);
        when(mappingManager.mapper(MigrationTaskEntry.class)).thenReturn(mapper);
        when(cassandraClient.isConnected()).thenReturn(true);
        when(cassandraClient.connect("sdcrepository")).thenReturn(Either.left(ImmutablePair.of(mock(Session.class), mappingManager)));

        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(MigrationSpringConfig.class);
            context.addBeanFactoryPostProcessor(factory -> factory.registerSingleton("cassandra-client", cassandraClient));
            context.refresh();

            assertThat(context.getBeanDefinitionNames()).contains("cassandra-client", "sdc-migration-tool",
                "spring-migrations-resolver", "sdc-repo-service", "sdc-migration-tasks-cassandra-dao");
            assertThat(context.getBeansOfType(TestMigrationStages.Unrelated.class)).isEmpty();
            assertThat(context.getBean(MigrationResolver.class).resolveMigrations())
                .containsSubsequence(context.getBean(TestMigrationStages.Versioned.class), context.getBean(TestMigrationStages.After.class));
        }
    }
}
