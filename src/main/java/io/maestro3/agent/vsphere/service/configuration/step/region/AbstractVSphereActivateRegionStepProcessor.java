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

package io.maestro3.agent.vsphere.service.configuration.step.region;

import io.maestro3.agent.admin.AdminCommandPipeline;
import io.maestro3.agent.service.step.IPrivateStepProcessor;
import io.maestro3.agent.util.PrivateWizardUtils;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.service.configuration.VSphereConfigurationWizardConstant;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStep;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateWizard;

public abstract class AbstractVSphereActivateRegionStepProcessor implements IPrivateStepProcessor {
    @Override
    public String getWizardType() {
        return AdminCommandPipeline.CONFIGURE_VSPHERE_REGION.getName();
    }

    protected VSphere buildVSphere(SdkPrivateWizard wizard){
        SdkPrivateStep firstStep = PrivateWizardUtils.getStepById(1, wizard.getStep());
        String server = PrivateWizardUtils.getTextValue(firstStep, VSphereConfigurationWizardConstant.SERVER_ITEM);
        String username = PrivateWizardUtils.getTextValue(firstStep, VSphereConfigurationWizardConstant.USERNAME);
        String password = PrivateWizardUtils.getTextValue(firstStep, VSphereConfigurationWizardConstant.PASSWORD_ITEM);
        return new VSphere(server,
            VSphereConfigurationWizardConstant.NO_REGION_ALIAS,
            username,
            password,
            true);
    }
}
