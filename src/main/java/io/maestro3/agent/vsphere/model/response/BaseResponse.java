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

package io.maestro3.agent.vsphere.model.response;

import com.fasterxml.jackson.core.type.TypeReference;
import io.maestro3.agent.vsphere.model.message.MessagesWrapper;

import java.util.List;
import java.util.Map;


public class BaseResponse<V> {
    public static final TypeReference<BaseResponse<String>> STRING_WRAPPER_REFERENCE =
        new TypeReference<BaseResponse<String>>() {};
    public static final TypeReference<BaseResponse<MessagesWrapper>> MESSAGES_WRAPPER_REFERENCE =
        new TypeReference<BaseResponse<MessagesWrapper>>() {};
    public static final TypeReference<BaseResponse<Map<String, Object>>> MAP_WRAPPER_REFERENCE =
        new TypeReference<BaseResponse<Map<String, Object>>>() {};
    public static final TypeReference<BaseResponse<List<String>>> STRING_LIST_REFERENCE =
        new TypeReference<BaseResponse<List<String>>>() {};
    public static final TypeReference<BaseResponse<List<Map<String, Object>>>> MAP_LIST_REFERENCE =
        new TypeReference<BaseResponse<List<Map<String, Object>>>>() {};

    private String type;
    private V value;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public V getValue() {
        return value;
    }

    public void setValue(V value) {
        this.value = value;
    }
}
