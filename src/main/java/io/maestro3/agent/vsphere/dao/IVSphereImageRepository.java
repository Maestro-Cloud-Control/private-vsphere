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

package io.maestro3.agent.vsphere.dao;

import io.maestro3.agent.dao.IImageRepository;
import io.maestro3.agent.vsphere.model.image.VsphereImage;

import java.util.List;


public interface IVSphereImageRepository extends IImageRepository {

    List<VsphereImage> findAll();

    List<VsphereImage> findImageForTenantInRegion(String vSphereTenant, String vSphereId);

    List<VsphereImage> findByVSphereId(String vSphereId);

    VsphereImage findImageForTenantInRegionByAlias(String vSphereTenant, String vSphereId, String alias);

    void save(VsphereImage image);

}
