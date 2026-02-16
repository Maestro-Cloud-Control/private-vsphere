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

package io.maestro3.agent.vsphere.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;


@JsonInclude(JsonInclude.Include.NON_NULL)
public class VSphereNetwork {
    @JsonProperty("start_connected")
    private boolean connected;
    private NetworkBacking backing;

    public VSphereNetwork(boolean connected, NetworkBacking backing) {
        this.connected = connected;
        this.backing = backing;
    }

    public boolean isConnected() {
        return connected;
    }

    public void setConnected(boolean connected) {
        this.connected = connected;
    }

    public NetworkBacking getBacking() {
        return backing;
    }

    public void setBacking(NetworkBacking backing) {
        this.backing = backing;
    }

    public static class NetworkBacking{
        private String network;
        private NetworkPortgroup type;

        public NetworkBacking(String network, NetworkPortgroup type) {
            this.network = network;
            this.type = type;
        }

        public String getNetwork() {
            return network;
        }

        public void setNetwork(String network) {
            this.network = network;
        }

        public NetworkPortgroup getType() {
            return type;
        }

        public void setType(NetworkPortgroup type) {
            this.type = type;
        }
    }
}
