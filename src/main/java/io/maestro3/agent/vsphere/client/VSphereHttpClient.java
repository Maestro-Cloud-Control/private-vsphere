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

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import io.maestro3.agent.exception.HttpRequestExecutionException;
import io.maestro3.agent.factory.CloseableHttpClientFactory;
import io.maestro3.agent.http.tracker.IHttpRequestTracker;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.message.Message;
import io.maestro3.agent.vsphere.model.message.MessagesWrapper;
import io.maestro3.agent.vsphere.model.request.IRequest;
import io.maestro3.agent.vsphere.model.response.BaseResponse;
import io.maestro3.sdk.internal.util.CollectionUtils;
import io.maestro3.sdk.internal.util.JsonUtils;
import org.apache.http.HttpException;
import org.apache.http.HttpResponse;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpDelete;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPatch;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpUriRequest;
import org.apache.http.entity.StringEntity;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.util.Pair;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;


@Component
public class VSphereHttpClient implements IVSphereHttpClient {

    private static final Logger LOG = LoggerFactory.getLogger(VSphereHttpClient.class);
    private static final int MAX_CACHE_SIZE = 20;
    private static final int DEFAULT_TIMEOUT_SEC = 30;

    private final Cache<String, Pair<VSphere, String>> tokensCache = CacheBuilder.newBuilder()
        .expireAfterWrite(30, TimeUnit.MINUTES)
        .maximumSize(10000)
        .build();
    private final Cache<String, HttpClient> httpClientsCache = CacheBuilder.newBuilder()
        .maximumSize(MAX_CACHE_SIZE)
        .build();


    private final IHttpRequestTracker requestTracker;

    @Autowired
    public VSphereHttpClient(IHttpRequestTracker requestTracker) {
        this.requestTracker = requestTracker;
    }

    @Override
    public void verifyCachedTokens() {
        ConcurrentMap<String, Pair<VSphere, String>> cacheMap = tokensCache.asMap();
        cacheMap.forEach((key, pair) -> {
            if (!isTokenValid(pair.getFirst(), pair.getSecond())) {
                tokensCache.invalidate(key);
            }
        });
    }

