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
import io.maestro3.agent.util.TagUtils;
import io.maestro3.agent.vsphere.dao.IInstanceRepository;
import io.maestro3.agent.vsphere.dao.IVSphereRegionRepository;
import io.maestro3.agent.vsphere.dao.IVSphereTenantRepository;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;
import io.maestro3.agent.vsphere.service.IVSphereTagsService;
import io.maestro3.agent.vsphere.service.IVSphereVirtualizationService;
import io.maestro3.sdk.v3.core.ActionType;
import io.maestro3.sdk.v3.model.instance.SdkInstanceState;
import io.maestro3.sdk.v3.model.instance.SdkResourceTagDto;
import io.maestro3.sdk.v3.request.tag.UpdateTagsRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;


@Component
public class VSphereUpdateTagsHandler extends AbstractVSphereActionHandler<UpdateTagsRequest, List<SdkResourceTagDto>> {

    private IInstanceRepository vmRepository;
    private IVSphereRegionRepository regionRepository;
    private IVSphereTenantRepository tenantRepository;
    private IVSphereTagsService tagsService;
    protected IVSphereVirtualizationService virtualizationService;

    @Autowired
    public VSphereUpdateTagsHandler(IVSphereVirtualizationService virtualizationService, IInstanceRepository vmRepository,
                                    IVSphereRegionRepository regionRepository, IVSphereTenantRepository tenantRepository,
                                    IVSphereTagsService tagsService) {
        super(UpdateTagsRequest.class, ActionType.UPDATE_TAGS);
        this.virtualizationService = virtualizationService;
        this.vmRepository = vmRepository;
        this.regionRepository = regionRepository;
        this.tenantRepository = tenantRepository;
        this.tagsService = tagsService;
    }

    @Override
    protected List<SdkResourceTagDto> handlePayload(ActionType action, UpdateTagsRequest request) {
        String regionAlias = request.getRegion();
        VSphere region = regionRepository.findByAliasInCloud(regionAlias);
        String tenantAlias = request.getTenantName();
        VSphereTenant tenant = tenantRepository.findByTenantAliasAndRegionIdInCloud(tenantAlias, region.getId());
        VSphereVM vm = vmRepository.findById(request.getInstanceId())
            .orElseThrow(() -> new ReadableAgentException("VM with id: " + request.getInstanceId() + " was not found"));
        if (vm.getState() == SdkInstanceState.STARTING || vm.getState() == SdkInstanceState.SHUTTING_DOWN) {
            throw new ReadableAgentException("VM with id: " + request.getInstanceId() + " is in a transitional state, " +
                "tags can not be modified now");
        }


        tagsService.updateTags(tenant, region, vm, request.getTags());
        return TagUtils.convertResourceTagToSdkResourceTagDto(vm.getTags());
    }
}
