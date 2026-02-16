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

package io.maestro3.agent.vsphere.service.task;

import io.maestro3.agent.exception.HttpRequestExecutionException;
import io.maestro3.agent.tasks.exception.ExpectedTaskException;
import io.maestro3.agent.tasks.impl.BaseTaskData;
import io.maestro3.agent.util.FileUtils;
import io.maestro3.agent.vsphere.client.IVSphereHttpClient;
import io.maestro3.agent.vsphere.client.VSphereApiConstants;
import io.maestro3.agent.vsphere.dao.IInstanceRepository;
import io.maestro3.agent.vsphere.model.HardwareVersions;
import io.maestro3.agent.vsphere.model.PlacementType;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSpherePlacement;
import io.maestro3.agent.vsphere.model.VSphereShape;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;
import io.maestro3.agent.vsphere.model.image.VsphereImage;
import io.maestro3.agent.vsphere.model.response.BaseResponse;
import io.maestro3.agent.vsphere.service.IVSphereTagsService;
import io.maestro3.agent.vsphere.service.IVSphereVirtualizationService;
import io.maestro3.agent.vsphere.service.VSphereVirtualizationService;
import io.maestro3.sdk.internal.util.Assert;
import io.maestro3.sdk.internal.util.JsonUtils;
import io.maestro3.sdk.internal.util.StringUtils;
import io.maestro3.sdk.v3.request.instance.RunInstanceRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.SocketTimeoutException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;


public class DeployVSphereTemplateTask extends BaseTaskData {

    private static final Logger LOG = LoggerFactory.getLogger(DeployVSphereTemplateTask.class);
    private static final String DEPLOY_TEMPLATE = FileUtils.read("deployVSphereTemplate.json");
    private static final String UPDATE_CPU_TEMPLATE = FileUtils.read("updateCpuSpec.json");
    private static final String UPDATE_MEMORY_TEMPLATE = FileUtils.read("updateMemorySpec.json");
    private static final String UPDATE_HARDWARE_TEMPLATE = FileUtils.read("updateHwSpec.json");
    private static final String HW_VERSION_PLACEHOLDER = "$VERSION";

    private IVSphereVirtualizationService virtService;
    private RunInstanceRequest request;
    private IVSphereHttpClient httpClient;
    private IInstanceRepository instanceRepository;
    private IVSphereTagsService tagsService;
    private VSphereVM targetVm;
    private VSphereTenant vSphereTenant;
    private String instanceName;
    private VSphereShape shape;
    private VsphereImage image;
    private Map<String, String> tags;
    private VSphere vSphere;

    //task state
    private boolean deployExecuted;
    private boolean hwUpdated;
    private boolean paramsPatched;
    private String vmId;
    private HardwareVersions hardwareVersion;

    private DeployVSphereTemplateTask(String id, String tenantId, String regionId, Runnable task,
                                      IInstanceRepository instanceRepository, IVSphereVirtualizationService virtService,
                                      IVSphereHttpClient httpClient, String instanceName, VSphereTenant vSphereTenant,
                                      VSphereShape shape, VsphereImage image, VSphereVM targetVm, VSphere vSphere,
                                      IVSphereTagsService tagsService, Map<String, String> tags, RunInstanceRequest request) {
        super(id, tenantId, regionId, task);
        this.httpClient = httpClient;
        this.vSphereTenant = vSphereTenant;
        this.tagsService = tagsService;
        this.shape = shape;
        this.image = image;
        this.vSphere = vSphere;
        this.request = request;
        this.instanceName = instanceName;
        this.targetVm = targetVm;
        this.instanceRepository = instanceRepository;
        this.virtService = virtService;
        this.tags = tags;
    }

    public static DeployVSphereTemplateTaskBuilder builder() {
        return new DeployVSphereTemplateTaskBuilder();
    }

    private void asyncDeployTemplate() {
        LOG.debug("Executing deploy template job");
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        executeDeployRequest(headers);

        resolveInstanceNativeId();
        updateInstanceNativeId();

        resolveHardwareVersion(headers);
        updateHardwareVersionIfNeeded(headers);
        patchVmParams(headers);

        boolean isVmReadyToStart = getHardwareVersion(headers) == vSphere.getHardwareVersion();
        if (!isVmReadyToStart) {
            throw new ExpectedTaskException("Vm is not in correct state and can't be started");
        }
        timoutAllowWrapper(() -> {
            virtService.start(vSphere, vSphereTenant, targetVm);
            return null;
        });
        tagsService.updateTags(vSphereTenant, vSphere, targetVm, tags);
    }

