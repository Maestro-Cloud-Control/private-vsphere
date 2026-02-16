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

import com.fasterxml.jackson.core.type.TypeReference;
import io.maestro3.agent.exception.M3PrivateAgentException;
import io.maestro3.agent.exception.ReadableAgentException;
import io.maestro3.agent.tasks.ITaskData;
import io.maestro3.agent.tasks.ITaskExecutor;
import io.maestro3.agent.tasks.impl.BaseTaskData;
import io.maestro3.agent.util.FileUtils;
import io.maestro3.agent.util.ManagementUtils;
import io.maestro3.agent.vsphere.client.IVSphereHttpClient;
import io.maestro3.agent.vsphere.client.VSphereApiConstants;
import io.maestro3.agent.vsphere.dao.IInstanceRepository;
import io.maestro3.agent.vsphere.dao.IVSphereDiskRepository;
import io.maestro3.agent.vsphere.dao.IVSphereImageRepository;
import io.maestro3.agent.vsphere.model.DeployType;
import io.maestro3.agent.vsphere.model.HostBusAdapterType;
import io.maestro3.agent.vsphere.model.PlacementType;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereNetwork;
import io.maestro3.agent.vsphere.model.VSphereShape;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;
import io.maestro3.agent.vsphere.model.VSphereVersion;
import io.maestro3.agent.vsphere.model.disk.VSphereDisk;
import io.maestro3.agent.vsphere.model.image.VsphereImage;
import io.maestro3.agent.vsphere.model.response.BaseResponse;
import io.maestro3.agent.vsphere.service.task.DeployVSphereTemplateTask;
import io.maestro3.agent.vsphere.utils.VSphereInstanceStatusMapper;
import io.maestro3.agent.vsphere.utils.VSphereVmStatus;
import io.maestro3.sdk.exception.M3SdkException;
import io.maestro3.sdk.internal.util.JsonUtils;
import io.maestro3.sdk.internal.util.StringUtils;
import io.maestro3.sdk.v3.model.instance.SdkInstanceState;
import io.maestro3.sdk.v3.request.instance.RunInstanceRequest;
import io.maestro3.sdk.v3.request.volume.AttachVolumeRequest;
import io.maestro3.sdk.v3.request.volume.CreateAndAttachVolumeRequest;
import io.maestro3.sdk.v3.request.volume.DetachVolumeRequest;
import org.apache.commons.collections4.MapUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;


@Component
public class VSphereVirtualizationService implements IVSphereVirtualizationService {

    private final Logger LOG = LoggerFactory.getLogger(this.getClass());

    private static final double GB = 1024 * 1024 * 1024d;

    private static final String BOOT_DISK_NAME = "boot";

    private static final String VM_ID_KEY = "vm";
    private static final String POWER_STATE_KEY = "power_state";
    private static final String CPU_COUNT_KEY = "cpu_count";
    private static final String MEMORY_COUNT_KEY = "memory_size_MiB";
    private static final String NAME_KEY = "name";

    public static final String VM_NAME = "$VM_NAME";
    public static final String PLACEMENT_DATASTORE = "$PLACEMENT_DATASTORE";
    public static final String PLACEMENT_FOLDER = "$PLACEMENT_FOLDER";
    public static final String PLACEMENT_RESOURCE_POOL = "$PLACEMENT_RESOURCE_POOL";
    public static final String CPU_COUNT = "$CPU_COUNT";
    public static final String MEMORY_SIZE = "$MEMORY_SIZE";
    private static final String PLACEMENT_DATA = "$PLACEMENT_DATA";
    private static final String DISK_TYPE = "$DISK_TYPE";
    private static final String DISK_NAME = "$DISK_NAME";
    private static final String DISK_CAPACITY = "$DISK_CAPACITY";
    private static final String NETWORK_DATA = "$NETWORK_DATA";
    private static final String CD_TYPE = "$CD_TYPE";
    private static final String ISO_FILE = "$ISO_FILE";
    private static final String CD_CONNECTED = "$CD_CONNECTED";
    private static final String GUEST_OS = "$GUEST_OS";
    private static final String DISK_SIZE_IN_BYTES = "$DISK_SIZE_IN_BYTES";
    private static final String ISO_PATH_PATTERN = "[%s] %s/%s";
    private static final String VMDK_PATH_PATTERN = "[%s] %s/%s.vmdk";

