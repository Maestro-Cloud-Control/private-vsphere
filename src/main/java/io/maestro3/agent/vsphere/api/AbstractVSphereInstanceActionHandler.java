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

import io.maestro3.agent.exception.ReadableAgentException;
import io.maestro3.agent.vsphere.dao.IInstanceRepository;
import io.maestro3.agent.vsphere.dao.IVSphereRegionRepository;
import io.maestro3.agent.vsphere.dao.IVSphereTenantRepository;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;
import io.maestro3.agent.vsphere.service.IVSphereVirtualizationService;
import io.maestro3.agent.vsphere.utils.SdkConversionUtils;
import io.maestro3.sdk.v3.core.ActionType;
import io.maestro3.sdk.v3.model.instance.SdkInstances;
import io.maestro3.sdk.v3.request.instance.InstanceActionRequest;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Collections;


public abstract class AbstractVSphereInstanceActionHandler<T extends InstanceActionRequest>
    extends AbstractVSphereActionHandler<T, SdkInstances> {

    private IInstanceRepository vmRepository;
    private IVSphereRegionRepository regionRepository;
    private IVSphereTenantRepository tenantRepository;
    protected IVSphereVirtualizationService virtualizationService;

    @Autowired
    public AbstractVSphereInstanceActionHandler(IVSphereVirtualizationService virtualizationService, IInstanceRepository vmRepository,
                                                IVSphereRegionRepository regionRepository, IVSphereTenantRepository tenantRepository,
                                                ActionType actionType, Class<T> requestClass) {
        super(requestClass, actionType);
        this.virtualizationService = virtualizationService;
        this.vmRepository = vmRepository;
        this.regionRepository = regionRepository;
        this.tenantRepository = tenantRepository;
    }

    protected abstract void doAction(VSphere sphere, VSphereTenant tenant, VSphereVM vm);

    @Override
    protected SdkInstances handlePayload(ActionType action, T request) {
        String regionAlias = request.getRegion();
        VSphere region = regionRepository.findByAliasInCloud(regionAlias);
        String tenantAlias = request.getTenantName();
        VSphereTenant tenant = tenantRepository.findByTenantAliasAndRegionIdInCloud(tenantAlias, region.getId());
        VSphereVM vm = vmRepository.findById(request.getInstanceId())
            .orElseThrow(() -> new ReadableAgentException("VM with id: " + request.getInstanceId() + " was not found"));
        doAction(region, tenant, vm);
        return new SdkInstances(Collections.singletonList(SdkConversionUtils.convertInstance(region, tenant, vm)));
    }

}
