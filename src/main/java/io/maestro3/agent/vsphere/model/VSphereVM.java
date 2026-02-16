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

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.maestro3.agent.model.base.IPrivateInstance;
import io.maestro3.agent.model.base.ResourceTag;
import io.maestro3.agent.model.base.ResourceWthTags;
import io.maestro3.sdk.internal.util.CollectionUtils;
import io.maestro3.sdk.internal.util.StringUtils;
import io.maestro3.sdk.v3.model.instance.SdkInstanceState;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;
import java.util.List;
import java.util.Objects;


@Document("VSphereVms")
public class VSphereVM  extends ResourceWthTags implements IPrivateInstance {

    @JsonIgnore
    public static final String DRS_UUID_TAG_KEY = "drsUuid";

    @Id
    private String id;
    private String nativeId;
    private String name;
    private String imageId;
    private SdkInstanceState state;
    private String regionId;
    private String tenantId;
    private Date createdDate;
    private Date updatedDate;
    private int cpu;
    private long memory;
    private boolean isWaitingOperationEnd;
    private boolean isOur;
    private boolean instanceRunSuccess;
    private String drsUuid;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public boolean isOur() {
        return isOur;
    }

    public void setOur(boolean our) {
        isOur = our;
    }

    public String getNativeId() {
        return nativeId;
    }

    public void setNativeId(String nativeId) {
        this.nativeId = nativeId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getImageId() {
        return imageId;
    }

    public void setImageId(String imageId) {
        this.imageId = imageId;
    }

    public SdkInstanceState getState() {
        return state;
    }

    public void setState(SdkInstanceState state) {
        this.state = state;
    }

    public String getRegionId() {
        return regionId;
    }

    public void setRegionId(String regionId) {
        this.regionId = regionId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public Date getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(Date createdDate) {
        this.createdDate = createdDate;
    }

    public Date getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(Date updatedDate) {
        this.updatedDate = updatedDate;
    }

    public boolean isWaitingOperationEnd() {
        return isWaitingOperationEnd;
    }

    public void setWaitingOperationEnd(boolean waitingOperationEnd) {
        isWaitingOperationEnd = waitingOperationEnd;
    }

    public int getCpu() {
        return cpu;
    }

    public void setCpu(int cpu) {
        this.cpu = cpu;
    }

    public long getMemory() {
        return memory;
    }

    public void setMemory(long memory) {
        this.memory = memory;
    }

    public String getDrsUuid() {
        return drsUuid;
    }

    public void setDrsUuid(String drsUuid) {
        this.drsUuid = drsUuid;
    }

    @Override
    public void setTags(List<ResourceTag> tags) {
        super.setTags(tags);
        if (StringUtils.isBlank(drsUuid) && CollectionUtils.isNotEmpty(tags)) {
            ResourceTag drsTag = tags.stream()
                .filter(t -> DRS_UUID_TAG_KEY.equals(t.getKey())).findFirst().orElse(null);
            drsUuid = drsTag != null ? drsTag.getValue() : null;
        }
    }

    @Override
    public long getStartTime() {
        return createdDate.getTime();
    }

    @Override
    public boolean isInstanceRunSuccess() {
        return instanceRunSuccess;
    }

    @Override
    public void setInstanceRunSuccess(boolean instanceRunSuccess) {
        this.instanceRunSuccess = instanceRunSuccess;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        VSphereVM vSphereVM = (VSphereVM) o;
        return cpu == vSphereVM.cpu &&
            memory == vSphereVM.memory &&
            Objects.equals(nativeId, vSphereVM.nativeId) &&
            Objects.equals(name, vSphereVM.name) &&
            state == vSphereVM.state;
    }

    @Override
    public int hashCode() {
        return Objects.hash(nativeId, name, state, cpu, memory);
    }
}
