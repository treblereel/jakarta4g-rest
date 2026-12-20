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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.server.EmbeddedTestServer;
import org.treblereel.gwt.rest.apt.service.EchoBytesService_RestCaller;
import org.treblereel.gwt.rest.apt.service.RawBodyService_RestCaller;
import org.treblereel.gwt.rest.apt.transport.JdkTransport;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;

/** Bytes as the body: over HTTP, and request filters that see or replace them. */
public class BinaryUploadTest {

    private static EmbeddedTestServer server;

    @BeforeClass
    public static void startServer() throws Exception {
        UrlBuilder.setEncoder(value -> value);
        server = new EmbeddedTestServer();
        server.start();
    }

    @AfterClass
    public static void stopServer() {
        server.stop();
    }

    private static RawBodyService_RestCaller mocked(MockTransport transport,
            RestConfig.Builder builder) {
        return new RawBodyService_RestCaller(builder
                .baseUrl("http://localhost").transport(transport).build());
    }

    @Test
    public void testFilterSeesAndReplacesTheBinaryBody() {
        MockTransport transport = new MockTransport();
        transport.setResponse(200, "ok");
        byte[] original = {1, 2, 3};
        byte[] signed = {1, 2, 3, 9};
        Object[] seen = new Object[1];

        mocked(transport, RestConfig.builder().requestFilter(ctx -> {
            seen[0] = ctx.getRawBody();
            ctx.setRawBody(signed);
        })).call(r -> { }).upload(original);

        assertSame(original, seen[0]);
        assertSame(signed, transport.getLastRequest().getRawBody());
        assertNull(transport.getLastRequest().getBody());
    }

    @Test
    public void testBytesOverHttp() {
        String[] echo = new String[1];

        new EchoBytesService_RestCaller(RestConfig.builder()
                .baseUrl(server.getBaseUrl()).transport(new JdkTransport()).build())
                .call(r -> echo[0] = (String) r).bytes(new byte[] {0, (byte) 0x89, 0x7F});

        assertEquals("application/octet-stream 00897f", echo[0]);
    }
}
