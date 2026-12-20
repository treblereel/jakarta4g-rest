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
import elemental2.core.ArrayBuffer;
import elemental2.core.Int8Array;
import elemental2.core.JsIteratorIterable;
import elemental2.dom.AbortController;
import elemental2.dom.Blob;
import elemental2.dom.DomGlobal;
import elemental2.dom.FormData;
import elemental2.dom.Headers;
import elemental2.dom.RequestInit;
import elemental2.dom.Response;

import jsinterop.base.Js;
import org.treblereel.gwt.rest.client.RestResponse;
import org.treblereel.gwt.rest.client.RestTimeoutException;
import org.treblereel.gwt.rest.client.Scheduler;
import org.treblereel.gwt.rest.client.proxy.MultipartBody;

public class FetchTransport implements RestTransport {

    /** Waits with the browser's {@code setTimeout}, so that a retry honours its delay. */
    private static final Scheduler TIMEOUT_SCHEDULER =
            (task, delayMs) -> DomGlobal.setTimeout(ignored -> task.run(), delayMs);

    @Override
    public Scheduler getScheduler() {
        return TIMEOUT_SCHEDULER;
    }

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

        Timeout timeout = new Timeout(init, request.getTimeoutMs());
        TransportCallback timed = timeout.wrap(callback);
        DomGlobal.fetch(request.getUrl(), init).then(response -> {
            readBody(request.getResponseType(), response, timed);
            return null;
        }, error -> fail(timed, error));
    }

    /**
     * Aborts the request when it has no answer, body included, within the time it allows;
     * the callback then gets a {@link RestTimeoutException}.
     */
    private static final class Timeout {

        private final int timeoutMs;
        private double timer;
        private boolean expired;

        Timeout(RequestInit init, int timeoutMs) {
            this.timeoutMs = timeoutMs;
            if (timeoutMs > 0) {
                AbortController controller = new AbortController();
                init.setSignal(controller.signal);
                timer = DomGlobal.setTimeout(ignored -> {
                    expired = true;
                    controller.abort();
                }, timeoutMs);
            }
        }

        private void stop() {
            if (timeoutMs > 0) {
                DomGlobal.clearTimeout(timer);
            }
        }

        TransportCallback wrap(TransportCallback callback) {
            return new TransportCallback() {
                @Override
                public void onSuccess(RestResponse response) {
                    stop();
                    callback.onSuccess(response);
                }

                @Override
                public void onError(Throwable error) {
                    stop();
                    callback.onError(expired ? new RestTimeoutException(timeoutMs) : error);
                }
            };
        }
    }

    /**
     * Reads the body as the request asked. A failed response is always read as text, so that
     * the error handlers can show what the server said.
     *
     * <p>The callback is called from the fulfilment handler of a two-argument {@code then}: an
     * exception that the caller's own code throws is not taken for a failed request, which the
     * retry policy would send again.
     */
    private void readBody(ResponseType type, Response response, TransportCallback callback) {
        Map<String, String> headers = extractHeaders(response);
        if (!response.ok || type == ResponseType.TEXT) {
            response.text().then(body -> {
                callback.onSuccess(new RestResponse(
                        response.status, response.statusText, body, headers));
                return null;
            }, error -> fail(callback, error));
        } else {
            response.arrayBuffer().then(buffer -> {
                callback.onSuccess(new RestResponse(response.status, response.statusText,
                        null, headers, toBytes(buffer)));
                return null;
            }, error -> fail(callback, error));
        }
    }

    private static <V> elemental2.promise.IThenable<V> fail(TransportCallback callback,
            Object error) {
        callback.onError(new RuntimeException(String.valueOf(error)));
        return null;
    }

    /** A J2CL or GWT2 byte[] is a JavaScript array of numbers: fetch needs a typed array. */
    private static Int8Array toTypedArray(byte[] bytes) {
        return new Int8Array(Js.<JsArray<Double>>uncheckedCast(bytes));
    }

    /**
     * A real Java array, which {@code instanceof byte[]} recognises: in J2CL and GWT2 a
     * {@code byte[]} is a JavaScript array of numbers, not a typed array.
     */
    private static byte[] toBytes(ArrayBuffer buffer) {
        Int8Array view = new Int8Array(buffer);
        byte[] bytes = new byte[view.length];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = view.getAt(i).byteValue();
        }
        return bytes;
    }

    private static void setRawBody(RequestInit init, Object rawBody) {
        if (rawBody instanceof byte[]) {
            init.setBody(toTypedArray((byte[]) rawBody));
        } else if (rawBody instanceof MultipartBody) {
            FormData form = new FormData();
            for (MultipartBody.Part part : ((MultipartBody) rawBody).getParts()) {
                if (part.isFile() && part.getValue() instanceof byte[]) {
                    Blob.ConstructorBlobPartsArrayUnionType bytes =
                            Js.uncheckedCast(toTypedArray((byte[]) part.getValue()));
                    form.append(part.getName(),
                            new Blob(new Blob.ConstructorBlobPartsArrayUnionType[] {bytes}));
                } else if (part.isFile()) {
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
