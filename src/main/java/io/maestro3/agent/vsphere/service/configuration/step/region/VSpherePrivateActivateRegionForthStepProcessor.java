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
import io.maestro3.agent.util.PrivateWizardUtils;
import io.maestro3.agent.vsphere.model.RegionType;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.service.configuration.VSphereConfigurationWizardConstant;
import io.maestro3.sdk.internal.util.CollectionUtils;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStep;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStepData;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateWizard;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkOptionItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkTableItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkTableRowItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkTextItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

@Service
public class VSpherePrivateActivateRegionForthStepProcessor extends AbstractVSphereActivateRegionStepProcessor {
    private static final Logger LOG = LoggerFactory.getLogger(VSpherePrivateActivateRegionForthStepProcessor.class);
    private Cache<String, Map<String, Object>> paramsCache;

    @Autowired
    public VSpherePrivateActivateRegionForthStepProcessor(Cache<String, Map<String, Object>> paramsCache) {
        this.paramsCache = paramsCache;
    }

    @Override
    public int getId() {
        return 4;
    }

    @Override
    public SdkPrivateStep buildFirstStepData(String currentWizardId, SdkPrivateWizard wizard) {
        return SdkPrivateStep.builder()
            .withTitle("Region network setup")
            .withDescription("#wizard.vsphere-manage-private-cloud-wizard.fifth-step.help")
            .withId(4)
            .withData(SdkPrivateStepData.builder().build())
            .build();
    }

    @Override
    public void prepareNextStep(SdkPrivateWizard wizard) {
        try {
            Map<String, Object> stringObjectMap = paramsCache.get(wizard.getId(), HashMap::new);
            stringObjectMap.put(VSphereConfigurationWizardConstant.WIZARD_CACHE_PARAM, wizard);
        } catch (ExecutionException e) {
            LOG.error("Cache error", e);
        }
        SdkPrivateStep secondStep = PrivateWizardUtils.getStepById(2, wizard.getStep());
        String regionName = PrivateWizardUtils.getTextValue(secondStep,
            VSphereConfigurationWizardConstant.REGION_NAME_ITEM);
        SdkOptionItem regionTypeSelect = PrivateWizardUtils.getSelectedOptionItem(
            PrivateWizardUtils.getStepById(1, wizard.getStep()),
            VSphereConfigurationWizardConstant.REGION_TYPE_SELECT_ITEM);
        SdkPrivateStep firstStep = PrivateWizardUtils.getStepById(1, wizard.getStep());
        String username = PrivateWizardUtils.getTextValue(firstStep,
            VSphereConfigurationWizardConstant.USERNAME);
        String server = PrivateWizardUtils.getTextValue(firstStep,
            VSphereConfigurationWizardConstant.SERVER_ITEM);
        wizard.getMeta().put(SdkPrivateWizard.REGION_NAME, regionName);
        wizard.getMeta().put(SdkPrivateWizard.SERVER, server);
        wizard.getMeta().put(SdkPrivateWizard.USERNAME, username);
        wizard.getMeta().put(SdkPrivateWizard.REGION_TYPE, regionTypeSelect.getTitle());
    }

    @Override
    public void validate(SdkPrivateWizard wizard) {
        SdkPrivateStep step = PrivateWizardUtils.getStepById(4, wizard.getStep());
        SdkTableItem networkTable = PrivateWizardUtils.findItem(step.getData().getTable(),
            VSphereConfigurationWizardConstant.NETWORK_TABLE, SdkTableItem::getName);
        List<SdkTableRowItem> rows = PrivateWizardUtils.getSelectedRowForTable(networkTable).stream()
            .filter(row -> !Boolean.TRUE.equals(row.getDeleted()))
            .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(rows)) {
            networkTable.setServerError("Networks can't be empty, please add at least one network");
            wizard.invalidate();
        }
    }
}
