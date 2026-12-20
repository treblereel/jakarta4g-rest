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

package org.treblereel.gwt.rest.client.filter;

import java.util.HashMap;
import java.util.Map;

import org.treblereel.gwt.rest.client.RestResponse;

public class ClientRequestContext {

    private String url;
    private String method;
    private final Map<String, String> headers;
    private String body;
    private Object rawBody;
    private final Map<String, Object> properties;
    private RestResponse abortResponse;

    public ClientRequestContext(String url, String method,
            Map<String, String> headers, String body) {
        this.url = url;
        this.method = method;
        this.headers = headers;
        this.body = body;
        this.properties = new HashMap<>();
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    /**
     * The body when it is not text: a {@code byte[]} or a
     * {@link org.treblereel.gwt.rest.client.proxy.MultipartBody}; null when the body is text,
     * or there is none.
     */
    public Object getRawBody() {
        return rawBody;
    }

    /** Replaces the body that is not text; the transport sends it instead of the text body. */
    public void setRawBody(Object rawBody) {
        this.rawBody = rawBody;
    }

    public Object getProperty(String name) {
        return properties.get(name);
    }

    public void setProperty(String name, Object value) {
        properties.put(name, value);
    }

    public void removeProperty(String name) {
        properties.remove(name);
    }

    public void abortWith(RestResponse response) {
        this.abortResponse = response;
    }

    public RestResponse getAbortResponse() {
        return abortResponse;
    }

    public boolean isAborted() {
        return abortResponse != null;
    }
}
