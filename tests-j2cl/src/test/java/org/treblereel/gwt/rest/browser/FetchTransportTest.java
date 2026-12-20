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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.j2cl.junit.apt.J2clTestInput;
import elemental2.core.Int8Array;
import elemental2.core.JsDate;
import elemental2.dom.Blob;
import elemental2.dom.DomGlobal;
import elemental2.dom.FormData;
import jsinterop.base.Js;
import elemental2.promise.Promise;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.client.ContentDisposition;
import org.treblereel.gwt.rest.client.FullResponseCallback;
import org.treblereel.gwt.rest.client.ResponseCallback;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RestException;
import org.treblereel.gwt.rest.client.RestTimeoutException;
import org.treblereel.gwt.rest.client.RetryPolicy;
import org.treblereel.gwt.rest.client.transport.FetchTransport;

/** The generated client and the fetch transport, compiled by J2CL and run in a browser. */
@J2clTestInput(FetchTransportTest.class)
public class FetchTransportTest {

    /** Runs the assertions on a result, in the callback that receives it. */
    private interface Check<T> {
        void check(T value);
    }

    private FileService_RestCaller proxy;

    @Before
    public void setUp() {
        proxy = new FileService_RestCaller(RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(new FetchTransport())
                .build());
    }

    @After
    public void tearDown() {
        FakeFetch.restore();
    }

    /** A promise that the test runner waits for: it settles when the call is answered. */
    private <T> Promise<Object> expect(Check<T> check, Runnable call) {
        return new Promise<>((resolve, reject) -> {
            proxy.onError((response, error) -> reject.onInvoke(error));
            proxy.call((ResponseCallback<T>) value -> {
                try {
                    check.check(value);
                    resolve.onInvoke((Object) null);
                } catch (Throwable t) {
                    reject.onInvoke(t);
                }
            });
            call.run();
        });
    }

    @Test(timeout = 5000)
    public Promise<Object> testBytes() {
        FakeFetch.respond(200, FakeFetch.allBytes());
        return expect((byte[] bytes) -> {
            // A real Java array, not a typed-array view: issue #1.
            Object array = bytes;
            assertTrue(array instanceof byte[]);
            assertEquals(256, bytes.length);
            for (int i = 0; i < 256; i++) {
                assertEquals((byte) i, bytes[i]);
            }
            assertEquals("http://localhost/api/files/a.bin", FakeFetch.lastUrl());
        }, () -> proxy.bytes("a.bin"));
    }

    @Test(timeout = 5000)
    public Promise<Object> testFileNameHeader() {
        FakeFetch.respond(200, FakeFetch.allBytes(),
                "Content-Disposition", "attachment; filename=\"a.bin\"");
        return new Promise<>((resolve, reject) -> {
            proxy.onError((response, error) -> reject.onInvoke(error));
            proxy.call((FullResponseCallback<byte[]>) (bytes, response) -> {
                try {
                    assertEquals(256, bytes.length);
                    assertEquals("attachment; filename=\"a.bin\"",
                            response.getHeader("content-disposition"));
                    resolve.onInvoke((Object) null);
                } catch (Throwable t) {
                    reject.onInvoke(t);
                }
            }).bytes("a.bin");
        });
    }

    @Test(timeout = 5000)
    public Promise<Object> testPromise() {
        FakeFetch.respond(200, FakeFetch.allBytes());
        return new Promise<>((resolve, reject) ->
                proxy.promiseBytes("a.bin").then(bytes -> {
                    try {
                        assertEquals(256, bytes.length);
                        assertEquals((byte) 0xFF, bytes[255]);
                        resolve.onInvoke((Object) null);
                    } catch (Throwable t) {
                        reject.onInvoke(t);
                    }
                }).catchError(error -> reject.onInvoke(error)));
    }

    @Test(timeout = 5000)
    public Promise<Object> testErrorIsReadAsText() {
        FakeFetch.respond(404, "no such file");
        return new Promise<>((resolve, reject) -> {
            proxy.onError((response, error) -> {
                try {
                    assertTrue(error instanceof RestException);
                    assertEquals(404, response.getStatusCode());
                    assertEquals("no such file", response.getBody());
                    resolve.onInvoke((Object) null);
                } catch (Throwable t) {
                    reject.onInvoke(t);
                }
            });
            proxy.call((ResponseCallback<byte[]>) bytes ->
                    reject.onInvoke("a 404 must not succeed")).bytes("missing.bin");
        });
    }

    @Test(timeout = 5000)
    public Promise<Object> testText() {
        FakeFetch.respond(200, "a file of every byte");
        return expect((String text) -> assertEquals("a file of every byte", text),
                () -> proxy.text("a.bin"));
    }

