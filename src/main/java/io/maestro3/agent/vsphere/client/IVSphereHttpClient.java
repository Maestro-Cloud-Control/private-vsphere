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

import io.maestro3.agent.vsphere.model.request.IRequest;
import io.maestro3.agent.vsphere.model.VSphere;

import java.util.Map;


public interface IVSphereHttpClient {

    String getAuthToken(VSphere vSphere, boolean force);

    String getAuthToken(VSphere vSphere, int timeout, boolean force);

    void verifyCachedTokens();

    String doGet(String url, VSphere vCloud, Map<String, String> headers);

    String doPost(String url, VSphere vCloud, Map<String, String> headers, String body);

    String doPatch(String url, VSphere sphere, Map<String, String> headers, String body);

    String doPost(String url, VSphere vCloud, Map<String, String> headers, IRequest request);

    String doPost(String url, VSphere vCloud, Map<String, String> headers);

    String doDelete(String url, VSphere vCloud, Map<String, String> headers);
}
