/*
 * Copyright (C) 2026 treblereel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.treblereel.gwt.rest.client.proxy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.treblereel.gwt.rest.client.ErrorCallback;
import org.treblereel.gwt.rest.client.ExceptionMapper;
import org.treblereel.gwt.rest.client.FullResponseCallback;
import org.treblereel.gwt.rest.client.ResponseCallback;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RestException;
import org.treblereel.gwt.rest.client.RestPromise;
import org.treblereel.gwt.rest.client.RestResponse;
import org.treblereel.gwt.rest.client.RetryPolicy;
import org.treblereel.gwt.rest.client.Scheduler;
import org.treblereel.gwt.rest.client.filter.ClientRequestContext;
import org.treblereel.gwt.rest.client.filter.ClientRequestFilter;
import org.treblereel.gwt.rest.client.filter.ClientResponseContext;
import org.treblereel.gwt.rest.client.filter.ClientResponseFilter;
import org.treblereel.gwt.rest.client.transport.RestRequest;
import org.treblereel.gwt.rest.client.transport.TransportCallback;

public abstract class AbstractRestProxy {

    private final RestConfig config;
    protected ResponseCallback successCallback;
    protected FullResponseCallback fullResponseCallback;
    protected ErrorCallback errorCallback;

    protected AbstractRestProxy(RestConfig config) {
        this.config = config;
    }

    protected RestConfig getConfig() {
        return config;
    }

    protected <R> void doSend(String httpMethod, String path,
            Map<String, String> headers, Map<String, String> queryParams,
            String body, ResponseHandler<R> handler) {
        doSend(httpMethod, path, headers, queryParams, body, null, handler);
    }

    /**
     * @param rawBody a body that is sent as it is instead of {@code body}, such as the
     *     {@code byte[]} of a method that consumes a file; null if there is none
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    protected <R> void doSend(String httpMethod, String path,
            Map<String, String> headers, Map<String, String> queryParams,
            String body, Object rawBody, ResponseHandler<R> handler) {

        String url = buildUrl(path, queryParams);
        Map<String, String> allHeaders = mergeHeaders(headers);

        ResponseCallback currentSuccess = this.successCallback;
        FullResponseCallback currentFullResponse = this.fullResponseCallback;
        ErrorCallback currentError = this.errorCallback;
        this.successCallback = null;
        this.fullResponseCallback = null;
        this.errorCallback = null;

        ClientRequestContext reqCtx = new ClientRequestContext(
                url, httpMethod, allHeaders, body);
        reqCtx.setRawBody(rawBody);

        List<ClientRequestFilter> reqFilters = config.getRequestFilters();
        for (ClientRequestFilter filter : reqFilters) {
            filter.filter(reqCtx);
            if (reqCtx.isAborted()) {
                RestResponse abortResponse = reqCtx.getAbortResponse();
                handleResponse(abortResponse, reqCtx, handler,
                        currentSuccess, currentFullResponse, currentError);
                return;
            }
        }

        RestRequest request = new RestRequest(
                reqCtx.getUrl(), reqCtx.getMethod(),
                reqCtx.getHeaders(), reqCtx.getBody(), reqCtx.getRawBody(), handler.responseType(),
                config.getTimeoutMs());

        sendWithRetry(request, reqCtx, new TransportCallback() {
            @Override
            public void onSuccess(RestResponse response) {
                handleResponse(response, reqCtx, handler,
                        currentSuccess, currentFullResponse, currentError);
            }

            @Override
            public void onError(Throwable error) {
                if (currentError != null) {
                    currentError.onError(null, error);
                }
            }
        }, 1);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private <R> void handleResponse(RestResponse response,
            ClientRequestContext reqCtx, ResponseHandler<R> handler,
            ResponseCallback currentSuccess,
            FullResponseCallback currentFullResponse,
            ErrorCallback currentError) {
        int status = response.getStatusCode();
        if (status >= 200 && status < 300) {
            if (handler.isVoid()) {
                if (currentFullResponse != null) {
                    currentFullResponse.onSuccess(null, response);
                } else if (currentSuccess != null) {
                    currentSuccess.onSuccess(null);
                }
            } else {
                R result;
                try {
                    result = handler.deserialize(response);
                } catch (Throwable t) {
                    if (currentError != null) {
                        currentError.onError(response, t);
                    }
                    return;
                }
                // Outside the try: what the caller's own callback throws is not a bad response.
                if (currentFullResponse != null) {
                    ((FullResponseCallback) currentFullResponse).onSuccess(result, response);
                } else if (currentSuccess != null) {
                    ((ResponseCallback) currentSuccess).onSuccess(result);
                }
            }
        } else {
            if (currentError != null) {
                currentError.onError(response, createException(response));
            }
        }
    }

    protected <R> RestPromise<R> doSendWithPromise(String httpMethod, String path,
            Map<String, String> headers, Map<String, String> queryParams,
            String body, ResponseHandler<R> handler) {
        return doSendWithPromise(httpMethod, path, headers, queryParams, body, null, handler);
    }

    /** @param rawBody as in {@link #doSend(String, String, Map, Map, String, Object, ResponseHandler)} */
    @SuppressWarnings({"unchecked", "rawtypes"})
    protected <R> RestPromise<R> doSendWithPromise(String httpMethod, String path,
            Map<String, String> headers, Map<String, String> queryParams,
            String body, Object rawBody, ResponseHandler<R> handler) {

        RestPromise<R> promise = new RestPromise<>();
        String url = buildUrl(path, queryParams);
        Map<String, String> allHeaders = mergeHeaders(headers);

        ClientRequestContext reqCtx = new ClientRequestContext(
                url, httpMethod, allHeaders, body);
        reqCtx.setRawBody(rawBody);

        List<ClientRequestFilter> reqFilters = config.getRequestFilters();
        for (ClientRequestFilter filter : reqFilters) {
            filter.filter(reqCtx);
            if (reqCtx.isAborted()) {
                RestResponse abortResponse = reqCtx.getAbortResponse();
                resolvePromise(promise, abortResponse, handler);
                return promise;
            }
        }

        RestRequest request = new RestRequest(
                reqCtx.getUrl(), reqCtx.getMethod(),
                reqCtx.getHeaders(), reqCtx.getBody(), reqCtx.getRawBody(), handler.responseType(),
                config.getTimeoutMs());

        sendWithRetry(request, reqCtx, new TransportCallback() {
            @Override
            public void onSuccess(RestResponse response) {
                resolvePromise(promise, response, handler);
            }

            @Override
            public void onError(Throwable error) {
                promise.reject(error);
            }
        }, 1);

        return promise;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private <R> void resolvePromise(RestPromise<R> promise, RestResponse response,
            ResponseHandler<R> handler) {
        int status = response.getStatusCode();
        if (status >= 200 && status < 300) {
            if (handler.isVoid()) {
                ((RestPromise) promise).resolve(null);
            } else {
                R result;
                try {
                    result = handler.deserialize(response);
                } catch (Throwable t) {
                    promise.reject(t);
                    return;
                }
                // Outside the try: what the caller's then() throws does not reject the promise.
                promise.resolve(result);
            }
        } else {
            promise.reject(createException(response));
        }
    }

    private Throwable createException(RestResponse response) {
        ExceptionMapper mapper = config.getExceptionMapper();
        if (mapper != null) {
            Throwable mapped = mapper.map(response);
            if (mapped != null) {
                return mapped;
            }
        }
        return new RestException("HTTP " + response.getStatusCode() + ": "
                + response.getStatusText(), response);
    }

    private void sendWithRetry(RestRequest request, ClientRequestContext reqCtx,
            TransportCallback resultCallback, int attempt) {
        config.getTransport().send(request, new TransportCallback() {
            @Override
            public void onSuccess(RestResponse response) {
                RestResponse filtered = applyResponseFilters(reqCtx, response);
                RetryPolicy retry = config.getRetryPolicy();
                if (retry != null && retry.shouldRetry(filtered, null, attempt)) {
                    retryLater(request, reqCtx, resultCallback, attempt);
                } else {
                    resultCallback.onSuccess(filtered);
                }
            }

            @Override
            public void onError(Throwable error) {
                RetryPolicy retry = config.getRetryPolicy();
                if (retry != null && retry.shouldRetry(null, error, attempt)) {
                    retryLater(request, reqCtx, resultCallback, attempt);
                } else {
                    resultCallback.onError(error);
                }
            }
        });
    }

    private void retryLater(RestRequest request, ClientRequestContext reqCtx,
            TransportCallback resultCallback, int attempt) {
        int delay = config.getRetryPolicy().getDelayForAttempt(attempt);
        Scheduler scheduler = config.getScheduler() != null
                ? config.getScheduler() : config.getTransport().getScheduler();
        Runnable retry = () -> {
            refreshBearerToken(reqCtx);
            sendWithRetry(request, reqCtx, resultCallback, attempt + 1);
        };
        if (scheduler != null) {
            scheduler.schedule(retry, delay);
        } else {
            retry.run();
        }
    }

    private void refreshBearerToken(ClientRequestContext reqCtx) {
        if (config.getBearerTokenSupplier() != null) {
            String token = config.getBearerTokenSupplier().get();
            if (token != null && !token.isEmpty()) {
                reqCtx.getHeaders().put("Authorization", "Bearer " + token);
            } else {
                reqCtx.getHeaders().remove("Authorization");
            }
        }
    }

    private RestResponse applyResponseFilters(ClientRequestContext reqCtx,
            RestResponse response) {
        List<ClientResponseFilter> respFilters = config.getResponseFilters();
        if (respFilters.isEmpty()) {
            return response;
        }
        ClientResponseContext respCtx = new ClientResponseContext(response);
        for (ClientResponseFilter filter : respFilters) {
            filter.filter(reqCtx, respCtx);
        }
        return respCtx.toRestResponse();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    protected <R> void doSendMultipart(String httpMethod, String path,
            Map<String, String> headers, Map<String, String> queryParams,
            MultipartBody multipart, ResponseHandler<R> handler) {

        String url = buildUrl(path, queryParams);
        Map<String, String> allHeaders = mergeHeaders(headers);
        allHeaders.remove("Content-Type");

        ResponseCallback currentSuccess = this.successCallback;
        FullResponseCallback currentFullResponse = this.fullResponseCallback;
        ErrorCallback currentError = this.errorCallback;
        this.successCallback = null;
        this.fullResponseCallback = null;
        this.errorCallback = null;

        ClientRequestContext reqCtx = new ClientRequestContext(
                url, httpMethod, allHeaders, null);
        reqCtx.setRawBody(multipart);

        List<ClientRequestFilter> reqFilters = config.getRequestFilters();
        for (ClientRequestFilter filter : reqFilters) {
            filter.filter(reqCtx);
            if (reqCtx.isAborted()) {
                RestResponse abortResponse = reqCtx.getAbortResponse();
                handleResponse(abortResponse, reqCtx, handler,
                        currentSuccess, currentFullResponse, currentError);
                return;
            }
        }

        RestRequest request = new RestRequest(
                reqCtx.getUrl(), reqCtx.getMethod(),
                reqCtx.getHeaders(), null, reqCtx.getRawBody(), handler.responseType(),
                config.getTimeoutMs());

        sendWithRetry(request, reqCtx, new TransportCallback() {
            @Override
            public void onSuccess(RestResponse response) {
                handleResponse(response, reqCtx, handler,
                        currentSuccess, currentFullResponse, currentError);
            }

            @Override
            public void onError(Throwable error) {
                if (currentError != null) {
                    currentError.onError(null, error);
                }
            }
        }, 1);
    }

    protected String buildUrl(String path, Map<String, String> queryParams) {
        String base = config.getBaseUrl();
        String url;
        if (base.isEmpty()) {
            url = path.startsWith("/") ? path : "/" + path;
        } else if (base.endsWith("/") || path.startsWith("/")) {
            url = base + path;
        } else {
            url = base + "/" + path;
        }
        return url + UrlBuilder.buildQueryString(queryParams);
    }

    protected Map<String, String> mergeHeaders(Map<String, String> headers) {
        Map<String, String> allHeaders = new LinkedHashMap<>();
        if (config.getDefaultHeaders() != null) {
            allHeaders.putAll(config.getDefaultHeaders());
        }
        if (config.getBearerTokenSupplier() != null) {
            String token = config.getBearerTokenSupplier().get();
            if (token != null && !token.isEmpty()) {
                allHeaders.put("Authorization", "Bearer " + token);
            }
        }
        if (headers != null) {
            allHeaders.putAll(headers);
        }
        return allHeaders;
    }
}
