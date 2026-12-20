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

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.service.MultipartService;
import org.treblereel.gwt.rest.apt.service.MultipartService_RestCaller;
import org.treblereel.gwt.rest.client.Caller;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.proxy.MultipartBody;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;

public class MultipartTest {

    private MockTransport transport;
    private Caller<MultipartService> caller;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
        caller = new MultipartService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(transport)
                        .build());
    }

    @Test
    public void testMultipart_formFields() {
        transport.setResponse(200, "uploaded");
        String[] result = new String[1];

        caller.call(r -> result[0] = (String) r).upload("test.txt", "A test file");

        assertEquals("uploaded", result[0]);
        assertTrue(transport.getLastRequest().hasRawBody());
        MultipartBody body = (MultipartBody) transport.getLastRequest().getRawBody();
        assertEquals(2, body.getParts().size());
        assertEquals("name", body.getParts().get(0).getName());
        assertEquals("test.txt", body.getParts().get(0).getStringValue());
        assertEquals("description", body.getParts().get(1).getName());
        assertEquals("A test file", body.getParts().get(1).getStringValue());
    }

    @Test
    public void testMultipart_noContentTypeHeader() {
        transport.setResponse(200, "ok");
        caller.call(r -> {}).upload("n", "d");

        assertNull(transport.getLastRequest().getHeaders().get("Content-Type"));
    }

    @Test
    public void testMultipart_stringBodyIsNull() {
        transport.setResponse(200, "ok");
        caller.call(r -> {}).upload("n", "d");

        assertNull(transport.getLastRequest().getBody());
    }

    @Test
    public void testMultipart_withPathParam() {
        transport.setResponse(200, "");
        boolean[] called = {false};
        caller.call(r -> called[0] = true).uploadToFolder("docs", "readme.md");

        assertTrue(called[0]);
        assertTrue(transport.getLastRequest().getUrl().contains("/docs"));
        MultipartBody body = (MultipartBody) transport.getLastRequest().getRawBody();
        assertEquals(1, body.getParts().size());
        assertEquals("fileName", body.getParts().get(0).getName());
        assertEquals("readme.md", body.getParts().get(0).getStringValue());
    }

    @Test
    public void testMultipart_withQueryParam() {
        transport.setResponse(200, "result");
        String[] result = new String[1];

        caller.call(r -> result[0] = (String) r)
                .uploadWithQuery(true, "hello");

        assertEquals("result", result[0]);
        assertTrue(transport.getLastRequest().getUrl().contains("overwrite=true"));
        MultipartBody body = (MultipartBody) transport.getLastRequest().getRawBody();
        assertEquals(1, body.getParts().size());
        assertEquals("content", body.getParts().get(0).getName());
    }

    @Test
    public void testMultipart_postMethod() {
        transport.setResponse(200, "ok");
        caller.call(r -> {}).upload("n", "d");

        assertEquals("POST", transport.getLastRequest().getMethod());
    }

    @Test
    public void testMultipart_acceptHeader() {
        transport.setResponse(200, "ok");
        caller.call(r -> {}).upload("n", "d");

        assertEquals("application/json",
                transport.getLastRequest().getHeaders().get("Accept"));
    }

    @Test
    public void testFilesAreSentAsFiles() {
        transport.setResponse(200, "ok");
        byte[] raw = {1, 2, (byte) 0xFF};

        caller.call(r -> { }).uploadFiles("holiday", null, null, raw);

        org.treblereel.gwt.rest.client.proxy.MultipartBody body =
                (org.treblereel.gwt.rest.client.proxy.MultipartBody)
                        transport.getLastRequest().getRawBody();
        java.util.List<org.treblereel.gwt.rest.client.proxy.MultipartBody.Part> parts =
                body.getParts();
        assertEquals(4, parts.size());
        assertEquals("title", parts.get(0).getName());
        assertFalse(parts.get(0).isFile());
        for (int i = 1; i < 4; i++) {
            assertTrue(parts.get(i).getName(), parts.get(i).isFile());
        }
        assertSame(raw, parts.get(3).getValue());
    }
}
