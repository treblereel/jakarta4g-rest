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
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.service.SimpleService_RestCaller;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RestException;
import org.treblereel.gwt.rest.client.RestPromise;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;

public class PromiseApiTest {

    private MockTransport transport;
    private SimpleService_RestCaller proxy;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
        proxy = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(transport)
                        .build());
    }

    @Test
    public void testPromise_resolveString() {
        transport.setResponse(200, "hello");
        String[] result = new String[1];

        proxy.promiseGetById("1").then(r -> result[0] = r);

        assertEquals("hello", result[0]);
    }

    @Test
    public void testPromise_resolveInt() {
        transport.setResponse(200, "42");
        int[] result = new int[1];

        proxy.promiseGetCount().then(r -> result[0] = r);

        assertEquals(42, result[0]);
    }

    @Test
    public void testPromise_resolveLong() {
        transport.setResponse(200, "9999999999");
        long[] result = new long[1];

        proxy.promiseGetTotal().then(r -> result[0] = r);

        assertEquals(9999999999L, result[0]);
    }

    @Test
    public void testPromise_resolveBoolean() {
        transport.setResponse(200, "true");
        boolean[] result = new boolean[1];

        proxy.promiseIsActive("1").then(r -> result[0] = r);

        assertTrue(result[0]);
    }

    @Test
    public void testPromise_resolveDouble() {
        transport.setResponse(200, "3.14");
        double[] result = new double[1];

        proxy.promiseScale(1.0).then(r -> result[0] = r);

        assertEquals(3.14, result[0], 0.001);
    }

    @Test
    public void testPromise_resolveVoid() {
        transport.setResponse(204, "");
        boolean[] called = {false};

        proxy.promiseCreate("data").then(r -> called[0] = true);

        assertTrue(called[0]);
    }

    @Test
    public void testPromise_httpErrorRejects() {
        transport.setResponse(404, "Not Found", "");
        Throwable[] caught = new Throwable[1];

        proxy.promiseGetById("1").catchError(e -> caught[0] = e);

        assertNotNull(caught[0]);
        assertTrue(caught[0] instanceof RestException);
        RestException rex = (RestException) caught[0];
        assertEquals(404, rex.getResponse().getStatusCode());
    }

    @Test
    public void testPromise_transportErrorRejects() {
        transport.setError(new RuntimeException("network down"));
        Throwable[] caught = new Throwable[1];

        proxy.promiseGetById("1").catchError(e -> caught[0] = e);

        assertNotNull(caught[0]);
        assertEquals("network down", caught[0].getMessage());
    }

    @Test
    public void testPromise_thenAndCatch_onlyThenCalled() {
        transport.setResponse(200, "ok");
        boolean[] thenCalled = {false};
        boolean[] catchCalled = {false};

        proxy.promiseGetById("1")
                .then(r -> thenCalled[0] = true)
                .catchError(e -> catchCalled[0] = true);

        assertTrue(thenCalled[0]);
        assertTrue(!catchCalled[0]);
    }

    @Test
    public void testPromise_thenAndCatch_onlyCatchCalled() {
        transport.setResponse(500, "Internal Server Error", "");
        boolean[] thenCalled = {false};
        boolean[] catchCalled = {false};

        proxy.promiseGetById("1")
                .then(r -> thenCalled[0] = true)
                .catchError(e -> catchCalled[0] = true);

        assertTrue(!thenCalled[0]);
        assertTrue(catchCalled[0]);
    }

    @Test
    public void testPromise_withQueryParams() {
        transport.setResponse(200, "results");
        String[] result = new String[1];

        proxy.promiseSearch("test", 2).then(r -> result[0] = r);

        assertEquals("results", result[0]);
        assertTrue(transport.getLastRequest().getUrl().contains("q=test"));
        assertTrue(transport.getLastRequest().getUrl().contains("page=2"));
    }

    @Test
    public void testPromise_withPathParams() {
        transport.setResponse(200, "found");

        proxy.promiseGetById("abc").then(r -> {});

        assertTrue(transport.getLastRequest().getUrl().contains("/abc"));
    }

    @Test
    public void testPromise_deleteVoid() {
        transport.setResponse(204, "");
        boolean[] called = {false};

        proxy.promiseDelete(42L).then(r -> called[0] = true);

        assertTrue(called[0]);
    }

    @Test
    public void testPromise_multipleSequentialCalls() {
        transport.setResponse(200, "first");
        String[] r1 = new String[1];
        proxy.promiseGetById("1").then(r -> r1[0] = r);

        transport.setResponse(200, "second");
        String[] r2 = new String[1];
        proxy.promiseGetById("2").then(r -> r2[0] = r);

        assertEquals("first", r1[0]);
        assertEquals("second", r2[0]);
    }

    @Test
    public void testPromise_filtersApply() {
        SimpleService_RestCaller filtered = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(transport)
                        .requestFilter(ctx ->
                                ctx.getHeaders().put("X-Promise", "yes"))
                        .build());

        transport.setResponse(200, "ok");
        filtered.promiseGetById("1").then(r -> {});

        assertEquals("yes",
                transport.getLastRequest().getHeaders().get("X-Promise"));
    }
}
