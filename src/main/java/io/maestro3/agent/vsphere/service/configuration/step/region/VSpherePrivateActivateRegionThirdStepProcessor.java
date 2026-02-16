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

import com.google.common.cache.Cache;
import io.maestro3.agent.exception.ReadableAgentException;
import io.maestro3.agent.util.PrivateWizardUtils;
import io.maestro3.agent.vsphere.model.RegionType;
import io.maestro3.agent.vsphere.model.VSphereNetworkModel;
import io.maestro3.agent.vsphere.service.IVSphereInfrastructureService;
import io.maestro3.agent.vsphere.service.configuration.VSphereConfigurationWizardConstant;
import io.maestro3.agent.vsphere.service.configuration.VSphereWizardItems;
import io.maestro3.sdk.internal.util.CollectionUtils;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStep;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStepData;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateWizard;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkOptionItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class VSpherePrivateActivateRegionThirdStepProcessor extends AbstractVSphereActivateRegionStepProcessor {
    private static final Logger LOG = LoggerFactory.getLogger(VSpherePrivateActivateRegionThirdStepProcessor.class);
    private Cache<String, Map<String, Object>> paramsCache;
    private IVSphereInfrastructureService infrastructureService;

    @Autowired
    public VSpherePrivateActivateRegionThirdStepProcessor(Cache<String, Map<String, Object>> paramsCache,
                                                          IVSphereInfrastructureService infrastructureService) {
        this.paramsCache = paramsCache;
        this.infrastructureService = infrastructureService;
    }

    @Override
    public int getId() {
        return 3;
    }

    @Override
    public SdkPrivateStep buildFirstStepData(String currentWizardId, SdkPrivateWizard wizard) {
        return SdkPrivateStep.builder()
            .withTitle("Region parameters setup")
            .withDescription("#wizard.vsphere-manage-private-cloud-wizard.forth-step.help")
            .withId(3)
            .withData(SdkPrivateStepData.builder().build())
            .build();
    }

    @Override
    public void prepareNextStep(SdkPrivateWizard wizard) {
        SdkPrivateStep forthStep = PrivateWizardUtils.getStepById(4, wizard.getStep());
        SdkPrivateStep firstStep = PrivateWizardUtils.getStepById(1, wizard.getStep());
        SdkOptionItem option = PrivateWizardUtils.getSelectedOptionItem(firstStep, VSphereConfigurationWizardConstant.REGION_TYPE_SELECT_ITEM);
        RegionType type = RegionType.valueOf(option.getValue());
        List<VSphereNetworkModel> networkModelList;
        if (type == RegionType.VCENTER) {
            networkModelList = infrastructureService.listNetworks(buildVSphere(wizard));
        } else {
            SdkPrivateStep thirdStep = PrivateWizardUtils.getStepById(3, wizard.getStep());
            SdkOptionItem datacenterItem = PrivateWizardUtils.getSelectedOptionItem(thirdStep, VSphereConfigurationWizardConstant.DATACENTER_SELECT_ITEM);
            String datacenterId = datacenterItem.getValue();
            networkModelList = infrastructureService.listNetworks(buildVSphere(wizard), datacenterId);
        }
        if (CollectionUtils.isEmpty(networkModelList)) {
            throw new ReadableAgentException("There are no available networks");
        }
        forthStep.getData().setTable(Collections.singletonList(VSphereWizardItems.buildNetworksTable(networkModelList)));
    }

    @Override
    public void validate(SdkPrivateWizard wizard) {
        //do nothing
    }
}
