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


public class CreateTagRequest implements IRequest {

    @JsonProperty("create_spec")
    private CreateSpec createSpec;

    public CreateTagRequest(String name, String description, String categoryId) {
        this.createSpec = new CreateSpec();
        this.createSpec.name = name;
        this.createSpec.description = description;
        this.createSpec.categoryId = categoryId;
    }

    public CreateSpec getCreateSpec() {
        return createSpec;
    }

    private static class CreateSpec {

        @JsonProperty("category_id")
        private String categoryId;
        private String description;
        private String name;

        public String getCategoryId() {
            return categoryId;
        }

        public String getDescription() {
            return description;
        }

        public String getName() {
            return name;
        }
    }
}
