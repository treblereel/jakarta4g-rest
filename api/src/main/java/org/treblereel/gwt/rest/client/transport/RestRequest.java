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

package org.treblereel.gwt.rest.client.transport;

import java.util.Collections;
import java.util.Map;

public class RestRequest {

    private final String url;
    private final String method;
    private final Map<String, String> headers;
    private final String body;
    private final Object rawBody;

    public RestRequest(String url, String method, Map<String, String> headers, String body) {
        this(url, method, headers, body, null);
    }

    public RestRequest(String url, String method, Map<String, String> headers,
            String body, Object rawBody) {
        this.url = url;
        this.method = method;
        this.headers = headers != null ? headers : Collections.emptyMap();
        this.body = body;
        this.rawBody = rawBody;
    }

    public String getUrl() {
        return url;
    }

    public String getMethod() {
        return method;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public String getBody() {
        return body;
    }

    public Object getRawBody() {
        return rawBody;
    }

    public boolean hasRawBody() {
        return rawBody != null;
    }
}
