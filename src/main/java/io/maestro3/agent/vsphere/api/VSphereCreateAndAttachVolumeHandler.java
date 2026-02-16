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

import io.maestro3.agent.cadf.ICadfAuditEventSender;
import io.maestro3.agent.exception.ReadableAgentException;
import io.maestro3.agent.vsphere.dao.IInstanceRepository;
import io.maestro3.agent.vsphere.dao.IVSphereDiskRepository;
import io.maestro3.agent.vsphere.dao.IVSphereRegionRepository;
import io.maestro3.agent.vsphere.dao.IVSphereTenantRepository;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.disk.VSphereDisk;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;
import io.maestro3.agent.vsphere.service.IVSphereVirtualizationService;
import io.maestro3.agent.vsphere.utils.SdkConversionUtils;
import io.maestro3.agent.vsphere.utils.VSphereCadfUtils;
import io.maestro3.sdk.v3.core.ActionType;
import io.maestro3.sdk.v3.model.SdkCloud;
import io.maestro3.sdk.v3.model.audit.AuditEventGroupType;
import io.maestro3.sdk.v3.model.instance.SdkVolume;
import io.maestro3.sdk.v3.request.volume.CreateAndAttachVolumeRequest;
import io.maestro3.cadf.model.CadfAuditEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;


@Component("VSphereCreateAndAttachVolumeHandler")
public class VSphereCreateAndAttachVolumeHandler extends AbstractVSphereActionHandler<CreateAndAttachVolumeRequest, List<SdkVolume>> {

    private IVSphereVirtualizationService virtualizationService;
    private IVSphereRegionRepository regionRepository;
    private IVSphereTenantRepository tenantRepository;
    private IInstanceRepository vmRepository;
    private IVSphereDiskRepository diskRepository;
    private ICadfAuditEventSender sender;

    @Autowired
    public VSphereCreateAndAttachVolumeHandler(IVSphereVirtualizationService virtualizationService,
                                               IVSphereRegionRepository regionRepository,
                                               IVSphereTenantRepository tenantRepository,
                                               IInstanceRepository vmRepository,
                                               IVSphereDiskRepository diskRepository,
                                               ICadfAuditEventSender sender) {
        super(CreateAndAttachVolumeRequest.class, ActionType.CREATE_AND_ATTACH_VOLUME);
        this.virtualizationService = virtualizationService;
        this.regionRepository = regionRepository;
        this.tenantRepository = tenantRepository;
        this.vmRepository = vmRepository;
        this.diskRepository = diskRepository;

    }

    @Override
    protected List<SdkVolume> handlePayload(ActionType action, CreateAndAttachVolumeRequest request) {
        try {
            String region = request.getRegion();
            VSphere vSphere = regionRepository.findByAliasInCloud(region);
            String tenant = request.getTenantName();
            VSphereTenant vSphereTenant = tenantRepository.findByTenantAliasAndRegionIdInCloud(tenant, vSphere.getId());
            VSphereVM vm = vmRepository.findById(request.getInstanceId())
                .orElseThrow(() -> new ReadableAgentException("Instance with id: " + request.getInstanceId() + " was not found"));
            VSphereDisk existing = diskRepository.findByRegionIdAndTenantIdAndName(vSphere.getId(), vSphereTenant.getId(), request.getVolumeName());
            if (existing != null) {
                throw new ReadableAgentException(String.format("Volume with name %s already exists in region %s",
                    request.getVolumeName(), request.getRegion()));
            }
            VSphereDisk disk = virtualizationService.createAndAttachDisk(vSphere, vSphereTenant, vm, request);
            return Collections.singletonList(SdkConversionUtils.convertToVolume(disk));
        } catch (Exception ex) {
            CadfAuditEvent cadfAuditEvent = VSphereCadfUtils.generateVolumeErrorAuditEvent(request.getTenantName(), request.getRegion(),
                request.getVolumeId());
            sender.sendCadfAuditEvent(cadfAuditEvent, Collections.singletonList(AuditEventGroupType.VOLUME_DATA));
            throw ex;
        }
    }
}
