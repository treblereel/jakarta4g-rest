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
package org.treblereel.gwt.rest.browser;

import elemental2.core.Uint8Array;
import elemental2.dom.Headers;
import elemental2.dom.RequestInit;
import elemental2.dom.Response;
import elemental2.dom.ResponseInit;
import elemental2.promise.Promise;
import jsinterop.annotations.JsFunction;
import jsinterop.base.Js;
import jsinterop.base.JsPropertyMap;

/**
 * Stands in for the browser's {@code fetch}: it answers with a real {@code Response}, so that
 * the transport reads it as it would read one from the network.
 */
public final class FakeFetch {

    @JsFunction
    private interface Fetch {
        Promise<Response> fetch(Object input, RequestInit init);
    }

    private static Object original;
    private static String lastUrl;
    private static RequestInit lastInit;

    private FakeFetch() {
    }

    /** Every byte value, so that a test sees that no byte was read as text. */
    public static Uint8Array allBytes() {
        Uint8Array bytes = new Uint8Array(256);
        for (int i = 0; i < 256; i++) {
            bytes.setAt(i, (double) i);
        }
        return bytes;
    }

    /**
     * Answers every request with this response.
     *
     * @param body a typed array, a string or null
     * @param headers names and values, in turn
     */
    public static void respond(int status, Object body, String... headers) {
        JsPropertyMap<Object> global = Js.asPropertyMap(Js.global());
        if (original == null) {
            original = global.get("fetch");
        }
        Fetch fake = (input, init) -> {
            lastUrl = String.valueOf(input);
            lastInit = init;
            ResponseInit responseInit = ResponseInit.create();
            responseInit.setStatus(status);
            Headers responseHeaders = new Headers();
            for (int i = 0; i + 1 < headers.length; i += 2) {
                responseHeaders.append(headers[i], headers[i + 1]);
            }
            responseInit.setHeaders(Js.<ResponseInit.GetHeadersUnionType>uncheckedCast(responseHeaders));
            return Promise.resolve(new Response(Js.<Response.ConstructorBodyUnionType>uncheckedCast(body), responseInit));
        };
        global.set("fetch", fake);
    }

    /** Puts the browser's own {@code fetch} back. */
    public static void restore() {
        if (original != null) {
            Js.asPropertyMap(Js.global()).set("fetch", original);
        }
        lastUrl = null;
        lastInit = null;
    }

    public static String lastUrl() {
        return lastUrl;
    }

    public static RequestInit lastInit() {
        return lastInit;
    }
}
