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

import io.maestro3.agent.exception.ReadableAgentException;
import io.maestro3.agent.util.PrivateWizardUtils;
import io.maestro3.agent.vsphere.dao.IVSphereRegionRepository;
import io.maestro3.agent.vsphere.model.RegionType;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereCluster;
import io.maestro3.agent.vsphere.model.VSphereDatacenter;
import io.maestro3.agent.vsphere.model.VSphereInfraElement;
import io.maestro3.agent.vsphere.service.IVSphereInfrastructureService;
import io.maestro3.agent.vsphere.service.configuration.VSphereConfigurationWizardConstant;
import io.maestro3.agent.vsphere.service.configuration.VSphereWizardItems;
import io.maestro3.sdk.internal.util.CollectionUtils;
import io.maestro3.sdk.internal.util.StringUtils;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStep;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateStepData;
import io.maestro3.sdk.v3.model.agent.wizard.SdkPrivateWizard;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkCellItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkOptionItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkSelectItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkTableItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkTableRowItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkTextItem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

@Service
public class VSpherePrivateActivateRegionSecondStepProcessor extends AbstractVSphereActivateRegionStepProcessor {
    private final IVSphereRegionRepository regionRepository;
    private final IVSphereInfrastructureService infrastructureService;
    private Map<RegionType, BiConsumer<SdkPrivateWizard, VSphere>> dataBuilders = new EnumMap<>(RegionType.class);

    private static final int MAX_CPU_COUNT = 100;
    private static final int MAX_RAM_MB = 102_400;
    private static final int MAX_STORAGE_GB = 200;

    @Autowired
    public VSpherePrivateActivateRegionSecondStepProcessor(IVSphereRegionRepository regionRepository,
                                                           IVSphereInfrastructureService infrastructureService) {
        this.regionRepository = regionRepository;
        this.infrastructureService = infrastructureService;
        this.dataBuilders.put(RegionType.VCENTER, this::buildDataForVCenter);
        this.dataBuilders.put(RegionType.DATACENTER, this::buildDataForDatacenter);
        this.dataBuilders.put(RegionType.CLUSTER, this::buildDataForCluster);
    }

    @Override
    public int getId() {
        return 2;
    }

    @Override
    public SdkPrivateStep buildFirstStepData(String currentWizardId, SdkPrivateWizard wizard) {
        return SdkPrivateStep.builder()
            .withTitle("Region parameters setup")
            .withDescription("#wizard.vsphere-manage-private-cloud-wizard.third-step.help")
            .withId(2)
            .withData(SdkPrivateStepData.builder().build())
            .build();
    }

    @Override
    public void prepareNextStep(SdkPrivateWizard wizard) {
        List<SdkPrivateStep> steps = wizard.getStep();
        SdkOptionItem regionTypeSelect = PrivateWizardUtils.getSelectedOptionItem(PrivateWizardUtils.getStepById(1, steps),
            VSphereConfigurationWizardConstant.REGION_TYPE_SELECT_ITEM);
        RegionType type = RegionType.valueOf(regionTypeSelect.getValue());
        BiConsumer<SdkPrivateWizard, VSphere> sphereConsumer = dataBuilders.get(type);
        if (sphereConsumer == null) {
            throw new ReadableAgentException("Unsupported region type");
        }
        sphereConsumer.accept(wizard, buildVSphere(wizard));
    }