    private final String bootTemplate;
    private final String volumeCreateTemplate;
    private final String volumeCreateExistingTemplate;
    private final VSphereVersion version;

    private final IVSphereHttpClient httpClient;
    private final IVSphereImageRepository imageRepository;
    private final IInstanceRepository instanceRepository;
    private final ITaskExecutor taskExecutor;
    private final IVSphereTagsService tagsService;
    private final IVSphereDiskRepository vSphereDiskRepository;

    @Autowired
    public VSphereVirtualizationService(IVSphereHttpClient httpClient, IVSphereImageRepository imageRepository,
                                        IInstanceRepository instanceRepository, ITaskExecutor taskExecutor,
                                        IVSphereDiskRepository vSphereDiskRepository, IVSphereTagsService tagsService) throws IOException {
        this.httpClient = httpClient;
        this.instanceRepository = instanceRepository;
        this.imageRepository = imageRepository;
        this.tagsService = tagsService;
        this.taskExecutor = taskExecutor;
        this.vSphereDiskRepository = vSphereDiskRepository;
        this.version = VSphereVersion.V6_5_7_0_U2;

        this.bootTemplate = FileUtils.readFile("bootVSphereVm.json");
        this.volumeCreateTemplate = FileUtils.readFile("volumeVSphereCreateTemplate.json");
        this.volumeCreateExistingTemplate = FileUtils.readFile("volumeVSphereUpdateTemplate.json");
    }

    public VSphereVirtualizationService(IVSphereHttpClient httpClient, IVSphereImageRepository imageRepository,
                                        IInstanceRepository instanceRepository, ITaskExecutor taskExecutor,
                                        IVSphereDiskRepository vSphereDiskRepository, IVSphereTagsService tagsService,
                                        String bootTemplateSource, VSphereVersion version) throws IOException {
        this.httpClient = httpClient;
        this.instanceRepository = instanceRepository;
        this.imageRepository = imageRepository;
        this.tagsService = tagsService;
        this.taskExecutor = taskExecutor;
        this.vSphereDiskRepository = vSphereDiskRepository;
        this.version = version;

        this.bootTemplate = FileUtils.readFile(bootTemplateSource);
        this.volumeCreateTemplate = FileUtils.readFile("volumeVSphereCreateTemplate.json");
        this.volumeCreateExistingTemplate = FileUtils.readFile("volumeVSphereUpdateTemplate.json");
    }

    @Override
    public VSphereVM run(VSphere vSphere, VSphereTenant vSphereTenant, RunInstanceRequest request) {
        checkAndFixDrsUuidTag(request);
        DeployType deployType = vSphereTenant.getDeployType();
        switch (deployType) {
            case ISO:
                return runVmFromIso(vSphere, vSphereTenant, request);
            case CONTENT_TEMPLATE:
                return runVmFromContentTemplate(vSphere, vSphereTenant, request);
            default:
                throw new IllegalStateException("Unsupported deploy type");
        }
    }

    @Override
    public void start(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm) {
        doInstanceAction(vSphere, vSphereTenant, vm, VSphereApiConstants.Vm.START_VM_ACTION, SdkInstanceState.STARTING);
    }

    @Override
    public void stop(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm) {
        doInstanceAction(vSphere, vSphereTenant, vm, VSphereApiConstants.Vm.STOP_VM_ACTION, SdkInstanceState.STOPPING);
    }

    @Override
    public void reboot(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm) {
        doInstanceAction(vSphere, vSphereTenant, vm, VSphereApiConstants.Vm.RESET_VM_ACTION, SdkInstanceState.REBOOTING);
    }

    @Override
    public void terminate(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm) {
        SdkInstanceState state = vm.getState();
        vm.setState(SdkInstanceState.SHUTTING_DOWN);
        if (state == SdkInstanceState.STOPPED) {
            delete(vSphere, vSphereTenant, vm);
        } else {
            doInstanceAction(vSphere, vSphereTenant, vm, VSphereApiConstants.Vm.STOP_VM_ACTION, SdkInstanceState.STOPPING, false);
            taskExecutor.addTask(new BaseTaskData(vm.getNativeId(), vSphereTenant.getId(), vSphere.getId(),
                () -> delete(vSphere, vSphereTenant, vm)));
        }
        instanceRepository.save(vm);
    }

