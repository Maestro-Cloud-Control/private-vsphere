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

import com.fasterxml.jackson.core.type.TypeReference;
import io.maestro3.agent.vsphere.client.IVSphereHttpClient;
import io.maestro3.agent.vsphere.client.VSphereApiConstants;
import io.maestro3.agent.vsphere.model.NetworkPortgroup;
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
import io.maestro3.agent.vsphere.model.response.BaseResponse;
import io.maestro3.sdk.internal.util.JsonUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;



@Service
public class VSphereInfrastructureService implements IVSphereInfrastructureService {
    private static final TypeReference<List<String>> STRING_LIST_REF = new TypeReference<List<String>>() {
    };
    private static final TypeReference<Map<String, Object>> MAP_REF = new TypeReference<Map<String, Object>>() {
    };
    private IVSphereHttpClient httpClient;

    @Autowired
    public VSphereInfrastructureService(IVSphereHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    @Override
    public List<VSphereDatacenter> listDatacenters(VSphere vSphere) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String datacenters = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.Datacenter.LIST,
            vSphere, headers);
        return JsonUtils.parseJson(datacenters, BaseResponse.MAP_LIST_REFERENCE)
            .getValue()
            .stream()
            .map(data -> new VSphereDatacenter((String) data.get("name"), (String) data.get("datacenter")))
            .collect(Collectors.toList());
    }

    @Override
    public List<VSphereNetworkModel> listNetworks(VSphere vSphere) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String nets = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.Network.LIST,
            vSphere, headers);
        return JsonUtils.parseJson(nets, BaseResponse.MAP_LIST_REFERENCE)
            .getValue()
            .stream()
            .map(data -> new VSphereNetworkModel((String) data.get("name"), (String) data.get("network"),
                NetworkPortgroup.valueOf((String) data.get("type"))))
            .collect(Collectors.toList());
    }

    @Override
    public List<VSphereNetworkModel> listNetworks(VSphere vSphere, String datacenterId) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String nets = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.Network.LIST_BY_DATACENTER_ID + datacenterId,
            vSphere, headers);
        return JsonUtils.parseJson(nets, BaseResponse.MAP_LIST_REFERENCE)
            .getValue()
            .stream()
            .map(data -> new VSphereNetworkModel((String) data.get("name"), (String) data.get("network"),
                NetworkPortgroup.valueOf((String) data.get("type"))))
            .collect(Collectors.toList());
    }

    @Override
    public List<VSphereCluster> listClusters(VSphere vSphere) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String clusters = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.Cluster.LIST,
            vSphere, headers);
        return JsonUtils.parseJson(clusters, BaseResponse.MAP_LIST_REFERENCE)
            .getValue()
            .stream()
            .map(data -> new VSphereCluster((String) data.get("name"), (String) data.get("cluster")))
            .collect(Collectors.toList());
    }

    @Override
    public Map<String, List<VSphereCluster>> listClusters(VSphere vSphere, List<VSphereDatacenter> datacenters) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        Map<String, List<VSphereCluster>> response = new HashMap<>();
        for (VSphereDatacenter datacenter : datacenters) {
            response.put(datacenter.getId(), listClusters(vSphere, datacenter.getId()));
        }
        return response;
    }

    @Override
    public List<VSphereCluster> listClusters(VSphere vSphere, String datacenter) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String clusters = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.Cluster.LIST_BY_DATACENTER + datacenter,
            vSphere, headers);
        return JsonUtils.parseJson(clusters, BaseResponse.MAP_LIST_REFERENCE)
            .getValue()
            .stream()
            .map(data -> new VSphereCluster((String) data.get("name"), (String) data.get("cluster")))
            .collect(Collectors.toList());
    }

    @Override
    public List<VSphereFolder> listFolders(VSphere vSphere, String datacenter) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String folders = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.Folder.LIST_BY_DATACENTER + datacenter,
            vSphere, headers);
        return JsonUtils.parseJson(folders, BaseResponse.MAP_LIST_REFERENCE)
            .getValue()
            .stream()
            .map(data -> new VSphereFolder((String) data.get("name"), (String) data.get("folder")))
            .collect(Collectors.toList());
    }

    @Override
    public List<VSphereContentLibrary> listLibraries(VSphere vSphere) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String libs = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.ContentLibrary.LIST,
            vSphere, headers);
        List<String> ids = JsonUtils.parseJson(libs, STRING_LIST_REF);

        return ids.stream()
            .map(id -> JsonUtils.parseJson(httpClient.doGet(vSphere.getServer() + VSphereApiConstants.ContentLibrary.GET_BY_ID + id,
                vSphere, headers), MAP_REF))
            .map(data -> new VSphereContentLibrary((String) data.get("name"), (String) data.get("id")))
            .collect(Collectors.toList());
    }

    @Override
    public List<VSphereDatastore> listDatastores(VSphere vSphere, String datacenter) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String datastores = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.Datastore.LIST_BY_DATACENTER + datacenter,
            vSphere, headers);
        return JsonUtils.parseJson(datastores, BaseResponse.MAP_LIST_REFERENCE)
            .getValue()
            .stream()
            .map(data -> new VSphereDatastore((String) data.get("name"), (String) data.get("datastore")))
            .collect(Collectors.toList());
    }

    @Override
    public List<VSphereResourcePool> listResourcePools(VSphere vSphere, String datacenter) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String pools = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.ResourcePool.LIST_BY_DATACENTER + datacenter,
            vSphere, headers);
        return JsonUtils.parseJson(pools, BaseResponse.MAP_LIST_REFERENCE)
            .getValue()
            .stream()
            .map(data -> new VSphereResourcePool((String) data.get("name"), (String) data.get("resource_pool")))
            .collect(Collectors.toList());
    }

    @Override
    public List<VSphereResourcePool> listResourcePools(VSphere vSphere, String datacenter, String cluster) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String pools = httpClient.doGet(vSphere.getServer()
            + String.format(VSphereApiConstants.ResourcePool.LIST_BY_DATACENTER_AND_CLUSTER, datacenter, cluster),
            vSphere, headers);
        return JsonUtils.parseJson(pools, BaseResponse.MAP_LIST_REFERENCE)
            .getValue()
            .stream()
            .map(data -> new VSphereResourcePool((String) data.get("name"), (String) data.get("resource_pool")))
            .collect(Collectors.toList());
    }

    @Override
    public List<VSphereHost> listHosts(VSphere vSphere, String datacenter) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String pools = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.Host.LIST_BY_DATACENTER + datacenter,
            vSphere, headers);
        return JsonUtils.parseJson(pools, BaseResponse.MAP_LIST_REFERENCE)
            .getValue()
            .stream()
            .map(data -> new VSphereHost((String) data.get("name"), (String) data.get("host")))
            .collect(Collectors.toList());
    }

    @Override
    public List<VSphereHost> listHosts(VSphere vSphere, String datacenter, String cluster) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String pools = httpClient.doGet(vSphere.getServer()
            + String.format(VSphereApiConstants.Host.LIST_BY_DATACENTER_AND_CLUSTER, datacenter, cluster),
            vSphere, headers);
        return JsonUtils.parseJson(pools, BaseResponse.MAP_LIST_REFERENCE)
            .getValue()
            .stream()
            .map(data -> new VSphereHost((String) data.get("name"), (String) data.get("host")))
            .collect(Collectors.toList());
    }

    @Override
    public List<VSphereLibraryItem> listContentLibraryItems(VSphere vSphere, String library) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String libs = httpClient.doGet(vSphere.getServer() + VSphereApiConstants.ContentLibrary.LIST_ITEMS_BY_ID + library,
            vSphere, headers);
        List<String> ids = JsonUtils.parseJson(libs, STRING_LIST_REF);

        return ids.stream()
            .map(id -> JsonUtils.parseJson(httpClient.doGet(vSphere.getServer() + VSphereApiConstants.ContentLibrary.GET_ITEM_BY_ID + id,
                vSphere, headers), MAP_REF))
            .map(data -> new VSphereLibraryItem((String) data.get("name"), (String) data.get("id"), (String) data.get("last_modified_time")))
            .collect(Collectors.toList());
    }
}
