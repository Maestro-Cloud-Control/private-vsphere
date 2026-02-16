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

package io.maestro3.agent.vsphere.service.configuration;

import io.maestro3.agent.model.base.PlatformType;
import io.maestro3.agent.util.PrivateWizardUtils;
import io.maestro3.agent.vsphere.model.DeployType;
import io.maestro3.agent.vsphere.model.PlacementType;
import io.maestro3.agent.vsphere.model.RegionType;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereCluster;
import io.maestro3.agent.vsphere.model.VSphereContentLibrary;
import io.maestro3.agent.vsphere.model.VSphereDatacenter;
import io.maestro3.agent.vsphere.model.VSphereDatastore;
import io.maestro3.agent.vsphere.model.VSphereFolder;
import io.maestro3.agent.vsphere.model.VSphereHost;
import io.maestro3.agent.vsphere.model.VSphereInfraElement;
import io.maestro3.agent.vsphere.model.VSphereLibraryItem;
import io.maestro3.agent.vsphere.model.VSphereNetworkModel;
import io.maestro3.agent.vsphere.model.VSphereResourcePool;
import io.maestro3.agent.vsphere.model.image.GuestOS;
import io.maestro3.sdk.internal.util.CollectionUtils;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkCellItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkOptionItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkSelectItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkTableHeaderItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkTableHeaderType;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkTableItem;
import io.maestro3.sdk.v3.model.agent.wizard.item.SdkTableRowItem;
import org.joda.time.DateTime;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class VSphereWizardItems {
    private static final String YYYY_MM_DD_FORMAT = "yyyy-MM-dd";
    private static final DateTimeFormatter FORMATTER_YYYY_MM_DD = DateTimeFormatter.ofPattern(YYYY_MM_DD_FORMAT);

    public static SdkSelectItem buildSelectRegions(List<VSphere> regions, String regionName) {
        List<SdkOptionItem> options = new ArrayList<>();
        for (VSphere region : regions) {
            SdkOptionItem optionItem = PrivateWizardUtils.getOptionItem(region.getRegionAlias(), region.getId(), false);
            if (region.getRegionAlias().equals(regionName)) {
                optionItem.setSelected(true);
            }
            options.add(optionItem);
        }
        return SdkSelectItem.builder()
            .withName(VSphereConfigurationWizardConstant.REGION_NAME_ITEM)
            .withTitle("Private region")
            .withType("list")
            .withDescription("Regions that were configured on private agent")
            .withOrder("0")
            .withOptions(options)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
            .build();
    }

    public static SdkSelectItem buildParamDatastoreSelect(List<VSphereDatastore> stores) {
        List<SdkOptionItem> options = new ArrayList<>();
        for (VSphereDatastore store : stores) {
            SdkOptionItem optionItem = PrivateWizardUtils.getOptionItem(store.getTitle(), store.getId(), false);
            options.add(optionItem);
        }
        return SdkSelectItem.builder()
            .withName(PlacementType.DATASTORE_PARAM)
            .withTitle("Datastore")
            .withType("list")
            .withDescription("Available datastores for new vm")
            .withOrder("10")
            .withOptions(options)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
            .build();
    }

    public static SdkSelectItem buildParamClusterSelect(List<VSphereCluster> stores) {
        List<SdkOptionItem> options = new ArrayList<>();
        for (VSphereCluster store : stores) {
            SdkOptionItem optionItem = PrivateWizardUtils.getOptionItem(store.getTitle(), store.getId(), false);
            options.add(optionItem);
        }
        return SdkSelectItem.builder()
            .withName(PlacementType.CLUSTER_PARAM)
            .withTitle("Cluster")
            .withType("list")
            .withDescription("Available clusters for new vm")
            .withOrder("10")
            .withOptions(options)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
            .build();
    }

    public static SdkSelectItem buildParamFolderSelect(List<VSphereFolder> stores) {
        List<SdkOptionItem> options = new ArrayList<>();
        for (VSphereFolder store : stores) {
            SdkOptionItem optionItem = PrivateWizardUtils.getOptionItem(store.getTitle(), store.getId(), false);
            options.add(optionItem);
        }
        return SdkSelectItem.builder()
            .withName(PlacementType.FOLDER_PARAM)
            .withTitle("Folder")
            .withType("list")
            .withDescription("Available folders for new vm")
            .withOrder("11")
            .withOptions(options)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
            .build();
    }

    public static SdkSelectItem buildParamHostSelect(List<VSphereHost> stores) {
        List<SdkOptionItem> options = new ArrayList<>();
        for (VSphereHost store : stores) {
            SdkOptionItem optionItem = PrivateWizardUtils.getOptionItem(store.getTitle(), store.getId(), false);
            options.add(optionItem);
        }
        return SdkSelectItem.builder()
            .withName(PlacementType.HOST_PARAM)
            .withTitle("Host")
            .withType("list")
            .withDescription("Available hosts for new vm")
            .withOrder("11")
            .withOptions(options)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
            .build();
    }

    public static SdkSelectItem buildParamPoolSelect(List<VSphereResourcePool> stores) {
        List<SdkOptionItem> options = new ArrayList<>();
        for (VSphereResourcePool store : stores) {
            SdkOptionItem optionItem = PrivateWizardUtils.getOptionItem(store.getTitle(), store.getId(), false);
            options.add(optionItem);
        }
        return SdkSelectItem.builder()
            .withName(PlacementType.POOL_PARAM)
            .withTitle("Resource pool")
            .withType("list")
            .withDescription("Available resource pools for new vm")
            .withOrder("12")
            .withOptions(options)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
            .build();
    }

    public static SdkSelectItem buildPlacementSelect(List<VSphereContentLibrary> vSphereContentLibraries) {
        List<SdkOptionItem> options = new ArrayList<>();
        for (PlacementType type : PlacementType.values()) {
            SdkOptionItem optionItem = PrivateWizardUtils.getOptionItem(type.getTitle(), type.name(), false);
            options.add(optionItem);
            optionItem.setSelect(List.of(buildDeployTypeSelect(type, vSphereContentLibraries)));
        }
        return SdkSelectItem.builder()
            .withName(VSphereConfigurationWizardConstant.PLACEMENT_SELECT_ITEM)
            .withTitle("Placement type")
            .withType("list")
            .withDescription("Available placement types for new vm")
            .withOrder("0")
            .withOptions(options)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
            .build();
    }

    private static SdkSelectItem buildDeployTypeSelect(PlacementType type, List<VSphereContentLibrary> vSphereContentLibraries) {
        List<SdkOptionItem> deployTypeOptions = type.getDeployTypes().stream()
            .map(t -> PrivateWizardUtils.getOptionItem(t.getTitle(), t.name(), false))
            .peek(item -> {
                if (DeployType.CONTENT_TEMPLATE.name().equals(item.getValue())) {
                    item.setSelect(List.of(buildLibraryItemSelect(vSphereContentLibraries)));
                }
            })
            .collect(Collectors.toList());
        return SdkSelectItem.builder()
            .withName(VSphereConfigurationWizardConstant.DEPLOY_SELECT_ITEM)
            .withTitle("Deploy type")
            .withType("list")
            .withDescription("Available deploy types for new vm")
            .withOrder("1")
            .withOptions(deployTypeOptions)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(deployTypeOptions))
            .build();
    }

    private static SdkSelectItem buildLibraryItemSelect(List<VSphereContentLibrary> vSphereContentLibraries) {
        List<SdkOptionItem> options = new ArrayList<>();
        for (VSphereContentLibrary lib : vSphereContentLibraries) {
            SdkOptionItem optionItem = PrivateWizardUtils.getOptionItem(lib.getTitle(), lib.getId(), false);
            options.add(optionItem);
        }
        return SdkSelectItem.builder()
            .withName(VSphereConfigurationWizardConstant.LIBRARY_SELECT_ITEM)
            .withTitle("Content library")
            .withType("list")
            .withDescription("Available content libraries")
            .withOrder("2")
            .withOptions(options)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
            .build();
    }

    public static SdkTableItem buildItemsTable(List<VSphereLibraryItem> items) {
        List<SdkTableHeaderItem> headers = new ArrayList<>();
        headers.add(SdkTableHeaderItem.builder().withTitle("Name").withName("name").build());
        headers.add(SdkTableHeaderItem.builder().withTitle("Modified at").withName("modified").build());
        headers.add(SdkTableHeaderItem.builder().withTitle("Platform type")
            .withOptions(Arrays.stream(PlatformType.values())
                .map(os -> PrivateWizardUtils.getOptionItem(os.name(), false))
                .collect(Collectors.toList()))
            .withName("os").build());
        headers.add(buildCheckboxHeader());
        return SdkTableItem.builder()
            .withName(VSphereConfigurationWizardConstant.ITEMS_TABLE_ITEM)
            .withOrder("0")
            .withHeaders(headers)
            .withRow(buildImageTableRows(items))
            .withTitle("Available templates")
            .withDescription("Available templates in content library")
            .build();
    }

    private static List<SdkTableRowItem> buildImageTableRows(List<VSphereLibraryItem> items) {
        List<SdkTableRowItem> rows = new ArrayList<>();
        items.stream()
            .sorted(Comparator.comparing(VSphereLibraryItem::getTitle))
            .forEach(image -> {
                List<SdkCellItem> cells = new ArrayList<>();
                cells.add(buildBaseCell(image.getTitle(), image.getTitle()));
                cells.add(buildBaseCell(image.getModifiedTime(), image.getModifiedTime()));
                cells.add(buildBaseCell(PlatformType.OTHER.name(), PlatformType.OTHER.name()));
                cells.add(buildBooleanCell(false));
                rows.add(SdkTableRowItem.builder().withCell(cells)
                    .withHiddenData("id", image.getId())
                    .withHiddenData("name", image.getTitle()).build());
            });
        return rows;
    }

    public static SdkSelectItem buildSelectRegionTypes() {
        List<SdkOptionItem> options = new ArrayList<>();
        for (RegionType type : RegionType.values()) {
            SdkOptionItem optionItem = PrivateWizardUtils.getOptionItem(type.getTitle(), type.name(), false);
            options.add(optionItem);
        }
        return SdkSelectItem.builder()
            .withName(VSphereConfigurationWizardConstant.REGION_TYPE_SELECT_ITEM)
            .withTitle("Region type")
            .withType("list")
            .withDescription("Available region types")
            .withOrder("4")
            .withOptions(options)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
            .build();
    }

    public static SdkSelectItem buildSelectDatacenters(Collection<VSphereDatacenter> datacenters) {
        List<SdkOptionItem> options = new ArrayList<>();
        for (VSphereInfraElement element : datacenters) {
            SdkOptionItem optionItem = PrivateWizardUtils.getOptionItem(element.getTitle(), element.getId(), false);
            options.add(optionItem);
        }
        options.sort(Comparator.comparing(SdkOptionItem::getTitle));
        return SdkSelectItem.builder()
            .withName(VSphereConfigurationWizardConstant.DATACENTER_SELECT_ITEM)
            .withTitle("Datacenter")
            .withType("list")
            .withDescription("Available datacenters")
            .withOrder("1")
            .withOptions(options)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
            .build();
    }

    public static SdkSelectItem buildSelectClusters(List<VSphereDatacenter> datacenters, Map<String, List<VSphereCluster>> clusters) {
        SdkSelectItem datacenterSelect = buildSelectDatacenters(datacenters);
        List<SdkOptionItem> datacenterOptions = datacenterSelect.getOption();
        Iterator<SdkOptionItem> iterator = datacenterOptions.iterator();
        while (iterator.hasNext()) {
            SdkOptionItem datacenterOption = iterator.next();
            List<VSphereCluster> elements = clusters.get(datacenterOption.getValue());
            if (CollectionUtils.isEmpty(elements)) {
                iterator.remove();
                continue;
            }
            List<SdkOptionItem> options = new ArrayList<>();
            for (VSphereInfraElement element : elements) {
                SdkOptionItem optionItem = PrivateWizardUtils.getOptionItem(element.getTitle(), element.getId(), false);
                options.add(optionItem);
            }
            datacenterOption.setSelect(List.of(SdkSelectItem.builder()
                .withName(VSphereConfigurationWizardConstant.CLUSTER_SELECT_ITEM)
                .withTitle("VCenter cluster")
                .withType("list")
                .withDescription("Available clusters")
                .withOrder("2")
                .withOptions(options)
                .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
                .build()));
        }
        return datacenterSelect;
    }

    public static SdkSelectItem buildSelectClusters(Collection<VSphereCluster> clusters) {
        List<SdkOptionItem> options = new ArrayList<>();
        for (VSphereCluster cluster : clusters) {
            SdkOptionItem optionItem = PrivateWizardUtils.getOptionItem(cluster.getTitle(), cluster.getId(), false);
            options.add(optionItem);
        }
        return SdkSelectItem.builder()
            .withName(VSphereConfigurationWizardConstant.CLUSTER_SELECT_ITEM)
            .withTitle("VCenter cluster")
            .withType("list")
            .withDescription("Available clusters")
            .withOrder("2")
            .withOptions(options)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
            .build();
    }

    public static SdkSelectItem buildSelectFolders(Collection<VSphereFolder> folders) {
        List<SdkOptionItem> options = new ArrayList<>();
        for (VSphereFolder folder : folders) {
            SdkOptionItem optionItem = PrivateWizardUtils.getOptionItem(folder.getTitle(), folder.getId(), false);
            options.add(optionItem);
        }
        return SdkSelectItem.builder()
            .withName(VSphereConfigurationWizardConstant.FOLDERS_SELECT_ITEM)
            .withTitle("VCenter folder")
            .withType("list")
            .withDescription("Available folders")
            .withOrder("2")
            .withOptions(options)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
            .build();
    }

    public static SdkTableItem buildNetworksTable(List<VSphereNetworkModel> networks) {
        List<SdkTableHeaderItem> headers = new ArrayList<>();
        headers.add(SdkTableHeaderItem.builder().withTitle("Name").withName("name").build());
        headers.add(SdkTableHeaderItem.builder().withTitle("Id").withName("id").build());
        headers.add(SdkTableHeaderItem.builder().withTitle("Type").withName("type").build());
        headers.add(buildCheckboxHeader());
        return SdkTableItem.builder()
            .withName(VSphereConfigurationWizardConstant.NETWORK_TABLE)
            .withOrder("0")
            .withHeaders(headers)
            .withRow(buildNetworkTableRows(networks))
            .withTitle("Available networks")
            .withDescription("Select networks that will be used for vms in region")
            .build();
    }

    private static List<SdkTableRowItem> buildNetworkTableRows(List<VSphereNetworkModel> networkModels) {
        List<SdkTableRowItem> rows = new ArrayList<>();
        networkModels.stream()
            .sorted(Comparator.comparing(VSphereNetworkModel::getTitle).thenComparing(VSphereNetworkModel::getId))
            .forEach(model -> {
                List<SdkCellItem> cells = new ArrayList<>();
                cells.add(buildBaseCell(model.getTitle(), model.getTitle()));
                cells.add(buildBaseCell(model.getId(), model.getId()));
                cells.add(buildBaseCell(model.getPortgroup().name(), model.getPortgroup().name()));
                cells.add(buildBooleanCell(false));
                rows.add(SdkTableRowItem.builder().withCell(cells)
                    .withHiddenData("id", model.getId())
                    .withHiddenData("title", model.getTitle())
                    .withHiddenData("type", model.getPortgroup().name())
                    .build());
            });
        return rows;
    }

    private static List<SdkTableRowItem> buildShapesRows(List<String> shapes) {
        List<SdkTableRowItem> rows = new ArrayList<>();
        try {
            shapes.stream()
                .sorted()
                .forEach(shape -> {
                    List<SdkCellItem> cells = new ArrayList<>();
                    String[] shapeParams = shape.split("\\.");
                    cells.add(buildBaseEditableCell(shapeParams[0]));
                    cells.add(buildBaseEditableCell(shapeParams[1]));
                    cells.add(buildBaseEditableCell(shapeParams[2]));
                    cells.add(buildBaseEditableCell(shapeParams[3]));
                    rows.add(SdkTableRowItem.builder().withCell(cells).build());
                });
            return rows;
        } catch (Exception ex) {
            return Collections.emptyList();
        }
    }

    private static SdkCellItem buildBaseCell(String title, String value) {
        return SdkCellItem.builder()
            .withValue(value)
            .withTitle(title)
            .withDisabled(true)
            .build();
    }

    private static SdkCellItem buildBaseEditableCell(String title) {
        return SdkCellItem.builder()
            .withValue(title)
            .withTitle(title)
            .withDisabled(true)
            .build();
    }

    private static SdkCellItem buildBooleanCell(boolean value) {
        return SdkCellItem.builder()
            .withValue(String.valueOf(value))
            .withDisabled(false)
            .build();
    }

    private static String getYearMonthDayUtcString(DateTime dateTime) {
        return FORMATTER_YYYY_MM_DD.format(toLocalDateTime(dateTime));
    }


    private static LocalDateTime toLocalDateTime(DateTime dateTime) {
        return LocalDateTime.ofInstant(dateTime.toDate().toInstant(), ZoneId.of("UTC"));
    }

    private static SdkTableHeaderItem buildCheckboxHeader() {
        return SdkTableHeaderItem.builder()
            .withName("needConfirmation")
            .withTitle("Activate")
            .withType(SdkTableHeaderType.CHECKBOX)
            .build();
    }

    public static SdkTableItem buildShapesTable(List<String> defaultShapes) {
        List<SdkTableHeaderItem> headers = new ArrayList<>();
        headers.add(SdkTableHeaderItem.builder().withTitle("Name").withName("name").build());
        headers.add(SdkTableHeaderItem.builder().withTitle("vCPU").withName("vcpu").build());
        headers.add(SdkTableHeaderItem.builder().withTitle("RAM (Mb)").withName("ram").build());
        headers.add(SdkTableHeaderItem.builder().withTitle("Storage (Gb)").withName("storage").build());
        return SdkTableItem.builder()
            .withName(VSphereConfigurationWizardConstant.SHAPES_TABLE_ITEM)
            .withOrder("3")
            .withHeaders(headers)
            .withRow(Collections.emptyList())
            .withTitle("VSphere shapes configuration")
            .withRow(buildShapesRows(defaultShapes))
            .withCanAdd(true)
            .withCanRemove(true)
            .withDescription("Create VSphere shapes to use its as shapes in maestro")
            .build();
    }

    public static List<SdkTableItem> buildIsoImageTable() {
        List<SdkTableHeaderItem> headers = new ArrayList<>();
        headers.add(SdkTableHeaderItem.builder().withTitle("Iso file name").withName("name").build());
        headers.add(SdkTableHeaderItem.builder().withTitle("Maestro alias").withName("alias").build());
        headers.add(SdkTableHeaderItem.builder().withTitle("Guest OS")
            .withOptions(Arrays.stream(GuestOS.values())
                .map(os -> PrivateWizardUtils.getOptionItem(os.name(), false))
                .collect(Collectors.toList()))
            .withName("os").build());
        headers.add(SdkTableHeaderItem.builder().withTitle("Platform type")
            .withOptions(Arrays.stream(PlatformType.values())
                .map(os -> PrivateWizardUtils.getOptionItem(os.name(), false))
                .collect(Collectors.toList()))
            .withName("os").build());
        return Collections.singletonList(SdkTableItem.builder()
            .withName(VSphereConfigurationWizardConstant.ISO_IMAGE_TABLE_ITEM)
            .withOrder("2")
            .withHeaders(headers)
            .withRow(Collections.emptyList())
            .withTitle("Iso images configuration")
            .withRow(Collections.emptyList())
            .withCanAdd(true)
            .withCanRemove(true)
            .withDescription("Specify iso images to use them in Maestro")
            .build());
    }

    public static SdkSelectItem buildEnableManagementSelectItem() {
        List<SdkOptionItem> optionItems = Collections.singletonList(PrivateWizardUtils.getOptionItem("Enable management", true));
        return SdkSelectItem.builder()
            .withName(VSphereConfigurationWizardConstant.ENABLE_MANAGEMENT_ITEM)
            .withType("BOX")
            .withOrder("4")
            .withDescription("Enable vm management")
            .withMultiple(true)
            .withSelectedIndex(0)
            .withOptions(optionItems)
            .build();
    }

    public static SdkSelectItem buildDatastoreSelect(List<VSphereDatastore> datastores) {
        List<SdkOptionItem> options = new ArrayList<>();
        for (VSphereDatastore datastore : datastores) {
            options.add(PrivateWizardUtils.getOptionItem(datastore.getTitle(), datastore.getId(), false));
        }
        return SdkSelectItem.builder()
            .withName(VSphereConfigurationWizardConstant.DATASTORE_SELECT_ITEM)
            .withTitle("Image datastore")
            .withType("list")
            .withDescription("Datastore for iso images")
            .withOrder("0")
            .withOptions(options)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
            .build();
    }

    public static SdkSelectItem buildDescriberModeSelect() {
        List<SdkOptionItem> options = new ArrayList<>();
        for (String mode : Arrays.asList(VSphereConfigurationWizardConstant.ALL_MODE, VSphereConfigurationWizardConstant.MAESTRO_MODE)) {
            options.add(PrivateWizardUtils.getOptionItem(mode, false));
        }
        return SdkSelectItem.builder()
            .withName(VSphereConfigurationWizardConstant.DESCRIBER_SELECT_ITEM)
            .withTitle("Describer mode")
            .withType("list")
            .withDescription("Default describer mode that will be used for vm on this tenant")
            .withOrder("7")
            .withOptions(options)
            .withSelectedIndex(PrivateWizardUtils.getAndFixSingleSelectedIndex(options))
            .build();
    }

    private VSphereWizardItems() {
    }
}