    @Test(timeout = 5000)
    public Promise<Object> testUploadSendsATypedArray() {
        FakeFetch.respond(200, "stored");
        byte[] content = {(byte) 0x89, 'P', 'N', 'G', 0, (byte) 0xFF};
        return expect((String reply) -> {
            assertEquals("stored", reply);
            Object body = FakeFetch.lastInit().getBody();
            assertTrue(body instanceof Int8Array);
            Int8Array sent = (Int8Array) body;
            assertEquals(content.length, sent.length);
            for (int i = 0; i < content.length; i++) {
                assertEquals(content[i], sent.getAt(i).byteValue());
            }
        }, () -> proxy.upload(content));
    }

    private static FileService_RestCaller proxy(RestConfig.Builder builder) {
        return new FileService_RestCaller(builder
                .baseUrl("http://localhost")
                .transport(new FetchTransport())
                .build());
    }

    @Test(timeout = 5000)
    public Promise<Object> testTimeoutAbortsTheRequest() {
        FakeFetch.hang();
        FileService_RestCaller slow = proxy(RestConfig.builder().timeoutMs(100));
        return new Promise<>((resolve, reject) -> {
            slow.onError((response, error) -> {
                try {
                    assertTrue(String.valueOf(error), error instanceof RestTimeoutException);
                    assertEquals(100, ((RestTimeoutException) error).getTimeoutMs());
                    assertTrue(FakeFetch.lastInit().getSignal().aborted);
                    resolve.onInvoke((Object) null);
                } catch (Throwable t) {
                    reject.onInvoke(t);
                }
            });
            slow.call((ResponseCallback<String>) text ->
                    reject.onInvoke("a request with no answer must not succeed")).text("a.bin");
        });
    }

    @Test(timeout = 5000)
    public Promise<Object> testRetryWaitsForItsDelay() {
        FakeFetch.respond(503, "busy");
        FakeFetch.thenRespond(200, "ready");
        FileService_RestCaller retrying = proxy(RestConfig.builder()
                .retryPolicy(RetryPolicy.builder().maxRetries(1).delayMs(300).build()));
        double start = JsDate.now();
        return new Promise<>((resolve, reject) -> {
            retrying.onError((response, error) -> reject.onInvoke(error));
            retrying.call((ResponseCallback<String>) text -> {
                try {
                    assertEquals("ready", text);
                    assertEquals(2, FakeFetch.calls());
                    double waited = JsDate.now() - start;
                    assertTrue("waited " + waited + " ms", waited >= 250);
                    resolve.onInvoke((Object) null);
                } catch (Throwable t) {
                    reject.onInvoke(t);
                }
            }).text("a.bin");
        });
    }

    @Test(timeout = 5000)
    public Promise<Object> testExceptionOfTheCallbackIsNotRetried() {
        FakeFetch.respond(200, "ready");
        FileService_RestCaller retrying = proxy(RestConfig.builder()
                .retryPolicy(RetryPolicy.builder().maxRetries(3).delayMs(0).build()));
        boolean[] errorCalled = {false};
        retrying.onError((response, error) -> errorCalled[0] = true);
        retrying.call((ResponseCallback<String>) text -> {
            throw new IllegalStateException("the caller's bug");
        }).text("a.bin");
        return new Promise<>((resolve, reject) -> DomGlobal.setTimeout(ignored -> {
            try {
                assertEquals(1, FakeFetch.calls());
                assertFalse(errorCalled[0]);
                resolve.onInvoke((Object) null);
            } catch (Throwable t) {
                reject.onInvoke(t);
            }
        }, 300));
    }

    @Test(timeout = 5000)
    public Promise<Object> testMultipartBytesAreAFile() {
        FakeFetch.respond(200, "stored");
        byte[] raw = {1, 2, (byte) 0xFF};
        return expect((String reply) -> {
            Object body = FakeFetch.lastInit().getBody();
            assertTrue(body instanceof FormData);
            FormData form = (FormData) body;
            assertEquals("holiday", Js.<String>uncheckedCast(form.get("title")));
            Object file = form.get("raw");
            assertTrue(file instanceof Blob);
            assertEquals(3, (int) ((Blob) file).size);
        }, () -> proxy.form("holiday", raw));
    }

    @Test(timeout = 5000)
    public Promise<Object> testFileNameOfTheDownload() {
        FakeFetch.respond(200, FakeFetch.allBytes(), "Content-Disposition",
                "attachment; filename=\"EUR.txt\"; filename*=UTF-8''%E2%82%AC%20na%C3%AFve.txt");
        return new Promise<>((resolve, reject) -> {
            proxy.onError((response, error) -> reject.onInvoke(error));
            proxy.call((FullResponseCallback<byte[]>) (bytes, response) -> {
                try {
                    assertEquals("\u20ac na\u00efve.txt", ContentDisposition.fileName(response));
                    resolve.onInvoke((Object) null);
                } catch (Throwable t) {
                    reject.onInvoke(t);
                }
            }).bytes("a.bin");
        });
    }

