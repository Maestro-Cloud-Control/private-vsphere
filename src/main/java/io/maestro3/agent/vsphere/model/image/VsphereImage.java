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

package io.maestro3.agent.vsphere.model.image;

import io.maestro3.agent.model.base.PlatformType;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;


@Document(collection = "IsoImages")
public class VsphereImage {
    @Id
    private String id;
    private String tenantId;
    private String vSphereId;
    private String name;
    private String alias;
    private GuestOS guestOS;
    private PlatformType platformType;
    private String itemId;
    private int sizeInGb;

    public int getSizeInGb() {
        return sizeInGb;
    }

    public void setSizeInGb(int sizeInGb) {
        this.sizeInGb = sizeInGb;
    }

    public String getItemId() {
        return itemId;
    }

    public void setItemId(String itemId) {
        this.itemId = itemId;
    }

    public PlatformType getPlatformType() {
        return platformType;
    }

    public void setPlatformType(PlatformType platformType) {
        this.platformType = platformType;
    }

    public GuestOS getGuestOS() {
        return guestOS;
    }

    public void setGuestOS(GuestOS guestOS) {
        this.guestOS = guestOS;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getvSphereId() {
        return vSphereId;
    }

    public void setvSphereId(String vSphereId) {
        this.vSphereId = vSphereId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAlias() {
        return alias;
    }

    public void setAlias(String alias) {
        this.alias = alias;
    }
}
