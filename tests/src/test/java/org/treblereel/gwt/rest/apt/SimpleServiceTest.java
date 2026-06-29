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
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.service.SimpleService;
import org.treblereel.gwt.rest.apt.service.SimpleService_RestCaller;
import org.treblereel.gwt.rest.client.Caller;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RestResponse;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;
import org.treblereel.gwt.rest.client.transport.RestRequest;

public class SimpleServiceTest {

    private MockTransport transport;
    private Caller<SimpleService> caller;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
        caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(transport)
                        .build());
    }

    @Test
    public void testGetById_urlAndMethod() {
        transport.setResponse(200, "\"hello\"");
        String[] result = new String[1];

        caller.call(r -> result[0] = (String) r)
                .getById("42");

        RestRequest req = transport.getLastRequest();
        assertNotNull(req);
        assertEquals("GET", req.getMethod());
        assertEquals("http://localhost:8080/api/simple/42", req.getUrl());
    }

    @Test
    public void testGetById_responseCallback() {
        transport.setResponse(200, "hello world");
        String[] result = new String[1];

        caller.call(r -> result[0] = (String) r)
                .getById("abc");

        assertEquals("hello world", result[0]);
    }

    @Test
    public void testCreate_postWithBody() {
        transport.setResponse(201, "");
        boolean[] called = {false};

        caller.call(r -> called[0] = true)
                .create("test body");

        RestRequest req = transport.getLastRequest();
        assertEquals("POST", req.getMethod());
        assertEquals("http://localhost:8080/api/simple", req.getUrl());
        assertEquals("test body", req.getBody());
        assertTrue(called[0]);
    }

    @Test
    public void testDelete_pathParam() {
        transport.setResponse(204, "");
        boolean[] called = {false};

        caller.call(r -> called[0] = true)
                .delete(99L);

        RestRequest req = transport.getLastRequest();
        assertEquals("DELETE", req.getMethod());
        assertEquals("http://localhost:8080/api/simple/99", req.getUrl());
        assertNull(req.getBody());
    }

    @Test
    public void testSearch_queryParams() {
        transport.setResponse(200, "results");
        String[] result = new String[1];

        caller.call(r -> result[0] = (String) r)
                .search("hello world", 2);

        RestRequest req = transport.getLastRequest();
        assertEquals("GET", req.getMethod());
        assertTrue(req.getUrl().contains("q=hello world"));
        assertTrue(req.getUrl().contains("page=2"));
        assertEquals("results", result[0]);
    }

    @Test
    public void testSearch_acceptHeader() {
        transport.setResponse(200, "ok");

        caller.call(r -> {}).search("test", 1);

        RestRequest req = transport.getLastRequest();
        assertEquals("application/json", req.getHeaders().get("Accept"));
    }

    @Test
    public void testErrorCallback() {
        transport.setResponse(404, "Not Found", "");
        boolean[] errorCalled = {false};
        RestResponse[] errorResponse = new RestResponse[1];

        caller.onError((resp, err) -> {
                    errorCalled[0] = true;
                    errorResponse[0] = resp;
                })
                .call(r -> {})
                .getById("missing");

        assertTrue(errorCalled[0]);
        assertNotNull(errorResponse[0]);
        assertEquals(404, errorResponse[0].getStatusCode());
    }

    @Test
    public void testTransportError() {
        transport.setError(new RuntimeException("network failure"));
        boolean[] errorCalled = {false};
        Throwable[] caughtError = new Throwable[1];

        caller.onError((resp, err) -> {
                    errorCalled[0] = true;
                    caughtError[0] = err;
                })
                .call(r -> {})
                .getById("any");

        assertTrue(errorCalled[0]);
        assertNotNull(caughtError[0]);
        assertEquals("network failure", caughtError[0].getMessage());
    }

    @Test
    public void testGetCount_intReturn() {
        transport.setResponse(200, "42");
        int[] result = new int[1];

        caller.call(r -> result[0] = (Integer) r)
                .getCount();

        assertEquals(42, result[0]);
    }

    @Test
    public void testGetTotal_longReturn() {
        transport.setResponse(200, "1000000");
        long[] result = new long[1];

        caller.call(r -> result[0] = (Long) r)
                .getTotal();

        assertEquals(1000000L, result[0]);
    }

    @Test
    public void testIsActive_booleanReturn() {
        transport.setResponse(200, "true");
        boolean[] result = new boolean[1];

        caller.call(r -> result[0] = (Boolean) r)
                .isActive("abc");

        assertTrue(result[0]);
    }

    @Test
    public void testIncrement_intBodyAndReturn() {
        transport.setResponse(200, "43");
        int[] result = new int[1];

        caller.call(r -> result[0] = (Integer) r)
                .increment(42);

        RestRequest req = transport.getLastRequest();
        assertEquals("POST", req.getMethod());
        assertEquals("42", req.getBody());
        assertEquals(43, result[0]);
    }

    @Test
    public void testToggle_booleanBodyAndReturn() {
        transport.setResponse(200, "false");
        boolean[] result = {true};

        caller.call(r -> result[0] = (Boolean) r)
                .toggle(true);

        RestRequest req = transport.getLastRequest();
        assertEquals("true", req.getBody());
        assertEquals(false, result[0]);
    }

    @Test
    public void testScale_doubleBodyAndReturn() {
        transport.setResponse(200, "6.28");
        double[] result = new double[1];

        caller.call(r -> result[0] = (Double) r)
                .scale(3.14);

        RestRequest req = transport.getLastRequest();
        assertEquals("3.14", req.getBody());
        assertEquals(6.28, result[0], 0.001);
    }

    @Test
    public void testBearerToken_static() {
        MockTransport t = new MockTransport();
        t.setResponse(200, "\"ok\"");
        Caller<SimpleService> tokenCaller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(t)
                        .bearerToken("my-secret-token")
                        .build());

        tokenCaller.call(r -> {}).getById("1");

        assertEquals("Bearer my-secret-token",
                t.getLastRequest().getHeaders().get("Authorization"));
    }

    @Test
    public void testBearerToken_dynamic() {
        String[] currentToken = {"token-v1"};
        MockTransport t = new MockTransport();
        t.setResponse(200, "\"ok\"");
        Caller<SimpleService> tokenCaller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(t)
                        .bearerToken(() -> currentToken[0])
                        .build());

        tokenCaller.call(r -> {}).getById("1");
        assertEquals("Bearer token-v1",
                t.getLastRequest().getHeaders().get("Authorization"));

        currentToken[0] = "token-v2";
        tokenCaller.call(r -> {}).getById("2");
        assertEquals("Bearer token-v2",
                t.getLastRequest().getHeaders().get("Authorization"));
    }

    @Test
    public void testBearerToken_nullSkipsHeader() {
        MockTransport t = new MockTransport();
        t.setResponse(200, "\"ok\"");
        Caller<SimpleService> tokenCaller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(t)
                        .bearerToken(() -> null)
                        .build());

        tokenCaller.call(r -> {}).getById("1");

        assertNull(t.getLastRequest().getHeaders().get("Authorization"));
    }
}
