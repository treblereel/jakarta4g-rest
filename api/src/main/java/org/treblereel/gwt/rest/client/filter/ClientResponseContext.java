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

import java.util.LinkedHashMap;
import java.util.Map;

import org.treblereel.gwt.rest.client.RestResponse;

public class ClientResponseContext {

    private int statusCode;
    private String statusText;
    private String body;
    private final Map<String, String> headers;
    private Object rawBody;

    public ClientResponseContext(RestResponse response) {
        this.statusCode = response.getStatusCode();
        this.statusText = response.getStatusText();
        this.body = response.getBody();
        this.rawBody = response.getRawBody();
        this.headers = new LinkedHashMap<>(response.getHeaders());
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    public String getStatusText() {
        return statusText;
    }

    public void setStatusText(String statusText) {
        this.statusText = statusText;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    /** The body when it was not read as text; see {@link RestResponse#getRawBody()}. */
    public Object getRawBody() {
        return rawBody;
    }

    public void setRawBody(Object rawBody) {
        this.rawBody = rawBody;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public RestResponse toRestResponse() {
        return new RestResponse(statusCode, statusText, body, headers, rawBody);
    }
}
