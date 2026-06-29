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

import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.mock.MockTransport;
import org.treblereel.gwt.rest.apt.model.User;
import org.treblereel.gwt.rest.apt.service.UserService;
import org.treblereel.gwt.rest.apt.service.UserService_RestCaller;
import org.treblereel.gwt.rest.client.Caller;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;
import org.treblereel.gwt.rest.client.transport.RestRequest;

public class UserServiceTest {

    private MockTransport transport;
    private Caller<UserService> caller;

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
        transport = new MockTransport();
        caller = new UserService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(transport)
                        .build());
    }

    @Test
    public void testGetUser_urlAndMethod() {
        transport.setResponse(200, "{\"id\":1,\"name\":\"Alice\",\"email\":\"a@b.com\"}");
        User[] result = new User[1];

        caller.call(r -> result[0] = (User) r)
                .getUser(1L);

        RestRequest req = transport.getLastRequest();
        assertEquals("GET", req.getMethod());
        assertEquals("http://localhost:8080/api/users/1", req.getUrl());
    }

    @Test
    public void testGetUser_deserialization() {
        transport.setResponse(200, "{\"id\":42,\"name\":\"Bob\",\"email\":\"bob@test.com\"}");
        User[] result = new User[1];

        caller.call(r -> result[0] = (User) r)
                .getUser(42L);

        assertNotNull(result[0]);
        assertEquals(42L, result[0].getId());
        assertEquals("Bob", result[0].getName());
        assertEquals("bob@test.com", result[0].getEmail());
    }

    @Test
    public void testCreateUser_serialization() {
        transport.setResponse(201, "{\"id\":1,\"name\":\"Alice\",\"email\":\"a@b.com\"}");
        User[] result = new User[1];

        User newUser = new User(0, "Alice", "a@b.com");
        caller.call(r -> result[0] = (User) r)
                .createUser(newUser);

        RestRequest req = transport.getLastRequest();
        assertEquals("POST", req.getMethod());
        assertNotNull(req.getBody());
        assertTrue(req.getBody().contains("\"name\":\"Alice\""));
        assertTrue(req.getBody().contains("\"email\":\"a@b.com\""));
    }

    @Test
    public void testCreateUser_headers() {
        transport.setResponse(201, "{\"id\":1,\"name\":\"A\",\"email\":\"a@b.com\"}");

        caller.call(r -> {})
                .createUser(new User(0, "A", "a@b.com"));

        RestRequest req = transport.getLastRequest();
        assertEquals("application/json", req.getHeaders().get("Content-Type"));
        assertEquals("application/json", req.getHeaders().get("Accept"));
    }

    @Test
    public void testUpdateUser_pathParamAndBody() {
        transport.setResponse(200, "{\"id\":5,\"name\":\"Updated\",\"email\":\"u@b.com\"}");
        User[] result = new User[1];

        User updated = new User(5, "Updated", "u@b.com");
        caller.call(r -> result[0] = (User) r)
                .updateUser(5L, updated);

        RestRequest req = transport.getLastRequest();
        assertEquals("PUT", req.getMethod());
        assertEquals("http://localhost:8080/api/users/5", req.getUrl());
        assertNotNull(req.getBody());
        assertTrue(req.getBody().contains("\"name\":\"Updated\""));
    }

    @Test
    public void testListUsers_queryParams() {
        transport.setResponse(200,
                "[{\"id\":1,\"name\":\"A\",\"email\":\"a@b.com\"},{\"id\":2,\"name\":\"B\",\"email\":\"b@b.com\"}]");
        List[] result = new List[1];

        caller.call(r -> result[0] = (List) r)
                .listUsers(0, 10);

        RestRequest req = transport.getLastRequest();
        assertEquals("GET", req.getMethod());
        assertTrue(req.getUrl().contains("page=0"));
        assertTrue(req.getUrl().contains("size=10"));
    }

    @Test
    public void testListUsers_deserialization() {
        transport.setResponse(200,
                "[{\"id\":1,\"name\":\"A\",\"email\":\"a@b.com\"},{\"id\":2,\"name\":\"B\",\"email\":\"b@b.com\"}]");
        List[] result = new List[1];

        caller.call(r -> result[0] = (List) r)
                .listUsers(0, 10);

        assertNotNull(result[0]);
        assertEquals(2, result[0].size());
    }

    @Test
    public void testDefaultHeaders() {
        MockTransport t = new MockTransport();
        t.setResponse(200, "{\"id\":1,\"name\":\"A\",\"email\":\"a@b.com\"}");
        Caller<UserService> customCaller = new UserService_RestCaller(
                RestConfig.builder()
                        .baseUrl("http://localhost:8080")
                        .transport(t)
                        .header("Authorization", "Bearer token123")
                        .build());

        customCaller.call(r -> {})
                .getUser(1L);

        RestRequest req = t.getLastRequest();
        assertEquals("Bearer token123", req.getHeaders().get("Authorization"));
    }
}
