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

import io.maestro3.sdk.internal.util.StringUtils;
import io.maestro3.sdk.v3.request.instance.RunInstanceRequest;

import java.util.Arrays;
import java.util.List;


public enum PlacementType {
    CLUSTER("Cluster placement", DeployType.ISO) {
        public boolean isRequestValid(RunInstanceRequest request) {
            String cluster = request.getAdditionalData().get(CLUSTER_PARAM);
            String datastore = request.getAdditionalData().get(DATASTORE_PARAM);
            String folder = request.getAdditionalData().get(FOLDER_PARAM);
            return StringUtils.isNotBlank(cluster) && StringUtils.isNotBlank(datastore)
                && StringUtils.isNotBlank(folder);
        }

        @Override
        public VSpherePlacement buildPlacement(RunInstanceRequest request) {
            VSpherePlacement vSpherePlacement = new VSpherePlacement();
            vSpherePlacement.setDatastore(request.getAdditionalData().get(DATASTORE_PARAM));
            vSpherePlacement.setFolder(request.getAdditionalData().get(FOLDER_PARAM));
            vSpherePlacement.setCluster(request.getAdditionalData().get(CLUSTER_PARAM));
            return vSpherePlacement;
        }
    },
    RESOURCE_POOL ("Resource pool placement", DeployType.ISO, DeployType.CONTENT_TEMPLATE){
        @Override
        public boolean isRequestValid(RunInstanceRequest request) {
            String datastore = request.getAdditionalData().get(DATASTORE_PARAM);
            String folder = request.getAdditionalData().get(FOLDER_PARAM);
            String pool = request.getAdditionalData().get(POOL_PARAM);
            return StringUtils.isNotBlank(pool) && StringUtils.isNotBlank(datastore)
                && StringUtils.isNotBlank(folder);
        }

        @Override
        public VSpherePlacement buildPlacement(RunInstanceRequest request) {
            VSpherePlacement vSpherePlacement = new VSpherePlacement();
            vSpherePlacement.setDatastore(request.getAdditionalData().get(DATASTORE_PARAM));
            vSpherePlacement.setFolder(request.getAdditionalData().get(FOLDER_PARAM));
            vSpherePlacement.setResourcePool(request.getAdditionalData().get(POOL_PARAM));
            return vSpherePlacement;
        }
    },
    HOST ("Host placement", DeployType.ISO){
        @Override
        public boolean isRequestValid(RunInstanceRequest request) {
            String datastore = request.getAdditionalData().get(DATASTORE_PARAM);
            String folder = request.getAdditionalData().get(FOLDER_PARAM);
            String host = request.getAdditionalData().get(HOST_PARAM);
            return StringUtils.isNotBlank(host) && StringUtils.isNotBlank(datastore)
                && StringUtils.isNotBlank(folder);
        }

        @Override
        public VSpherePlacement buildPlacement(RunInstanceRequest request) {
            VSpherePlacement vSpherePlacement = new VSpherePlacement();
            vSpherePlacement.setDatastore(request.getAdditionalData().get(DATASTORE_PARAM));
            vSpherePlacement.setFolder(request.getAdditionalData().get(FOLDER_PARAM));
            vSpherePlacement.setHost(request.getAdditionalData().get(HOST_PARAM));
            return vSpherePlacement;
        }
    };
    public static final String CLUSTER_PARAM = "clusterId";
    public static final String DATASTORE_PARAM = "datastoreId";
    public static final String FOLDER_PARAM = "folderId";
    public static final String POOL_PARAM = "resPoolId";
    public static final String HOST_PARAM = "hostId";
    private List<DeployType> deployTypes;
    private String title;

    PlacementType(String title, DeployType... deployTypes) {
        this.deployTypes = Arrays.asList(deployTypes);
        this.title = title;
    }

    public List<DeployType> getDeployTypes() {
        return deployTypes;
    }

    public String getTitle() {
        return title;
    }

    public boolean isRequestValid(RunInstanceRequest request) {
        throw new UnsupportedOperationException(String.format("Placement type %s is not supported", this));
    }

    public VSpherePlacement buildPlacement(RunInstanceRequest region) {
        throw new UnsupportedOperationException(String.format("Placement type %s is not supported", this));
    }
}
