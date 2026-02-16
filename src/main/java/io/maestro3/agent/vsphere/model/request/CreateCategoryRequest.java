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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;


public class CreateCategoryRequest implements IRequest{

    @JsonProperty("create_spec")
    private CreateSpec createSpec;

    public CreateCategoryRequest(String name, String description, TagCardinality cardinality, TagAssociableType... associableTypes) {
        this.createSpec = new CreateSpec();
        this.createSpec.name = name;
        this.createSpec.description = description;
        this.createSpec.cardinality = cardinality;
        this.createSpec.associableTypes = Arrays.asList(associableTypes);
    }

    public CreateSpec getCreateSpec() {
        return createSpec;
    }

    private static class CreateSpec {

        @JsonProperty("associable_types")
        private List<TagAssociableType> associableTypes = new ArrayList<>();
        private TagCardinality cardinality;
        private String description;
        private String name;

        public List<TagAssociableType> getAssociableTypes() {
            return associableTypes;
        }

        public TagCardinality getCardinality() {
            return cardinality;
        }

        public String getDescription() {
            return description;
        }

        public String getName() {
            return name;
        }
    }
}
