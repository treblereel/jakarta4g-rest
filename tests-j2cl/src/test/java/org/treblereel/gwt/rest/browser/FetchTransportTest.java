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
import static org.junit.Assert.assertTrue;

import java.nio.ByteBuffer;

import com.google.j2cl.junit.apt.J2clTestInput;
import elemental2.core.Int8Array;
import elemental2.dom.Blob;
import elemental2.promise.Promise;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.client.FullResponseCallback;
import org.treblereel.gwt.rest.client.ResponseCallback;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RestException;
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
    public Promise<Object> testByteBuffer() {
        FakeFetch.respond(200, FakeFetch.allBytes());
        return expect((ByteBuffer buffer) -> {
            assertEquals(256, buffer.remaining());
            assertEquals((byte) 0, buffer.get(0));
            assertEquals((byte) 0x7F, buffer.get(127));
            assertEquals((byte) 0xFF, buffer.get(255));
        }, () -> proxy.buffer("a.bin"));
    }

    @Test(timeout = 5000)
    public Promise<Object> testBlob() {
        FakeFetch.respond(200, FakeFetch.allBytes(), "Content-Type", "image/png");
        return expect((Blob blob) -> {
            assertEquals(256, (int) blob.size);
            assertEquals("image/png", blob.type);
        }, () -> proxy.blob("a.png"));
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
}
