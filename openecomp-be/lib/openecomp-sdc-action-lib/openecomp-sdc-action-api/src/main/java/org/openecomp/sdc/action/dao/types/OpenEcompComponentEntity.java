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
package org.openecomp.sdc.action.dao.types;

import com.datastax.oss.driver.api.mapper.annotations.CqlName;
import com.datastax.oss.driver.api.mapper.annotations.Entity;
import com.datastax.oss.driver.api.mapper.annotations.PartitionKey;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.openecomp.sdc.action.types.OpenEcompComponent;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity(defaultKeyspace = "dox")
@CqlName("ecompcomponent")
public class OpenEcompComponentEntity {

    @PartitionKey
    @CqlName("id")
    private String id;
    @CqlName("name")
    private String name;

    /**
     * To dto OPENECOMP component.
     *
     * @return the OPENECOMP component
     */
    public OpenEcompComponent toDto() {
        OpenEcompComponent destination = new OpenEcompComponent();
        destination.setId(this.getId());
        destination.setName(this.getName());
        return destination;
    }
}
