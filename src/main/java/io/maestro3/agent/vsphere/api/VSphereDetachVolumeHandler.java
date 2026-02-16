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
import io.maestro3.agent.vsphere.dao.IVSphereRegionRepository;
import io.maestro3.agent.vsphere.dao.IVSphereTenantRepository;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.service.IVSphereVirtualizationService;
import io.maestro3.agent.vsphere.utils.VSphereCadfUtils;
import io.maestro3.sdk.v3.core.ActionType;
import io.maestro3.sdk.v3.model.audit.AuditEventGroupType;
import io.maestro3.sdk.v3.request.volume.DetachVolumeRequest;
import io.maestro3.cadf.model.CadfAuditEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Collections;


@Component("VSphereDetachVolumeHandler")
public class VSphereDetachVolumeHandler extends AbstractVSphereActionHandler<DetachVolumeRequest, Void> {

    private IVSphereVirtualizationService virtualizationService;
    private IVSphereRegionRepository regionRepository;
    private IVSphereTenantRepository tenantRepository;
    private ICadfAuditEventSender sender;

    @Autowired
    public VSphereDetachVolumeHandler(IVSphereVirtualizationService virtualizationService, ICadfAuditEventSender sender,
                                      IVSphereRegionRepository regionRepository, IVSphereTenantRepository tenantRepository) {
        super(DetachVolumeRequest.class, ActionType.DETACH_VOLUME);
        this.sender = sender;
        this.virtualizationService = virtualizationService;
        this.regionRepository = regionRepository;
        this.tenantRepository = tenantRepository;
    }

    @Override
    protected Void handlePayload(ActionType action, DetachVolumeRequest request) {
        try {
            String region = request.getRegion();
            VSphere vSphere = regionRepository.findByAliasInCloud(region);
            String tenant = request.getTenantName();
            VSphereTenant vSphereTenant = tenantRepository.findByTenantAliasAndRegionIdInCloud(tenant, vSphere.getId());
            virtualizationService.detachDisk(vSphere, vSphereTenant, request);
            return null;
        } catch (Exception ex) {
            CadfAuditEvent cadfAuditEvent = VSphereCadfUtils.generateVolumeErrorAuditEvent(request.getTenantName(), request.getRegion(),
                request.getVolumeId());
            sender.sendCadfAuditEvent(cadfAuditEvent, Collections.singletonList(AuditEventGroupType.VOLUME_DATA));
            throw ex;
        }
    }
}
