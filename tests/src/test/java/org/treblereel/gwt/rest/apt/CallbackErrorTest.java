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
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.service.PromiseService_RestCaller;
import org.treblereel.gwt.rest.apt.service.SimpleService_RestCaller;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RetryPolicy;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;

/** What the caller's own callbacks throw is theirs: not a bad response, nor a retry. */
public class CallbackErrorTest {

    private MockTransport transport;
    private RestConfig config;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
        config = RestConfig.builder()
                .baseUrl("http://localhost")
                .transport(transport)
                .retryPolicy(RetryPolicy.builder().maxRetries(3).delayMs(0).build())
                .build();
    }

    @Test
    public void testExceptionOfTheCallbackIsNotAnErrorOfTheResponse() {
        transport.setResponse(200, "item-1");
        RuntimeException own = new IllegalStateException("the caller's bug");
        boolean[] errorCalled = {false};
        SimpleService_RestCaller proxy = new SimpleService_RestCaller(config);
        proxy.onError((response, error) -> errorCalled[0] = true);

        try {
            proxy.call(r -> {
                throw own;
            }).getById("1");
            fail("the callback's exception must reach its caller");
        } catch (IllegalStateException e) {
            assertSame(own, e);
        }

        assertFalse(errorCalled[0]);
        assertEquals(1, transport.getCallCount());
    }

    @Test
    public void testBadResponseStillGoesToTheErrorCallback() {
        transport.setResponse(200, "not a number");
        Throwable[] error = new Throwable[1];
        SimpleService_RestCaller proxy = new SimpleService_RestCaller(config);
        proxy.onError((response, e) -> error[0] = e);

        proxy.call(r -> fail("must not succeed")).getCount();

        assertTrue(error[0] instanceof NumberFormatException);
    }

    @Test
    public void testExceptionOfThenDoesNotRejectThePromise() {
        transport.setResponse(200, "item-1");
        boolean[] caught = {false};
        PromiseService_RestCaller proxy = new PromiseService_RestCaller(config);

        try {
            proxy.getById("1").catchError(e -> caught[0] = true).then(r -> {
                throw new IllegalStateException("the caller's bug");
            });
            fail("the then() exception must reach its caller");
        } catch (IllegalStateException expected) {
            // as wanted
        }

        assertFalse(caught[0]);
    }
}
