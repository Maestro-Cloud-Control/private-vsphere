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

import io.maestro3.agent.model.base.ResourceTag;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;

import java.util.List;
import java.util.Map;
import java.util.Set;


public interface IVSphereTagsService {

    VSphereVM updateTags(VSphereTenant tenant, VSphere region, VSphereVM vm, Map<String, String> tags);

    VSphereVM removeTags(VSphereTenant tenant, VSphere region, VSphereVM vm, Set<String> tagKeys);

    List<String> getAttachedTagIds(VSphere region, String nativeId);

    List<String> getAvailableTags(VSphere region);

    List<ResourceTag> processTags(VSphere sphere, List<String> tags);
}
