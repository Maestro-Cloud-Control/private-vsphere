/*
 * Copyright 2023 Maestro Cloud Control LLC
 *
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
 *
 */

package io.maestro3.agent.vsphere.api;

import io.maestro3.agent.vsphere.dao.IInstanceRepository;
import io.maestro3.agent.vsphere.dao.IVSphereRegionRepository;
import io.maestro3.agent.vsphere.dao.IVSphereTenantRepository;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;
import io.maestro3.agent.vsphere.service.IVSphereVirtualizationService;
import io.maestro3.sdk.v3.core.ActionType;
import io.maestro3.sdk.v3.request.instance.TerminateInstanceRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;


@Component("VSphereTerminateInstanceHandler")
public class VSphereTerminateInstanceHandler extends AbstractVSphereInstanceActionHandler<TerminateInstanceRequest> {

    @Autowired
    public VSphereTerminateInstanceHandler(IVSphereVirtualizationService virtualizationService, IInstanceRepository vmRepository,
                                           IVSphereRegionRepository regionRepository, IVSphereTenantRepository tenantRepository) {
        super(virtualizationService, vmRepository, regionRepository, tenantRepository, ActionType.TERMINATE_INSTANCE,
            TerminateInstanceRequest.class);
    }

    @Override
    protected void doAction(VSphere region, VSphereTenant tenant, VSphereVM vm) {
        virtualizationService.terminate(region, tenant, vm);
    }
}