    @Override
    public String doGet(String url, VSphere sphere, Map<String, String> headers) {
        LOG.debug("Executing GET request \nurl: {} \nheaders: {}", url, headers);
        HttpGet httpRequest = null;
        try {
            httpRequest = new HttpGet(url);
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                httpRequest.addHeader(entry.getKey(), entry.getValue());
            }
            HttpResponse response = executeRequest(httpRequest, sphere);

            String result = EntityUtils.toString(response.getEntity());
            checkResponse(response, result);
            return result;
        } catch (Exception ex) {
            throw new HttpRequestExecutionException(ex);
        } finally {
            if (Objects.nonNull(httpRequest)) {
                httpRequest.releaseConnection();
            }
        }
    }

    @Override
    public String doPost(String url, VSphere sphere, Map<String, String> headers, String body) {
        LOG.debug("Executing POST request \nurl: {} \nheaders: {} \nbody: {}", url, headers, body);
        HttpPost httpRequest = null;
        try {
            httpRequest = new HttpPost(url);
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                httpRequest.addHeader(entry.getKey(), entry.getValue());
            }
            httpRequest.setEntity(new StringEntity(body));

            HttpResponse response = executeRequest(httpRequest, sphere);

            String result = EntityUtils.toString(response.getEntity());
            checkResponse(response, result);
            return result;
        } catch (Exception ex) {
            throw new HttpRequestExecutionException(ex);
        } finally {
            if (Objects.nonNull(httpRequest)) {
                httpRequest.releaseConnection();
            }
        }
    }


    @Override
    public String doPatch(String url, VSphere sphere, Map<String, String> headers, String body) {
        LOG.debug("Executing PATCH request \nurl: {} \nheaders: {} \nbody: {}", url, headers, body);
        HttpPatch httpRequest = null;
        try {
            httpRequest = new HttpPatch(url);
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                httpRequest.addHeader(entry.getKey(), entry.getValue());
            }
            httpRequest.setEntity(new StringEntity(body));

            HttpResponse response = executeRequest(httpRequest, sphere);

            String result = EntityUtils.toString(response.getEntity());
            checkResponse(response, result);
            return result;
        } catch (Exception ex) {
            throw new HttpRequestExecutionException(ex);
        } finally {
            if (Objects.nonNull(httpRequest)) {
                httpRequest.releaseConnection();
            }
        }
    }

    @Override
    public String doPost(String url, VSphere sphere, Map<String, String> headers) {
        return doPost(url, sphere, headers, "");
    }

    @Override
    public String doPost(String url, VSphere sphere, Map<String, String> headers, IRequest request) {
        return doPost(url, sphere, headers, request.toJson());
    }

    @Override
    public String doDelete(String url, VSphere sphere, Map<String, String> headers) {
        LOG.debug("Executing request DELETE request\n url: {} \nheaders: {}", url, headers);
        HttpDelete httpRequest = null;
        try {
            httpRequest = new HttpDelete(url);
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                httpRequest.addHeader(entry.getKey(), entry.getValue());
            }

            HttpResponse response = executeRequest(httpRequest, sphere);

            String result = EntityUtils.toString(response.getEntity());
            checkResponse(response, result);
            return result;
        } catch (Exception ex) {
            throw new HttpRequestExecutionException(ex);
        } finally {
            if (Objects.nonNull(httpRequest)) {
                httpRequest.releaseConnection();
            }
        }
    }

    @Override
    public String getAuthToken(VSphere sphere, boolean force) {
      return getAuthToken(sphere, DEFAULT_TIMEOUT_SEC, force);
    }

    @Override
    public String getAuthToken(VSphere sphere, int timeout, boolean force) {
        synchronized (tokensCache) {
            String key = sphere.getServer() + "::" + sphere.getUsername();
            if (!force) {
                Pair<VSphere, String> tokenHolder = tokensCache.getIfPresent(key);
                if (tokenHolder != null) {
                    return tokenHolder.getSecond();
                }
            }
            tokensCache.invalidate(key);
            String token = getVSphereAuthToken(sphere, timeout);
            if (token != null) {
                tokensCache.put(key, Pair.of(sphere, token));
            }
            return token;
        }
    }

    private HttpResponse executeRequest(HttpUriRequest httpRequest, VSphere sphere) throws IOException {
        httpRequest.addHeader(VSphereApiConstants.Auth.SPHERE_SESSION_ID, getAuthToken(sphere, false));
        HttpResponse res = getHttpClient(sphere).execute(httpRequest);
        int responseCode = res.getStatusLine().getStatusCode();
        if (responseCode == 401) {
            EntityUtils.toString(res.getEntity());
            httpRequest.removeHeaders(VSphereApiConstants.Auth.SPHERE_SESSION_ID);
            httpRequest.addHeader(VSphereApiConstants.Auth.SPHERE_SESSION_ID, getAuthToken(sphere, true));
            res = getHttpClient(sphere).execute(httpRequest);
        }
        return res;
    }

    private String getVSphereAuthToken(VSphere sphere, int timeout) {
        HttpPost httpRequest = null;
        try {
            httpRequest = new HttpPost(sphere.getServer() + VSphereApiConstants.Auth.API_SESSION_ENDPOINT);
            httpRequest.addHeader(VSphereApiConstants.AUTHORIZATION_HEADER, prepareCredentials(sphere));

            HttpResponse response = getHttpClient(sphere, timeout).execute(httpRequest);
            String result = EntityUtils.toString(response.getEntity());
            checkResponse(response, result);
            return JsonUtils.parseJson(result, BaseResponse.STRING_WRAPPER_REFERENCE).getValue();
        } catch (Exception ex) {
            throw new HttpRequestExecutionException(ex);
        } finally {
            if (Objects.nonNull(httpRequest)) {
                httpRequest.releaseConnection();
            }
        }
    }

    private boolean isTokenValid(VSphere sphere, String token) {
        HttpPost httpRequest = null;
        try {
            httpRequest = new HttpPost(sphere.getServer() + VSphereApiConstants.Auth.API_SESSION_STATE_ENDPOINT);
            httpRequest.addHeader(VSphereApiConstants.Auth.SPHERE_SESSION_ID, token);

            HttpResponse response = getHttpClient(sphere).execute(httpRequest);

            return response.getStatusLine().getStatusCode() == 200;
        } catch (Exception ex) {
            throw new HttpRequestExecutionException(ex);
        } finally {
            if (Objects.nonNull(httpRequest)) {
                httpRequest.releaseConnection();
            }
        }
    }

    private String prepareCredentials(VSphere sphere) {
        return "Basic " + Base64.getEncoder().encodeToString(String.format("%s:%s", sphere.getUsername(), sphere.getPassword()).getBytes());
    }

    private void expireToken(VSphere sphere, String token) {
        HttpDelete httpRequest = null;
        try {
            httpRequest = new HttpDelete(sphere.getServer() + VSphereApiConstants.Auth.API_SESSION_ENDPOINT);
            httpRequest.addHeader(VSphereApiConstants.Auth.SPHERE_SESSION_ID, token);
            getHttpClient(sphere).execute(httpRequest);
        } catch (Exception ex) {
            throw new HttpRequestExecutionException(ex);
        } finally {
            if (Objects.nonNull(httpRequest)) {
                httpRequest.releaseConnection();
            }
        }
    }

    private void checkResponse(HttpResponse response, String result) throws HttpException {
        int statusCode = response.getStatusLine().getStatusCode();
        LOG.debug("Request executed with status code: {}", statusCode);
        LOG.debug("Raw data from response: \n{}", result);
        if (statusCode == 409) {
            throw new HttpException(resolveErrorMessage(result, "Failed to execute request with code: "
                + statusCode + ", try to check your configuration."));
        }
        if (statusCode - 200 > 100) {
            throw new HttpException(resolveErrorMessage(result, "Failed to execute request with code: " + statusCode));
        }
    }

    private String resolveErrorMessage(String response, String defaultMessage) {
        try {
            BaseResponse<MessagesWrapper> wrapperBaseResponse = JsonUtils.parseJson(response, BaseResponse.MESSAGES_WRAPPER_REFERENCE);
            List<Message> messages = wrapperBaseResponse.getValue().getMessages();
            if (CollectionUtils.isNotEmpty(messages)) {
                return messages.toString();
            }
            return defaultMessage;
        } catch (Exception ex) {
            return defaultMessage;
        }
    }

    private HttpClient getHttpClient(VSphere sphere, int timeout) {
        String id = sphere.getId();
        if (id != null) {
            synchronized (httpClientsCache) {
                HttpClient httpClient = httpClientsCache.getIfPresent(id);
                if (httpClient != null) {
                    return httpClient;
                }
                httpClient = CloseableHttpClientFactory.getHttpClient(id, timeout, requestTracker);
                httpClientsCache.put(id, httpClient);
                return httpClient;
            }
        } else {
            return CloseableHttpClientFactory.getHttpClient("admin", timeout, requestTracker);
        }
    }

    private HttpClient getHttpClient(VSphere sphere) {
        return getHttpClient(sphere, DEFAULT_TIMEOUT_SEC);
    }

}
