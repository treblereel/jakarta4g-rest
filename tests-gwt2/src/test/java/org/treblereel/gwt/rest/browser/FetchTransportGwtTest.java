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

import com.google.gwt.junit.client.GWTTestCase;
import com.google.gwt.user.client.Timer;
import elemental2.core.Int8Array;
import elemental2.core.JsDate;
import elemental2.dom.Blob;
import elemental2.dom.FormData;
import jsinterop.base.Js;
import org.treblereel.gwt.rest.client.ContentDisposition;
import org.treblereel.gwt.rest.client.FullResponseCallback;
import org.treblereel.gwt.rest.client.ResponseCallback;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RestException;
import org.treblereel.gwt.rest.client.RestTimeoutException;
import org.treblereel.gwt.rest.client.RetryPolicy;
import org.treblereel.gwt.rest.client.transport.FetchTransport;

/** The generated client and the fetch transport, compiled by GWT2 and run in a browser. */
public class FetchTransportGwtTest extends GWTTestCase {

    private static final int TIMEOUT = 5000;

    private FileService_RestCaller proxy;

    @Override
    public String getModuleName() {
        return "org.treblereel.gwt.rest.browser.BrowserTest";
    }

    @Override
    protected void gwtSetUp() {
        proxy = new FileService_RestCaller(RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(new FetchTransport())
                .build());
        proxy.onError((response, error) -> later(() -> fail("unexpected error: " + error)));
    }

    @Override
    protected void gwtTearDown() {
        FakeFetch.restore();
    }

    /**
     * Runs the assertions, then ends the test, outside the promise that delivered the result:
     * a promise would swallow a failed assertion.
     */
    private void later(Runnable check) {
        new Timer() {
            @Override
            public void run() {
                check.run();
                finishTest();
            }
        }.schedule(0);
    }

    public void testBytes() {
        FakeFetch.respond(200, FakeFetch.allBytes());
        delayTestFinish(TIMEOUT);
        proxy.call((ResponseCallback<byte[]>) bytes -> later(() -> {
            // A real Java array, not a typed-array view: issue #1.
            Object array = bytes;
            assertTrue(array instanceof byte[]);
            assertEquals(256, bytes.length);
            for (int i = 0; i < 256; i++) {
                assertEquals((byte) i, bytes[i]);
            }
            assertEquals("http://localhost/api/files/a.bin", FakeFetch.lastUrl());
        })).bytes("a.bin");
    }

    public void testFileNameHeader() {
        FakeFetch.respond(200, FakeFetch.allBytes(),
                "Content-Disposition", "attachment; filename=\"a.bin\"");
        delayTestFinish(TIMEOUT);
        proxy.call((FullResponseCallback<byte[]>) (bytes, response) -> later(() -> {
            assertEquals(256, bytes.length);
            assertEquals("attachment; filename=\"a.bin\"",
                    response.getHeader("content-disposition"));
        })).bytes("a.bin");
    }

    public void testPromise() {
        FakeFetch.respond(200, FakeFetch.allBytes());
        delayTestFinish(TIMEOUT);
        proxy.promiseBytes("a.bin")
                .then(bytes -> later(() -> {
                    assertEquals(256, bytes.length);
                    assertEquals((byte) 0xFF, bytes[255]);
                }))
                .catchError(error -> later(() -> fail("unexpected error: " + error)));
    }

    public void testErrorIsReadAsText() {
        FakeFetch.respond(404, "no such file");
        delayTestFinish(TIMEOUT);
        proxy.onError((response, error) -> later(() -> {
            assertTrue(error instanceof RestException);
            assertEquals(404, response.getStatusCode());
            assertEquals("no such file", response.getBody());
        }));
        proxy.call((ResponseCallback<byte[]>) bytes ->
                later(() -> fail("a 404 must not succeed"))).bytes("missing.bin");
    }

    public void testText() {
        FakeFetch.respond(200, "a file of every byte");
        delayTestFinish(TIMEOUT);
        proxy.call((ResponseCallback<String>) text ->
                later(() -> assertEquals("a file of every byte", text))).text("a.bin");
    }

