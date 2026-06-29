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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.service.HeaderParamService;
import org.treblereel.gwt.rest.apt.service.HeaderParamService_RestCaller;
import org.treblereel.gwt.rest.client.Caller;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;
import org.treblereel.gwt.rest.client.transport.RestRequest;

public class HeaderParamTest {

    private MockTransport transport;
    private Caller<HeaderParamService> caller;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
        caller = new HeaderParamService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(transport)
                        .build());
    }

    @Test
    public void testSingleHeader() {
        transport.setResponse(200, "\"ok\"");

        caller.call(r -> {}).withSingleHeader("myValue");

        RestRequest req = transport.getLastRequest();
        assertEquals("myValue", req.getHeaders().get("X-Custom"));
    }

    @Test
    public void testMultipleHeaders() {
        transport.setResponse(200, "\"ok\"");

        caller.call(r -> {}).withMultipleHeaders("first", 42);

        RestRequest req = transport.getLastRequest();
        assertEquals("first", req.getHeaders().get("X-First"));
        assertEquals("42", req.getHeaders().get("X-Second"));
    }

    @Test
    public void testNullHeaderOmitted() {
        transport.setResponse(200, "\"ok\"");

        caller.call(r -> {}).withSingleHeader(null);

        RestRequest req = transport.getLastRequest();
        assertNull(req.getHeaders().get("X-Custom"));
    }

    @Test
    public void testAuthHeader() {
        transport.setResponse(200, "\"ok\"");

        caller.call(r -> {}).withAuth("Bearer xyz");

        RestRequest req = transport.getLastRequest();
        assertEquals("Bearer xyz", req.getHeaders().get("Authorization"));
    }

    @Test
    public void testHeaderParamWithDefaultHeaders() {
        MockTransport t = new MockTransport();
        t.setResponse(200, "\"ok\"");
        Caller<HeaderParamService> c = new HeaderParamService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(t)
                        .header("X-Default", "defaultVal")
                        .build());

        c.call(r -> {}).withSingleHeader("custom");

        RestRequest req = t.getLastRequest();
        assertEquals("defaultVal", req.getHeaders().get("X-Default"));
        assertEquals("custom", req.getHeaders().get("X-Custom"));
    }
}
