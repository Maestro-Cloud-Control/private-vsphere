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
import io.maestro3.agent.vsphere.model.VSphereVersion;
import io.maestro3.agent.vsphere.model.disk.VSphereDisk;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;
import io.maestro3.sdk.v3.model.instance.SdkInstanceState;
import io.maestro3.sdk.v3.request.instance.RunInstanceRequest;
import io.maestro3.sdk.v3.request.volume.AttachVolumeRequest;
import io.maestro3.sdk.v3.request.volume.CreateAndAttachVolumeRequest;
import io.maestro3.sdk.v3.request.volume.DetachVolumeRequest;

import java.util.List;


public interface IVSphereVirtualizationService {
    VSphereVM run(VSphere vSphere, VSphereTenant vSphereTenant, RunInstanceRequest runInstanceRequest);

    void start(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm);

    void stop(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm);

    void reboot(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm);

    void terminate(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm);

    List<VSphereVM> describeVMs(VSphere vSphere, VSphereTenant vSphereTenant);

    SdkInstanceState getInstanceState(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm);

    boolean isResourceAvailable(VSphere vSphere, VSphereTenant vSphereTenant, String url);

    void detachDisk(VSphere vSphere, VSphereTenant vSphereTenant, DetachVolumeRequest request);

    VSphereDisk createAndAttachDisk(VSphere vSphere, VSphereTenant tenant, VSphereVM vm, CreateAndAttachVolumeRequest request);

    VSphereDisk attachDisk(VSphere vSphere, VSphereTenant vSphereTenant, VSphereVM vm, AttachVolumeRequest request);

    List<VSphereVersion> getSupportedVersions();
}
