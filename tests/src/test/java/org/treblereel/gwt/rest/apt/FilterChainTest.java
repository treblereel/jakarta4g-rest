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
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;

public class FilterChainTest {

    private MockTransport transport;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
    }

    private Caller<SimpleService> caller(RestConfig config) {
        return new SimpleService_RestCaller(config);
    }

    @Test
    public void testRequestFilter_addsHeader() {
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .requestFilter(ctx -> ctx.getHeaders().put("X-Custom", "filter-value"))
                .build();

        transport.setResponse(200, "ok");
        String[] result = new String[1];
        caller(config).call(r -> result[0] = (String) r).getById("1");

        assertEquals("filter-value", transport.getLastRequest().getHeaders().get("X-Custom"));
        assertEquals("ok", result[0]);
    }

    @Test
    public void testRequestFilter_modifiesUrl() {
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .requestFilter(ctx -> ctx.setUrl(ctx.getUrl() + "?injected=true"))
                .build();

        transport.setResponse(200, "ok");
        caller(config).call(r -> {}).getById("1");

        assertTrue(transport.getLastRequest().getUrl().contains("?injected=true"));
    }

    @Test
    public void testRequestFilter_modifiesBody() {
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .requestFilter(ctx -> {
                    if (ctx.getBody() != null) {
                        ctx.setBody(ctx.getBody().replace("original", "modified"));
                    }
                })
                .build();

        transport.setResponse(200, "ok");
        SimpleService_RestCaller proxy = new SimpleService_RestCaller(config);
        proxy.call(r -> {}).create("original");

        assertTrue(transport.getLastRequest().getBody().contains("modified"));
    }

    @Test
    public void testRequestFilter_executionOrder() {
        List<String> order = new ArrayList<>();
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .requestFilter(ctx -> order.add("first"))
                .requestFilter(ctx -> order.add("second"))
                .requestFilter(ctx -> order.add("third"))
                .build();

        transport.setResponse(200, "ok");
        caller(config).call(r -> {}).getById("1");

        assertEquals(3, order.size());
        assertEquals("first", order.get(0));
        assertEquals("second", order.get(1));
        assertEquals("third", order.get(2));
    }

    @Test
    public void testRequestFilter_abort() {
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .requestFilter(ctx -> ctx.abortWith(
                        new RestResponse(403, "Forbidden", "access denied", null)))
                .build();

        transport.setResponse(200, "should not reach");
        boolean[] errorCalled = {false};
        String[] errorBody = new String[1];

        caller(config).onError((resp, err) -> {
            errorCalled[0] = true;
            errorBody[0] = resp.getBody();
        }).call(r -> {}).getById("1");

        assertTrue(errorCalled[0]);
        assertEquals("access denied", errorBody[0]);
        assertEquals(0, transport.getCallCount());
    }

    @Test
    public void testRequestFilter_abortStopsChain() {
        List<String> order = new ArrayList<>();
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .requestFilter(ctx -> {
                    order.add("first");
                    ctx.abortWith(new RestResponse(401, "Unauthorized", "", null));
                })
                .requestFilter(ctx -> order.add("second"))
                .build();

        transport.setResponse(200, "ok");
        caller(config).onError((r, e) -> {}).call(r -> {}).getById("1");

        assertEquals(1, order.size());
        assertEquals("first", order.get(0));
    }

    @Test
    public void testResponseFilter_modifiesBody() {
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .responseFilter((reqCtx, respCtx) ->
                        respCtx.setBody(respCtx.getBody().toUpperCase()))
                .build();

        transport.setResponse(200, "hello");
        String[] result = new String[1];
        caller(config).call(r -> result[0] = (String) r).getById("1");

        assertEquals("HELLO", result[0]);
    }

    @Test
    public void testResponseFilter_modifiesStatus() {
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .responseFilter((reqCtx, respCtx) -> {
                    if (respCtx.getStatusCode() == 404) {
                        respCtx.setStatusCode(200);
                        respCtx.setBody("default");
                    }
                })
                .build();

        transport.setResponse(404, "Not Found", "");
        String[] result = new String[1];
        caller(config).call(r -> result[0] = (String) r).getById("1");

        assertEquals("default", result[0]);
    }

    @Test
    public void testResponseFilter_addsHeader() {
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .responseFilter((reqCtx, respCtx) ->
                        respCtx.getHeaders().put("X-Filtered", "yes"))
                .build();

        transport.setResponse(200, "ok");
        RestResponse[] captured = new RestResponse[1];
        caller(config).call((b, resp) -> captured[0] = resp).getById("1");

        assertNotNull(captured[0]);
        assertEquals("yes", captured[0].getHeader("X-Filtered"));
    }

    @Test
    public void testResponseFilter_executionOrder() {
        List<String> order = new ArrayList<>();
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .responseFilter((reqCtx, respCtx) -> order.add("first"))
                .responseFilter((reqCtx, respCtx) -> order.add("second"))
                .build();

        transport.setResponse(200, "ok");
        caller(config).call(r -> {}).getById("1");

        assertEquals(2, order.size());
        assertEquals("first", order.get(0));
        assertEquals("second", order.get(1));
    }

    @Test
    public void testInterFilterProperties() {
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .requestFilter(ctx -> ctx.setProperty("startTime", 12345L))
                .responseFilter((reqCtx, respCtx) -> {
                    Long start = (Long) reqCtx.getProperty("startTime");
                    respCtx.getHeaders().put("X-Start", String.valueOf(start));
                })
                .build();

        transport.setResponse(200, "ok");
        RestResponse[] captured = new RestResponse[1];
        caller(config).call((b, resp) -> captured[0] = resp).getById("1");

        assertNotNull(captured[0]);
        assertEquals("12345", captured[0].getHeader("X-Start"));
    }

    @Test
    public void testNoFilters_existingBehaviorUnchanged() {
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .build();

        transport.setResponse(200, "hello");
        String[] result = new String[1];
        caller(config).call(r -> result[0] = (String) r).getById("1");

        assertEquals("hello", result[0]);
    }

    @Test
    public void testRequestFilter_methodOverride() {
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .requestFilter(ctx -> {
                    if ("DELETE".equals(ctx.getMethod())) {
                        ctx.setMethod("POST");
                        ctx.getHeaders().put("X-HTTP-Method-Override", "DELETE");
                    }
                })
                .build();

        transport.setResponse(204, "");
        caller(config).call(r -> {}).delete(1L);

        assertEquals("POST", transport.getLastRequest().getMethod());
        assertEquals("DELETE",
                transport.getLastRequest().getHeaders().get("X-HTTP-Method-Override"));
    }

    @Test
    public void testAbort_with2xxResponse() {
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .requestFilter(ctx -> ctx.abortWith(
                        new RestResponse(200, "OK", "cached-value", null)))
                .build();

        transport.setResponse(200, "from-server");
        String[] result = new String[1];
        caller(config).call(r -> result[0] = (String) r).getById("1");

        assertEquals("cached-value", result[0]);
        assertEquals(0, transport.getCallCount());
    }

    @Test
    public void testRequestAndResponseFilters_combined() {
        List<String> order = new ArrayList<>();
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .requestFilter(ctx -> {
                    order.add("req");
                    ctx.getHeaders().put("X-Req", "added");
                })
                .responseFilter((reqCtx, respCtx) -> {
                    order.add("resp");
                    respCtx.setBody(respCtx.getBody() + "-filtered");
                })
                .build();

        transport.setResponse(200, "data");
        String[] result = new String[1];
        caller(config).call(r -> result[0] = (String) r).getById("1");

        assertEquals(2, order.size());
        assertEquals("req", order.get(0));
        assertEquals("resp", order.get(1));
        assertEquals("data-filtered", result[0]);
        assertEquals("added", transport.getLastRequest().getHeaders().get("X-Req"));
    }

    @Test
    public void testResponseFilter_seesRequestContext() {
        RestConfig config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .responseFilter((reqCtx, respCtx) ->
                        respCtx.getHeaders().put("X-Original-Method", reqCtx.getMethod()))
                .build();

        transport.setResponse(200, "ok");
        RestResponse[] captured = new RestResponse[1];
        caller(config).call((b, resp) -> captured[0] = resp).getById("1");

        assertNotNull(captured[0]);
        assertEquals("GET", captured[0].getHeader("X-Original-Method"));
    }
}
