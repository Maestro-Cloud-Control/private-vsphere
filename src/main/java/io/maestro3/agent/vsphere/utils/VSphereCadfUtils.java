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

package io.maestro3.agent.vsphere.utils;

import io.maestro3.agent.model.base.DiskState;
import io.maestro3.agent.model.base.IWithTags;
import io.maestro3.agent.model.base.ResourceTag;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereShape;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;
import io.maestro3.agent.vsphere.model.disk.VSphereDisk;
import io.maestro3.agent.vsphere.model.image.VsphereImage;
import io.maestro3.sdk.internal.util.CollectionUtils;
import io.maestro3.sdk.internal.util.DateUtils;
import io.maestro3.sdk.internal.util.StringUtils;
import io.maestro3.sdk.v3.model.SdkCloud;
import io.maestro3.sdk.v3.model.instance.SdkInstanceState;
import io.maestro3.cadf.ICadfAction;
import io.maestro3.cadf.model.CadfActions;
import io.maestro3.cadf.model.CadfAttachment;
import io.maestro3.cadf.model.CadfAuditEvent;
import io.maestro3.cadf.model.CadfEventType;
import io.maestro3.cadf.model.CadfMeasurement;
import io.maestro3.cadf.model.CadfOutcomes;
import io.maestro3.cadf.model.CadfResource;
import io.maestro3.cadf.model.CadfResourceTypes;
import io.maestro3.cadf.model.CadfTag;
import org.bson.types.ObjectId;
import org.joda.time.DateTime;
import org.joda.time.DateTimeZone;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public final class VSphereCadfUtils {

    private static final String ID_NAMESPACE = "maestro2:";

    private static final CadfResource SYSTEM = CadfResource.builder()
        .ofType(CadfResourceTypes.system())
        .withId(ID_NAMESPACE + "SYSTEM")
        .withName("System")
        .build();

    private static final CadfResource UNKNOWN = CadfResource.builder()
        .ofType(CadfResourceTypes.unknown())
        .withId(ID_NAMESPACE + "PRIVATE_AGENT")
        .withName("System")
        .build();

    public static final String STRING_CONTENT_TYPE = "string";

    public static CadfResource createInstanceTarget(String instanceId) {
        return CadfResource.builder()
            .ofType(CadfResourceTypes.compute().machine().vm())
            .withId(ID_NAMESPACE + instanceId)
            .withName(instanceId)
            .build();
    }

    public static List<CadfMeasurement> resolveInstanceMeasurements(VSphere sphere, VSphereVM vm) {
        List<CadfMeasurement> result = new ArrayList<>();

        VSphereShape shape = getShapeByCpuAndMemory(sphere, vm);

        CadfMeasurement measurement = CadfMeasurement.builder()
            .withMetricId(ID_NAMESPACE + "vmCpuCount")
            .withResult(vm.getCpu())
            .build();
        result.add(measurement);

        measurement = CadfMeasurement.builder()
            .withMetricId(ID_NAMESPACE + "vmMemoryMB")
            .withResult(vm.getMemory())
            .build();
        result.add(measurement);

        measurement = CadfMeasurement.builder()
            .withMetricId(ID_NAMESPACE + "vmDiskGb")
            .withResult(shape != null ? shape.getDiskSizeMb() : 0)
            .build();
        result.add(measurement);

        return result;
    }

    public static List<CadfTag> prepareCadfTags(IWithTags resource){
        List<CadfTag> tags = new ArrayList<>();
        if (resource == null || CollectionUtils.isEmpty(resource.getTags())){
            return tags;
        }
        for (ResourceTag tag : resource.getTags()) {
            CadfTag cadfTag = new CadfTag();
            cadfTag.setName(tag.getKey());
            cadfTag.setValue(tag.getValue());
            tags.add(cadfTag);
        }
        return tags;
    }

    public static List<CadfAttachment> resolveInstanceAttachments(ICadfAction action,
                                                                  VSphere region,
                                                                  VSphereTenant tenant,
                                                                  VSphereVM vmFromProvider,
                                                                  VSphereVM vmFromRepository,
                                                                  VsphereImage vsphereImage) {
        List<CadfAttachment> result = new ArrayList<>();

        CadfAttachment<Object> cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "type");
        cadfAttachment.setContent("VSphereInstance");
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>("request", "request");
        Map<String, String> requestParameters = new HashMap<>();
        requestParameters.put("tenant", tenant.getTenantAlias());
        requestParameters.put("region", region.getRegionAlias());
        requestParameters.put("cloud", SdkCloud.VSPHERE.name());
        requestParameters.put("instanceId", vmFromProvider != null ? vmFromProvider.getId() : vmFromRepository.getId());
        cadfAttachment.setContent(requestParameters);
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "instanceState");
        cadfAttachment.setContent(vmFromProvider != null
            ? vmFromProvider.getState().getStateName()
            : SdkInstanceState.MISSING.equals(vmFromRepository.getState())
            ? SdkInstanceState.MISSING.getStateName()
            : SdkInstanceState.TERMINATED.getStateName());
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "shape");
        cadfAttachment.setContent(vmFromProvider == null
            ? getShapeNameByCpuAndMemory(region, vmFromRepository)
            : getShapeNameByCpuAndMemory(region, vmFromProvider));
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "machineImage");
        cadfAttachment.setContent(vsphereImage != null ? vsphereImage.getAlias() : "CUSTOM");
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "tenantName");
        cadfAttachment.setContent(tenant.getTenantAlias());
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "regionName");
        cadfAttachment.setContent(region.getRegionAlias());
        result.add(cadfAttachment);

        // TODO: 2/12/2019 change handling of missed attachments on server side
        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "privateIp");
        cadfAttachment.setContent(null);
        result.add(cadfAttachment);

        // TODO: 2/12/2019 change handling of missed attachments on server side
        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "publicIp");
        cadfAttachment.setContent(null);
        result.add(cadfAttachment);

        // TODO: 2/12/2019 change handling of missed attachments on server side
        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "privateDnsName");
        cadfAttachment.setContent(null);
        result.add(cadfAttachment);

        // TODO: 2/12/2019 change handling of missed attachments on server side
        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "publicDnsName");
        cadfAttachment.setContent(null);
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "searchId");
        cadfAttachment.setContent(vmFromProvider != null ? vmFromProvider.getId() : vmFromRepository.getId());
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "keyName");
        cadfAttachment.setContent(null);
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "availabilityZone");
        cadfAttachment.setContent(null);
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "vmName");
        cadfAttachment.setContent(vmFromProvider != null ? vmFromProvider.getName() : vmFromRepository.getName());
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>("date", "createdDate");
        cadfAttachment.setContent(vmFromProvider != null ? vmFromProvider.getCreatedDate() : vmFromRepository.getCreatedDate());
        result.add(cadfAttachment);


        cadfAttachment = new CadfAttachment<>("date", "updatedDate");
        cadfAttachment.setContent(vmFromProvider != null ? vmFromProvider.getUpdatedDate() : vmFromRepository.getUpdatedDate());
        result.add(cadfAttachment);

        String name = vmFromProvider != null ? vmFromProvider.getName() : vmFromRepository.getName();
        if (StringUtils.isNotBlank(name)) {
            result.add(CadfAttachment.<String>builder()
                .withContentType(STRING_CONTENT_TYPE)
                .withName("name")
                .withContent(name)
                .build());
        }

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "description");
        cadfAttachment.setContent(VSphereEventTypeActionMapping.getDescriptionByCadfAction(action));
        result.add(cadfAttachment);


        return result;
    }

    private static String getShapeNameByCpuAndMemory(VSphere cloud, VSphereVM vm) {
        VSphereShape shapeByCpuAndMemory = getShapeByCpuAndMemory(cloud, vm);
        if (shapeByCpuAndMemory != null) {
            return shapeByCpuAndMemory.getNameAlias();
        }
        return "CUSTOM";
    }

    private static VSphereShape getShapeByCpuAndMemory(VSphere cloud, VSphereVM vm) {
        if (cloud.getAllowedShapes() != null) {
            for (VSphereShape allowedShape : cloud.getAllowedShapes()) {
                if (allowedShape.getCpuCount() == vm.getCpu() && allowedShape.getMemorySizeMb() == vm.getMemory()) {
                    return allowedShape;
                }
            }
        }
        return null;
    }

    public static CadfResource createVolumeTarget(String volumeId) {
        return CadfResource.builder()
            .ofType(CadfResourceTypes.storage().volume())
            .withId(ID_NAMESPACE + volumeId)
            .withName(volumeId)
            .build();
    }

    public static CadfAuditEvent generateVolumeErrorAuditEvent(String tenantName, String regionName, String volumeId) {

        List<CadfAttachment> result = new ArrayList<>();

        CadfAttachment<Object> cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "tenantName");
        cadfAttachment.setContent(tenantName);
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "regionName");
        cadfAttachment.setContent(regionName);
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "volumeId");
        cadfAttachment.setContent(volumeId);
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "state");
        cadfAttachment.setContent("error");
        result.add(cadfAttachment);

        Date date = DateTime.now().withZone(DateTimeZone.UTC).toDate();

        CadfResource target = createVolumeTarget(volumeId);
        String actionId = new ObjectId().toHexString();

        return generateCadfAuditEvent(CadfActions.error(), date, actionId, target, new ArrayList<>(), result, Collections.emptyList());
    }

    static List<CadfMeasurement> resolveVolumeMeasurements(int diskSizeGb) {
        List<CadfMeasurement> result = new ArrayList<>();

        CadfMeasurement<String> measurement = CadfMeasurement.<String>builder()
            .withMetricId(ID_NAMESPACE + "volSizeMb")
            .withResult(String.valueOf(diskSizeGb * 1024))
            .build();
        result.add(measurement);

        return result;
    }

    static List<CadfAttachment> resolveVolumeAttachments(VSphere region,
                                                         VSphereTenant tenant,
                                                         VSphereDisk disk,
                                                         String volumeId,
                                                         DiskState state) {
        List<CadfAttachment> result = new ArrayList<>();

        CadfAttachment<Object> cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "tenantName");
        cadfAttachment.setContent(tenant.getTenantAlias());
        result.add(cadfAttachment);

        if (StringUtils.isNotBlank(disk.getVmId())) {
            cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "instanceId");
            cadfAttachment.setContent(disk.getVmId());
            result.add(cadfAttachment);
        }
        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "regionName");
        cadfAttachment.setContent(region.getRegionAlias());
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "volumeId");
        cadfAttachment.setContent(volumeId == null ? disk.getId() : volumeId);
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "volumeUuid");
        cadfAttachment.setContent(disk.getId());
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "cloud");
        cadfAttachment.setContent(SdkCloud.OPEN_STACK.name());
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "diskName");
        cadfAttachment.setContent(disk.getName() != null ? disk.getName() : disk.getId());
        result.add(cadfAttachment);

        cadfAttachment = new CadfAttachment<>(STRING_CONTENT_TYPE, "state");
        cadfAttachment.setContent(state.getStateString());
        result.add(cadfAttachment);

        return result;
    }

    public static CadfAuditEvent generateCadfAuditEvent(ICadfAction action,
                                                        Date date,
                                                        String actionId,
                                                        CadfResource target,
                                                        List<CadfMeasurement> measurements,
                                                        List<CadfAttachment> attachments,
                                                        List<CadfTag> tags) {
        return CadfAuditEvent.builder()
            .withId(ID_NAMESPACE + actionId)
            .withAction(action)
            .withEventTime(DateUtils.formatDate(date, DateUtils.CADF_FORMAT_TIME))
            .withEventType(CadfEventType.ACTIVITY)
            // TODO: 2/12/2019 provide normal initiator
            .withInitiator(UNKNOWN)
            .withObserver(SYSTEM)
            .withTarget(target)
            .withOutcome(CadfOutcomes.success()) // all billing events are of this type, need to add logic to convert other events
            .withMeasurements(measurements)
            .withAttachments(attachments)
            .withTags(tags)
            .build();
    }

    private VSphereCadfUtils(){
    }
}
