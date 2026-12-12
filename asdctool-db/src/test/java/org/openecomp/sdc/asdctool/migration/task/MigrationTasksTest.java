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

package org.openecomp.sdc.asdctool.migration.task;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang.StringUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openecomp.sdc.asdctool.migration.core.DBVersion;
import org.openecomp.sdc.asdctool.migration.core.task.IMigrationStage;
import org.openecomp.sdc.asdctool.migration.core.task.Migration;
import org.openecomp.sdc.asdctool.migration.scanner.ClassScanner;
import org.openecomp.sdc.asdctool.migration.tasks.TestMigrationStages;

public class MigrationTasksTest {

    public static final String MIGRATIONS_BASE_PACKAGE = "org.openecomp.sdc.asdctool.migration.tasks";
    private List<Migration> migrations;

    @BeforeEach
    public void setUp() throws Exception {
        Path productionClasses = Path.of(Migration.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        migrations = new ClassScanner().getAllClassesOfType(productionClasses, MIGRATIONS_BASE_PACKAGE, Migration.class);
    }

    @Test
    void scansOnlyTheSelectedClassesDirectory(@TempDir Path classesRoot) throws Exception {
        var scanner = new ClassScanner();
        String resource = TestMigrationStages.After.class.getName().replace('.', '/') + ".class";
        Path destination = classesRoot.resolve(resource);
        Files.createDirectories(destination.getParent());
        try (var bytecode = TestMigrationStages.After.class.getResourceAsStream("/" + resource)) {
            Files.copy(bytecode, destination);
        }

        // The test classpath supplies both fixture stages, but this root contains only the post-migration.
        var stages = scanner.getAllClassesOfType(classesRoot, MIGRATIONS_BASE_PACKAGE, IMigrationStage.class);
        Assertions.assertEquals(List.of(TestMigrationStages.After.class), stages.stream().map(Object::getClass).toList());
    }

    @Test
    public void testNoTasksWithSameVersion() throws Exception {
        Map<DBVersion, List<Migration>> migrationsByVersion = migrations.stream().collect(Collectors.groupingBy(Migration::getVersion));
        migrationsByVersion.forEach((version, migrations) -> {
            if (migrations.size() > 1) {
                System.out.println(
                    String.format("the following migration tasks have the same version %s. versions must be unique", version.toString()));
                Assertions.fail(String.format("migration tasks %s has same version %s. migration tasks versions must be unique.",
                    getMigrationsNameAsString(migrations), version.toString()));
            }
        });
    }

    @Test
    public void testNoTaskWithVersionGreaterThanCurrentVersion() throws Exception {
        Set<Migration> migrationsWithVersionsGreaterThanCurrent = migrations.stream()
            .filter(mig -> mig.getVersion().compareTo(DBVersion.DEFAULT_VERSION) > 0)
            .collect(Collectors.toSet());

        if (!migrationsWithVersionsGreaterThanCurrent.isEmpty()) {
            Assertions.fail(String.format(
                "migrations tasks %s have version which is greater than DBVersion.DEFAULT_VERSION %s. did you forget to update current version?",
                getMigrationsNameAsString(migrationsWithVersionsGreaterThanCurrent),
                DBVersion.DEFAULT_VERSION.toString()));
        }
    }

    private String getMigrationsNameAsString(Collection<Migration> migrations) {
        return StringUtils.join(migrations.stream().map(mig -> mig.getClass().getName()).collect(Collectors.toList()), ",");
    }
}
