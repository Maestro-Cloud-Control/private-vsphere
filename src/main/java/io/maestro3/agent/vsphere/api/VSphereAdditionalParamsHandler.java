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

package io.maestro3.agent.vsphere.api;

import io.maestro3.agent.exception.ReadableAgentException;
import io.maestro3.agent.vsphere.dao.IVSphereRegionRepository;
import io.maestro3.agent.vsphere.dao.IVSphereTenantRepository;
import io.maestro3.agent.vsphere.model.DeployType;
import io.maestro3.agent.vsphere.model.RegionType;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereCluster;
import io.maestro3.agent.vsphere.model.VSphereDatastore;
import io.maestro3.agent.vsphere.model.VSphereFolder;
import io.maestro3.agent.vsphere.model.VSphereHost;
import io.maestro3.agent.vsphere.model.VSphereResourcePool;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.service.IVSphereInfrastructureService;
import io.maestro3.agent.vsphere.service.IVSphereVirtualizationService;
import io.maestro3.agent.vsphere.service.configuration.VSphereWizardItems;
import io.maestro3.sdk.internal.util.CollectionUtils;
import io.maestro3.sdk.v3.core.ActionType;
import io.maestro3.sdk.v3.request.agent.AdditionalParametersRequest;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStepData;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkSelectItem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;


@Component
public class VSphereAdditionalParamsHandler extends AbstractVSphereActionHandler<AdditionalParametersRequest, SdkPrivateStepData> {

    private IVSphereRegionRepository regionRepository;
    private IVSphereTenantRepository tenantRepository;
    protected IVSphereVirtualizationService virtualizationService;
    protected IVSphereInfrastructureService infrastructureService;

    @Autowired
    public VSphereAdditionalParamsHandler(IVSphereVirtualizationService virtualizationService,
                                          IVSphereInfrastructureService infrastructureService,
                                          IVSphereRegionRepository regionRepository,
                                          IVSphereTenantRepository tenantRepository) {
        super(AdditionalParametersRequest.class, ActionType.ADDITIONAL_PARAM_ACTION);
        this.virtualizationService = virtualizationService;
        this.infrastructureService = infrastructureService;
        this.regionRepository = regionRepository;
        this.tenantRepository = tenantRepository;
    }

    @Override
    protected SdkPrivateStepData handlePayload(ActionType action, AdditionalParametersRequest request) {
        String regionAlias = request.getRegion();
        VSphere region = regionRepository.findByAliasInCloud(regionAlias);
        String tenantAlias = request.getTenantName();
        VSphereTenant tenant = tenantRepository.findByTenantAliasAndRegionIdInCloud(tenantAlias, region.getId());
        RegionType regionType = region.getRegionType();
        DeployType deployType = tenant.getDeployType();
        if (deployType == DeployType.CONTENT_TEMPLATE) {
            return buildDataForPoolPlacement(region, tenant, regionType);
        } else {
            return buildDataForIsoDeploy(region, tenant, regionType);
        }
    }

    private SdkPrivateStepData buildDataForIsoDeploy(VSphere region, VSphereTenant tenant, RegionType regionType) {
        switch (tenant.getPlacementType()) {
            case RESOURCE_POOL:
                return buildDataForPoolPlacement(region, tenant, regionType);
            case CLUSTER:
                return buildDataForClusterPlacement(region, tenant, regionType);
            case HOST:
                return buildDataForHostPlacement(region, tenant, regionType);
            default:
                throw new ReadableAgentException("Unknown placement type");
        }
    }