    /** The bytes the fake fetch was given as the request body. */
    private static byte[] sentBytes() {
        Int8Array sent = (Int8Array) FakeFetch.lastInit().getBody();
        byte[] bytes = new byte[sent.length];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = sent.getAt(i).byteValue();
        }
        return bytes;
    }

    /** A filter that signs the body: it sees the bytes of the call and sends others. */
    private static RestConfig.Builder signing(Object[] seen) {
        return RestConfig.builder().requestFilter(ctx -> {
            seen[0] = ctx.getRawBody();
            byte[] original = (byte[]) ctx.getRawBody();
            byte[] signed = new byte[original.length + 1];
            System.arraycopy(original, 0, signed, 0, original.length);
            signed[original.length] = (byte) 0xA5;
            ctx.setRawBody(signed);
        });
    }

    /** A filter that sends a Blob of its own instead of the bytes of the call. */
    private static RestConfig.Builder sendingBlob(Blob blob) {
        return RestConfig.builder().requestFilter(ctx -> ctx.setRawBody(blob));
    }

    private static Blob blobOfThreeBytes() {
        return new Blob(new Blob.ConstructorBlobPartsArrayUnionType[] {
                Blob.ConstructorBlobPartsArrayUnionType.of(new Int8Array(3))});
    }

    @Test(timeout = 5000)
    public Promise<Object> testFilterReplacesTheBinaryBody() {
        FakeFetch.respond(200, "stored");
        byte[] content = {1, 2, (byte) 0xFF};
        Object[] seen = new Object[1];
        proxy = proxy(signing(seen));
        return expect((String reply) -> {
            assertTrue("the filter sees the bytes of the call", seen[0] == (Object) content);
            byte[] sent = sentBytes();
            assertEquals(4, sent.length);
            assertEquals(1, sent[0]);
            assertEquals(2, sent[1]);
            assertEquals((byte) 0xFF, sent[2]);
            assertEquals((byte) 0xA5, sent[3]);
        }, () -> proxy.upload(content));
    }

    @Test(timeout = 5000)
    public Promise<Object> testFilterCanSendABlob() {
        FakeFetch.respond(200, "stored");
        Blob blob = blobOfThreeBytes();
        proxy = proxy(sendingBlob(blob));
        return expect((String reply) ->
                assertTrue(FakeFetch.lastInit().getBody() == (Object) blob),
                () -> proxy.upload(new byte[] {1}));
    }

    private static UserService_RestCaller users() {
        return new UserService_RestCaller(RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(new FetchTransport())
                .build());
    }

    /** Settles when the call is answered, after the check of its result. */
    private static <T> Promise<Object> expectFrom(UserService_RestCaller caller, Check<T> check,
            Runnable call) {
        return new Promise<>((resolve, reject) -> {
            caller.onError((response, error) -> reject.onInvoke(error));
            caller.call((ResponseCallback<T>) value -> {
                try {
                    check.check(value);
                    resolve.onInvoke((Object) null);
                } catch (Throwable t) {
                    reject.onInvoke(t);
                }
            });
            call.run();
        });
    }

    @Test(timeout = 5000)
    public Promise<Object> testJsonObject() {
        FakeFetch.respond(200, "{\"id\":7,\"name\":\"\u0410\u043d\u043d\u0430 \\\"\u20ac\\\"\",\"active\":true}",
                "Content-Type", "application/json");
        UserService_RestCaller caller = users();
        return expectFrom(caller, (User user) -> {
            assertEquals(7, user.getId());
            assertEquals("\u0410\u043d\u043d\u0430 \"\u20ac\"", user.getName());
            assertTrue(user.isActive());
            assertEquals("http://localhost/api/users/7", FakeFetch.lastUrl());
        }, () -> caller.get(7));
    }

    @Test(timeout = 5000)
    public Promise<Object> testJsonList() {
        FakeFetch.respond(200, "[{\"id\":1,\"name\":\"a, [b]\"},{\"id\":2,\"name\":\"c\"}]",
                "Content-Type", "application/json");
        UserService_RestCaller caller = users();
        return expectFrom(caller, (java.util.List<User> list) -> {
            assertEquals(2, list.size());
            assertEquals("a, [b]", list.get(0).getName());
            assertEquals(2, list.get(1).getId());
        }, caller::list);
    }

    @Test(timeout = 5000)
    public Promise<Object> testJsonBody() {
        FakeFetch.respond(200, "{\"id\":9,\"name\":\"new\"}", "Content-Type", "application/json");
        UserService_RestCaller caller = users();
        return expectFrom(caller, (User created) -> {
            assertEquals(9, created.getId());
            jsinterop.base.JsPropertyMap<Object> sent = jsinterop.base.Js.cast(
                    elemental2.core.Global.JSON.parse(FakeFetch.lastInit().getBody().asString()));
            assertEquals("\u00e9t\u00e9 \"x\"", sent.get("name"));
            assertEquals(Boolean.TRUE, sent.get("active"));
            assertEquals("application/json",
                    ((elemental2.dom.Headers) FakeFetch.lastInit().getHeaders()).get("Content-Type"));
        }, () -> caller.create(new User(0, "\u00e9t\u00e9 \"x\"", true)));
    }
}