    @Override
    public List<VSphereVM> describeVMs(VSphere vSphere, VSphereTenant vSphereTenant) {
        ManagementUtils.isManagementAvailable(vSphere, vSphereTenant);
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String filter = vSphere.getRegionType().getSearchString(vSphereTenant);
        String response = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.Vm.VM_ENDPOINT + filter, vSphere, headers);
        List<Map<String, Object>> vmsFromProvider = JsonUtils.parseJson(response, new TypeReference<BaseResponse<List<Map<String, Object>>>>() {
        }).getValue();
        List<VSphereVM> parsedVMs = new ArrayList<>();
        for (Map<String, Object> vm : vmsFromProvider) {
            VSphereVM vSphereVM = new VSphereVM();
            vSphereVM.setImageId("UNKNOWN");
            vSphereVM.setNativeId((String) vm.get(VM_ID_KEY));
            vSphereVM.setCpu((Integer) vm.get(CPU_COUNT_KEY));
            vSphereVM.setMemory((Integer) vm.get(MEMORY_COUNT_KEY));
            vSphereVM.setName((String) vm.get(NAME_KEY));
            vSphereVM.setOur(false);
            vSphereVM.setState(VSphereInstanceStatusMapper.fromStatus(VSphereVmStatus.valueOf((String) vm.get(POWER_STATE_KEY))));
            vSphereVM.setRegionId(vSphere.getId());
            vSphereVM.setTenantId(vSphereTenant.getId());
            parsedVMs.add(vSphereVM);
        }
        return parsedVMs;
    }

    @Override
    public SdkInstanceState getInstanceState(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm) {
        ManagementUtils.isManagementAvailable(vSphere, vSphereTenant);
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String response = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.Vm.VM_ENDPOINT + "/" + vm.getNativeId(),
            vSphere, headers);
        Map<String, Object> vmsFromProvider = JsonUtils.parseJson(response, new TypeReference<BaseResponse<Map<String, Object>>>() {
        }).getValue();
        return VSphereInstanceStatusMapper.fromStatus(VSphereVmStatus.valueOf((String) vmsFromProvider.get(POWER_STATE_KEY)));
    }

    @Override
    public void detachDisk(VSphere vSphere, VSphereTenant tenant, DetachVolumeRequest request) {
        ManagementUtils.isManagementAvailable(vSphere, tenant);

        VSphereDisk disk = vSphereDiskRepository.findById(request.getVolumeId())
            .orElseThrow(() -> new ReadableAgentException("Volume with id " + request.getVolumeId() + " does not exist"));

        String url = vSphere.getServer() + VSphereApiConstants.Disk.VM_ENDPOINT + disk.getVmNativeId() + VSphereApiConstants.Disk.DISK_ENDPOINT + disk.getNativeId();

        Map<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        httpClient.doDelete(url, vSphere, headers);
        disk.setAttached(false);
        vSphereDiskRepository.save(disk);
    }

    @Override
    public VSphereDisk createAndAttachDisk(VSphere vSphere, VSphereTenant tenant, VSphereVM vm, CreateAndAttachVolumeRequest request) {
        ManagementUtils.isManagementAvailable(vSphere, tenant);

        String createDiskUrl = vSphere.getServer() + VSphereApiConstants.Disk.VM_ENDPOINT + vm.getNativeId() + VSphereApiConstants.Disk.DISK_ENDPOINT;

        String createDisk = volumeCreateTemplate.replace(DISK_NAME, request.getVolumeName())
            .replace(DISK_SIZE_IN_BYTES, Long.toUnsignedString((long) (request.getSizeInGB() * GB)));

        Map<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String response = httpClient.doPost(createDiskUrl, vSphere, headers, createDisk);
        VSphereDisk disk = new VSphereDisk();
        String nativeId = JsonUtils.parseJson(response, BaseResponse.STRING_WRAPPER_REFERENCE).getValue();
        disk.setNativeId(nativeId);
        disk.setName(request.getVolumeName());
        disk.setRegionId(vSphere.getId());
        disk.setTenantId(tenant.getId());
        disk.setSizeInGB(request.getSizeInGB());
        disk.setVmId(request.getInstanceId());
        disk.setVmNativeId(vm.getNativeId());
        disk.setAttached(true);

        String diskBackingPath = String.format(VMDK_PATH_PATTERN, tenant.getDatastoreName(), vm.getName(), disk.getName());
        disk.setBackingPath(diskBackingPath);

        disk = vSphereDiskRepository.save(disk);
        return disk;
    }

    @Override
    public VSphereDisk attachDisk(VSphere vSphere, VSphereTenant tenant, VSphereVM vm, AttachVolumeRequest request) {

        VSphereDisk disk = vSphereDiskRepository.findById(request.getVolumeId())
            .orElseThrow(() -> new ReadableAgentException("Volume with id " + request.getVolumeId() + " does not exist"));

        if (disk.isAttached()) {
            throw new M3SdkException("Volume with id " + request.getVolumeId() + " is already attached");
        }
        String createDiskUrl = vSphere.getServer() + VSphereApiConstants.Disk.VM_ENDPOINT + vm.getNativeId() + VSphereApiConstants.Disk.DISK_ENDPOINT;

        String createDisk = volumeCreateExistingTemplate.replace(DISK_NAME, disk.getBackingPath());

        Map<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String response = httpClient.doPost(createDiskUrl, vSphere, headers, createDisk);
        String nativeId = JsonUtils.parseJson(response, BaseResponse.STRING_WRAPPER_REFERENCE).getValue();
        disk.setNativeId(nativeId);
        disk.setName(disk.getName());
        disk.setRegionId(vSphere.getId());
        disk.setTenantId(tenant.getId());
        disk.setSizeInGB(disk.getSizeInGB());
        disk.setVmId(request.getInstanceId());
        disk.setVmNativeId(vm.getNativeId());
        disk.setAttached(true);
        vSphereDiskRepository.save(disk);
        return disk;
    }

    @Override
    public boolean isResourceAvailable(VSphere vSphere, VSphereTenant vSphereTenant, String url) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String response = httpClient.doGet(vSphere.getServer() + url, vSphere, headers);
        List<Map<String, Object>> resources = JsonUtils.parseJson(response, new TypeReference<BaseResponse<List<Map<String, Object>>>>() {
        }).getValue();
        return resources.size() == 1;
    }

    private VSphereVM runVmFromIso(VSphere vSphere, VSphereTenant vSphereTenant, RunInstanceRequest request) {
        ManagementUtils.isManagementAvailable(vSphere, vSphereTenant);

        String instanceName = request.getInstanceName();
        VSphereShape shape = vSphere.resolveShapeByName(request.getShape());
        PlacementType placementType = vSphereTenant.getPlacementType();
        boolean requestValid = placementType.isRequestValid(request);
        if (!requestValid) {
            throw new ReadableAgentException("Request contains invalid placement data");
        }
        String imageAlias = request.getImageId();
        VsphereImage image = imageRepository.findImageForTenantInRegionByAlias(vSphereTenant.getId(), vSphere.getId(), imageAlias);
        if (image == null) {
            throw new ReadableAgentException("Image not found for alias ", imageAlias);
        }

        String isoPath = String.format(ISO_PATH_PATTERN, vSphereTenant.getDatastoreName(), vSphereTenant.getIsoFolder(), image.getName());

        String bootRequest = bootTemplate.replace(VM_NAME, instanceName)
            .replace(PLACEMENT_DATA, JsonUtils.convertObjectToJson(placementType.buildPlacement(request)))
            .replace(CPU_COUNT, String.valueOf(shape.getCpuCount()))
            .replace(MEMORY_SIZE, String.valueOf(shape.getMemorySizeMb()))
            .replace(DISK_TYPE, String.valueOf(HostBusAdapterType.SCSI))
            .replace(DISK_NAME, BOOT_DISK_NAME)
            .replace(DISK_CAPACITY, Long.toUnsignedString((long)(shape.getDiskSizeMb() * GB)))
            .replace(NETWORK_DATA, buildNetworks(vSphere))
            .replace(CD_TYPE, "ISO_FILE")
            .replace(ISO_FILE, isoPath)
            .replace(CD_CONNECTED, String.valueOf(true))
            .replace(GUEST_OS, String.valueOf(image.getGuestOS()));
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String response = httpClient.doPost(getCreateVmUrl(vSphere), vSphere, headers, bootRequest);
        String vmId = extractVmId(response);
        String vmInfo = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.Vm.VM_ENDPOINT + "/" + vmId, vSphere, headers);
        VSphereVM vSphereVM = buildNewVm(vSphere, vSphereTenant, vmId, instanceName, image.getId(), shape.getCpuCount(), shape.getMemorySizeMb(), vmInfo);
        instanceRepository.save(vSphereVM);
        doInstanceAction(vSphere, vSphereTenant, vSphereVM, VSphereApiConstants.Vm.START_VM_ACTION, SdkInstanceState.STARTING);
        return vSphereVM;
    }

    protected String extractVmId(String response) {
        return JsonUtils.parseJson(response, BaseResponse.STRING_WRAPPER_REFERENCE).getValue();
    }

    protected String getCreateVmUrl(VSphere vSphere) {
        return vSphere.getServer() + VSphereApiConstants.Vm.VM_ENDPOINT;
    }

    private VSphereVM runVmFromContentTemplate(VSphere vSphere, VSphereTenant vSphereTenant, RunInstanceRequest request) {
        ManagementUtils.isManagementAvailable(vSphere, vSphereTenant);
        boolean requestValid = PlacementType.RESOURCE_POOL.isRequestValid(request);
        if (!requestValid) {
            throw new ReadableAgentException("Request contains invalid placement data");
        }
        String instanceName = request.getInstanceName();
        VSphereShape shape = vSphere.resolveShapeByName(request.getShape());
        String imageAlias = request.getImageId();
        VsphereImage image = imageRepository.findImageForTenantInRegionByAlias(vSphereTenant.getId(), vSphere.getId(), imageAlias);
        if (image == null || StringUtils.isBlank(image.getItemId())) {
            throw new ReadableAgentException("Image with alias %s is not configured", imageAlias);
        }
        isDatastoreSpaceEnough(vSphere, image, request);

        VSphereVM vSphereVM = buildNewVm(vSphere, vSphereTenant, null, instanceName, image.getId(), shape.getCpuCount(), shape.getMemorySizeMb(), SdkInstanceState.STARTING);
        vSphereVM.setId(UUID.randomUUID().toString());
        vSphereVM.setWaitingOperationEnd(true);
        instanceRepository.save(vSphereVM);
        String taskId = UUID.randomUUID().toString();
        Map<String, String> tags = MapUtils.isEmpty(request.getTags()) ? new HashMap<>() : request.getTags();
        ITaskData task = DeployVSphereTemplateTask.builder()
            .withHttpClient(httpClient)
            .withId(taskId)
            .withRequest(request)
            .withImage(image)
            .withInstanceName(instanceName)
            .withInstanceRepository(instanceRepository)
            .withShape(shape)
            .withVirtService(this)
            .withTargetVm(vSphereVM)
            .withVSphere(vSphere)
            .withTags(tags)
            .withTagService(tagsService)
            .withVSphereTenant(vSphereTenant)
            .build();

        taskExecutor.addTask(task);
        LOG.debug("Created deploy task with id {}", taskId);
        return vSphereVM;
    }

    private void isDatastoreSpaceEnough(VSphere vSphere, VsphereImage image, RunInstanceRequest request) {
        String datastoreId = request.getAdditionalData().get(PlacementType.DATASTORE_PARAM);
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String datastoreInfo = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.Datastore.GET_INFO + datastoreId,
            vSphere, headers);
        long freeBytes = (long) JsonUtils.parseJson(datastoreInfo, BaseResponse.MAP_WRAPPER_REFERENCE)
            .getValue()
            .get("free_space");
        double freeGb = freeBytes / GB;
        if (image.getSizeInGb() != 0 && freeGb <= image.getSizeInGb()) {
            throw new ReadableAgentException("There is not enough free space in configured datastore, required %.2f GB , but available only %.2f GB",
                image.getSizeInGb(), freeGb);
        }
    }

    private void delete(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm) {
        ManagementUtils.isManagementAvailable(vSphere, vSphereTenant);
        SdkInstanceState state = getInstanceState(vSphere, vSphereTenant, vm);
        if (state != SdkInstanceState.STOPPED || vm.isWaitingOperationEnd()) {
            throw new IllegalStateException("\"Delete\" action available only for instances in STOPPED state " +
                "that not in waiting state");
        }
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        httpClient.doDelete(vSphere.getServer() + VSphereApiConstants.Vm.VM_ENDPOINT + "/" + vm.getNativeId(), vSphere, headers);
        vm.setState(SdkInstanceState.SHUTTING_DOWN);
        vm.setUpdatedDate(new Date());
        instanceRepository.save(vm);
    }


    private void doInstanceAction(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm,
                                  String action, SdkInstanceState instanceState, boolean updateState) {
        LOG.debug("Executing instance action");
        ManagementUtils.isManagementAvailable(vSphere, vSphereTenant);
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        httpClient.doPost(vSphere.getServer() + VSphereApiConstants.Vm.VM_ENDPOINT + "/" + vm.getNativeId() + action,
            vSphere, headers);
        vm.setUpdatedDate(new Date());
        if (updateState) {
            vm.setState(instanceState);
        }
        LOG.debug("Updating instance state in db");
        instanceRepository.save(vm);
    }


    private void doInstanceAction(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm,
                                  String action, SdkInstanceState instanceState) {
        doInstanceAction(vSphere, vSphereTenant, vm, action, instanceState, true);
    }

    private VSphereVM buildNewVm(VSphere sphere, VSphereTenant tenant, String id, String name, String imageId, int cpu, long memory, String response) {
        Map<String, Object> map = JsonUtils.parseJson(response, BaseResponse.MAP_WRAPPER_REFERENCE).getValue();
        return buildNewVm(sphere, tenant, id, name, imageId, cpu, memory,
            VSphereInstanceStatusMapper.fromStatus(VSphereVmStatus.valueOf((String) map.get(POWER_STATE_KEY))));
    }

    private VSphereVM buildNewVm(VSphere sphere, VSphereTenant tenant, String id, String name, String imageId, int cpu, long memory, SdkInstanceState state) {
        VSphereVM vSphereVM = new VSphereVM();
        vSphereVM.setName(name);
        vSphereVM.setNativeId(id);
        vSphereVM.setImageId(imageId);
        Date createdDate = new Date();
        vSphereVM.setCpu(cpu);
        vSphereVM.setMemory(memory);
        vSphereVM.setCreatedDate(createdDate);
        vSphereVM.setUpdatedDate(createdDate);
        vSphereVM.setOur(true);
        vSphereVM.setTenantId(tenant.getId());
        vSphereVM.setRegionId(sphere.getId());
        vSphereVM.setState(state);
        return vSphereVM;
    }

    private String buildNetworks(VSphere vSphere) {
        List<VSphereNetwork> networks = vSphere.getNetwork().entrySet().stream()
            .map(e -> new VSphereNetwork(true,
                new VSphereNetwork.NetworkBacking(e.getKey(), e.getValue())))
            .collect(Collectors.toList());
        return JsonUtils.convertObjectToJson(networks);
    }

    private void checkAndFixDrsUuidTag(RunInstanceRequest request) {
        if (null == request.getTags()) {
            setTags(request);
        }
        Map<String, String> tags = request.getTags();
        if (!tags.containsKey(VSphereVM.DRS_UUID_TAG_KEY)
            || StringUtils.isBlank(tags.get(VSphereVM.DRS_UUID_TAG_KEY))) {
            tags.put(VSphereVM.DRS_UUID_TAG_KEY, UUID.randomUUID().toString());
        }
    }


    private void setTags(RunInstanceRequest request) { // TODO: Andreiev 9/16/2023 Rework
        try {
            Field field = request.getClass().getDeclaredField("tags");
            field.setAccessible(true);
            field.set(request, new HashMap<>());
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new M3PrivateAgentException("Failed to modify request");
        }
    }

    @Override
    public List<VSphereVersion> getSupportedVersions() {
        return Collections.singletonList(version);
    }
}