    private void updateInstanceNativeId() {
        if (StringUtils.isBlank(targetVm.getNativeId())) {
            targetVm.setNativeId(vmId);
            instanceRepository.save(targetVm);
        }
    }

    private void patchVmParams(HashMap<String, String> headers) {
        if (!paramsPatched) {
            String updateCpu = UPDATE_CPU_TEMPLATE.replace(VSphereVirtualizationService.CPU_COUNT, String.valueOf(shape.getCpuCount()));
            String updateMemory = UPDATE_MEMORY_TEMPLATE.replace(VSphereVirtualizationService.MEMORY_SIZE, String.valueOf(shape.getMemorySizeMb()));
            String updateMemoryUrl = String.format(vSphere.getServer() + VSphereApiConstants.Vm.UPDATE_VM_MEMORY_TEMPLATE, vmId);
            String updateCpuUrl = String.format(vSphere.getServer() + VSphereApiConstants.Vm.UPDATE_VM_CPU_TEMPLATE, vmId);
            timoutAllowWrapper(() -> httpClient.doPatch(updateCpuUrl, vSphere, headers, updateCpu));
            timoutAllowWrapper(() -> httpClient.doPatch(updateMemoryUrl, vSphere, headers, updateMemory));
            paramsPatched = true;
        }
    }

    private void updateHardwareVersionIfNeeded(HashMap<String, String> headers) {
        if (!hwUpdated && vSphere.getHardwareVersion() != hardwareVersion) {
            String hardwareVersionUrl = String.format(vSphere.getServer() + VSphereApiConstants.Vm.HARDWARE_VERSION_UPDATE, vmId);
            String request = UPDATE_HARDWARE_TEMPLATE.replace(HW_VERSION_PLACEHOLDER, vSphere.getHardwareVersion().name());
            timoutAllowWrapper(() -> httpClient.doPost(hardwareVersionUrl, vSphere, headers, request));
        }
        hwUpdated = true;
    }

    private void resolveHardwareVersion(HashMap<String, String> headers) {
        if (hardwareVersion == null) {
            hardwareVersion = getHardwareVersion(headers);
        }
    }

    private HardwareVersions getHardwareVersion(HashMap<String, String> headers) {
        String hardwareVersionUrl = String.format(vSphere.getServer() + VSphereApiConstants.Vm.HARDWARE_VERSION, vmId);
        String response = httpClient.doGet(hardwareVersionUrl, vSphere, headers);
        String versionName = (String) JsonUtils.parseJson(response, BaseResponse.MAP_WRAPPER_REFERENCE)
            .getValue()
            .get("version");
        return HardwareVersions.valueOf(versionName);
    }


    private void resolveInstanceNativeId() {
        if (StringUtils.isBlank(vmId)) {
            List<VSphereVM> vSphereVMS = virtService.describeVMs(vSphere, vSphereTenant);
            VSphereVM target = vSphereVMS.stream()
                .filter(vm -> vm.getName().equals(instanceName))
                .findFirst()
                .orElseThrow(() -> new ExpectedTaskException("Can't describe instance with name " + instanceName));
            vmId = target.getNativeId();
        }
    }

    private void executeDeployRequest(HashMap<String, String> headers) {
        if (!deployExecuted) {
            VSpherePlacement vSpherePlacement = PlacementType.RESOURCE_POOL.buildPlacement(request);
            String bootRequest = DEPLOY_TEMPLATE.replace(VSphereVirtualizationService.VM_NAME, instanceName)
                .replace(VSphereVirtualizationService.PLACEMENT_DATASTORE, vSpherePlacement.getDatastore())
//                .replace(VSphereVirtualizationService.PLACEMENT_HOST, vSpherePlacement.getHost())
                .replace(VSphereVirtualizationService.PLACEMENT_FOLDER, vSpherePlacement.getFolder())
                .replace(VSphereVirtualizationService.PLACEMENT_RESOURCE_POOL, vSpherePlacement.getResourcePool());
            String deployTemplateUrl = String.format(vSphere.getServer() + VSphereApiConstants.Vm.DEPLOY_LIBRARY_TEMPLATE, image.getItemId());
            String response = timoutAllowWrapper(() -> httpClient.doPost(deployTemplateUrl, vSphere, headers, bootRequest));
            if (StringUtils.isNotBlank(response)) {
                Map<String, String> resource = (Map<String, String>) JsonUtils.parseJson(response, BaseResponse.MAP_WRAPPER_REFERENCE)
                    .getValue()
                    .get("resource_id");
                vmId = resource.get("id");
            }
            deployExecuted = true;
        }
    }

