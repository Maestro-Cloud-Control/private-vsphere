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

package io.maestro3.agent.vsphere.model.request;

import com.fasterxml.jackson.annotation.JsonValue;


public enum TagAssociableType {
    CLUSTER("ClusterComputeResource"),
    DISTRIBUTED_SWITCH("DistributedVirtualSwitch"),
    VMWARE_DISTRIBUTED_SWITCH("VmwareDistributedVirtualSwitch"),
    LIBRARY_ITEM("com.vmware.content.library.Item"),
    RESOURCE_POOL("ResourcePool"),
    FOLDER("Folder"),
    HOST_NETWORK("HostNetwork"),
    DISTRIBUTED_PORTGROUP("DistributedVirtualPortgroup"),
    VIRT_APP("VirtualApp"),
    STORAGE_POD("StoragePod"),
    DATASTORE("Datastore"),
    NETWORK("Network"),
    DATACENTER("Datacenter"),
    LIBRARY("com.vmware.content.Library"),
    HOST_SYSTEM("HostSystem"),
    OPAQUE_NETWORK("OpaqueNetwork"),
    VM("VirtualMachine");

    private String type;

    TagAssociableType(String type) {
        this.type = type;
    }

    @JsonValue
    public String getType() {
        return type;
    }}
