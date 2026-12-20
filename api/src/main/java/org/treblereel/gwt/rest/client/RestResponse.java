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

import java.util.Collections;
import java.util.Map;

public class RestResponse {

    private final int statusCode;
    private final String statusText;
    private final String body;
    private final Map<String, String> headers;
    private final Object rawBody;

    public RestResponse(int statusCode, String statusText, String body,
            Map<String, String> headers) {
        this(statusCode, statusText, body, headers, null);
    }

    /**
     * @param rawBody the body when it was not read as text, as the request's
     *     {@link org.treblereel.gwt.rest.client.transport.ResponseType} asked; null otherwise
     */
    public RestResponse(int statusCode, String statusText, String body,
            Map<String, String> headers, Object rawBody) {
        this.rawBody = rawBody;
        this.statusCode = statusCode;
        this.statusText = statusText;
        this.body = body;
        this.headers = headers != null ? headers : Collections.emptyMap();
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getStatusText() {
        return statusText;
    }

    public String getBody() {
        return body;
    }

    /**
     * The body when it was read as bytes or as a {@code Blob}: a {@link java.nio.ByteBuffer} or an
     * {@code elemental2.dom.Blob}; null when it was read as text.
     */
    public Object getRawBody() {
        return rawBody;
    }

    public String getHeader(String name) {
        return headers.get(name);
    }

    public Map<String, String> getHeaders() {
        return Collections.unmodifiableMap(headers);
    }
}
