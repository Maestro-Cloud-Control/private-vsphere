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

package io.maestro3.agent.vsphere.service;

import io.maestro3.agent.cadf.ICadfAuditEventSender;
import io.maestro3.agent.model.base.PrivateCloudType;
import io.maestro3.agent.service.AbstractInstanceChecker;
import io.maestro3.agent.vsphere.dao.IInstanceRepository;
import io.maestro3.agent.vsphere.dao.IVSphereImageRepository;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;
import io.maestro3.agent.vsphere.model.image.VsphereImage;
import io.maestro3.agent.vsphere.utils.VSphereCadfUtils;
import io.maestro3.agent.vsphere.utils.VSphereEventTypeActionMapping;
import io.maestro3.sdk.v3.model.audit.AuditEventGroupType;
import io.maestro3.sdk.v3.model.instance.SdkInstance;
import io.maestro3.sdk.v3.model.instance.SdkInstanceState;
import io.maestro3.cadf.ICadfAction;
import io.maestro3.cadf.model.CadfActions;
import io.maestro3.cadf.model.CadfAttachment;
import io.maestro3.cadf.model.CadfAuditEvent;
import io.maestro3.cadf.model.CadfMeasurement;
import io.maestro3.cadf.model.CadfResource;
import io.maestro3.cadf.model.CadfTag;
import org.apache.commons.lang3.tuple.Pair;
import org.bson.types.ObjectId;
import org.joda.time.DateTime;
import org.joda.time.DateTimeZone;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;


@Service
public class VSphereInstanceChecker extends AbstractInstanceChecker<VSphereTenant, VSphere, VSphereVM> {
    private IInstanceRepository instanceRepository;
    private IVSphereImageRepository imageRepository;

    @Autowired
    public VSphereInstanceChecker(IInstanceRepository instanceRepository, ICadfAuditEventSender eventSender,
                                  IVSphereImageRepository imageRepository) {
        super(PrivateCloudType.VSPHERE, eventSender);
        this.imageRepository = imageRepository;
        this.instanceRepository = instanceRepository;
    }

    @Override
    protected void processNewInstances(VSphereTenant tenant, VSphere region, List<Pair<VSphereVM, SdkInstance>> newInstances) {
        Map<String, VsphereImage> images = imageRepository.findAll().stream()
            .collect(Collectors.toMap(VsphereImage::getId, Function.identity()));
        for (Pair<VSphereVM, SdkInstance> newInstance : newInstances) {
            VSphereVM vm = newInstance.getKey();
            generateAuditEventInternally(region, tenant, vm, null, images.get(vm.getImageId()), CadfActions.discover());
        }
    }

    @Override
    protected void processTerminatedInstances(VSphereTenant tenant, VSphere region, List<Pair<VSphereVM, SdkInstance>> newInstances) {
        for (Pair<VSphereVM, SdkInstance> terminatedInstance : newInstances) {
            SdkInstance sdkInstance = terminatedInstance.getRight();
            VSphereVM terminatedVm = new VSphereVM();
            terminatedVm.setName(sdkInstance.getInstanceName());
            terminatedVm.setState(SdkInstanceState.TERMINATED);
            terminatedVm.setId(sdkInstance.getInstanceId());
            terminatedVm.setRegionId(region.getId());
            terminatedVm.setTenantId(tenant.getId());
            terminatedVm.setCreatedDate(sdkInstance.getCreationDateTimestamp() != 0 ? new Date(sdkInstance.getCreationDateTimestamp()) : new Date());
            terminatedVm.setUpdatedDate(new Date());
            terminatedVm.setCpu(sdkInstance.getCpuCount());
            terminatedVm.setMemory(sdkInstance.getMemoryMb());
            generateAuditEventInternally(region, tenant, null, terminatedVm, null, CadfActions.delete());
        }
    }

