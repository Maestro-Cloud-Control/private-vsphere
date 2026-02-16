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

package io.maestro3.agent.vsphere.model;


public enum RegionType {
    VCENTER ("Region as vCenter") {
        @Override
        public String getSearchString(VSphereTenant tenant) {
            return String.format("?filter.datacenters.1=%s", tenant.getDatacenterId());
        }
    },
    DATACENTER ("Region as datacenter"){
        @Override
        public String getSearchString(VSphereTenant tenant) {
            return String.format("?filter.clusters.1=%s", tenant.getClusterId());
        }
    },
    CLUSTER ("Region as cluster"){
        @Override
        public String getSearchString(VSphereTenant tenant) {
            return String.format("?filter.folders.1=%s&filter.clusters.1=%s",
                tenant.getVmFolder(), tenant.getClusterId());
        }
    };
    private final String title;

    RegionType(String title) {
        this.title = title;
    }

    public String getTitle(){
        return title;
    }

    public abstract String getSearchString(VSphereTenant tenant);
}
