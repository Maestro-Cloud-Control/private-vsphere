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

package io.maestro3.agent.vsphere.utils;

import io.maestro3.sdk.v3.model.instance.SdkInstanceState;
import io.maestro3.cadf.ICadfAction;
import io.maestro3.cadf.model.CadfActions;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;


public enum VSphereEventTypeActionMapping {

    INSTANCE_CREATED(CadfActions.create(), SdkInstanceState.RUNNING, Collections.singletonList(null), "Instance found"),
    INSTANCE_CREATED_STOPPED(CadfActions.create(), SdkInstanceState.STOPPED, Collections.singletonList(null), "Instance found"),
    INSTANCE_STARTED(CadfActions.start(), SdkInstanceState.RUNNING, Arrays.asList(SdkInstanceState.STARTING, SdkInstanceState.STOPPED), "Instance started"),
    INSTANCE_REBOOTED(CadfActions.renew(), SdkInstanceState.RUNNING, Collections.singletonList(SdkInstanceState.REBOOTING), "Instance rebooted"),
    INSTANCE_STOPPED(CadfActions.stop(), SdkInstanceState.STOPPED, Arrays.asList(SdkInstanceState.STOPPING, SdkInstanceState.RUNNING), "Instance stopped"),
    INSTANCE_TERMINATED(CadfActions.delete(), null, Arrays.stream(SdkInstanceState.values()).filter(s -> !SdkInstanceState.MISSING.equals(s)).collect(Collectors.toList()), "Instance terminated"),
    INSTANCE_MISSING(CadfActions.lose(), null, Collections.singletonList(SdkInstanceState.MISSING), "Instance lost"),
    INSTANCE_MIGRATED_STARTED(CadfActions.start(), SdkInstanceState.RUNNING, Collections.singletonList(SdkInstanceState.MISSING), "Instance migrated"),
    INSTANCE_MIGRATED_STOPPED(CadfActions.stop(), SdkInstanceState.STOPPED, Collections.singletonList(SdkInstanceState.MISSING), "Instance migrated"),
    INSTANCE_CONFIGURATION_CHANGE(CadfActions.configure(), null, "Instance configuration changed");

    private ICadfAction cadfAction;
    private SdkInstanceState instanceState;
    private String description;
    private List<SdkInstanceState> previousState;

    VSphereEventTypeActionMapping(ICadfAction cadfAction, SdkInstanceState instanceState,
                                  List<SdkInstanceState> previousState, String description) {
        this.cadfAction = cadfAction;
        this.instanceState = instanceState;
        this.description = description;
        this.previousState = previousState;
    }

    VSphereEventTypeActionMapping(ICadfAction cadfAction, SdkInstanceState instanceState, String description) {
        this.cadfAction = cadfAction;
        this.instanceState = instanceState;
        this.description = description;
    }

    public static ICadfAction getActionByStateAndPreviousState(SdkInstanceState state, SdkInstanceState previousState) {
        for (VSphereEventTypeActionMapping mapping : values()) {
            if (Objects.equals(mapping.instanceState, state) && mapping.previousState.contains(previousState)) {
                return mapping.cadfAction;
            }
        }
        return null;
    }

    public static String getDescriptionByCadfAction(ICadfAction cadfAction) {
        if (cadfAction == null) {
            return null;
        }
        for (VSphereEventTypeActionMapping mapping : values()) {
            if (mapping.cadfAction.equals(cadfAction)) {
                return mapping.description;
            }
        }
        return null;
    }
}
