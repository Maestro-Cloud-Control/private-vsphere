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

package io.maestro3.agent.vsphere.model.message;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;


public class Message {
    private String id;
    @JsonProperty("default_message")
    private String defaultMessage;
    private List<String> args;

    public Message() {
    }

    public Message(String defaultMessage) {
        this.defaultMessage = defaultMessage;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }

    public void setDefaultMessage(String defaultMessage) {
        this.defaultMessage = defaultMessage;
    }

    public List<String> getArgs() {
        return args;
    }

    public void setArgs(List<String> args) {
        this.args = args;
    }


    @Override
    public String toString() {
        return "ErrorMessage{" +
            " message='" + defaultMessage + "'" +
            ", args=" + args +
            '}';
    }
}
