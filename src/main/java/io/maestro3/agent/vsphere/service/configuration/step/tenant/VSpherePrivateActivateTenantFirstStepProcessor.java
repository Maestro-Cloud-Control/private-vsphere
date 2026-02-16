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

package io.maestro3.agent.vsphere.service.configuration.step.tenant;

import com.google.common.cache.Cache;
import io.maestro3.agent.exception.ReadableAgentException;
import io.maestro3.agent.util.PrivateWizardUtils;
import io.maestro3.agent.vsphere.dao.IVSphereRegionRepository;
import io.maestro3.agent.vsphere.dao.IVSphereTenantRepository;
import io.maestro3.agent.vsphere.model.RegionType;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereCluster;
import io.maestro3.agent.vsphere.model.VSphereContentLibrary;
import io.maestro3.agent.vsphere.model.VSphereDatacenter;
import io.maestro3.agent.vsphere.model.VSphereFolder;
import io.maestro3.agent.vsphere.model.VSphereInfraElement;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.service.IVSphereInfrastructureService;
import io.maestro3.agent.vsphere.service.configuration.VSphereConfigurationWizardConstant;
import io.maestro3.agent.vsphere.service.configuration.VSphereWizardItems;
import io.maestro3.sdk.internal.util.CollectionUtils;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStep;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStepData;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateWizard;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkOptionItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkSelectItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class VSpherePrivateActivateTenantFirstStepProcessor extends AbstractVSphereActivateTenantStepProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(VSpherePrivateActivateTenantFirstStepProcessor.class);

    private final IVSphereRegionRepository regionRepository;
    private final IVSphereTenantRepository tenantRepository;
    private final IVSphereInfrastructureService infrastructureService;
    private final Cache<String, Map<String, Object>> paramsCache;

    @Autowired
    public VSpherePrivateActivateTenantFirstStepProcessor(IVSphereRegionRepository regionRepository,
                                                          IVSphereTenantRepository tenantRepository,
                                                          IVSphereInfrastructureService infrastructureService,
                                                          Cache<String, Map<String, Object>> paramsCache) {
        this.paramsCache = paramsCache;
        this.regionRepository = regionRepository;
        this.infrastructureService = infrastructureService;
        this.tenantRepository = tenantRepository;
    }

    @Override
    public int getId() {
        return 1;
    }

    @Override
    public SdkPrivateStep buildFirstStepData(String currentWizardId, SdkPrivateWizard wizard) {
        List<VSphere> regions = regionRepository.findAllRegionsForCloud();
        SdkPrivateStepData.Builder builder = SdkPrivateStepData.builder();
        if (regions.size() == 0) {
            builder.withMessage(PrivateWizardUtils.messageWarningItem("regionMessage", "There are no activated regions on the selected private agent", "0"));
        } else {
            String regionName = null;
            try {
                if (wizard != null) {
                    Map<String, Object> regionConfigData = paramsCache.get(wizard.getId(), HashMap::new);
                    wizard = (SdkPrivateWizard) regionConfigData.get(VSphereConfigurationWizardConstant.WIZARD_CACHE_PARAM);
                    if (wizard != null) {
                        SdkPrivateStep secondStep = PrivateWizardUtils.getStepById(2, wizard.getStep());
                        regionName = PrivateWizardUtils.getTextValue(secondStep, VSphereConfigurationWizardConstant.REGION_NAME_ITEM);
                    }
                }
                Map<String, Object> wizardParams = paramsCache.get(currentWizardId, HashMap::new);
                wizardParams.put(VSphereConfigurationWizardConstant.WIZARD_CACHE_PARAM, wizard);
            } catch (ExecutionException e) {
                LOG.error("Cache error", e);
            }
            builder.withSelect(VSphereWizardItems.buildSelectRegions(regions, regionName))
                .withText(PrivateWizardUtils.textItem(VSphereConfigurationWizardConstant.TENANT_NAME, "Tenant name",
                    "Tenant name", "Name for tenant on private agent", "1",
                    VSphereConfigurationWizardConstant.REGION_TENANT_NAME_REGEX, VSphereConfigurationWizardConstant.REGION_TENANT_NAME_REGEX_ERROR));
        }
        return SdkPrivateStep.builder()
            .withTitle("Tenant setup")
            .withDescription("#wizard.vsphere-manage-private-tenant-wizard.tenant.second-step.help")
            .withId(1)
            .withData(builder.build())
            .build();
    }

    @Override
    public void prepareNextStep(SdkPrivateWizard wizard) {
        SdkPrivateStep firstStep = PrivateWizardUtils.getStepById(1, wizard.getStep());
        SdkPrivateStep secondStep = PrivateWizardUtils.getStepById(2, wizard.getStep());
        SdkPrivateStepData secondStepData = secondStep.getData();
        SdkOptionItem regionItem = PrivateWizardUtils.getSelectedOptionItem(firstStep.getData().getSelect(), VSphereConfigurationWizardConstant.REGION_NAME_ITEM);
        String regionId = regionItem.getValue();
        String regionName = regionItem.getTitle();
        VSphere region = regionRepository.findByAliasInCloud(regionName);
        List<VSphereTenant> activatedTenants = tenantRepository.findByRegionIdInCloud(regionId);
        if (region.getRegionType() == RegionType.VCENTER) {
            List<VSphereDatacenter> datacenters = infrastructureService.listDatacenters(region);
            Map<String, VSphereDatacenter> datacenterMap = datacenters.stream()
                .collect(Collectors.toMap(VSphereInfraElement::getId, Function.identity()));
            activatedTenants.forEach(t -> datacenterMap.remove(t.getDatacenterId()));
            if (CollectionUtils.isEmpty(datacenterMap)) {
                throw new ReadableAgentException("There are no available datacenters for activation");
            }
            secondStepData.addSelect(VSphereWizardItems.buildSelectDatacenters(datacenterMap.values()));
        } else if (region.getRegionType() == RegionType.DATACENTER) {
            List<VSphereCluster> clusters = infrastructureService.listClusters(region, region.getDatacenter());
            Map<String, VSphereCluster> clustersMap = clusters.stream()
                .collect(Collectors.toMap(VSphereInfraElement::getId, Function.identity()));
            activatedTenants.forEach(t -> clustersMap.remove(t.getClusterId()));
            if (CollectionUtils.isEmpty(clustersMap)) {
                throw new ReadableAgentException("There are no available clusters for activation in the datacenter");
            }
            secondStepData.addSelect(VSphereWizardItems.buildSelectClusters(clustersMap.values()));
        }else {
            List<VSphereFolder> clusters = infrastructureService.listFolders(region, region.getDatacenter());
            Map<String, VSphereFolder> foldersMap = clusters.stream()
                .collect(Collectors.toMap(VSphereInfraElement::getId, Function.identity()));
            activatedTenants.forEach(t -> foldersMap.remove(t.getVmFolder()));
            if (CollectionUtils.isEmpty(foldersMap)) {
                throw new ReadableAgentException("There are no available folders for activation in the datacenter");
            }
            secondStepData.addSelect(VSphereWizardItems.buildSelectFolders(foldersMap.values()));
        }
        List<VSphereContentLibrary> vSphereContentLibraries = infrastructureService.listLibraries(region);
        secondStepData.addSelect(
            VSphereWizardItems.buildPlacementSelect(vSphereContentLibraries),
            VSphereWizardItems.buildDescriberModeSelect(),
            VSphereWizardItems.buildEnableManagementSelectItem()
        );
    }

    @Override
    public void validate(SdkPrivateWizard wizard) {
        SdkPrivateStep firstStep = PrivateWizardUtils.getStepById(1, wizard.getStep());
        String tenantName = PrivateWizardUtils.getTextValue(firstStep, VSphereConfigurationWizardConstant.TENANT_NAME);
        SdkSelectItem regionItem = PrivateWizardUtils.getSelectItem(firstStep, VSphereConfigurationWizardConstant.REGION_NAME_ITEM);
        SdkOptionItem selectedRegion = PrivateWizardUtils.getSelectedOptionItem(regionItem.getOption());
        String regionName = selectedRegion.getTitle();
        String regionId = selectedRegion.getValue();
        VSphereTenant existingTenant = tenantRepository.findByTenantAliasAndRegionIdInCloud(tenantName, regionId);
        if (existingTenant != null) {
            regionItem.setServerError(String.format("Tenant with alias %s already exists in region %s", tenantName, regionName));
            wizard.invalidate();
        }
    }
}
