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
package org.openecomp.sdc.be.resources.data;

import static com.datastax.oss.driver.api.mapper.entity.naming.NamingConvention.CASE_INSENSITIVE;

import com.datastax.oss.driver.api.mapper.annotations.CqlName;
import com.datastax.oss.driver.api.mapper.annotations.Entity;
import com.datastax.oss.driver.api.mapper.annotations.NamingStrategy;
import com.datastax.oss.driver.api.mapper.annotations.PartitionKey;
import com.datastax.oss.driver.api.mapper.annotations.Transient;
import java.nio.ByteBuffer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@NoArgsConstructor
@Entity
@NamingStrategy(convention = CASE_INSENSITIVE)
@CqlName("resources")
public class DAOArtifactData {

    public static final String RRESOURCE_ID_FIELD = "resourceId";
    public static final String SERVICE_NAME_FIELD = "serviceName";
    public static final String SERVICE_VERSION_FIELD = "serviceVersion";
    public static final String ARTIFACT_NAME_FIELD = "artifactName";
    public static final String delim = ":";
    @PartitionKey
    @CqlName("id")
    @Setter
    private String id;
    /*
     * Base64 encoded Artifact file data
     */
    private ByteBuffer data;

    public DAOArtifactData(String id) {
        this.id = id;
    }

    public DAOArtifactData(String artifactId, byte[] data) {
        super();
        this.id = artifactId;
        if (data != null) {
            this.data = ByteBuffer.wrap(data.clone());
            // this.data = data.clone();
        }
    }

    @Transient
    public byte[] getDataAsArray() {
        if (data == null) {
            return null;
        }
        var bytes = new byte[data.remaining()];
        data.duplicate().get(bytes);
        return bytes;
    }

    public void setDataAsArray(byte[] data) {
        if (data != null) {
            // this.data = data.clone();
            this.data = ByteBuffer.wrap(data.clone());
        }
    }

    public void setData(ByteBuffer data) {
        if (data != null) {
            // this.data = data.clone();
            this.data = data.duplicate();
        }
    }
}
