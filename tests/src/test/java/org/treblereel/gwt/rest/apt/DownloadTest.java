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
package org.treblereel.gwt.rest.apt;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.ByteBuffer;
import java.util.Collections;

import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.service.DownloadService_RestCaller;
import org.treblereel.gwt.rest.apt.service.UndeclaredDownloadService_RestCaller;
import org.treblereel.gwt.rest.client.FullResponseCallback;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RestException;
import org.treblereel.gwt.rest.client.RestResponse;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;
import org.treblereel.gwt.rest.client.transport.ResponseType;

public class DownloadTest {

    private static final byte[] FILE = {(byte) 0x89, 'P', 'N', 'G', 0, (byte) 0xFF};

    private MockTransport transport;
    private DownloadService_RestCaller proxy;
    private RestConfig.Builder config;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
        config = RestConfig.builder().baseUrl("http://localhost:8080").transport(transport);
        proxy = new DownloadService_RestCaller(config.build());
    }

    @Test
    public void testBytes() {
        transport.setBinaryResponse(200, FILE, Collections.emptyMap());
        byte[][] result = new byte[1][];

        proxy.call(r -> result[0] = (byte[]) r).bytes("a.png");

        assertEquals(ResponseType.BINARY, transport.getLastRequest().getResponseType());
        assertEquals("application/octet-stream",
                transport.getLastRequest().getHeaders().get("Accept"));
        assertArrayEquals(FILE, result[0]);
    }

    @Test
    public void testByteBuffer() {
        transport.setBinaryResponse(200, FILE, Collections.emptyMap());
        ByteBuffer[] result = new ByteBuffer[1];

        proxy.call(r -> result[0] = (ByteBuffer) r).buffer("a.png");

        assertEquals(FILE.length, result[0].remaining());
        assertEquals((byte) 0x89, result[0].get(0));
    }

    @Test
    public void testHeadersOfTheFile() {
        transport.setBinaryResponse(200, FILE,
                Collections.singletonMap("Content-Disposition", "attachment; filename=\"a.png\""));
        RestResponse[] response = new RestResponse[1];
        byte[][] result = new byte[1][];

        proxy.call((FullResponseCallback<byte[]>) (r, resp) -> {
            result[0] = r;
            response[0] = resp;
        }).bytes("a.png");

        assertArrayEquals(FILE, result[0]);
        assertEquals("attachment; filename=\"a.png\"",
                response[0].getHeader("Content-Disposition"));
    }

    @Test
    public void testPromise() {
        transport.setBinaryResponse(200, FILE, Collections.emptyMap());
        byte[][] result = new byte[1][];

        proxy.promiseBytes("a.png").then(r -> result[0] = r);

        assertArrayEquals(FILE, result[0]);
    }

    @Test
    public void testEmptyFile() {
        transport.setResponse(204, "");
        byte[][] result = new byte[1][];

        proxy.call(r -> result[0] = (byte[]) r).bytes("empty.bin");

        assertEquals(0, result[0].length);
    }

    @Test
    public void testErrorIsReadAsText() {
        transport.setResponse(404, "Not Found", "no such file");
        Throwable[] error = new Throwable[1];

        ((org.treblereel.gwt.rest.client.Caller<?>) proxy).onError((resp, e) -> error[0] = e);
        proxy.call(r -> { }).bytes("missing.bin");

        assertTrue(error[0] instanceof RestException);
        assertEquals("no such file",
                ((RestException) error[0]).getResponse().getBody());
    }

    @Test
    public void testResponseFilterKeepsTheBytes() {
        proxy = new DownloadService_RestCaller(config
                .responseFilter((req, resp) -> resp.getHeaders().put("X-Seen", "1"))
                .build());
        transport.setBinaryResponse(200, FILE, Collections.emptyMap());
        byte[][] result = new byte[1][];

        proxy.call(r -> result[0] = (byte[]) r).bytes("a.png");

        assertArrayEquals(FILE, result[0]);
    }

    @Test
    public void testBlobIsAskedOfTheTransport() {
        transport.setResponse(200, "");
        Object[] result = {"unset"};

        proxy.call(r -> result[0] = r).blob("a.png");

        assertEquals(ResponseType.BLOB, transport.getLastRequest().getResponseType());
        assertNull(result[0]);
    }

    @Test
    public void testMethodOfTheIssue() {
        transport.setBinaryResponse(200, FILE, Collections.emptyMap());
        byte[][] result = new byte[1][];

        proxy.call(r -> result[0] = (byte[]) r).raw("/tmp/a.png");

        assertTrue(transport.getLastRequest().getUrl().endsWith("/api/download/raw?path=/tmp/a.png"));
        assertEquals("*/*", transport.getLastRequest().getHeaders().get("Accept"));
        assertArrayEquals(FILE, result[0]);
    }

    @Test
    public void testDeclaredPromiseOfBytes() {
        transport.setBinaryResponse(200, FILE, Collections.emptyMap());
        byte[][] result = new byte[1][];

        proxy.later("a.png").then(r -> result[0] = r);

        assertEquals(ResponseType.BINARY, transport.getLastRequest().getResponseType());
        assertArrayEquals(FILE, result[0]);
    }

    @Test
    public void testAnyTypeIsAcceptedWithoutProduces() {
        transport.setBinaryResponse(200, FILE, Collections.emptyMap());
        new UndeclaredDownloadService_RestCaller(config.build()).call(r -> { }).bytes("a.png");

        assertEquals("*/*", transport.getLastRequest().getHeaders().get("Accept"));
    }

    @Test
    public void testJsonErrorReachesTheExceptionMapper() {
        String json = "{\"error\":\"forbidden\",\"path\":\"a.png\"}";
        transport.setResponse(403, "Forbidden", json);
        RestResponse[] mapped = new RestResponse[1];
        proxy = new DownloadService_RestCaller(config
                .exceptionMapper(response -> {
                    mapped[0] = response;
                    return null;
                })
                .build());
        Throwable[] error = new Throwable[1];

        proxy.onError((resp, e) -> error[0] = e);
        proxy.call(r -> { }).bytes("a.png");

        assertEquals(json, mapped[0].getBody());
        assertTrue(error[0] instanceof RestException);
        assertEquals(403, ((RestException) error[0]).getResponse().getStatusCode());
        assertEquals(json, ((RestException) error[0]).getResponse().getBody());
    }

    @Test
    public void testDeclaredPromiseOfBytesIsRejectedOnError() {
        transport.setResponse(404, "Not Found", "{\"error\":\"missing\"}");
        Throwable[] error = new Throwable[1];

        proxy.later("missing.bin").catchError(e -> error[0] = e);

        assertTrue(error[0] instanceof RestException);
        assertEquals("{\"error\":\"missing\"}",
                ((RestException) error[0]).getResponse().getBody());
    }

    @Test
    public void testTextMethodsStillAskForText() {
        transport.setResponse(200, "");
        new org.treblereel.gwt.rest.apt.service.SimpleService_RestCaller(config.build())
                .call(r -> { }).getCount();

        assertEquals(ResponseType.TEXT, transport.getLastRequest().getResponseType());
    }
}
