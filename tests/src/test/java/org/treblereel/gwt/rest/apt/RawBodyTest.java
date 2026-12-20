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
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.model.User;
import org.treblereel.gwt.rest.apt.service.RawBodyService_RestCaller;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;
import org.treblereel.gwt.rest.client.transport.RestRequest;

public class RawBodyTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G'};

    private MockTransport transport;
    private RawBodyService_RestCaller proxy;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
        proxy = new RawBodyService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(transport)
                        .build());
    }

    @Test
    public void testBytesAreSentAsTheyAre() {
        transport.setResponse(200, "{\"id\":1,\"name\":\"a.png\",\"email\":null}");
        User[] result = new User[1];

        proxy.call(r -> result[0] = (User) r).put("a.png", true, PNG);

        RestRequest request = transport.getLastRequest();
        assertEquals("PUT", request.getMethod());
        assertTrue(request.getUrl().endsWith("/api/files/a.png?replace=true"));
        assertSame(PNG, request.getRawBody());
        assertNull(request.getBody());
        assertEquals("a.png", result[0].getName());
    }

    @Test
    public void testDeclaredContentTypeIsSent() {
        transport.setResponse(200, "{}");
        proxy.call(r -> {}).put("a.png", false, PNG);

        assertEquals("image/png", transport.getLastRequest().getHeaders().get("Content-Type"));
    }

    @Test
    public void testOctetStreamByDefault() {
        transport.setResponse(200, "ok");
        proxy.call(r -> {}).upload(PNG);

        assertEquals("application/octet-stream",
                transport.getLastRequest().getHeaders().get("Content-Type"));
    }

    @Test
    public void testPromise() {
        transport.setResponse(200, "stored");
        String[] result = new String[1];

        proxy.promiseUpload(PNG).then(r -> result[0] = r);

        assertSame(PNG, transport.getLastRequest().getRawBody());
        assertEquals("stored", result[0]);
    }
}
