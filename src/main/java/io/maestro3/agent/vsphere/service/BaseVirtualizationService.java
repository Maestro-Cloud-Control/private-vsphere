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

import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;
import io.maestro3.agent.vsphere.model.VSphereVersion;
import io.maestro3.agent.vsphere.model.disk.VSphereDisk;
import io.maestro3.sdk.v3.model.instance.SdkInstanceState;
import io.maestro3.sdk.v3.request.instance.RunInstanceRequest;
import io.maestro3.sdk.v3.request.volume.AttachVolumeRequest;
import io.maestro3.sdk.v3.request.volume.CreateAndAttachVolumeRequest;
import io.maestro3.sdk.v3.request.volume.DetachVolumeRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Service
@Primary
public class BaseVirtualizationService implements IVSphereVirtualizationService {
    private static final VSphereVersion DEFAULT_VERSION = VSphereVersion.V7_0_U2;

    private Map<VSphereVersion, IVSphereVirtualizationService> services = new HashMap<>();

    @Autowired
    public BaseVirtualizationService(List<IVSphereVirtualizationService> servicesList) {
        servicesList.forEach(
            s -> s.getSupportedVersions().forEach(
                version -> this.services.put(version, s)
            )
        );
        services.computeIfAbsent(DEFAULT_VERSION, (k) -> {
            throw new RuntimeException("Failed to find service for default version " + DEFAULT_VERSION);
        });
    }

    @Override
    public VSphereVM run(VSphere vSphere, VSphereTenant vSphereTenant, RunInstanceRequest runInstanceRequest) {
        return getVirtService(vSphere).run(vSphere, vSphereTenant, runInstanceRequest);
    }

    @Override
    public void start(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm) {
        getVirtService(vSphere).start(vSphere, vSphereTenant, vm);
    }

    @Override
    public void stop(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm) {
        getVirtService(vSphere).stop(vSphere, vSphereTenant, vm);

    }

    @Override
    public void reboot(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm) {
        getVirtService(vSphere).reboot(vSphere, vSphereTenant, vm);

    }

    @Override
    public void terminate(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm) {
        getVirtService(vSphere).terminate(vSphere, vSphereTenant, vm);
    }

    @Override
    public List<VSphereVM> describeVMs(VSphere vSphere, VSphereTenant vSphereTenant) {
        return getVirtService(vSphere).describeVMs(vSphere, vSphereTenant);
    }

    @Override
    public SdkInstanceState getInstanceState(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm) {
        return getVirtService(vSphere).getInstanceState(vSphere, vSphereTenant, vm);
    }

    @Override
    public boolean isResourceAvailable(VSphere vSphere, VSphereTenant vSphereTenant, String url) {
        return getVirtService(vSphere).isResourceAvailable(vSphere, vSphereTenant, url);
    }

    @Override
    public void detachDisk(VSphere vSphere, VSphereTenant vSphereTenant, DetachVolumeRequest request) {
        getVirtService(vSphere).detachDisk(vSphere, vSphereTenant, request);
    }

    @Override
    public VSphereDisk createAndAttachDisk(VSphere vSphere, VSphereTenant tenant, VSphereVM vm, CreateAndAttachVolumeRequest request) {
        return getVirtService(vSphere).createAndAttachDisk(vSphere, tenant, vm, request);
    }

    @Override
    public VSphereDisk attachDisk(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm, AttachVolumeRequest request) {
        return getVirtService(vSphere).attachDisk(vSphere, vSphereTenant, vm, request);
    }

    @Override
    public List<VSphereVersion> getSupportedVersions() {
        return new ArrayList<>(services.keySet());
    }

    private IVSphereVirtualizationService getVirtService(VSphere sphere) {
        return services.get(sphere.getVersion() != null ? sphere.getVersion() : DEFAULT_VERSION);
    }
}
