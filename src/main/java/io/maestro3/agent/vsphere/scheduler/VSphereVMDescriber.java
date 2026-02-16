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

import io.maestro3.agent.cadf.ICadfAuditEventSender;
import io.maestro3.agent.dao.IInstanceRunRecordDao;
import io.maestro3.agent.model.base.InstanceRunRecord;
import io.maestro3.agent.model.base.PrivateCloudType;
import io.maestro3.agent.scheduler.AbstractScheduler;
import io.maestro3.agent.util.TagUtils;
import io.maestro3.agent.vsphere.dao.IInstanceRepository;
import io.maestro3.agent.vsphere.dao.IVSphereImageRepository;
import io.maestro3.agent.vsphere.dao.IVSphereRegionRepository;
import io.maestro3.agent.vsphere.dao.IVSphereTenantRepository;
import io.maestro3.agent.vsphere.model.DeployType;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;
import io.maestro3.agent.vsphere.model.image.VsphereImage;
import io.maestro3.agent.vsphere.service.IVSphereTagsService;
import io.maestro3.agent.vsphere.service.IVSphereVirtualizationService;
import io.maestro3.agent.vsphere.utils.VSphereCadfUtils;
import io.maestro3.agent.vsphere.utils.VSphereEventTypeActionMapping;
import io.maestro3.agent.vsphere.utils.VSphereInstanceStatusMapper;
import io.maestro3.sdk.internal.util.StringUtils;
import io.maestro3.sdk.v3.model.audit.AuditEventGroupType;
import io.maestro3.sdk.v3.model.instance.SdkInstanceState;
import io.maestro3.cadf.ICadfAction;
import io.maestro3.cadf.model.CadfActions;
import io.maestro3.cadf.model.CadfAttachment;
import io.maestro3.cadf.model.CadfAuditEvent;
import io.maestro3.cadf.model.CadfMeasurement;
import io.maestro3.cadf.model.CadfResource;
import io.maestro3.cadf.model.CadfTag;
import org.bson.types.ObjectId;
import org.joda.time.DateTime;
import org.joda.time.DateTimeZone;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;


