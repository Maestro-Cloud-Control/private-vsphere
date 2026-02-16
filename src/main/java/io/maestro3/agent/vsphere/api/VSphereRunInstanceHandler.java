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
import io.maestro3.agent.vsphere.model.VSphereShape;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;
import io.maestro3.agent.vsphere.service.IVSphereVirtualizationService;
import io.maestro3.agent.vsphere.utils.SdkConversionUtils;
import io.maestro3.sdk.v3.core.ActionType;
import io.maestro3.sdk.v3.model.instance.SdkInstances;
import io.maestro3.sdk.v3.request.instance.RunInstanceRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;


@Component("VSphereRunInstanceHandler")
public class VSphereRunInstanceHandler extends AbstractVSphereActionHandler<RunInstanceRequest, SdkInstances> {

    private IVSphereVirtualizationService virtualizationService;
    private IVSphereRegionRepository regionRepository;
    private IVSphereTenantRepository tenantRepository;
    private IInstanceRepository instanceRepository;

    @Autowired
    public VSphereRunInstanceHandler(IVSphereVirtualizationService virtualizationService,
                                     IVSphereRegionRepository regionRepository,
                                     IVSphereTenantRepository tenantRepository,
                                     IInstanceRepository instanceRepository) {
        super(RunInstanceRequest.class, ActionType.RUN_INSTANCE);
        this.virtualizationService = virtualizationService;
        this.instanceRepository = instanceRepository;
        this.regionRepository = regionRepository;
        this.tenantRepository = tenantRepository;
    }

    @Override
    protected SdkInstances handlePayload(ActionType action, RunInstanceRequest request) {
        String region = request.getRegion();
        VSphere vSphere = regionRepository.findByAliasInCloud(region);
        String tenantAlias = request.getTenantName();
        VSphereTenant tenant = tenantRepository.findByTenantAliasAndRegionIdInCloud(tenantAlias, vSphere.getId());
        if (tenant == null){
            throw new ReadableAgentException("Tenant not found by alias %s", tenantAlias);
        }
        List<VSphereShape> allowedShapes = vSphere.getAllowedShapes();
        if (allowedShapes != null) {
            VSphereShape vmwareShape = vSphere.resolveShapeByName(request.getShape());
            if (vmwareShape == null) {
                throw new ReadableAgentException("Shape " + request.getShape() + " is not allowed for tenant " + tenantAlias);
            }
        }
        VSphereVM existingVm = instanceRepository.findByRegionIdAndTenantIdAndName(
            vSphere.getId(), tenant.getId(), request.getInstanceName());
        if (existingVm != null){
            throw new ReadableAgentException("Instance '%s(%s)' already exists in region %s", request.getInstanceName(),
                existingVm.getId(), vSphere.getRegionAlias());
        }
        VSphereVM vm = virtualizationService.run(vSphere, tenant, request);
        return SdkConversionUtils.convertToInstances(vSphere, tenant, vm, request);
    }
}
