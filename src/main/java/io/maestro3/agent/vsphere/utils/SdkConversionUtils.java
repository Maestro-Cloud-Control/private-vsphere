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
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereShape;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;
import io.maestro3.agent.vsphere.model.disk.VSphereDisk;
import io.maestro3.sdk.v3.model.instance.SdkInstance;
import io.maestro3.sdk.v3.model.instance.SdkInstances;
import io.maestro3.sdk.v3.model.instance.SdkVSphereInstance;
import io.maestro3.sdk.v3.model.instance.SdkVolume;
import io.maestro3.sdk.v3.request.instance.RunInstanceRequest;

import java.util.ArrayList;
import java.util.List;


public final class SdkConversionUtils {

    private SdkConversionUtils() {
        throw new UnsupportedOperationException("Instantiation is forbidden.");
    }

    public static SdkVSphereInstance convertInstance(VSphere region, VSphereTenant tenant, VSphereVM vm) {
        SdkVSphereInstance sdkInstance = new SdkVSphereInstance();

        sdkInstance.setInstanceId(vm.getId());
        sdkInstance.setTenant(tenant.getTenantAlias());
        sdkInstance.setRegion(region.getRegionAlias());
        sdkInstance.setState(vm.getState());

        return sdkInstance;
    }

    public static SdkInstances convertToInstances(VSphere region, VSphereTenant tenant, VSphereVM vm, RunInstanceRequest request) {
        List<SdkInstance> instances = new ArrayList<>();
        VSphereShape shape = region.resolveShapeByName(request.getShape());
        SdkVSphereInstance sdkInstance = new SdkVSphereInstance();

        sdkInstance.setInstanceId(vm.getId());
        sdkInstance.setTenant(tenant.getTenantAlias());
        sdkInstance.setRegion(region.getRegionAlias());
        sdkInstance.setState(vm.getState());
        sdkInstance.setInstanceName(request.getInstanceName());
        sdkInstance.setCpuCount(shape.getCpuCount());
        sdkInstance.setMemoryMb((int) shape.getMemorySizeMb());
        sdkInstance.setInstanceType(request.getShape());
        sdkInstance.setDiskSize(shape.getDiskSizeMb());
        instances.add(sdkInstance);
        return new SdkInstances(instances);
    }

    public static SdkVolume convertToVolume(VSphereDisk disk) {
        SdkVolume sdkVolume = new SdkVolume();
        sdkVolume.setVolumeId(disk.getId());
        sdkVolume.setVolumeName(disk.getName());
        sdkVolume.setSizeLabel(disk.getSizeInGB() + " GB");
        sdkVolume.setState(disk.isAttached()
            ? DiskState.IN_USE.getStateString()
            : DiskState.AVAILABLE.getStateString());
        sdkVolume.setInstanceId(disk.getVmId());
        return sdkVolume;
    }
}
