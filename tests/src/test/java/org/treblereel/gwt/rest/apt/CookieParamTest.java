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
import org.treblereel.gwt.rest.apt.service.CookieParamService;
import org.treblereel.gwt.rest.apt.service.CookieParamService_RestCaller;
import org.treblereel.gwt.rest.client.Caller;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;
import org.treblereel.gwt.rest.client.transport.RestRequest;

public class CookieParamTest {

    private MockTransport transport;
    private Caller<CookieParamService> caller;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
        caller = new CookieParamService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(transport)
                        .build());
    }

    @Test
    public void testCookieParam() {
        transport.setResponse(200, "\"ok\"");

        caller.call(r -> {}).withCookie("abc123");

        RestRequest req = transport.getLastRequest();
        String cookie = req.getHeaders().get("Cookie");
        assertNotNull(cookie);
        assertEquals("sessionId=abc123", cookie);
    }

    @Test
    public void testMultipleCookieParams_lastWins() {
        transport.setResponse(200, "\"ok\"");

        caller.call(r -> {}).withMultipleCookies("dark", "en");

        RestRequest req = transport.getLastRequest();
        String cookie = req.getHeaders().get("Cookie");
        assertNotNull(cookie);
        assertEquals("lang=en", cookie);
    }

    @Test
    public void testNullCookieOmitted() {
        transport.setResponse(200, "\"ok\"");

        caller.call(r -> {}).withCookie(null);

        RestRequest req = transport.getLastRequest();
        // Cookie header should not have sessionId when null
        String cookie = req.getHeaders().get("Cookie");
        // null cookie param should be omitted
        assertTrue(cookie == null || !cookie.contains("sessionId"));
    }
}
