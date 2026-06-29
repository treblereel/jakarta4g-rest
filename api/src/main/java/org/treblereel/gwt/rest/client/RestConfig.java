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

package org.treblereel.gwt.rest.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.treblereel.gwt.rest.client.filter.ClientRequestFilter;
import org.treblereel.gwt.rest.client.filter.ClientResponseFilter;
import org.treblereel.gwt.rest.client.transport.FetchTransport;
import org.treblereel.gwt.rest.client.transport.RestTransport;

public class RestConfig {

    private final String baseUrl;
    private final Map<String, String> defaultHeaders;
    private final RestTransport transport;
    private final Supplier<String> bearerTokenSupplier;
    private final List<ClientRequestFilter> requestFilters;
    private final List<ClientResponseFilter> responseFilters;
    private final int timeoutMs;
    private final RetryPolicy retryPolicy;
    private final Scheduler scheduler;
    private final ExceptionMapper exceptionMapper;

    private RestConfig(String baseUrl, Map<String, String> defaultHeaders,
            RestTransport transport, Supplier<String> bearerTokenSupplier,
            List<ClientRequestFilter> requestFilters,
            List<ClientResponseFilter> responseFilters,
            int timeoutMs, RetryPolicy retryPolicy, Scheduler scheduler,
            ExceptionMapper exceptionMapper) {
        this.baseUrl = baseUrl;
        this.defaultHeaders = Collections.unmodifiableMap(defaultHeaders);
        this.transport = transport;
        this.bearerTokenSupplier = bearerTokenSupplier;
        this.requestFilters = Collections.unmodifiableList(requestFilters);
        this.responseFilters = Collections.unmodifiableList(responseFilters);
        this.timeoutMs = timeoutMs;
        this.retryPolicy = retryPolicy;
        this.scheduler = scheduler;
        this.exceptionMapper = exceptionMapper;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public Map<String, String> getDefaultHeaders() {
        return defaultHeaders;
    }

    public RestTransport getTransport() {
        return transport;
    }

    public Supplier<String> getBearerTokenSupplier() {
        return bearerTokenSupplier;
    }

    public List<ClientRequestFilter> getRequestFilters() {
        return requestFilters;
    }

    public List<ClientResponseFilter> getResponseFilters() {
        return responseFilters;
    }

    public int getTimeoutMs() {
        return timeoutMs;
    }

    public RetryPolicy getRetryPolicy() {
        return retryPolicy;
    }

    public Scheduler getScheduler() {
        return scheduler;
    }

    public ExceptionMapper getExceptionMapper() {
        return exceptionMapper;
    }

    public RestConfig withBaseUrl(String newBaseUrl) {
        return new RestConfig(newBaseUrl, new LinkedHashMap<>(defaultHeaders),
                transport, bearerTokenSupplier,
                new ArrayList<>(requestFilters), new ArrayList<>(responseFilters),
                timeoutMs, retryPolicy, scheduler, exceptionMapper);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String baseUrl = "";
        private final Map<String, String> headers = new LinkedHashMap<>();
        private RestTransport transport;
        private Supplier<String> bearerTokenSupplier;
        private final List<ClientRequestFilter> requestFilters = new ArrayList<>();
        private final List<ClientResponseFilter> responseFilters = new ArrayList<>();
        private int timeoutMs = 0;
        private RetryPolicy retryPolicy;
        private Scheduler scheduler;
        private ExceptionMapper exceptionMapper;

        private Builder() {
        }

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl != null ? baseUrl : "";
            return this;
        }

        public Builder header(String name, String value) {
            this.headers.put(name, value);
            return this;
        }

        public Builder transport(RestTransport transport) {
            this.transport = transport;
            return this;
        }

        public Builder bearerToken(Supplier<String> tokenSupplier) {
            this.bearerTokenSupplier = tokenSupplier;
            return this;
        }

        public Builder bearerToken(String token) {
            this.bearerTokenSupplier = () -> token;
            return this;
        }

        public Builder requestFilter(ClientRequestFilter filter) {
            this.requestFilters.add(filter);
            return this;
        }

        public Builder responseFilter(ClientResponseFilter filter) {
            this.responseFilters.add(filter);
            return this;
        }

        public Builder timeoutMs(int timeoutMs) {
            this.timeoutMs = timeoutMs;
            return this;
        }

        public Builder retryPolicy(RetryPolicy retryPolicy) {
            this.retryPolicy = retryPolicy;
            return this;
        }

        public Builder scheduler(Scheduler scheduler) {
            this.scheduler = scheduler;
            return this;
        }

        public Builder exceptionMapper(ExceptionMapper exceptionMapper) {
            this.exceptionMapper = exceptionMapper;
            return this;
        }

        public RestConfig build() {
            RestTransport t = transport != null ? transport : new FetchTransport();
            return new RestConfig(baseUrl, headers, t, bearerTokenSupplier,
                    requestFilters, responseFilters, timeoutMs, retryPolicy, scheduler,
                    exceptionMapper);
        }
    }
}
