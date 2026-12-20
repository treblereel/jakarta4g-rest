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
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.server.EmbeddedTestServer;
import org.treblereel.gwt.rest.apt.service.SimpleService_RestCaller;
import org.treblereel.gwt.rest.apt.transport.JdkTransport;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RestTimeoutException;
import org.treblereel.gwt.rest.client.RetryPolicy;
import org.treblereel.gwt.rest.client.Scheduler;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;
import org.treblereel.gwt.rest.client.transport.RestRequest;
import org.treblereel.gwt.rest.client.transport.TransportCallback;

/** timeoutMs reaches the transport, and a retry waits as its transport says. */
public class RequestTimeoutTest {

    private static EmbeddedTestServer server;

    @BeforeClass
    public static void startServer() throws Exception {
        UrlBuilder.setEncoder(value -> value);
        server = new EmbeddedTestServer();
        server.start();
    }

    @AfterClass
    public static void stopServer() {
        server.stop();
    }

    @Test
    public void testTimeoutReachesTheTransport() {
        MockTransport transport = new MockTransport();
        transport.setResponse(200, "item-1");
        new SimpleService_RestCaller(RestConfig.builder()
                .baseUrl("http://localhost").transport(transport).timeoutMs(1500).build())
                .call(r -> { }).getById("1");

        assertEquals(1500, transport.getLastRequest().getTimeoutMs());
    }

    @Test
    public void testSlowServerTimesOut() {
        Throwable[] error = new Throwable[1];
        long start = System.currentTimeMillis();
        SimpleService_RestCaller proxy = new SimpleService_RestCaller(RestConfig.builder()
                .baseUrl(server.getBaseUrl() + "/api/slow")
                .transport(new JdkTransport())
                .timeoutMs(200)
                .build());
        proxy.onError((response, e) -> error[0] = e);

        proxy.call(r -> { }).getById("1");

        assertTrue(String.valueOf(error[0]), error[0] instanceof RestTimeoutException);
        assertEquals(200, ((RestTimeoutException) error[0]).getTimeoutMs());
        assertTrue(System.currentTimeMillis() - start < 900);
    }

    @Test
    public void testRetryWaitsWithTheSchedulerOfTheTransport() {
        MockTransport mock = new MockTransport();
        mock.addSequenceResponse(503, "busy");
        mock.addSequenceResponse(200, "item-1");
        List<Integer> delays = new ArrayList<>();
        Scheduler scheduler = (task, delayMs) -> {
            delays.add(delayMs);
            task.run();
        };
        org.treblereel.gwt.rest.client.transport.RestTransport transport =
                new org.treblereel.gwt.rest.client.transport.RestTransport() {
                    @Override
                    public void send(RestRequest request, TransportCallback callback) {
                        mock.send(request, callback);
                    }

                    @Override
                    public Scheduler getScheduler() {
                        return scheduler;
                    }
                };
        String[] result = new String[1];

        new SimpleService_RestCaller(RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .retryPolicy(RetryPolicy.builder().maxRetries(2).delayMs(300).build())
                .build())
                .call(r -> result[0] = (String) r).getById("1");

        assertEquals("item-1", result[0]);
        assertEquals(List.of(300), delays);
    }
}
