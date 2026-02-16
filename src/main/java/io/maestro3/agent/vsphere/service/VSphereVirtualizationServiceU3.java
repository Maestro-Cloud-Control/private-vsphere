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

import io.maestro3.agent.tasks.ITaskExecutor;
import io.maestro3.agent.vsphere.client.IVSphereHttpClient;
import io.maestro3.agent.vsphere.client.VSphereApiConstants;
import io.maestro3.agent.vsphere.dao.IInstanceRepository;
import io.maestro3.agent.vsphere.dao.IVSphereDiskRepository;
import io.maestro3.agent.vsphere.dao.IVSphereImageRepository;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereVersion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;


@Component
public class VSphereVirtualizationServiceU3 extends VSphereVirtualizationService {

    @Autowired
    public VSphereVirtualizationServiceU3(IVSphereHttpClient httpClient, IVSphereImageRepository imageRepository,
                                          IInstanceRepository instanceRepository, ITaskExecutor taskExecutor,
                                          IVSphereDiskRepository vSphereDiskRepository, IVSphereTagsService tagsService) throws IOException {
        super(httpClient, imageRepository, instanceRepository, taskExecutor, vSphereDiskRepository, tagsService,
            "bootVSphereVmU3.json", VSphereVersion.V7_0_U2);
    }

    @Override
    protected String getCreateVmUrl(VSphere vSphere) {
        return vSphere.getServer() + VSphereApiConstants.Vm.VM_ENDPOINT_U3;
    }

    @Override
    protected String extractVmId(String response) {
        return response.replace("\"", "");
    }
}
