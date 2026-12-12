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

package org.openecomp.sdc.asdctool.configuration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigurationUploaderTest {

    @Test
    void testUploadConfigurationFiles(@TempDir Path appConfigDir) throws IOException {
        Files.writeString(appConfigDir.resolve("configuration.yaml"), "artifactGeneratorConfig: Artifact-Generator.properties");

        ConfigurationUploader.uploadConfigurationFiles(appConfigDir.toString());

        assertEquals(appConfigDir.toString(), System.getProperty("config.home"));
        assertEquals(appConfigDir.resolve("Artifact-Generator.properties").toString(), System.getProperty("artifactgenerator.config"));
    }
}
