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

import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.service.ContentNegotiationService;
import org.treblereel.gwt.rest.apt.service.ContentNegotiationService_RestCaller;
import org.treblereel.gwt.rest.client.Caller;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;
import org.treblereel.gwt.rest.client.transport.RestRequest;

public class ContentNegotiationTest {

    private MockTransport transport;
    private Caller<ContentNegotiationService> caller;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
        caller = new ContentNegotiationService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(transport)
                        .build());
    }

    @Test
    public void testGetText_acceptHeader() {
        transport.setResponse(200, "hello");

        caller.call(r -> {}).getText();

        RestRequest req = transport.getLastRequest();
        assertEquals("text/plain", req.getHeaders().get("Accept"));
    }

    @Test
    public void testGetJson_acceptHeader() {
        transport.setResponse(200, "{}");

        caller.call(r -> {}).getJson();

        RestRequest req = transport.getLastRequest();
        assertEquals("application/json", req.getHeaders().get("Accept"));
    }

    @Test
    public void testPostText_contentTypeAndAccept() {
        transport.setResponse(200, "echo");

        caller.call(r -> {}).postText("hello");

        RestRequest req = transport.getLastRequest();
        assertEquals("text/plain", req.getHeaders().get("Content-Type"));
        assertEquals("text/plain", req.getHeaders().get("Accept"));
        assertEquals("hello", req.getBody());
    }

    @Test
    public void testPostJson_contentTypeAndAccept() {
        transport.setResponse(200, "{}");

        caller.call(r -> {}).postJson("{\"key\":\"value\"}");

        RestRequest req = transport.getLastRequest();
        assertEquals("application/json", req.getHeaders().get("Content-Type"));
        assertEquals("application/json", req.getHeaders().get("Accept"));
        assertEquals("{\"key\":\"value\"}", req.getBody());
    }

    @Test
    public void testPostForm_contentType() {
        transport.setResponse(200, "");
        boolean[] called = {false};

        caller.call(r -> called[0] = true).postForm("key=value");

        RestRequest req = transport.getLastRequest();
        assertEquals("application/x-www-form-urlencoded",
                req.getHeaders().get("Content-Type"));
    }

    @Test
    public void testGetText_noContentTypeOnGet() {
        transport.setResponse(200, "hi");

        caller.call(r -> {}).getText();

        RestRequest req = transport.getLastRequest();
        assertNull(req.getHeaders().get("Content-Type"));
    }
}