    public void testUploadSendsATypedArray() {
        FakeFetch.respond(200, "stored");
        byte[] content = {(byte) 0x89, 'P', 'N', 'G', 0, (byte) 0xFF};
        delayTestFinish(TIMEOUT);
        proxy.call((ResponseCallback<String>) reply -> later(() -> {
            assertEquals("stored", reply);
            Object body = FakeFetch.lastInit().getBody();
            assertTrue(body instanceof Int8Array);
            Int8Array sent = (Int8Array) body;
            assertEquals(content.length, sent.length);
            for (int i = 0; i < content.length; i++) {
                assertEquals(content[i], sent.getAt(i).byteValue());
            }
        })).upload(content);
    }

    private static FileService_RestCaller proxy(RestConfig.Builder builder) {
        return new FileService_RestCaller(builder
                .baseUrl("http://localhost")
                .transport(new FetchTransport())
                .build());
    }

    public void testTimeoutAbortsTheRequest() {
        FakeFetch.hang();
        FileService_RestCaller slow = proxy(RestConfig.builder().timeoutMs(100));
        delayTestFinish(TIMEOUT);
        slow.onError((response, error) -> later(() -> {
            assertTrue(String.valueOf(error), error instanceof RestTimeoutException);
            assertEquals(100, ((RestTimeoutException) error).getTimeoutMs());
            assertTrue(FakeFetch.lastInit().getSignal().aborted);
        }));
        slow.call((ResponseCallback<String>) text ->
                later(() -> fail("a request with no answer must not succeed"))).text("a.bin");
    }

    public void testRetryWaitsForItsDelay() {
        FakeFetch.respond(503, "busy");
        FakeFetch.thenRespond(200, "ready");
        FileService_RestCaller retrying = proxy(RestConfig.builder()
                .retryPolicy(RetryPolicy.builder().maxRetries(1).delayMs(300).build()));
        double start = JsDate.now();
        delayTestFinish(TIMEOUT);
        retrying.onError((response, error) -> later(() -> fail("unexpected error: " + error)));
        retrying.call((ResponseCallback<String>) text -> later(() -> {
            assertEquals("ready", text);
            assertEquals(2, FakeFetch.calls());
            double waited = JsDate.now() - start;
            assertTrue("waited " + waited + " ms", waited >= 250);
        })).text("a.bin");
    }

    public void testExceptionOfTheCallbackIsNotRetried() {
        FakeFetch.respond(200, "ready");
        FileService_RestCaller retrying = proxy(RestConfig.builder()
                .retryPolicy(RetryPolicy.builder().maxRetries(3).delayMs(0).build()));
        boolean[] errorCalled = {false};
        delayTestFinish(TIMEOUT);
        retrying.onError((response, error) -> errorCalled[0] = true);
        retrying.call((ResponseCallback<String>) text -> {
            throw new IllegalStateException("the caller's bug");
        }).text("a.bin");
        new Timer() {
            @Override
            public void run() {
                assertEquals(1, FakeFetch.calls());
                assertFalse(errorCalled[0]);
                finishTest();
            }
        }.schedule(300);
    }

    public void testMultipartBytesAreAFile() {
        FakeFetch.respond(200, "stored");
        byte[] raw = {1, 2, (byte) 0xFF};
        delayTestFinish(TIMEOUT);
        proxy.call((ResponseCallback<String>) reply -> later(() -> {
            Object body = FakeFetch.lastInit().getBody();
            assertTrue(body instanceof FormData);
            FormData form = (FormData) body;
            assertEquals("holiday", Js.<String>uncheckedCast(form.get("title")));
            Object file = form.get("raw");
            assertTrue(file instanceof Blob);
            assertEquals(3, (int) ((Blob) file).size);
        })).form("holiday", raw);
    }