    private <T> T timoutAllowWrapper(Supplier<T> requestExecutor) {
        try {
            return requestExecutor.get();
        } catch (HttpRequestExecutionException ex) {
            if (!(ex.getCause() instanceof SocketTimeoutException)) { // expected behavior
                throw ex;
            }
            return null;
        }
    }

    @Override
    public Runnable getTask() {
        return this::asyncDeployTemplate;
    }

    public static final class DeployVSphereTemplateTaskBuilder {
        private String id;
        private IVSphereVirtualizationService virtService;
        private IVSphereHttpClient httpClient;
        private IInstanceRepository instanceRepository;
        private VSphereVM targetVm;
        private VSphereTenant vSphereTenant;
        private String instanceName;
        private VSphereShape shape;
        private VsphereImage image;
        private VSphere vSphere;
        private RunInstanceRequest request;
        private Map<String, String> tags;
        private IVSphereTagsService tagsService;

        private DeployVSphereTemplateTaskBuilder() {
        }

        public DeployVSphereTemplateTaskBuilder withId(String id) {
            this.id = id;
            return this;
        }

        public DeployVSphereTemplateTaskBuilder withRequest(RunInstanceRequest request) {
            this.request = request;
            return this;
        }

        public DeployVSphereTemplateTaskBuilder withVirtService(IVSphereVirtualizationService virtService) {
            this.virtService = virtService;
            return this;
        }

        public DeployVSphereTemplateTaskBuilder withHttpClient(IVSphereHttpClient httpClient) {
            this.httpClient = httpClient;
            return this;
        }

        public DeployVSphereTemplateTaskBuilder withTagService(IVSphereTagsService tagsService) {
            this.tagsService = tagsService;
            return this;
        }

        public DeployVSphereTemplateTaskBuilder withInstanceRepository(IInstanceRepository instanceRepository) {
            this.instanceRepository = instanceRepository;
            return this;
        }

        public DeployVSphereTemplateTaskBuilder withTargetVm(VSphereVM targetVm) {
            this.targetVm = targetVm;
            return this;
        }

        public DeployVSphereTemplateTaskBuilder withTags(Map<String, String> tags) {
            this.tags = tags;
            return this;
        }

        public DeployVSphereTemplateTaskBuilder withVSphereTenant(VSphereTenant vSphereTenant) {
            this.vSphereTenant = vSphereTenant;
            return this;
        }

        public DeployVSphereTemplateTaskBuilder withInstanceName(String instanceName) {
            this.instanceName = instanceName;
            return this;
        }

        public DeployVSphereTemplateTaskBuilder withShape(VSphereShape shape) {
            this.shape = shape;
            return this;
        }

        public DeployVSphereTemplateTaskBuilder withVSphere(VSphere vSphere) {
            this.vSphere = vSphere;
            return this;
        }

        public DeployVSphereTemplateTaskBuilder withImage(VsphereImage image) {
            this.image = image;
            return this;
        }

        public DeployVSphereTemplateTask build() {
            Assert.notNull(vSphereTenant, "tenant can't be null");
            Assert.notNull(shape, "shape can't be null");
            Assert.notNull(image, "image can't be null");
            Assert.notNull(vSphere, "vSphere can't be null");
            Assert.notNull(instanceName, "instanceName can't be null");
            Assert.notNull(targetVm, "targetVm can't be null");
            Assert.notNull(instanceRepository, "instanceRepository can't be null");
            Assert.notNull(httpClient, "httpClient can't be null");
            Assert.notNull(request, "request can't be null");
            Assert.notNull(virtService, "virtService can't be null");
            Assert.notNull(id, "id can't be null");
            return new DeployVSphereTemplateTask(id, vSphereTenant.getId(),
                vSphereTenant.getRegionId(), null, instanceRepository, virtService, httpClient, instanceName,
                vSphereTenant, shape, image, targetVm, vSphere, tagsService, tags, request);
        }
    }
}
