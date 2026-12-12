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

package org.openecomp.sdc.asdctool.migration.tasks;

import java.math.BigInteger;
import org.openecomp.sdc.asdctool.migration.core.DBVersion;
import org.openecomp.sdc.asdctool.migration.core.task.Migration;
import org.openecomp.sdc.asdctool.migration.core.task.MigrationResult;
import org.openecomp.sdc.asdctool.migration.core.task.PostMigration;
import org.springframework.stereotype.Component;

public class TestMigrationStages {

    @Component("contextTestMigration")
    public static class Versioned implements Migration {

        @Override
        public String description() {
            return "Versioned test migration";
        }

        @Override
        public DBVersion getVersion() {
            return DBVersion.from(BigInteger.valueOf(1709), BigInteger.ZERO);
        }

        @Override
        public MigrationResult migrate() {
            return MigrationResult.success();
        }
    }

    @Component("contextTestPostMigration")
    public static class After implements PostMigration {

        @Override
        public String description() {
            return "Test post-migration";
        }

        @Override
        public MigrationResult migrate() {
            return MigrationResult.success();
        }
    }

    @Component
    public static class Unrelated {
    }
}
