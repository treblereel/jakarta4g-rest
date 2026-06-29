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

import java.util.HashMap;
import java.util.Map;

import elemental2.core.JsArray;
import elemental2.core.JsIIterableResult;
import elemental2.core.JsIteratorIterable;
import elemental2.dom.DomGlobal;
import elemental2.dom.Headers;
import elemental2.dom.RequestInit;
import elemental2.dom.Response;

import org.treblereel.gwt.rest.client.RestResponse;

public class FetchTransport implements RestTransport {

    @Override
    public void send(RestRequest request, TransportCallback callback) {
        RequestInit init = RequestInit.create();
        init.setMethod(request.getMethod());

        if (!request.getHeaders().isEmpty()) {
            Headers headers = new Headers();
            for (Map.Entry<String, String> entry : request.getHeaders().entrySet()) {
                headers.append(entry.getKey(), entry.getValue());
            }
            init.setHeaders(headers);
        }

        if (request.getBody() != null) {
            init.setBody(request.getBody());
        }

        DomGlobal.fetch(request.getUrl(), init)
                .then(response -> {
                    response.text().then(body -> {
                        Map<String, String> responseHeaders = extractHeaders(response);
                        RestResponse restResponse = new RestResponse(
                                response.status,
                                response.statusText,
                                body,
                                responseHeaders);
                        callback.onSuccess(restResponse);
                        return null;
                    });
                    return null;
                })
                .catch_(error -> {
                    callback.onError(new RuntimeException(String.valueOf(error)));
                    return null;
                });
    }

    private Map<String, String> extractHeaders(Response response) {
        Map<String, String> headers = new HashMap<>();
        JsIteratorIterable<JsArray<String>, Object, Object> entries = response.headers.entries();
        JsIIterableResult<JsArray<String>> next = entries.next();
        while (!next.isDone()) {
            JsArray<String> entry = next.getValue();
            headers.put(entry.getAt(0), entry.getAt(1));
            next = entries.next();
        }
        return headers;
    }
}
