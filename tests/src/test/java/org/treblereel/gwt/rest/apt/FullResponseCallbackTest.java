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

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.service.SimpleService;
import org.treblereel.gwt.rest.apt.service.SimpleService_RestCaller;
import org.treblereel.gwt.rest.client.Caller;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RestResponse;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;

public class FullResponseCallbackTest {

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
    public void testFullResponse_bodyAndStatus() {
        transport.setResponse(200, "OK", "hello");
        String[] body = new String[1];
        int[] status = new int[1];

        caller.call((b, resp) -> {
            body[0] = (String) b;
            status[0] = resp.getStatusCode();
        }).getById("1");

        assertEquals("hello", body[0]);
        assertEquals(200, status[0]);
    }

    @Test
    public void testFullResponse_201Created() {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Location", "/api/simple/42");
        transport.setResponse(201, "Created", "new-resource", headers);
        String[] location = new String[1];

        caller.call((b, resp) -> {
            location[0] = resp.getHeader("Location");
        }).getById("x");

        assertEquals("/api/simple/42", location[0]);
    }

    @Test
    public void testFullResponse_responseHeaders() {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("X-Total-Count", "100");
        headers.put("X-Page", "2");
        transport.setResponse(200, "OK", "data", headers);
        RestResponse[] captured = new RestResponse[1];

        caller.call((b, resp) -> captured[0] = resp).getById("1");

        assertNotNull(captured[0]);
        assertEquals("100", captured[0].getHeader("X-Total-Count"));
        assertEquals("2", captured[0].getHeader("X-Page"));
    }

    @Test
    public void testFullResponse_voidMethod() {
        transport.setResponse(204, "No Content", "");
        boolean[] called = {false};
        RestResponse[] captured = new RestResponse[1];

        caller.call((b, resp) -> {
            called[0] = true;
            captured[0] = resp;
            assertNull(b);
        }).delete(1L);

        assertTrue(called[0]);
        assertEquals(204, captured[0].getStatusCode());
    }

    @Test
    public void testFullResponse_withErrorCallback() {
        transport.setResponse(500, "Internal Server Error", "");
        boolean[] errorCalled = {false};

        caller.onError((resp, err) -> errorCalled[0] = true)
                .call((Object b, RestResponse resp) -> {})
                .getById("x");

        assertTrue(errorCalled[0]);
    }

    @Test
    public void testFullResponse_primitiveReturn() {
        transport.setResponse(200, "OK", "42");
        int[] result = new int[1];
        int[] status = new int[1];

        caller.call((b, resp) -> {
            result[0] = (Integer) b;
            status[0] = resp.getStatusCode();
        }).getCount();

        assertEquals(42, result[0]);
        assertEquals(200, status[0]);
    }

    @Test
    public void testBackwardCompatibility_simpleCallback() {
        transport.setResponse(200, "hello");
        String[] result = new String[1];

        caller.call(r -> result[0] = (String) r).getById("1");

        assertEquals("hello", result[0]);
    }

    @Test
    public void testCallbacksResetBetweenFullAndSimple() {
        transport.setResponse(200, "OK", "first");
        RestResponse[] captured = new RestResponse[1];
        caller.call((b, resp) -> captured[0] = resp).getById("1");
        assertNotNull(captured[0]);

        transport.setResponse(200, "second");
        String[] result = new String[1];
        caller.call(r -> result[0] = (String) r).getById("2");
        assertEquals("second", result[0]);
    }
}
