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

package io.maestro3.agent.vsphere.scheduler;

import io.maestro3.agent.model.base.PrivateCloudType;
import io.maestro3.agent.scheduler.AbstractScheduler;
import io.maestro3.agent.util.ManagementUtils;
import io.maestro3.agent.vsphere.dao.IVSphereRegionRepository;
import io.maestro3.agent.vsphere.dao.IVSphereTenantRepository;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.service.IVSphereTagsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;


@Component
public class VSphereTagsDescriber extends AbstractScheduler {

    private IVSphereTagsService tagsService;
    private IVSphereRegionRepository sphereRegionRepository;
    private IVSphereTenantRepository sphereTenantRepository;

    @Autowired
    public VSphereTagsDescriber(IVSphereTagsService tagsService, IVSphereTenantRepository sphereTenantRepository,
                                IVSphereRegionRepository sphereRegionRepository) {
        super(PrivateCloudType.VSPHERE, true);
        this.tagsService = tagsService;
        this.sphereRegionRepository = sphereRegionRepository;
        this.sphereTenantRepository = sphereTenantRepository;
    }

    @Scheduled(cron = "${cron.update.vsphere.tags}")
    public void executeSchedule() {
        super.executeSchedule();
    }

    public void execute() {// TODO: 04.06.2021 implement tags/categories cleanup
        start("Beginning to update tags and categories (VSphere)");
        Map<String, VSphere> vSphereByIds = sphereRegionRepository.findAllRegionsForCloud().stream()
            .collect(Collectors.toMap(VSphere::getId, Function.identity()));
        Map<String, VSphereTenant> vSphereTenants = sphereTenantRepository.findAllInCloud()
            .stream().collect(Collectors.toMap(VSphereTenant::getId, Function.identity()));
        for (VSphereTenant vSphereTenant : vSphereTenants.values()) {
            VSphere vSphere = vSphereByIds.get(vSphereTenant.getRegionId());
            ManagementUtils.isManagementAvailable(vSphere, vSphereTenant);
            List<String> availableTags = tagsService.getAvailableTags(vSphere);
            tagsService.processTags(vSphere, availableTags);
        }
        end("Finished updating tags and categories (VSphere)");
    }


    @Override
    public String getScheduleTitle() {
        return "Updating VSphere tags and categories";
    }
}
