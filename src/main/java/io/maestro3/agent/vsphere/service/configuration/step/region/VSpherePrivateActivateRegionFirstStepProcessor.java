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

import io.maestro3.agent.util.PrivateWizardUtils;
import io.maestro3.agent.vsphere.client.IVSphereHttpClient;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.service.configuration.VSphereConfigurationWizardConstant;
import io.maestro3.agent.vsphere.service.configuration.VSphereWizardItems;
import io.maestro3.sdk.internal.util.StringUtils;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStep;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStepData;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateWizard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class VSpherePrivateActivateRegionFirstStepProcessor extends AbstractVSphereActivateRegionStepProcessor {
    private static final Logger LOG = LoggerFactory.getLogger(VSpherePrivateActivateRegionFirstStepProcessor.class);

    private final IVSphereHttpClient httpClient;
    private final List<String> defaultShapes;

    @Autowired
    public VSpherePrivateActivateRegionFirstStepProcessor(IVSphereHttpClient httpClient,
                                                          @Value("${vsphere.configuration.shapes.preset}") List<String> defaultShapes) {
        this.httpClient = httpClient;
        this.defaultShapes = defaultShapes;
    }

    @Override
    public int getId() {
        return 1;
    }

    @Override
    public SdkPrivateStep buildFirstStepData(String currentWizardId, SdkPrivateWizard wizard) {
        SdkPrivateStepData data = SdkPrivateStepData.builder()
            .withText(Arrays.asList(
                PrivateWizardUtils.textItem(VSphereConfigurationWizardConstant.SERVER_ITEM, "Server URL", "vCenter URL",
                    "Url for vCenter api", "1", VSphereConfigurationWizardConstant.URL_REGEX,
                    "Parameter should be correct url"),
                PrivateWizardUtils.textItem(VSphereConfigurationWizardConstant.USERNAME, "Username", "Username",
                    "Username from vCenter user", "2",
                    VSphereConfigurationWizardConstant.DEFAULT_REGEX, VSphereConfigurationWizardConstant.DEFAULT_REGEX_ERROR),
                PrivateWizardUtils.securedTextItem(VSphereConfigurationWizardConstant.PASSWORD_ITEM, "Password",
                    "Password", "Password from vCenter user", "3",
                    VSphereConfigurationWizardConstant.DEFAULT_REGEX, VSphereConfigurationWizardConstant.DEFAULT_REGEX_ERROR)
            ))
            .withSelect(Collections.singletonList(
                VSphereWizardItems.buildSelectRegionTypes()
            ))
            .build();
        return SdkPrivateStep.builder()
            .withTitle("Credentials setup")
            .withDescription("#wizard.vsphere-manage-private-cloud-wizard.second-step.help")
            .withId(1)
            .withData(data)
            .build();
    }

    @Override
    public void prepareNextStep(SdkPrivateWizard wizard) {
        List<SdkPrivateStep> steps = wizard.getStep();
        SdkPrivateStep step = PrivateWizardUtils.getStepById(2, steps);
        SdkPrivateStepData stepData = step.getData();
        stepData.setText(Collections.singletonList(
            PrivateWizardUtils.textItem(VSphereConfigurationWizardConstant.REGION_NAME_ITEM, "Maestro region name",
                "Maestro region name", "Name that will be used for this project in maestro", "0",
                VSphereConfigurationWizardConstant.REGION_TENANT_NAME_REGEX, VSphereConfigurationWizardConstant.REGION_TENANT_NAME_REGEX_ERROR)));
        stepData.getSelect().add(VSphereWizardItems.buildEnableManagementSelectItem());
        stepData.getTable().add(VSphereWizardItems.buildShapesTable(defaultShapes));
    }

    @Override
    public void validate(SdkPrivateWizard wizard) {
        SdkPrivateStep firstStep = PrivateWizardUtils.getStepById(1, wizard.getStep());
        int clientTimeout = 15;
        String authToken = null;
        try {
            authToken = httpClient.getAuthToken(buildVSphere(wizard), clientTimeout, true);
        } catch (Exception ex) {
            LOG.error("Failed to get authToken", ex);
        }
        if (StringUtils.isBlank(authToken)) {
            firstStep.getData().getMessage().add(PrivateWizardUtils.messageWarningItem("errorAuth",
                "Failed to execute auth request with the specified parameters. Please review them and try submitting them again.", "0"));
            wizard.invalidate();
        }
    }
}