    @Override
    protected void processStateChangedInstances(VSphereTenant tenant, VSphere region, List<Pair<VSphereVM, SdkInstance>> newInstances) {
        Map<String, VsphereImage> images = imageRepository.findAll().stream()
            .collect(Collectors.toMap(VsphereImage::getId, Function.identity()));
        for (Pair<VSphereVM, SdkInstance> changedInstance : newInstances) {
            SdkInstance prevStateSdkInstance = changedInstance.getRight();
            VSphereVM actualStateVm = changedInstance.getLeft();
            if (actualStateVm.getState().isTransitive()) {
                continue;
            }
            VSphereVM prevStateVm = new VSphereVM();
            prevStateVm.setName(prevStateSdkInstance.getInstanceName());
            prevStateVm.setState(prevStateSdkInstance.getState());
            prevStateVm.setId(prevStateSdkInstance.getInstanceId());
            prevStateVm.setRegionId(region.getId());
            prevStateVm.setTenantId(tenant.getId());
            prevStateVm.setCreatedDate(prevStateSdkInstance.getCreationDateTimestamp() != 0 ? new Date(prevStateSdkInstance.getCreationDateTimestamp()) : new Date());
            prevStateVm.setUpdatedDate(new Date());
            prevStateVm.setCpu(prevStateSdkInstance.getCpuCount());
            prevStateVm.setMemory(prevStateSdkInstance.getMemoryMb());
            ICadfAction action = resolveAuditAction(actualStateVm, prevStateVm);
            if (action == null) {
                action = getPossibleActionFromState(actualStateVm.getState());
                if (action == null) {
                    continue;
                }
            }
            generateAuditEventInternally(region, tenant, actualStateVm, prevStateVm, images.get(actualStateVm.getImageId()), action);
        }
    }


    @Override
    protected void processConfigChangedInstances(VSphereTenant tenant, VSphere region, List<Pair<VSphereVM, SdkInstance>> newInstances) {
        // TODO: 27.07.2021 check instance configuration cpu/ram/storage/volumes/tags and publish CadfActions.configure() if needed
    }

    @Override
    protected boolean isVmStatusChanged(SdkInstance sdkInstance, VSphereVM actualVm) {
        return actualVm.getState() != sdkInstance.getState();
    }

    @Override
    protected Map<String, VSphereVM> getVmsFromDb(VSphereTenant tenant, VSphere region) {
        return instanceRepository.findByRegionIdAndTenantId(region.getId(), tenant.getId()).stream()
            .collect(Collectors.toMap(VSphereVM::getId, Function.identity()));
    }

    @Override
    protected List<String> getUniqueIdKeys(VSphereVM vSphereVM) {
        return Collections.singletonList(vSphereVM.getId());
    }

    private ICadfAction resolveAuditAction(VSphereVM vmFromProvider,
                                           VSphereVM vmFromRepository) {

        return VSphereEventTypeActionMapping.getActionByStateAndPreviousState(
            vmFromProvider != null ? vmFromProvider.getState() : null,
            vmFromRepository != null ? vmFromRepository.getState() : null);
    }

    private void generateAuditEventInternally(VSphere region,
                                              VSphereTenant tenant,
                                              VSphereVM vmFromProvider,
                                              VSphereVM vmFromRepository,
                                              VsphereImage vsphereImage,
                                              ICadfAction action) {
        Date date = DateTime.now().withZone(DateTimeZone.UTC).toDate();

        String actionId = new ObjectId().toHexString();
        CadfResource target = VSphereCadfUtils.createInstanceTarget(vmFromProvider != null ? vmFromProvider.getId() : vmFromRepository.getId());
        List<CadfTag> tags = VSphereCadfUtils.prepareCadfTags(vmFromProvider != null ? vmFromProvider : vmFromRepository);

        List<CadfMeasurement> measurements = VSphereCadfUtils.resolveInstanceMeasurements(region, vmFromProvider == null ? vmFromRepository : vmFromProvider);
        List<CadfAttachment> attachments = VSphereCadfUtils.resolveInstanceAttachments(action,
            region, tenant, vmFromProvider, vmFromRepository, vsphereImage);
        CadfAuditEvent auditEvent = VSphereCadfUtils.generateCadfAuditEvent(
            action, date, actionId, target, measurements, attachments, tags);

        auditEventSender.sendCadfAuditEvent(auditEvent, Arrays.asList(AuditEventGroupType.BILLING_AUDIT, AuditEventGroupType.INSTANCE_DATA, AuditEventGroupType.NATIVE_AUDIT));
    }
}
