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
import static org.junit.Assert.assertTrue;

import java.nio.ByteBuffer;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.server.EmbeddedTestServer;
import org.treblereel.gwt.rest.apt.service.DownloadService_RestCaller;
import org.treblereel.gwt.rest.apt.transport.JdkTransport;
import org.treblereel.gwt.rest.client.FullResponseCallback;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RestException;
import org.treblereel.gwt.rest.client.RestResponse;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;

/** Downloads over real HTTP, with the JVM transport. */
public class DownloadIntegrationTest {

    private static EmbeddedTestServer server;
    private static RestConfig config;

    @BeforeClass
    public static void startServer() throws Exception {
        UrlBuilder.setEncoder(value -> value);
        server = new EmbeddedTestServer();
        server.start();
        config = RestConfig.builder()
                .baseUrl(server.getBaseUrl())
                .transport(new JdkTransport())
                .build();
    }

    @AfterClass
    public static void stopServer() {
        server.stop();
    }

    @Test
    public void testBytesWithFileName() {
        byte[][] result = new byte[1][];
        RestResponse[] response = new RestResponse[1];

        new DownloadService_RestCaller(config).call((FullResponseCallback<byte[]>) (r, resp) -> {
            result[0] = r;
            response[0] = resp;
        }).bytes("report.bin");

        assertArrayEquals(EmbeddedTestServer.downloadContent(), result[0]);
        assertEquals("attachment; filename=\"report.bin\"",
                response[0].getHeader("Content-disposition"));
    }

    @Test
    public void testByteBuffer() {
        ByteBuffer[] result = new ByteBuffer[1];

        new DownloadService_RestCaller(config).call(r -> result[0] = (ByteBuffer) r)
                .buffer("report.bin");

        byte[] bytes = new byte[result[0].remaining()];
        result[0].get(bytes);
        assertArrayEquals(EmbeddedTestServer.downloadContent(), bytes);
    }

    @Test
    public void testPromise() {
        byte[][] result = new byte[1][];

        new DownloadService_RestCaller(config).promiseBytes("report.bin")
                .then(r -> result[0] = r);

        assertArrayEquals(EmbeddedTestServer.downloadContent(), result[0]);
    }

    @Test
    public void testEmptyFile() {
        byte[][] result = new byte[1][];

        new DownloadService_RestCaller(config).call(r -> result[0] = (byte[]) r)
                .bytes("empty.bin");

        assertEquals(0, result[0].length);
    }

    @Test
    public void testMissingFileGivesTheServerMessage() {
        Throwable[] error = new Throwable[1];
        DownloadService_RestCaller caller = new DownloadService_RestCaller(config);

        caller.onError((resp, e) -> error[0] = e);
        caller.call(r -> { }).bytes("missing.bin");

        assertTrue(error[0] instanceof RestException);
        assertEquals("no such file: missing.bin",
                ((RestException) error[0]).getResponse().getBody());
    }
}
