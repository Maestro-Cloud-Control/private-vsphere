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

import io.maestro3.agent.model.base.BaseRegion;
import io.maestro3.agent.model.base.PrivateCloudType;

import java.util.HashMap;
import java.util.Map;


public class VSphere extends BaseRegion<VSphereShape> {

    private String server;
    private String username;
    private String password;
    private RegionType regionType;
    private String datacenter;
    private String cluster;
    private VSphereVersion version;
    private Map<String, NetworkPortgroup> network = new HashMap<>();
    private HardwareVersions hardwareVersion = HardwareVersions.VMX_13;

    public VSphere() {
        super(PrivateCloudType.VSPHERE);
    }

    public VSphere(String server, String regionAlias, String username, String password, boolean managementAvailable) {
        super(PrivateCloudType.VSPHERE);
        this.server = server;
        this.username = username;
        this.password = password;
        setRegionAlias(regionAlias);
        setManagementAvailable(managementAvailable);
    }

    public VSphereShape resolveShapeByName(String name) {
        for (VSphereShape allowedShape : getAllowedShapes()) {
            if (allowedShape.getNameAlias().equalsIgnoreCase(name)) {
                return allowedShape;
            }
        }
        return null;
    }

    public VSphereVersion getVersion() {
        return version;
    }

    public void setVersion(VSphereVersion version) {
        this.version = version;
    }

    public String getDatacenter() {
        return datacenter;
    }

    public void setDatacenter(String datacenter) {
        this.datacenter = datacenter;
    }

    public String getCluster() {
        return cluster;
    }

    public void setCluster(String cluster) {
        this.cluster = cluster;
    }

    public HardwareVersions getHardwareVersion() {
        return hardwareVersion;
    }

    public void setHardwareVersion(HardwareVersions hardwareVersion) {
        this.hardwareVersion = hardwareVersion;
    }


    public RegionType getRegionType() {
        return regionType;
    }

    public void setRegionType(RegionType regionType) {
        this.regionType = regionType;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getServer() {
        return server;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }


    public void setServer(String server) {
        this.server = server;
    }

    public Map<String, NetworkPortgroup> getNetwork() {
        return network;
    }

    public void setNetwork(Map<String, NetworkPortgroup> network) {
        this.network = network;
    }
}