    private SdkPrivateStepData buildDataForPoolPlacement(VSphere region, VSphereTenant tenant, RegionType regionType) {
        String datacenterId = regionType == RegionType.VCENTER ? tenant.getDatacenterId() : region.getDatacenter();
        List<VSphereDatastore> datastores = validate(infrastructureService.listDatastores(region, datacenterId), "datastores");
        List<VSphereFolder> folders = validate(infrastructureService.listFolders(region, datacenterId), "folders");
        List<VSphereResourcePool> pools;
        switch (regionType) {
            case VCENTER:
                pools = infrastructureService.listResourcePools(region, datacenterId);
                break;
            case DATACENTER:
                pools = infrastructureService.listResourcePools(region, datacenterId, tenant.getClusterId());
                break;
            case CLUSTER:
                pools = infrastructureService.listResourcePools(region, datacenterId, tenant.getClusterId());
                folders = folders.stream().filter(f -> f.getId().equals(tenant.getVmFolder())).collect(Collectors.toList());
                break;
            default:
                throw new ReadableAgentException("Unknown region type");
        }
        List<SdkSelectItem> selectItems = Arrays.asList(
            VSphereWizardItems.buildParamDatastoreSelect(validate(datastores, "resource pools")),
            VSphereWizardItems.buildParamFolderSelect(folders),
            VSphereWizardItems.buildParamPoolSelect(pools));
        return SdkPrivateStepData.builder()
            .withSelect(selectItems).build();
    }

    private SdkPrivateStepData buildDataForClusterPlacement(VSphere region, VSphereTenant tenant, RegionType regionType) {
        String datacenterId = regionType == RegionType.VCENTER ? tenant.getDatacenterId() : region.getDatacenter();
        List<VSphereDatastore> datastores = validate(infrastructureService.listDatastores(region, datacenterId), "datastores");
        List<VSphereFolder> folders = validate(infrastructureService.listFolders(region, datacenterId), "folders");
        List<VSphereCluster> clusters = infrastructureService.listClusters(region, datacenterId);
        switch (regionType) {
            case VCENTER:
                break;
            case DATACENTER:
                clusters = clusters.stream().filter(c -> c.getId().equals(tenant.getClusterId())).collect(Collectors.toList());
                break;
            case CLUSTER:
                clusters = clusters.stream().filter(c -> c.getId().equals(tenant.getClusterId())).collect(Collectors.toList());
                folders = folders.stream().filter(f -> f.getId().equals(tenant.getVmFolder())).collect(Collectors.toList());
                break;
            default:
                throw new ReadableAgentException("Unknown region type");
        }
        List<SdkSelectItem> selectItems = Arrays.asList(
            VSphereWizardItems.buildParamDatastoreSelect(validate(datastores, "resource pools")),
            VSphereWizardItems.buildParamFolderSelect(folders),
            VSphereWizardItems.buildParamClusterSelect(clusters));
        return SdkPrivateStepData.builder()
            .withSelect(selectItems).build();
    }

    private SdkPrivateStepData buildDataForHostPlacement(VSphere region, VSphereTenant tenant, RegionType regionType) {
        String datacenterId = regionType == RegionType.VCENTER ? tenant.getDatacenterId() : region.getDatacenter();
        List<VSphereDatastore> datastores = validate(infrastructureService.listDatastores(region, datacenterId), "datastores");
        List<VSphereFolder> folders = validate(infrastructureService.listFolders(region, datacenterId), "folders");
        List<VSphereHost> hosts;
        switch (regionType) {
            case VCENTER:
                hosts = infrastructureService.listHosts(region, datacenterId);
                break;
            case DATACENTER:
                hosts = infrastructureService.listHosts(region, datacenterId, tenant.getClusterId());
                break;
            case CLUSTER:
                hosts = infrastructureService.listHosts(region, datacenterId, tenant.getClusterId());
                folders = folders.stream().filter(f -> f.getId().equals(tenant.getVmFolder())).collect(Collectors.toList());
                break;
            default:
                throw new ReadableAgentException("Unknown region type");
        }
        List<SdkSelectItem> selectItems = Arrays.asList(
            VSphereWizardItems.buildParamDatastoreSelect(validate(datastores, "resource pools")),
            VSphereWizardItems.buildParamFolderSelect(folders),
            VSphereWizardItems.buildParamHostSelect(hosts));
        return SdkPrivateStepData.builder()
            .withSelect(selectItems).build();
    }

    private <T> List<T> validate(List<T> list, String entity) {
        if (CollectionUtils.isEmpty(list)) {
            throw new ReadableAgentException("There are no available " + entity);
        }
        return list;
    }
}
