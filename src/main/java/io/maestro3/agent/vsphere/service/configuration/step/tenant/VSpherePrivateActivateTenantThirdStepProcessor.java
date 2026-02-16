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

import io.maestro3.agent.util.PrivateWizardUtils;
import io.maestro3.agent.vsphere.service.configuration.VSphereConfigurationWizardConstant;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStep;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStepData;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateWizard;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkOptionItem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class VSpherePrivateActivateTenantThirdStepProcessor extends AbstractVSphereActivateTenantStepProcessor {


    @Autowired
    public VSpherePrivateActivateTenantThirdStepProcessor() {
    }

    @Override
    public int getId() {
        return 3;
    }

    @Override
    public SdkPrivateStep buildFirstStepData(String currentWizardId, SdkPrivateWizard wizard) {
        return SdkPrivateStep.builder()
            .withTitle("Image parameters")
            .withDescription("#wizard.vsphere-manage-private-tenant-wizard.tenant.forth-step.help")
            .withId(3)
            .withData(SdkPrivateStepData.builder().build())
            .build();
    }

    @Override
    public void prepareNextStep(SdkPrivateWizard wizard) {
        SdkPrivateStep firstStep = PrivateWizardUtils.getStepById(1, wizard.getStep());
        SdkPrivateStep secondStep = PrivateWizardUtils.getStepById(2, wizard.getStep());
        String tenantName = PrivateWizardUtils.getTextValue(firstStep, VSphereConfigurationWizardConstant.TENANT_NAME);
        String regionName = PrivateWizardUtils.getSelectedOptionItem(firstStep, VSphereConfigurationWizardConstant.REGION_NAME_ITEM).getTitle();
        SdkOptionItem placementSelect = PrivateWizardUtils.getSelectedOptionItem(secondStep,
            VSphereConfigurationWizardConstant.PLACEMENT_SELECT_ITEM);
        SdkOptionItem deploySelect = PrivateWizardUtils.getSelectedOptionItem(placementSelect.getSelect(),
            VSphereConfigurationWizardConstant.DEPLOY_SELECT_ITEM);
        wizard.getMeta().put(SdkPrivateWizard.REGION_NAME, regionName);
        wizard.getMeta().put(SdkPrivateWizard.TENANT_NAME, tenantName);
        wizard.getMeta().put(SdkPrivateWizard.PLACEMENT_TYPE, placementSelect.getTitle());
        wizard.getMeta().put(SdkPrivateWizard.DEPLOY_TYPE, deploySelect.getTitle());
    }

    @Override
    public void validate(SdkPrivateWizard wizard) {
        //do nothing
    }
}
