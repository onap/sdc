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
package org.openecomp.sdc.vendorsoftwareproduct.dao.type;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.openecomp.core.utilities.json.JsonUtil;
import org.openecomp.sdc.vendorsoftwareproduct.types.composition.CompositionEntityId;
import org.openecomp.sdc.vendorsoftwareproduct.types.composition.CompositionEntityType;
import org.openecomp.sdc.vendorsoftwareproduct.types.composition.Nic;
import org.openecomp.sdc.versioning.dao.types.Version;

@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
public class NicEntity implements CompositionEntity {

    private static final String ENTITY_TYPE = "Vendor Software Product NIC";
    private String vspId;

    private Version version;
    private String componentId;
    private String id;
    private String compositionData;
    private String questionnaireData;

    /**
     * Instantiates a new Nic entity.
     *
     * @param vspId       the vsp id
     * @param version     the version
     * @param componentId the component id
     * @param id          the id
     */
    public NicEntity(String vspId, Version version, String componentId, String id) {
        this.vspId = vspId;
        this.version = version;
        this.componentId = componentId;
        this.id = id;
    }

    @Override
    public CompositionEntityType getType() {
        return CompositionEntityType.nic;
    }

    @Override
    public CompositionEntityId getCompositionEntityId() {
        return new CompositionEntityId(getId(), new CompositionEntityId(getComponentId(), new CompositionEntityId(getVspId(), null)));
    }

    @Override
    public String getEntityType() {
        return ENTITY_TYPE;
    }

    @Override
    public String getFirstClassCitizenId() {
        return getVspId();
    }

    public Nic getNicCompositionData() {
        return compositionData == null ? null : JsonUtil.json2Object(compositionData, Nic.class);
    }

    public void setNicCompositionData(Nic nic) {
        this.compositionData = nic == null ? null : JsonUtil.object2Json(nic);
    }
}