    public void testFileNameOfTheDownload() {
        FakeFetch.respond(200, FakeFetch.allBytes(), "Content-Disposition",
                "attachment; filename=\"EUR.txt\"; filename*=UTF-8''%E2%82%AC%20na%C3%AFve.txt");
        delayTestFinish(TIMEOUT);
        proxy.call((FullResponseCallback<byte[]>) (bytes, response) -> later(() ->
                assertEquals("\u20ac na\u00efve.txt", ContentDisposition.fileName(response))))
                .bytes("a.bin");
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

    public void testFilterReplacesTheBinaryBody() {
        FakeFetch.respond(200, "stored");
        byte[] content = {1, 2, (byte) 0xFF};
        Object[] seen = new Object[1];
        FileService_RestCaller signed = proxy(signing(seen));
        delayTestFinish(TIMEOUT);
        signed.onError((response, error) -> later(() -> fail("unexpected error: " + error)));
        signed.call((ResponseCallback<String>) reply -> later(() -> {
            assertTrue("the filter sees the bytes of the call", seen[0] == (Object) content);
            byte[] sent = sentBytes();
            assertEquals(4, sent.length);
            assertEquals(1, sent[0]);
            assertEquals(2, sent[1]);
            assertEquals((byte) 0xFF, sent[2]);
            assertEquals((byte) 0xA5, sent[3]);
        })).upload(content);
    }

    public void testFilterCanSendABlob() {
        FakeFetch.respond(200, "stored");
        Blob blob = blobOfThreeBytes();
        FileService_RestCaller withBlob = proxy(sendingBlob(blob));
        delayTestFinish(TIMEOUT);
        withBlob.onError((response, error) -> later(() -> fail("unexpected error: " + error)));
        withBlob.call((ResponseCallback<String>) reply -> later(() ->
                assertTrue(FakeFetch.lastInit().getBody() == (Object) blob)))
                .upload(new byte[] {1});
    }

    private UserService_RestCaller users() {
        UserService_RestCaller caller = new UserService_RestCaller(RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(new FetchTransport())
                .build());
        caller.onError((response, error) -> later(() -> fail("unexpected error: " + error)));
        return caller;
    }

    public void testJsonObject() {
        FakeFetch.respond(200, "{\"id\":7,\"name\":\"\u0410\u043d\u043d\u0430 \\\"\u20ac\\\"\",\"active\":true}",
                "Content-Type", "application/json");
        delayTestFinish(TIMEOUT);
        users().call((ResponseCallback<User>) user -> later(() -> {
            assertEquals(7, user.getId());
            assertEquals("\u0410\u043d\u043d\u0430 \"\u20ac\"", user.getName());
            assertTrue(user.isActive());
            assertEquals("http://localhost/api/users/7", FakeFetch.lastUrl());
        })).get(7);
    }

    public void testJsonList() {
        FakeFetch.respond(200, "[{\"id\":1,\"name\":\"a, [b]\"},{\"id\":2,\"name\":\"c\"}]",
                "Content-Type", "application/json");
        delayTestFinish(TIMEOUT);
        users().call((ResponseCallback<java.util.List<User>>) list -> later(() -> {
            assertEquals(2, list.size());
            assertEquals("a, [b]", list.get(0).getName());
            assertEquals(2, list.get(1).getId());
        })).list();
    }

    public void testJsonBody() {
        FakeFetch.respond(200, "{\"id\":9,\"name\":\"new\"}", "Content-Type", "application/json");
        delayTestFinish(TIMEOUT);
        users().call((ResponseCallback<User>) created -> later(() -> {
            assertEquals(9, created.getId());
            jsinterop.base.JsPropertyMap<Object> sent = jsinterop.base.Js.cast(
                    elemental2.core.Global.JSON.parse(FakeFetch.lastInit().getBody().asString()));
            assertEquals("\u00e9t\u00e9 \"x\"", sent.get("name"));
            assertEquals(Boolean.TRUE, sent.get("active"));
            assertEquals("application/json",
                    ((elemental2.dom.Headers) FakeFetch.lastInit().getHeaders()).get("Content-Type"));
        })).create(new User(0, "\u00e9t\u00e9 \"x\"", true));
    }
}
