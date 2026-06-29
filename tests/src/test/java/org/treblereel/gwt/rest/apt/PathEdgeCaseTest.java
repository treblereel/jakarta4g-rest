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
import org.treblereel.gwt.rest.apt.service.PathEdgeCaseService;
import org.treblereel.gwt.rest.apt.service.PathEdgeCaseService_RestCaller;
import org.treblereel.gwt.rest.client.Caller;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;
import org.treblereel.gwt.rest.client.transport.RestRequest;

public class PathEdgeCaseTest {

    private MockTransport transport;
    private Caller<PathEdgeCaseService> caller;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
        caller = new PathEdgeCaseService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(transport)
                        .build());
    }

    @Test
    public void testPathWithoutLeadingSlash() {
        transport.setResponse(200, "\"ok\"");

        caller.call(r -> {}).getRoot();

        RestRequest req = transport.getLastRequest();
        assertEquals("GET", req.getMethod());
        // base path "api/noLeadingSlash", no method path
        assertEquals("http://localhost:8080/api/noLeadingSlash", req.getUrl());
    }

    @Test
    public void testMethodPathWithoutLeadingSlash() {
        transport.setResponse(200, "\"ok\"");

        caller.call(r -> {}).getWithoutSlash("42");

        RestRequest req = transport.getLastRequest();
        assertEquals("http://localhost:8080/api/noLeadingSlash/42", req.getUrl());
    }

    @Test
    public void testMultiplePathParams() {
        transport.setResponse(200, "\"ok\"");

        caller.call(r -> {}).multiplePathParams("acme", "myrepo");

        RestRequest req = transport.getLastRequest();
        assertEquals("http://localhost:8080/api/noLeadingSlash/acme/repos/myrepo",
                req.getUrl());
    }

    @Test
    public void testLongPathParam() {
        transport.setResponse(200, "\"ok\"");

        caller.call(r -> {}).postWithLongPathParam(999L);

        RestRequest req = transport.getLastRequest();
        assertEquals("POST", req.getMethod());
        assertEquals("http://localhost:8080/api/noLeadingSlash/999", req.getUrl());
    }

    @Test
    public void testTriplePathParams() {
        transport.setResponse(200, "");
        boolean[] called = {false};

        caller.call(r -> called[0] = true).triplePathParams("x", "y", "z");

        RestRequest req = transport.getLastRequest();
        assertEquals("PUT", req.getMethod());
        assertEquals("http://localhost:8080/api/noLeadingSlash/x/y/z", req.getUrl());
        assertNull(req.getBody());
    }

    @Test
    public void testEmptyBaseUrl() {
        MockTransport t = new MockTransport();
        t.setResponse(200, "\"ok\"");
        Caller<PathEdgeCaseService> c = new PathEdgeCaseService_RestCaller(
                RestConfig.builder()
                        .baseUrl("")
                        .transport(t)
                        .build());

        c.call(r -> {}).getRoot();

        assertEquals("/api/noLeadingSlash", t.getLastRequest().getUrl());
    }

    @Test
    public void testBaseUrlWithTrailingSlash() {
        MockTransport t = new MockTransport();
        t.setResponse(200, "\"ok\"");
        Caller<PathEdgeCaseService> c = new PathEdgeCaseService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080/")
                        .transport(t)
                        .build());

        c.call(r -> {}).getRoot();

        String url = t.getLastRequest().getUrl();
        assertEquals("http://localhost:8080/api/noLeadingSlash", url);
    }
}
