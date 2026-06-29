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

import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.service.ParentResource;
import org.treblereel.gwt.rest.apt.service.ParentResource_RestCaller;
import org.treblereel.gwt.rest.apt.service.PostSubResource;
import org.treblereel.gwt.rest.apt.service.UserSubResource;
import org.treblereel.gwt.rest.client.Caller;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;

public class SubResourceLocatorTest {

    private MockTransport transport;
    private ParentResource_RestCaller parent;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
        parent = new ParentResource_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(transport)
                        .build());
    }

    @Test
    public void testParentDirectMethod() {
        transport.setResponse(200, "root-data");
        String[] result = new String[1];

        ((Caller<ParentResource>) parent).call(r -> result[0] = (String) r).root();

        assertEquals("root-data", result[0]);
        assertTrue(transport.getLastRequest().getUrl().contains("/api"));
    }

    @Test
    public void testSubResource_userGet() {
        transport.setResponse(200, "user-42");
        UserSubResource userSub = parent.user(42);
        String[] result = new String[1];

        ((Caller) userSub).call(r -> result[0] = (String) r);
        userSub.get();

        assertEquals("user-42", result[0]);
        String url = transport.getLastRequest().getUrl();
        assertTrue("Expected URL to contain /api/users/42, got: " + url,
                url.contains("/api/users/42"));
    }

    @Test
    public void testSubResource_userUpdate() {
        transport.setResponse(200, "");
        UserSubResource userSub = parent.user(7);
        boolean[] called = {false};

        ((Caller) userSub).call(r -> called[0] = true);
        userSub.update("new-data");

        assertTrue(called[0]);
        assertEquals("PUT", transport.getLastRequest().getMethod());
        assertTrue(transport.getLastRequest().getUrl().contains("/api/users/7"));
    }

    @Test
    public void testSubResource_userDelete() {
        transport.setResponse(204, "");
        UserSubResource userSub = parent.user(99);
        boolean[] called = {false};

        ((Caller) userSub).call(r -> called[0] = true);
        userSub.delete();

        assertTrue(called[0]);
        assertEquals("DELETE", transport.getLastRequest().getMethod());
        assertTrue(transport.getLastRequest().getUrl().contains("/api/users/99"));
    }

    @Test
    public void testSubResource_postsList() {
        transport.setResponse(200, "posts-list");
        PostSubResource postSub = parent.posts(42);
        String[] result = new String[1];

        ((Caller) postSub).call(r -> result[0] = (String) r);
        postSub.list();

        assertEquals("posts-list", result[0]);
        assertTrue(transport.getLastRequest().getUrl()
                .contains("/api/users/42/posts"));
    }

    @Test
    public void testSubResource_postsGetById() {
        transport.setResponse(200, "post-content");
        PostSubResource postSub = parent.posts(42);
        String[] result = new String[1];

        ((Caller) postSub).call(r -> result[0] = (String) r);
        postSub.getById("post-7");

        assertEquals("post-content", result[0]);
        String url = transport.getLastRequest().getUrl();
        assertTrue("Expected URL to contain /api/users/42/posts/post-7, got: " + url,
                url.contains("/api/users/42/posts/post-7"));
    }

    @Test
    public void testSubResource_postsCreate() {
        transport.setResponse(201, "");
        PostSubResource postSub = parent.posts(10);
        boolean[] called = {false};

        ((Caller) postSub).call(r -> called[0] = true);
        postSub.create("new-post");

        assertTrue(called[0]);
        assertEquals("POST", transport.getLastRequest().getMethod());
        assertTrue(transport.getLastRequest().getUrl()
                .contains("/api/users/10/posts"));
    }

    @Test
    public void testSubResource_inheritsConfig() {
        MockTransport t = new MockTransport();
        ParentResource_RestCaller p = new ParentResource_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://api.example.com")
                        .transport(t)
                        .header("Authorization", "Bearer token123")
                        .build());

        t.setResponse(200, "ok");
        UserSubResource userSub = p.user(1);
        ((Caller) userSub).call(r -> {});
        userSub.get();

        assertEquals("Bearer token123",
                t.getLastRequest().getHeaders().get("Authorization"));
        assertTrue(t.getLastRequest().getUrl()
                .startsWith("http://api.example.com"));
    }

    @Test
    public void testSubResource_inheritsFilters() {
        MockTransport t = new MockTransport();
        ParentResource_RestCaller p = new ParentResource_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost")
                        .transport(t)
                        .requestFilter(ctx ->
                                ctx.getHeaders().put("X-Traced", "true"))
                        .build());

        t.setResponse(200, "ok");
        UserSubResource userSub = p.user(5);
        ((Caller) userSub).call(r -> {});
        userSub.get();

        assertEquals("true",
                t.getLastRequest().getHeaders().get("X-Traced"));
    }

    @Test
    public void testSubResource_noDoubleSlash() {
        transport.setResponse(200, "ok");
        UserSubResource userSub = parent.user(1);
        ((Caller) userSub).call(r -> {});
        userSub.get();

        String url = transport.getLastRequest().getUrl();
        assertTrue("URL should not contain double slash (//api), got: " + url,
                !url.contains("://") || !url.substring(url.indexOf("://") + 3).contains("//"));
    }
}
