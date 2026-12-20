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

import java.nio.ByteBuffer;

import com.google.gwt.junit.client.GWTTestCase;
import com.google.gwt.user.client.Timer;
import elemental2.core.Int8Array;
import elemental2.dom.Blob;
import org.treblereel.gwt.rest.client.FullResponseCallback;
import org.treblereel.gwt.rest.client.ResponseCallback;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RestException;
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

    public void testByteBuffer() {
        FakeFetch.respond(200, FakeFetch.allBytes());
        delayTestFinish(TIMEOUT);
        proxy.call((ResponseCallback<ByteBuffer>) buffer -> later(() -> {
            assertEquals(256, buffer.remaining());
            assertEquals((byte) 0, buffer.get(0));
            assertEquals((byte) 0x7F, buffer.get(127));
            assertEquals((byte) 0xFF, buffer.get(255));
        })).buffer("a.bin");
    }

    public void testBlob() {
        FakeFetch.respond(200, FakeFetch.allBytes(), "Content-Type", "image/png");
        delayTestFinish(TIMEOUT);
        proxy.call((ResponseCallback<Blob>) blob -> later(() -> {
            assertEquals(256, (int) blob.size);
            assertEquals("image/png", blob.type);
        })).blob("a.png");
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
}
