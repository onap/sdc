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

package org.openecomp.sdc.asdctool.migration.scanner;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ClassScanner {

    public <T> List<T> getAllClassesOfType(Path classesRoot, String basePackage, Class<T> type)
        throws IOException, ReflectiveOperationException {
        Path packageDirectory = classesRoot.resolve(basePackage.replace('.', '/'));
        if (Files.notExists(packageDirectory)) {
            return List.of();
        }

        List<T> instances = new ArrayList<>();
        try (var files = Files.walk(packageDirectory)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".class")).toList()) {
                String relativePath = classesRoot.relativize(file).toString();
                String className = relativePath.substring(0, relativePath.length() - ".class".length()).replace(File.separatorChar, '.');
                Class<?> candidate = Class.forName(className, false, type.getClassLoader());
                if (type.isAssignableFrom(candidate) && !Modifier.isAbstract(candidate.getModifiers())
                    && !candidate.isEnum() && !candidate.isAnonymousClass()) {
                    instances.add(candidate.asSubclass(type).getDeclaredConstructor().newInstance());
                }
            }
        }
        return instances;
    }
}
