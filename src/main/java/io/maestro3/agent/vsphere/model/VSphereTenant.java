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

import io.maestro3.agent.model.base.BaseTenant;
import io.maestro3.agent.model.base.PrivateCloudType;


public class VSphereTenant extends BaseTenant {

    private String clusterId;
    private String vmFolder;
    private String host;
    private String datacenterId;
    private String datastoreName;
    private String datastoreId;
    private String isoFolder;
    private String libraryId;
    private PlacementType placementType = PlacementType.RESOURCE_POOL;
    private DeployType deployType;

    public VSphereTenant() {
        super(PrivateCloudType.VSPHERE);
    }


    public String getLibraryId() {
        return libraryId;
    }

    public void setLibraryId(String libraryId) {
        this.libraryId = libraryId;
    }

    public PlacementType getPlacementType() {
        return placementType;
    }

    public void setPlacementType(PlacementType placementType) {
        this.placementType = placementType;
    }

    public DeployType getDeployType() {
        return deployType;
    }

    public void setDeployType(DeployType deployType) {
        this.deployType = deployType;
    }

    public String getDatastoreName() {
        return datastoreName;
    }

    public void setDatastoreName(String datastoreName) {
        this.datastoreName = datastoreName;
    }

    public String getDatastoreId() {
        return datastoreId;
    }

    public void setDatastoreId(String datastoreId) {
        this.datastoreId = datastoreId;
    }

    public String getIsoFolder() {
        return isoFolder;
    }

    public void setIsoFolder(String isoFolder) {
        this.isoFolder = isoFolder;
    }

    public String getVmFolder() {
        return vmFolder;
    }

    public void setVmFolder(String vmFolder) {
        this.vmFolder = vmFolder;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public String getClusterId() {
        return clusterId;
    }

    public void setClusterId(String clusterId) {
        this.clusterId = clusterId;
    }

    public String getDatacenterId() {
        return datacenterId;
    }

    public void setDatacenterId(String datacenterId) {
        this.datacenterId = datacenterId;
    }

}
