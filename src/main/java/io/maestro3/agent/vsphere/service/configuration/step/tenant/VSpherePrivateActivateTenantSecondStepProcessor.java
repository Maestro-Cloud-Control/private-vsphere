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

import io.maestro3.agent.exception.ReadableAgentException;
import io.maestro3.agent.util.PrivateWizardUtils;
import io.maestro3.agent.vsphere.dao.IVSphereRegionRepository;
import io.maestro3.agent.vsphere.dao.IVSphereTenantRepository;
import io.maestro3.agent.vsphere.model.DeployType;
import io.maestro3.agent.vsphere.model.RegionType;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereDatastore;
import io.maestro3.agent.vsphere.model.VSphereLibraryItem;
import io.maestro3.agent.vsphere.service.IVSphereInfrastructureService;
import io.maestro3.agent.vsphere.service.IVSphereVirtualizationService;
import io.maestro3.agent.vsphere.service.configuration.VSphereConfigurationWizardConstant;
import io.maestro3.agent.vsphere.service.configuration.VSphereWizardItems;
import io.maestro3.sdk.internal.util.CollectionUtils;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStep;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStepData;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateWizard;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkOptionItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkTableItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Service
public class VSpherePrivateActivateTenantSecondStepProcessor extends AbstractVSphereActivateTenantStepProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(VSpherePrivateActivateTenantSecondStepProcessor.class);

    private final IVSphereRegionRepository regionRepository;
    private final IVSphereTenantRepository tenantRepository;
    private final IVSphereInfrastructureService infrastructureService;
    private final IVSphereVirtualizationService virtualizationService;

    @Autowired
    public VSpherePrivateActivateTenantSecondStepProcessor(IVSphereRegionRepository regionRepository,
                                                           IVSphereTenantRepository tenantRepository,
                                                           IVSphereInfrastructureService infrastructureService,
                                                           IVSphereVirtualizationService virtualizationService) {
        this.tenantRepository = tenantRepository;
        this.regionRepository = regionRepository;
        this.virtualizationService = virtualizationService;
        this.infrastructureService = infrastructureService;
    }

    @Override
    public int getId() {
        return 2;
    }

    @Override
    public SdkPrivateStep buildFirstStepData(String currentWizardId, SdkPrivateWizard wizard) {
        return SdkPrivateStep.builder()
            .withTitle("Placement parameters")
            .withDescription("#wizard.vsphere-manage-private-tenant-wizard.tenant.third-step.help")
            .withId(2)
            .withData(SdkPrivateStepData.builder().build())
            .build();
    }

    @Override
    public void prepareNextStep(SdkPrivateWizard wizard) {
        SdkPrivateStep firstStep = PrivateWizardUtils.getStepById(1, wizard.getStep());
        SdkPrivateStep secondStep = PrivateWizardUtils.getStepById(2, wizard.getStep());
        SdkPrivateStep thirdStep = PrivateWizardUtils.getStepById(3, wizard.getStep());
        SdkOptionItem regionItem = PrivateWizardUtils.getSelectedOptionItem(firstStep.getData().getSelect(),
            VSphereConfigurationWizardConstant.REGION_NAME_ITEM);
        String regionName = regionItem.getTitle();
        VSphere region = regionRepository.findByAliasInCloud(regionName);
        SdkOptionItem placementSelect = PrivateWizardUtils.getSelectedOptionItem(secondStep,
            VSphereConfigurationWizardConstant.PLACEMENT_SELECT_ITEM);
        SdkOptionItem deploySelect = PrivateWizardUtils.getSelectedOptionItem(placementSelect.getSelect(),
            VSphereConfigurationWizardConstant.DEPLOY_SELECT_ITEM);
        if (DeployType.ISO.name().equals(deploySelect.getValue())) {
            String datacenterId = region.getDatacenter();
            if (region.getRegionType() == RegionType.VCENTER) {
                datacenterId = PrivateWizardUtils.getSelectedOptionItem(secondStep,
                    VSphereConfigurationWizardConstant.DATACENTER_SELECT_ITEM).getValue();
            }
            List<VSphereDatastore> datastores = infrastructureService.listDatastores(region, datacenterId);
            SdkPrivateStepData data = thirdStep.getData();

            data.setSelect(List.of(VSphereWizardItems.buildDatastoreSelect(datastores)));
            data.setText(List.of(PrivateWizardUtils.textItem(VSphereConfigurationWizardConstant.IMAGE_PATH_ITEM,
                "Iso image folder", "Folder in the selected datastore",
                "Folder in the selected datastore",
                "1")));
            data.setTable(VSphereWizardItems.buildIsoImageTable());
        } else {
            String libraryId = PrivateWizardUtils.getSelectedOptionItem(deploySelect.getSelect(),
                VSphereConfigurationWizardConstant.LIBRARY_SELECT_ITEM).getValue();
            List<VSphereLibraryItem> items = infrastructureService.listContentLibraryItems(region, libraryId);
            if (CollectionUtils.isEmpty(items)){
                throw new ReadableAgentException("There are no available template items in the selected library");
            }
            SdkTableItem sdkTableItem = VSphereWizardItems.buildItemsTable(items);
            thirdStep.getData().setTable(Collections.singletonList(sdkTableItem));
        }
    }

    @Override
    public void validate(SdkPrivateWizard wizard) {
        //do nothing
    }
}
