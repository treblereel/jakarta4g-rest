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

import java.util.ArrayList;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.service.SimpleService;
import org.treblereel.gwt.rest.apt.service.SimpleService_RestCaller;
import org.treblereel.gwt.rest.client.Caller;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RestResponse;
import org.treblereel.gwt.rest.client.RetryPolicy;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;

public class TimeoutRetryTest {

    private MockTransport transport;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
    }

    @Test
    public void testRetry_networkErrorThenSuccess() {
        transport.addSequenceError(new RuntimeException("connection refused"));
        transport.addSequenceResponse(200, "success");

        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .retryPolicy(RetryPolicy.defaultPolicy())
                        .build());

        String[] result = new String[1];
        caller.call(r -> result[0] = (String) r).getById("1");

        assertEquals("success", result[0]);
        assertEquals(2, transport.getCallCount());
    }

    @Test
    public void testRetry_503ThenSuccess() {
        transport.addSequenceResponse(503, "Service Unavailable", "");
        transport.addSequenceResponse(200, "recovered");

        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .retryPolicy(RetryPolicy.defaultPolicy())
                        .build());

        String[] result = new String[1];
        caller.call(r -> result[0] = (String) r).getById("1");

        assertEquals("recovered", result[0]);
        assertEquals(2, transport.getCallCount());
    }

    @Test
    public void testRetry_429ThenSuccess() {
        transport.addSequenceResponse(429, "Too Many Requests", "");
        transport.addSequenceResponse(200, "ok");

        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .retryPolicy(RetryPolicy.defaultPolicy())
                        .build());

        String[] result = new String[1];
        caller.call(r -> result[0] = (String) r).getById("1");

        assertEquals("ok", result[0]);
    }

    @Test
    public void testRetry_exhausted_errorCallbackCalled() {
        transport.addSequenceError(new RuntimeException("fail1"));
        transport.addSequenceError(new RuntimeException("fail2"));
        transport.addSequenceError(new RuntimeException("fail3"));
        transport.addSequenceError(new RuntimeException("fail4"));

        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .retryPolicy(RetryPolicy.builder().maxRetries(3).build())
                        .build());

        Throwable[] caught = new Throwable[1];
        caller.onError((resp, err) -> caught[0] = err)
                .call(r -> {}).getById("1");

        assertNotNull(caught[0]);
        assertEquals("fail4", caught[0].getMessage());
        assertEquals(4, transport.getCallCount());
    }

    @Test
    public void testRetry_noRetryOn400() {
        transport.addSequenceResponse(400, "Bad Request", "invalid");

        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .retryPolicy(RetryPolicy.defaultPolicy())
                        .build());

        boolean[] errorCalled = {false};
        RestResponse[] errorResp = new RestResponse[1];
        caller.onError((resp, err) -> {
            errorCalled[0] = true;
            errorResp[0] = resp;
        }).call(r -> {}).getById("1");

        assertTrue(errorCalled[0]);
        assertEquals(400, errorResp[0].getStatusCode());
        assertEquals(1, transport.getCallCount());
    }

    @Test
    public void testRetry_noRetryOn404() {
        transport.addSequenceResponse(404, "Not Found", "");

        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .retryPolicy(RetryPolicy.defaultPolicy())
                        .build());

        boolean[] errorCalled = {false};
        caller.onError((resp, err) -> errorCalled[0] = true)
                .call(r -> {}).getById("1");

        assertTrue(errorCalled[0]);
        assertEquals(1, transport.getCallCount());
    }

    @Test
    public void testRetry_schedulerCalledWithDelay() {
        transport.addSequenceError(new RuntimeException("fail"));
        transport.addSequenceResponse(200, "ok");

        List<Integer> delays = new ArrayList<>();
        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .retryPolicy(RetryPolicy.builder()
                                .maxRetries(3)
                                .delayMs(500)
                                .build())
                        .scheduler((task, delayMs) -> {
                            delays.add(delayMs);
                            task.run();
                        })
                        .build());

        String[] result = new String[1];
        caller.call(r -> result[0] = (String) r).getById("1");

        assertEquals("ok", result[0]);
        assertEquals(1, delays.size());
        assertEquals(500, (int) delays.get(0));
    }

    @Test
    public void testRetry_exponentialBackoff() {
        transport.addSequenceError(new RuntimeException("f1"));
        transport.addSequenceError(new RuntimeException("f2"));
        transport.addSequenceError(new RuntimeException("f3"));
        transport.addSequenceResponse(200, "ok");

        List<Integer> delays = new ArrayList<>();
        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .retryPolicy(RetryPolicy.builder()
                                .maxRetries(5)
                                .delayMs(100)
                                .exponentialBackoff(true)
                                .build())
                        .scheduler((task, delayMs) -> {
                            delays.add(delayMs);
                            task.run();
                        })
                        .build());

        String[] result = new String[1];
        caller.call(r -> result[0] = (String) r).getById("1");

        assertEquals("ok", result[0]);
        assertEquals(3, delays.size());
        assertEquals(100, (int) delays.get(0));
        assertEquals(200, (int) delays.get(1));
        assertEquals(400, (int) delays.get(2));
    }

    @Test
    public void testRetry_customCondition() {
        transport.addSequenceResponse(409, "Conflict", "");
        transport.addSequenceResponse(200, "resolved");

        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .retryPolicy(RetryPolicy.builder()
                                .maxRetries(2)
                                .condition((resp, err, attempt) ->
                                        resp != null && resp.getStatusCode() == 409)
                                .build())
                        .build());

        String[] result = new String[1];
        caller.call(r -> result[0] = (String) r).getById("1");

        assertEquals("resolved", result[0]);
        assertEquals(2, transport.getCallCount());
    }

    @Test
    public void testRetry_noRetryPolicyMeansNoRetry() {
        transport.addSequenceError(new RuntimeException("fail"));

        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .build());

        Throwable[] caught = new Throwable[1];
        caller.onError((resp, err) -> caught[0] = err)
                .call(r -> {}).getById("1");

        assertNotNull(caught[0]);
        assertEquals(1, transport.getCallCount());
    }

    @Test
    public void testRetry_promiseApi() {
        transport.addSequenceError(new RuntimeException("fail"));
        transport.addSequenceResponse(200, "ok");

        SimpleService_RestCaller proxy = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .retryPolicy(RetryPolicy.defaultPolicy())
                        .build());

        String[] result = new String[1];
        proxy.promiseGetById("1").then(r -> result[0] = r);

        assertEquals("ok", result[0]);
        assertEquals(2, transport.getCallCount());
    }

    @Test
    public void testRetry_502ThenSuccess() {
        transport.addSequenceResponse(502, "Bad Gateway", "");
        transport.addSequenceResponse(200, "ok");

        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .retryPolicy(RetryPolicy.defaultPolicy())
                        .build());

        String[] result = new String[1];
        caller.call(r -> result[0] = (String) r).getById("1");

        assertEquals("ok", result[0]);
    }

    @Test
    public void testRetry_504ThenSuccess() {
        transport.addSequenceResponse(504, "Gateway Timeout", "");
        transport.addSequenceResponse(200, "ok");

        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .retryPolicy(RetryPolicy.defaultPolicy())
                        .build());

        String[] result = new String[1];
        caller.call(r -> result[0] = (String) r).getById("1");

        assertEquals("ok", result[0]);
    }

    @Test
    public void testRetry_401WithBearerTokenRefresh() {
        String[] currentToken = {"expired-token"};

        transport.addSequenceResponse(401, "Unauthorized", "");
        transport.addSequenceResponse(200, "protected-data");

        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .bearerToken(() -> currentToken[0])
                        .retryPolicy(RetryPolicy.builder()
                                .maxRetries(1)
                                .condition((resp, err, attempt) ->
                                        resp != null && resp.getStatusCode() == 401)
                                .build())
                        .responseFilter((reqCtx, respCtx) -> {
                            if (respCtx.getStatusCode() == 401) {
                                currentToken[0] = "refreshed-token";
                            }
                        })
                        .build());

        String[] result = new String[1];
        caller.call(r -> result[0] = (String) r).getById("1");

        assertEquals("protected-data", result[0]);
        assertEquals(2, transport.getCallCount());
        assertEquals("Bearer expired-token",
                transport.getCapturedHeaders().get(0).get("Authorization"));
        assertEquals("Bearer refreshed-token",
                transport.getCapturedHeaders().get(1).get("Authorization"));
    }

    @Test
    public void testRetry_bearerTokenRemovedWhenSupplierReturnsNull() {
        String[] currentToken = {"some-token"};

        transport.addSequenceResponse(401, "Unauthorized", "");
        transport.addSequenceResponse(200, "ok");

        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .bearerToken(() -> currentToken[0])
                        .retryPolicy(RetryPolicy.builder()
                                .maxRetries(1)
                                .condition((resp, err, attempt) ->
                                        resp != null && resp.getStatusCode() == 401)
                                .build())
                        .responseFilter((reqCtx, respCtx) -> {
                            if (respCtx.getStatusCode() == 401) {
                                currentToken[0] = null;
                            }
                        })
                        .build());

        String[] result = new String[1];
        caller.call(r -> result[0] = (String) r).getById("1");

        assertEquals("ok", result[0]);
        assertEquals("Bearer some-token",
                transport.getCapturedHeaders().get(0).get("Authorization"));
        assertNull(transport.getCapturedHeaders().get(1).get("Authorization"));
    }

    @Test
    public void testRetry_noBearerSupplierSkipsRefresh() {
        transport.addSequenceResponse(503, "Service Unavailable", "");
        transport.addSequenceResponse(200, "recovered");

        Caller<SimpleService> caller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(transport)
                        .retryPolicy(RetryPolicy.defaultPolicy())
                        .build());

        String[] result = new String[1];
        caller.call(r -> result[0] = (String) r).getById("1");

        assertEquals("recovered", result[0]);
        assertEquals(2, transport.getCallCount());
        assertNull(transport.getCapturedHeaders().get(0).get("Authorization"));
        assertNull(transport.getCapturedHeaders().get(1).get("Authorization"));
    }
}
