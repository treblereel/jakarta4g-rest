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
import static org.junit.Assert.assertFalse;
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

public class ErrorHandlingTest {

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
    public void testHttp400BadRequest() {
        transport.setResponse(400, "Bad Request", "{\"error\":\"invalid\"}");
        boolean[] errorCalled = {false};
        RestResponse[] resp = new RestResponse[1];

        caller.onError((r, err) -> {
            errorCalled[0] = true;
            resp[0] = r;
        }).call(r -> {}).getById("x");

        assertTrue(errorCalled[0]);
        assertEquals(400, resp[0].getStatusCode());
    }

    @Test
    public void testHttp401Unauthorized() {
        transport.setResponse(401, "Unauthorized", "");
        boolean[] errorCalled = {false};

        caller.onError((r, err) -> errorCalled[0] = true)
                .call(r -> {}).getById("x");

        assertTrue(errorCalled[0]);
    }

    @Test
    public void testHttp403Forbidden() {
        transport.setResponse(403, "Forbidden", "");
        boolean[] errorCalled = {false};

        caller.onError((r, err) -> errorCalled[0] = true)
                .call(r -> {}).getById("x");

        assertTrue(errorCalled[0]);
    }

    @Test
    public void testHttp404NotFound() {
        transport.setResponse(404, "Not Found", "");
        boolean[] errorCalled = {false};
        RestResponse[] resp = new RestResponse[1];

        caller.onError((r, err) -> {
            errorCalled[0] = true;
            resp[0] = r;
        }).call(r -> {}).getById("x");

        assertTrue(errorCalled[0]);
        assertEquals(404, resp[0].getStatusCode());
        assertEquals("Not Found", resp[0].getStatusText());
    }

    @Test
    public void testHttp500InternalServerError() {
        transport.setResponse(500, "Internal Server Error", "stacktrace");
        boolean[] errorCalled = {false};
        RestResponse[] resp = new RestResponse[1];

        caller.onError((r, err) -> {
            errorCalled[0] = true;
            resp[0] = r;
        }).call(r -> {}).getById("x");

        assertTrue(errorCalled[0]);
        assertEquals(500, resp[0].getStatusCode());
        assertEquals("stacktrace", resp[0].getBody());
    }

    @Test
    public void testNetworkError() {
        transport.setError(new RuntimeException("Connection refused"));
        boolean[] errorCalled = {false};
        Throwable[] err = new Throwable[1];
        RestResponse[] resp = new RestResponse[1];

        caller.onError((r, e) -> {
            errorCalled[0] = true;
            err[0] = e;
            resp[0] = r;
        }).call(r -> {}).getById("x");

        assertTrue(errorCalled[0]);
        assertEquals("Connection refused", err[0].getMessage());
        assertNull(resp[0]);
    }

    @Test
    public void testSuccessNotCalledOnError() {
        transport.setResponse(500, "Error", "");
        boolean[] successCalled = {false};

        caller.onError((r, e) -> {})
                .call(r -> successCalled[0] = true)
                .getById("x");

        assertFalse(successCalled[0]);
    }

    @Test
    public void testErrorNotCalledOnSuccess() {
        transport.setResponse(200, "\"ok\"");
        boolean[] errorCalled = {false};

        caller.onError((r, e) -> errorCalled[0] = true)
                .call(r -> {})
                .getById("x");

        assertFalse(errorCalled[0]);
    }

    @Test
    public void testNoErrorCallbackOnError() {
        transport.setResponse(500, "Error", "");
        // no error callback set — should not throw
        caller.call(r -> {}).getById("x");
    }

    @Test
    public void testNoCallbacksAtAll() {
        transport.setResponse(200, "\"ok\"");
        // no callbacks — should not throw
        SimpleService_RestCaller proxy = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(transport)
                        .build());
        proxy.getById("x");
    }

    @Test
    public void testHttp204NoContent() {
        transport.setResponse(204, "No Content", "");
        boolean[] called = {false};

        caller.call(r -> called[0] = true).delete(1L);

        assertTrue(called[0]);
    }

    @Test
    public void testHttp201Created() {
        transport.setResponse(201, "Created", "new-id");
        String[] result = new String[1];

        caller.call(r -> result[0] = (String) r).getById("x");

        assertEquals("new-id", result[0]);
    }

    @Test
    public void testCallbacksResetBetweenCalls() {
        transport.setResponse(200, "first");
        String[] result1 = new String[1];
        caller.call(r -> result1[0] = (String) r).getById("1");
        assertEquals("first", result1[0]);

        transport.setResponse(200, "second");
        String[] result2 = new String[1];
        caller.call(r -> result2[0] = (String) r).getById("2");
        assertEquals("second", result2[0]);
    }
}