@Component
public class VSphereVMDescriber extends AbstractScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(VSphereVMDescriber.class);

    private static final long FOUR_MIN_IN_MILLIS = 4 * 60 * 1000L;
    private static final long INSTANCE_TRANSITIONAL_STATE_DELAY = 40 * 60 * 1000L;

    private IVSphereRegionRepository sphereRegionRepository;
    private IVSphereTenantRepository sphereTenantRepository;
    private IVSphereVirtualizationService sphereVirtualizationService;
    private IInstanceRepository instanceRepository;
    private IVSphereImageRepository isoImageRepository;
    private IVSphereTagsService tagsService;
    private ICadfAuditEventSender auditEventSender;
    private IInstanceRunRecordDao runRecordDao;


    @Autowired
    public VSphereVMDescriber(IVSphereTenantRepository sphereTenantRepository, IVSphereRegionRepository sphereRegionRepository,
                              IVSphereVirtualizationService sphereVirtualizationService, IInstanceRepository instanceRepository,
                              IVSphereImageRepository isoImageRepository, ICadfAuditEventSender auditEventSender,
                              IVSphereTagsService tagsService, IInstanceRunRecordDao runRecordDao) {
        super(PrivateCloudType.VSPHERE, true);
        this.sphereTenantRepository = sphereTenantRepository;
        this.tagsService = tagsService;
        this.sphereRegionRepository = sphereRegionRepository;
        this.runRecordDao = runRecordDao;
        this.sphereVirtualizationService = sphereVirtualizationService;
        this.instanceRepository = instanceRepository;
        this.isoImageRepository = isoImageRepository;
        this.auditEventSender = auditEventSender;
    }

    @Scheduled(cron = "${cron.update.vsphere.vm}")
    public void executeSchedule() {
        super.executeSchedule();
    }

    public void execute() {
        start("Beginning to update VMs (VSphere)");
        Map<String, VSphere> vSphereByIds = sphereRegionRepository.findAllRegionsForCloud().stream()
            .collect(Collectors.toMap(VSphere::getId, Function.identity()));
        Map<String, VSphereTenant> vSphereTenants = sphereTenantRepository.findAllInCloud()
            .stream().collect(Collectors.toMap(VSphereTenant::getId, Function.identity()));

        Map<String, VSphereVM> vmsFromDB = instanceRepository.findAll()
            .stream().collect(Collectors.toMap(VSphereVM::getId, Function.identity()));

        Map<String, VsphereImage> images = isoImageRepository.findAll()
            .stream().collect(Collectors.toMap(VsphereImage::getId, Function.identity()));
        for (VSphereTenant vSphereTenant : vSphereTenants.values()) {
            VSphere vSphere = vSphereByIds.get(vSphereTenant.getRegionId());
            List<VSphereVM> vmList = instanceRepository.findByRegionIdAndTenantId(vSphere.getId(), vSphereTenant.getId());
            Map<String, VSphereVM> vmsFromDBForTenantByNativeIdsInRegion = vmList
                .stream().collect(Collectors.toMap(vm -> buildKey(vSphere.getId(),
                    vm.getNativeId() == null ? vm.getName() : vm.getNativeId()), Function.identity()));
            Map<String, VSphereVM> vmsFromDBForTenantByDrsUuid = vmList.stream()
                .filter(vm -> StringUtils.isNotBlank(vm.getDrsUuid())).collect(Collectors.toMap(VSphereVM::getDrsUuid, Function.identity()));
            try {
                List<VSphereVM> vmsFromProvider = sphereVirtualizationService.describeVMs(vSphere, vSphereTenant);
                for (VSphereVM vmFromProvider : vmsFromProvider) {
                    vmFromProvider = populateWithTags(vSphere, vmFromProvider);
                    VSphereVM vmFromRepository = vmsFromDBForTenantByNativeIdsInRegion.get(buildKey(vSphere.getId(),
                        vmFromProvider.getNativeId()));
                    if (null == vmFromRepository && null != vmFromProvider.getDrsUuid()) {
                        vmFromRepository = vmsFromDBForTenantByDrsUuid.get(vmFromProvider.getDrsUuid());
                    }
                    if (Objects.isNull(vmFromRepository)) {
                        if (vSphereTenant.isDescribeAllInstances()) {
                            vmFromProvider.setId(UUID.randomUUID().toString());
                            vmFromProvider.setUpdatedDate(new Date());
                            vmFromProvider.setCreatedDate(new Date());
                            instanceRepository.save(vmFromProvider);
                            generateAuditEventInternally(vSphere, vSphereTenant, vmFromProvider, null, null);
                        }
                        continue;
                    }
                    if (vmFromRepository.isWaitingOperationEnd() && VSphereInstanceStatusMapper.isPossibleState(vmFromProvider.getState(), vmFromRepository.getState())
                        || !vmFromRepository.isWaitingOperationEnd() && !vmFromRepository.equals(vmFromProvider)) {
                        vmFromProvider.setInstanceRunSuccess(vmFromRepository.isInstanceRunSuccess());
                        if (vmFromRepository.isOur() && !vmFromRepository.isInstanceRunSuccess() && vmFromProvider.getState() == SdkInstanceState.RUNNING) {
                            runRecordDao.save(new InstanceRunRecord(vSphereTenant.getRegionId(), vSphereTenant.getId(),
                                vmFromRepository.getImageId(), System.currentTimeMillis() - vmFromRepository.getStartTime()));
                            vmFromProvider.setInstanceRunSuccess(true);
                        }
                        vmFromProvider.setId(vmFromRepository.getId());
                        vmFromProvider.setUpdatedDate(new Date());
                        vmFromProvider.setImageId(vmFromRepository.getImageId());
                        vmFromProvider.setCreatedDate(vmFromRepository.getCreatedDate());
                        vmFromProvider.setOur(vmFromRepository.isOur());
                        vmFromProvider.setName(vmFromRepository.getName());
                        instanceRepository.save(vmFromProvider);
                        generateAuditEventInternally(vSphere, vSphereTenant, vmFromProvider, vmFromRepository,
                            images.get(vmFromRepository.getImageId()));
                        vmsFromDB.remove(vmFromRepository.getId());
                        continue;
                    }
                    if (TagUtils.isTagsChanged(vmFromProvider, vmFromRepository)){
                        vmFromProvider.setId(vmFromRepository.getId());
                        vmFromProvider.setUpdatedDate(new Date());
                        vmFromProvider.setImageId(vmFromRepository.getImageId());
                        vmFromProvider.setCreatedDate(vmFromRepository.getCreatedDate());
                        vmFromProvider.setOur(vmFromRepository.isOur());
                        vmFromProvider.setName(vmFromRepository.getName());
                        instanceRepository.save(vmFromProvider);
                        generateAuditEventInternally(vSphere, vSphereTenant, vmFromProvider, vmFromRepository,
                            images.get(vmFromRepository.getImageId()), CadfActions.configure());
                        vmsFromDB.remove(vmFromRepository.getId());
                        continue;
                    }
                    if (vmFromProvider.getState() == SdkInstanceState.STOPPED
                        && vmFromRepository.getState() == SdkInstanceState.STARTING
                        && vmFromRepository.getCreatedDate().getTime() + INSTANCE_TRANSITIONAL_STATE_DELAY > System.currentTimeMillis()) {
                        LOGGER.debug("Vm {} is in creation process", vmFromRepository.getName());
                        vmsFromDB.remove(vmFromRepository.getId());
                        continue;
                    }
                    if (vmFromProvider.getState() == SdkInstanceState.STOPPED
                        && vmFromRepository.getState() == SdkInstanceState.SHUTTING_DOWN
                        && vmFromRepository.getCreatedDate().getTime() + FOUR_MIN_IN_MILLIS > System.currentTimeMillis()) {
                        LOGGER.debug("Vm {} is in termination process", vmFromRepository.getName());
                        vmsFromDB.remove(vmFromRepository.getId());
                        continue;
                    }
                    if (Objects.equals(vmFromProvider, vmFromRepository)){
                        vmsFromDB.remove(vmFromRepository.getId());
                    }
                }
            } catch (Exception ex) {
                LOGGER.error("Failed to process VSphereTenant {}", vSphereTenant.getId(), ex);
            }
        }
        for (VSphereVM nonExistingVM : vmsFromDB.values()) {
            VSphere vSphere = vSphereByIds.get(nonExistingVM.getRegionId());
            VSphereTenant vSphereTenant = vSphereTenants.get(nonExistingVM.getTenantId());
            if (vSphere != null) {
                boolean isInstanceRunNotFromTemplate = !vSphereTenant.getDeployType().equals(DeployType.CONTENT_TEMPLATE);
                boolean isInstanceNotAppeared = nonExistingVM.getUpdatedDate().getTime() + INSTANCE_TRANSITIONAL_STATE_DELAY < System.currentTimeMillis();
                boolean isLongMissing = isInstanceNotAppeared && SdkInstanceState.MISSING == nonExistingVM.getState();
                boolean isShutdown = nonExistingVM.getState() == SdkInstanceState.SHUTTING_DOWN;
                boolean isAuditRequired = false;
                if (isInstanceRunNotFromTemplate || isLongMissing || isShutdown) {
                    instanceRepository.delete(nonExistingVM);
                    nonExistingVM.setState(SdkInstanceState.TERMINATED);
                    isAuditRequired = true;
                } else if (!SdkInstanceState.MISSING.equals(nonExistingVM.getState())
                        && (isInstanceNotAppeared || StringUtils.isNotBlank(nonExistingVM.getDrsUuid()))) {
                    nonExistingVM.setUpdatedDate(new Date());
                    nonExistingVM.setState(SdkInstanceState.MISSING);
                    instanceRepository.save(nonExistingVM);
                    isAuditRequired = true;
                }
                if (isAuditRequired) {
                    generateAuditEventInternally(vSphereByIds.get(vSphereTenant.getRegionId()), vSphereTenant, null, nonExistingVM, images.get(nonExistingVM.getImageId()));
                }
            }
        }
        end("Finished updating VMs (VSphere)");
    }

    private VSphereVM populateWithTags(VSphere sphere, VSphereVM vm) {
        List<String> attachedTagIds = tagsService.getAttachedTagIds(sphere, vm.getNativeId());
        vm.setTags(tagsService.processTags(sphere, attachedTagIds));
        return vm;
    }

    private void generateAuditEventInternally(VSphere region,
                                              VSphereTenant tenant,
                                              VSphereVM vmFromProvider,
                                              VSphereVM vmFromRepository,
                                              VsphereImage vsphereImage) {

        ICadfAction action = VSphereEventTypeActionMapping.getActionByStateAndPreviousState(
            vmFromProvider != null ? vmFromProvider.getState() : null,
            vmFromRepository != null ? vmFromRepository.getState() : null);
        if (Objects.isNull(action) || vmFromProvider == null && vmFromRepository == null) {
            return;
        }

        generateAuditEventInternally(region, tenant, vmFromProvider, vmFromRepository, vsphereImage, action);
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

    private String buildKey(String region, String name) {
        return region + name;
    }

    @Override
    public String getScheduleTitle() {
        return "Updating VSphere resources";
    }
}