    @Override
    public void validate(SdkPrivateWizard wizard) {
        SdkPrivateStep step = PrivateWizardUtils.getStepById(2, wizard.getStep());
        SdkTextItem regionAliasItem = PrivateWizardUtils.getTextItem(step, VSphereConfigurationWizardConstant.REGION_NAME_ITEM);
        VSphere existingRegion = regionRepository.findByAliasInCloud(regionAliasItem.getValue());
        if (existingRegion != null) {
            regionAliasItem.setServerError(String.format("Region with name %s already exists", regionAliasItem.getValue()));
            wizard.invalidate();
        }
        SdkTableItem shapeTable = PrivateWizardUtils.findItem(step.getData().getTable(),
            VSphereConfigurationWizardConstant.SHAPES_TABLE_ITEM, SdkTableItem::getName);
        List<SdkTableRowItem> rows = shapeTable.getRow().stream()
            .filter(row -> !Boolean.TRUE.equals(row.getDeleted()))
            .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(rows)) {
            shapeTable.setServerError("Shapes can't be empty, please add at least one shape");
            wizard.invalidate();
        }
        for (SdkTableRowItem row : rows) {
            if (Boolean.FALSE.equals(row.getDeleted())) {
                List<SdkCellItem> cells = row.getCell();
                String shapeName = (String) cells.get(0).getValue();
                String cpuCountString = (String) cells.get(1).getValue();
                String ramCountString = (String) cells.get(2).getValue();
                String storageCountString = (String) cells.get(3).getValue();
                if (!VSphereConfigurationWizardConstant.SHAPE_NAME_REGEX_PATTERN.matcher(shapeName).matches()) {
                    shapeTable.setServerError(String.format("Shape can't be named as '%s'. %s", shapeName, VSphereConfigurationWizardConstant.SHAPE_NAME_REGEX_ERROR));
                    wizard.invalidate();
                }
                String error = "";
                error += validateShapeParam(cpuCountString, 1, MAX_CPU_COUNT,
                    String.format("Incorrect CPU count for shape '%s'. Value should be correct integer from 1 to %s. ", shapeName, MAX_CPU_COUNT));
                error += validateShapeParam(ramCountString, 512, MAX_RAM_MB,
                    String.format("Incorrect RAM count for shape '%s'. Value should be correct integer from 512 to %s. ", shapeName, MAX_RAM_MB));
                error += validateShapeParam(storageCountString, 10, MAX_STORAGE_GB,
                    String.format("Incorrect storage count for shape '%s'. Value should be correct integer from 10 to %s. ", shapeName, MAX_STORAGE_GB));
                if (StringUtils.isNotBlank(error)) {
                    shapeTable.setServerError(error);
                    wizard.invalidate();
                    return;
                }
            }
        }
    }

    private String validateShapeParam(String stringValue, int minValue, int maxValue, String error) {
        try {
            int value = Integer.parseInt(stringValue);
            if (value < minValue || value > maxValue) {
                return error;
            }
        } catch (Exception ex) {
            return error;
        }
        return "";
    }

    private void buildDataForVCenter(SdkPrivateWizard wizard, VSphere sphere) {
        SdkPrivateStep step = PrivateWizardUtils.getStepById(3, wizard.getStep());
        step.getData().getMessage().add(
            PrivateWizardUtils.messageInfoItem("info", "This maestro region will represent the entire vcenter. " +
                "Nested datacenters can be activated as tenants in the region.", "0")
        );
    }

    private void buildDataForDatacenter(SdkPrivateWizard wizard, VSphere sphere) {
        SdkPrivateStep step = PrivateWizardUtils.getStepById(3, wizard.getStep());
        List<VSphereDatacenter> datacenters = infrastructureService.listDatacenters(sphere);
        step.getData().setSelect(List.of(VSphereWizardItems.buildSelectDatacenters(datacenters)));
        step.getData().getMessage().add(
            PrivateWizardUtils.messageInfoItem("info", "This maestro region will represent the datacenter. " +
                "Nested clusters can be activated as tenants in the region.", "0")
        );
    }

    private void buildDataForCluster(SdkPrivateWizard wizard, VSphere sphere) {
        SdkPrivateStep step = PrivateWizardUtils.getStepById(3, wizard.getStep());
        List<VSphereDatacenter> datacenters = infrastructureService.listDatacenters(sphere);
        Map<String, List<VSphereCluster>> clustersByDatacenters = infrastructureService.listClusters(sphere, datacenters);
        SdkSelectItem sdkSelectItem = VSphereWizardItems.buildSelectClusters(datacenters, clustersByDatacenters);
        if (CollectionUtils.isEmpty(sdkSelectItem.getOption())) {
            PrivateWizardUtils.messageWarningItem("warnMessage", "There are no available clusters that can " +
                "be activated as region in maestro.", "0");
            wizard.invalidate();
            return;
        }
        step.getData().setSelect(List.of(sdkSelectItem));
        step.getData().getMessage().add(
            PrivateWizardUtils.messageInfoItem("infoMessage", "This maestro region will represent the entire cluster " +
                "in the specified datacenter . " +
                "You can activate folders from the same datacenter as tenants in the region.", "0")
        );
    }
}
