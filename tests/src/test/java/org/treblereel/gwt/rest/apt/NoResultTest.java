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
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.model.User;
import org.treblereel.gwt.rest.apt.service.NoResultService_RestCaller;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;

/** Void as no result, and a List of models as the body. */
public class NoResultTest {

    private MockTransport transport;
    private NoResultService_RestCaller proxy;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
        proxy = new NoResultService_RestCaller(RestConfig.builder()
                .baseUrl("http://localhost").transport(transport).build());
    }

    @Test
    public void testPromiseOfVoidResolvesWithNull() {
        transport.setResponse(204, "");
        Object[] result = {"unset"};

        proxy.remove(3).then(r -> result[0] = r);

        assertNull(result[0]);
        assertEquals("DELETE", transport.getLastRequest().getMethod());
        assertEquals("http://localhost/api/users/3", transport.getLastRequest().getUrl());
    }

    @Test
    public void testVoidIsNoResult() {
        transport.setResponse(200, "not JSON");
        boolean[] called = {false};
        Object[] result = {"unset"};

        proxy.call(r -> {
            called[0] = true;
            result[0] = r;
        }).ping();

        assertTrue(called[0]);
        assertNull(result[0]);
    }

    @Test
    public void testListOfModelsIsTheBody() {
        transport.setResponse(200, "ok");

        proxy.call(r -> { }).saveAll(Arrays.asList(
                new User(1, "a", "a@x"), new User(2, "b \"q\"", "b@x")));

        String body = transport.getLastRequest().getBody();
        assertTrue(body, body.startsWith("[{") && body.endsWith("}]"));
        jakarta.json.JsonArray array = jakarta.json.Json.createReader(
                new java.io.StringReader(body)).readArray();
        assertEquals(2, array.size());
        assertEquals(1, array.getJsonObject(0).getInt("id"));
        assertEquals("b \"q\"", array.getJsonObject(1).getString("name"));
    }

    @Test
    public void testNullListSendsNoBody() {
        transport.setResponse(200, "ok");

        proxy.call(r -> { }).saveAll(null);

        assertNull(transport.getLastRequest().getBody());
    }
}
