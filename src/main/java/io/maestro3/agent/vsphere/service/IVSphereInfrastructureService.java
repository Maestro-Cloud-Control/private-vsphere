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
import io.maestro3.agent.vsphere.model.VSphereCluster;
import io.maestro3.agent.vsphere.model.VSphereContentLibrary;
import io.maestro3.agent.vsphere.model.VSphereDatacenter;
import io.maestro3.agent.vsphere.model.VSphereDatastore;
import io.maestro3.agent.vsphere.model.VSphereFolder;
import io.maestro3.agent.vsphere.model.VSphereHost;
import io.maestro3.agent.vsphere.model.VSphereLibraryItem;
import io.maestro3.agent.vsphere.model.VSphereNetworkModel;
import io.maestro3.agent.vsphere.model.VSphereResourcePool;

import java.util.List;
import java.util.Map;


public interface IVSphereInfrastructureService {

    List<VSphereDatacenter> listDatacenters(VSphere vSphere);

    List<VSphereNetworkModel> listNetworks(VSphere vSphere);

    List<VSphereNetworkModel> listNetworks(VSphere vSphere, String datacenterId);

    List<VSphereCluster> listClusters(VSphere vSphere);

    Map<String, List<VSphereCluster>> listClusters(VSphere vSphere, List<VSphereDatacenter> datacenters);

    List<VSphereCluster> listClusters(VSphere vSphere, String datacenter);

    List<VSphereFolder> listFolders(VSphere vSphere, String datacenter);

    List<VSphereContentLibrary> listLibraries(VSphere vSphere);

    List<VSphereDatastore> listDatastores(VSphere vSphere, String datacenter);

    List<VSphereLibraryItem> listContentLibraryItems(VSphere vSphere, String library);

    List<VSphereResourcePool> listResourcePools(VSphere region, String datacenterId);

    List<VSphereResourcePool> listResourcePools(VSphere region, String datacenterId, String clusterId);

    List<VSphereHost> listHosts(VSphere region, String datacenterId);

    List<VSphereHost> listHosts(VSphere region, String datacenterId, String clusterId);

}
