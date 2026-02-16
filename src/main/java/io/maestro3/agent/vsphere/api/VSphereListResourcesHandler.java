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

import io.maestro3.agent.api.ApiConstants;
import io.maestro3.agent.vsphere.dao.IInstanceRepository;
import io.maestro3.agent.vsphere.dao.IVSphereDiskRepository;
import io.maestro3.agent.vsphere.dao.IVSphereImageRepository;
import io.maestro3.agent.vsphere.dao.IVSphereRegionRepository;
import io.maestro3.agent.vsphere.dao.IVSphereTenantRepository;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.disk.VSphereDisk;
import io.maestro3.agent.vsphere.model.image.VsphereImage;
import io.maestro3.sdk.v3.core.ActionType;
import io.maestro3.sdk.v3.model.SdkCloud;
import io.maestro3.sdk.v3.model.resource.SdkResource;
import io.maestro3.sdk.v3.model.resource.SdkVSphereResource;
import io.maestro3.sdk.v3.request.resource.ResourceRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;


@Component("VSphereListResourcesHandler")
public class VSphereListResourcesHandler extends AbstractVSphereActionHandler<ResourceRequest, List<SdkResource>> {

    private IVSphereRegionRepository regionRepository;
    private IVSphereTenantRepository tenantRepository;
    private IVSphereDiskRepository diskRepository;
    private IVSphereImageRepository imageRepository;

    @Autowired
    public VSphereListResourcesHandler(IVSphereRegionRepository regionRepository, IVSphereTenantRepository tenantRepository,
                                       IVSphereDiskRepository diskRepository, IVSphereImageRepository imageRepository) {
        super(ResourceRequest.class, ActionType.LIST_RESOURCES);
        this.regionRepository = regionRepository;
        this.diskRepository = diskRepository;
        this.imageRepository = imageRepository;
        this.tenantRepository = tenantRepository;
    }

    @Override
    protected List<SdkResource> handlePayload(ActionType action, ResourceRequest request) {
        String region = request.getRegion();
        VSphere vsphere = regionRepository.findByAliasInCloud(region);
        String tenant = request.getTenantName();
        VSphereTenant vSphereTenant = tenantRepository.findByTenantAliasAndRegionIdInCloud(tenant, vsphere.getId());
        List<VSphereDisk> disks = diskRepository.findByRegionIdAndTenantId(vsphere.getId(), vSphereTenant.getId());
        List<VsphereImage> images = imageRepository.findImageForTenantInRegion(vSphereTenant.getId(), vsphere.getId());
        List<SdkResource> resources = new ArrayList<>();

        addResourcesToResult(region, tenant, resources, disks, ApiConstants.VOLUME, VSphereDisk::getId);
        addResourcesToResult(region, tenant, resources, images, ApiConstants.MACHINE_IMAGES, VsphereImage::getId);
        return resources;
    }

    private <T> void addResourcesToResult(String region, String tenant, List<SdkResource> resources, List<T> models,
                                          String type, Function<T, String> func) {
        for (T obj : models) {
            resources.add(new SdkVSphereResource()
                .setId(func.apply(obj))
                .setCloud(SdkCloud.VSPHERE)
                .setTenant(tenant)
                .setRegion(region)
                .setService(ApiConstants.COMPUTE_SERVICE)
                .setType(type));
        }
    }
}
