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
import elemental2.core.Int8Array;
import elemental2.core.JsIteratorIterable;
import elemental2.dom.Blob;
import elemental2.dom.DomGlobal;
import elemental2.dom.FormData;
import elemental2.dom.Headers;
import elemental2.dom.RequestInit;
import elemental2.dom.Response;

import jsinterop.base.Js;
import org.gwtproject.nio.TypedArrayHelper;
import org.treblereel.gwt.rest.client.RestResponse;
import org.treblereel.gwt.rest.client.proxy.MultipartBody;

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

        if (request.hasRawBody()) {
            setRawBody(init, request.getRawBody());
        } else if (request.getBody() != null) {
            init.setBody(request.getBody());
        }

        DomGlobal.fetch(request.getUrl(), init)
                .then(response -> {
                    readBody(request.getResponseType(), response, callback);
                    return null;
                })
                .catch_(error -> {
                    callback.onError(new RuntimeException(String.valueOf(error)));
                    return null;
                });
    }

    /**
     * Reads the body as the request asked. A failed response is always read as text, so that
     * the error handlers can show what the server said.
     */
    private void readBody(ResponseType type, Response response, TransportCallback callback) {
        Map<String, String> headers = extractHeaders(response);
        if (!response.ok || type == ResponseType.TEXT) {
            response.text().then(body -> {
                callback.onSuccess(new RestResponse(
                        response.status, response.statusText, body, headers));
                return null;
            }).catch_(error -> {
                fail(callback, error);
                return null;
            });
        } else if (type == ResponseType.BINARY) {
            response.arrayBuffer().then(buffer -> {
                callback.onSuccess(new RestResponse(response.status, response.statusText,
                        null, headers, TypedArrayHelper.wrap(buffer)));
                return null;
            }).catch_(error -> {
                fail(callback, error);
                return null;
            });
        } else {
            response.blob().then(blob -> {
                callback.onSuccess(new RestResponse(
                        response.status, response.statusText, null, headers, blob));
                return null;
            }).catch_(error -> {
                fail(callback, error);
                return null;
            });
        }
    }

    private static void fail(TransportCallback callback, Object error) {
        callback.onError(new RuntimeException(String.valueOf(error)));
    }

    private static void setRawBody(RequestInit init, Object rawBody) {
        if (rawBody instanceof byte[]) {
            // A J2CL byte[] is a JavaScript array of numbers: fetch needs a typed array.
            init.setBody(new Int8Array(Js.<JsArray<Double>>uncheckedCast(rawBody)));
        } else if (rawBody instanceof MultipartBody) {
            FormData form = new FormData();
            for (MultipartBody.Part part : ((MultipartBody) rawBody).getParts()) {
                if (part.isFile()) {
                    form.append(part.getName(), Js.<Blob>uncheckedCast(part.getValue()));
                } else {
                    form.append(part.getName(), part.getStringValue());
                }
            }
            init.setBody(form);
        } else {
            init.setBody(Js.<RequestInit.GetBodyUnionType>uncheckedCast(rawBody));
        }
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
