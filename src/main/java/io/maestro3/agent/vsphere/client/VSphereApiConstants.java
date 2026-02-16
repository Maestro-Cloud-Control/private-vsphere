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

package io.maestro3.agent.vsphere.client;


public final class VSphereApiConstants {

    public static final String AUTHORIZATION_HEADER = "Authorization";
    public static final String ACCEPT_HEADER = "Accept";
    public static final String CONTENT_TYPE_HEADER = "Content-type";
    public static final String APPLICATION_JSON = "application/json";
    public static final String VALUE_KEY = "value";

    private VSphereApiConstants() {
        throw new UnsupportedOperationException("Instantiation is forbidden.");
    }

    public static class Auth {
        public static final String SPHERE_SESSION_ID = "vmware-api-session-id";
        public static final String API_SESSION_ENDPOINT = "/rest/com/vmware/cis/session";
        public static final String API_SESSION_STATE_ENDPOINT = "/rest/com/vmware/cis/session?~action=get";

        private Auth() {
            throw new UnsupportedOperationException("Instantiation is forbidden.");
        }
    }

    public static class Tags {
        public static final String ATTACHED_TAGS = "/rest/com/vmware/cis/tagging/tag-association?~action=list-attached-tags";
        public static final String CREATE_TAG_CATEGORY = "/rest/com/vmware/cis/tagging/category";
        public static final String CREATE_TAG = "/rest/com/vmware/cis/tagging/tag";
        public static final String DESCRIBE_TAG_INFO = "/rest/com/vmware/cis/tagging/tag/id:";
        public static final String DESCRIBE_CATEGORY_INFO = "/rest/com/vmware/cis/tagging/category/id:";
        public static final String ATTACH_TAGS = "/rest/com/vmware/cis/tagging/tag-association?~action=attach-multiple-tags-to-object";
        public static final String DETACH_TAGS = "/rest/com/vmware/cis/tagging/tag-association?~action=detach-multiple-tags-from-object";

        private Tags() {
            throw new UnsupportedOperationException("Instantiation is forbidden.");
        }
    }

    public static class Vm {
        public static final String VM_ENDPOINT = "/rest/vcenter/vm";
        public static final String VM_ENDPOINT_U3 = "/api/vcenter/vm";
        public static final String DEPLOY_LIBRARY_TEMPLATE = "/rest/com/vmware/vcenter/ovf/library-item/id:%s?~action=deploy";
        public static final String UPDATE_VM_MEMORY_TEMPLATE = "/rest/vcenter/vm/%s/hardware/memory";
        public static final String UPDATE_VM_CPU_TEMPLATE = "/rest/vcenter/vm/%s/hardware/cpu";
        public static final String HARDWARE_VERSION = "/rest/vcenter/vm/%s/hardware";
        public static final String HARDWARE_VERSION_UPDATE = "/rest/vcenter/vm/%s/hardware/action/upgrade";

        public static final String START_VM_ACTION = "/power/start";
        public static final String STOP_VM_ACTION = "/power/stop";
        public static final String SUSPEND_VM_ACTION = "/power/suspend";
        public static final String RESET_VM_ACTION = "/power/reset";

        private Vm() {
            throw new UnsupportedOperationException("Instantiation is forbidden.");
        }
    }

    public static class Disk {
        public static final String VM_ENDPOINT = "/rest/vcenter/vm/";

        public static final String DISK_ENDPOINT = "/hardware/disk/";

        private Disk() {
            throw new UnsupportedOperationException("Instantiation is forbidden.");
        }
    }

    public static class Datastore {

        private Datastore() {
            throw new UnsupportedOperationException("Instantiation is forbidden.");
        }

        public static final String LIST_BY_ID_URL = "/rest/vcenter/datastore?filter.datastores.1=";
        public static final String LIST_BY_DATACENTER = "/rest/vcenter/datastore?filter.datacenters.1=";
        public static final String GET_INFO = "/rest/vcenter/datastore/";
    }

    public static class Network {
        public static final String LIST = "/rest/vcenter/network";
        public static final String LIST_BY_ID_URL = "/rest/vcenter/network?filter.networks.1=";
        public static final String LIST_BY_DATACENTER_ID = "/rest/vcenter/network?filter.datacenters.1=";

        private Network() {
            throw new UnsupportedOperationException("Instantiation is forbidden.");
        }
    }

    public static class Datacenter {
        public static final String LIST = "/rest/vcenter/datacenter";

        private Datacenter() {
            throw new UnsupportedOperationException("Instantiation is forbidden.");
        }
    }

    public static class Cluster {
        public static final String LIST = "/rest/vcenter/cluster";
        public static final String LIST_BY_DATACENTER = "/rest/vcenter/cluster?filter.datacenters.1=";

        private Cluster() {
            throw new UnsupportedOperationException("Instantiation is forbidden.");
        }
    }

    public static class Folder {
        public static final String LIST_BY_ID_URL = "/rest/vcenter/folder?filter.folders.1=";
        public static final String LIST_BY_DATACENTER = "/rest/vcenter/folder?filter.type=VIRTUAL_MACHINE&filter.datacenters.1=";

        private Folder() {
            throw new UnsupportedOperationException("Instantiation is forbidden.");
        }
    }

    public static class ResourcePool {
        public static final String LIST_BY_ID_URL = "/rest/vcenter/resource-pool?filter.resource_pools.1=";
        public static final String LIST_BY_DATACENTER = "/rest/vcenter/resource-pool?filter.datacenters.1=";
        public static final String LIST_BY_DATACENTER_AND_CLUSTER = "/rest/vcenter/resource-pool?filter.datacenters.1=%s&filter.clusters.1=%s";

        private ResourcePool() {
            throw new UnsupportedOperationException("Instantiation is forbidden.");
        }
    }

    public static class Host {
        public static final String LIST_BY_DATACENTER = "/rest/vcenter/host?filter.datacenters.1=";
        public static final String LIST_BY_DATACENTER_AND_CLUSTER = "/rest/vcenter/host?filter.datacenters.1=%s&filter.clusters.1=%s";

        private Host() {
            throw new UnsupportedOperationException("Instantiation is forbidden.");
        }
    }

    public static class ContentLibrary {
        public static final String LIST = "/api/content/library";
        public static final String LIST_ITEMS_BY_ID = "/api/content/library/item?library_id=";
        public static final String GET_ITEM_BY_ID = "/api/content/library/item/";
        public static final String GET_BY_ID = "/api/content/library/";

        private ContentLibrary() {
            throw new UnsupportedOperationException("Instantiation is forbidden.");
        }
    }
}
