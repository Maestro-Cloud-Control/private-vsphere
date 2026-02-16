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

import java.util.regex.Pattern;

public class VSphereConfigurationWizardConstant {
    public static final String NO_REGION_ALIAS = null;
    public static final String IMAGE_PATH_ITEM = "imagePath";
    public static final String ITEMS_TABLE_ITEM = "itemsPath";
    public static final String SERVER_ITEM = "serverItem";
    public static final String USERNAME = "username";
    public static final String PASSWORD_ITEM = "passwordText";
    public static final String REGION_NAME_ITEM = "regionName";
    public static final String PLACEMENT_SELECT_ITEM = "placementSelect";
    public static final String DEPLOY_SELECT_ITEM = "deploySelect";
    public static final String ENABLE_MANAGEMENT_ITEM = "enableManagement";
    public static final String SHAPES_TABLE_ITEM = "shapeItems";
    public static final String ISO_IMAGE_TABLE_ITEM = "isoItems";
    public static final String TENANT_NAME = "tenantNameText";
    public static final String LIBRARY_SELECT_ITEM = "libSelect";
    public static final String REGION_TYPE_SELECT_ITEM = "regionTypeSelect";
    public static final String DATACENTER_SELECT_ITEM = "datacenterSelect";
    public static final String CLUSTER_SELECT_ITEM = "clusterSelect";
    public static final String FOLDERS_SELECT_ITEM = "foldersSelect";
    public static final String DESCRIBER_SELECT_ITEM = "describerSelect";
    public static final String DATASTORE_SELECT_ITEM = "datastoreSelect";
    public static final String NETWORK_TABLE = "networkTable";
    public static final String ALL_MODE = "ALL";
    public static final String MAESTRO_MODE = "MAESTRO";
    public static final String URL_REGEX = "^https?:\\/\\/(?:www\\.)?[-a-zA-Z0-9@:%._\\+~#=]{1,256}\\.[a-zA-Z0-9()]{1,6}\\b(?:[-a-zA-Z0-9()@:%_\\+.~#?&\\/=]*)$";
    public static final String DEFAULT_REGEX = "^\\S{4,36}$";
    public static final String DEFAULT_REGEX_ERROR = "Value should be between 4 and 36 symbols and should not contain whitespaces";
    public static final String SHAPE_NAME_REGEX = "^[A-Za-z_0-9]{4,12}$";
    public static final Pattern SHAPE_NAME_REGEX_PATTERN = Pattern.compile(SHAPE_NAME_REGEX);
    public static final String SHAPE_NAME_REGEX_ERROR = "Shape name should be between 5 and 12 symbols and should contain only alphabetic symbols and numbers";
    public static final String REGION_TENANT_NAME_REGEX = "^[\\.\\-_A-Z0-9]{6,25}$";
    public static final String REGION_TENANT_NAME_REGEX_ERROR = "Name may contain alphabetic symbols in upper case, " +
        "numbers, special symbols (.-_) and should be between 6 and 25 symbols";
    public static final String WIZARD_CACHE_PARAM = "wizard";

}
