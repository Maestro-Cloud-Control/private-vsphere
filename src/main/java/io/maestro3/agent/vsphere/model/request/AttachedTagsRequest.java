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

package io.maestro3.agent.vsphere.model.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.maestro3.sdk.internal.util.JsonUtils;

import java.util.ArrayList;
import java.util.List;


public class AttachedTagsRequest implements IRequest{
    private List<TagRequestWrapper> requests = new ArrayList<>();

    public AttachedTagsRequest add(String id, VSphereResourceType type){
        ObjectRequest objectRequest = new ObjectRequest(id, type.getType());
        requests.add(new TagRequestWrapper(objectRequest));
        return this;
    }

    @Override
    public String toJson() {
        return JsonUtils.convertObjectToJson(requests);
    }

    private static class TagRequestWrapper {
        @JsonProperty("object_id")
        private ObjectRequest object;

        public TagRequestWrapper(ObjectRequest object) {
            this.object = object;
        }

        public ObjectRequest getObject() {
            return object;
        }

        public void setObject(ObjectRequest object) {
            this.object = object;
        }
    }



}
