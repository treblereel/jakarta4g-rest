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

import java.net.URLEncoder;
import java.util.List;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.treblereel.gwt.rest.apt.model.User;
import org.treblereel.gwt.rest.apt.server.EmbeddedTestServer;
import org.treblereel.gwt.rest.apt.service.ContentNegotiationService;
import org.treblereel.gwt.rest.apt.service.ContentNegotiationService_RestCaller;
import org.treblereel.gwt.rest.apt.service.CookieParamService;
import org.treblereel.gwt.rest.apt.service.CookieParamService_RestCaller;
import org.treblereel.gwt.rest.apt.service.EchoHeadersService;
import org.treblereel.gwt.rest.apt.service.EchoHeadersService_RestCaller;
import org.treblereel.gwt.rest.apt.service.HeaderParamService;
import org.treblereel.gwt.rest.apt.service.HeaderParamService_RestCaller;
import org.treblereel.gwt.rest.apt.service.RetryService;
import org.treblereel.gwt.rest.apt.service.RetryService_RestCaller;
import org.treblereel.gwt.rest.apt.service.DefaultValueService;
import org.treblereel.gwt.rest.apt.service.DefaultValueService_RestCaller;
import org.treblereel.gwt.rest.apt.service.FormParamService;
import org.treblereel.gwt.rest.apt.service.FormParamService_RestCaller;
import org.treblereel.gwt.rest.apt.service.ParentResource;
import org.treblereel.gwt.rest.apt.service.ParentResource_RestCaller;
import org.treblereel.gwt.rest.apt.service.PostSubResource;
import org.treblereel.gwt.rest.apt.service.SimpleService;
import org.treblereel.gwt.rest.apt.service.SimpleService_RestCaller;
import org.treblereel.gwt.rest.apt.service.UserService;
import org.treblereel.gwt.rest.apt.service.UserService_RestCaller;
import org.treblereel.gwt.rest.apt.service.UserSubResource;
import org.treblereel.gwt.rest.apt.transport.JdkTransport;
import org.treblereel.gwt.rest.apt.service.PromiseService;
import org.treblereel.gwt.rest.apt.service.PromiseService_RestCaller;
import org.treblereel.gwt.rest.client.Caller;
import org.treblereel.gwt.rest.client.ExceptionMapper;
import org.treblereel.gwt.rest.client.ForbiddenException;
import org.treblereel.gwt.rest.client.NotFoundException;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RestException;
import org.treblereel.gwt.rest.client.RestPromise;
import org.treblereel.gwt.rest.client.RestResponse;
import org.treblereel.gwt.rest.client.RetryPolicy;
import org.treblereel.gwt.rest.client.ServerErrorException;
import org.treblereel.gwt.rest.client.UnauthorizedException;
import org.treblereel.gwt.rest.client.proxy.UrlBuilder;

public class IntegrationTest {

    private static EmbeddedTestServer server;
    private static Caller<SimpleService> simpleCaller;
    private static Caller<UserService> userCaller;
    private static Caller<HeaderParamService> headerCaller;
    private static Caller<ContentNegotiationService> contentCaller;
    private static Caller<EchoHeadersService> echoCaller;
    private static Caller<CookieParamService> cookieCaller;
    private static Caller<FormParamService> formCaller;

    @BeforeClass
    public static void startServer() throws Exception {
        UrlBuilder.setEncoder(value -> {
            try {
                return URLEncoder.encode(value, "UTF-8");
            } catch (Exception e) {
                return value;
            }
        });
        server = new EmbeddedTestServer();
        server.start();

        RestConfig config = RestConfig.builder()
                .baseUrl(server.getBaseUrl())
                .transport(new JdkTransport())
                .build();

        simpleCaller = new SimpleService_RestCaller(config);
        userCaller = new UserService_RestCaller(config);
        headerCaller = new HeaderParamService_RestCaller(config);
        contentCaller = new ContentNegotiationService_RestCaller(config);
        echoCaller = new EchoHeadersService_RestCaller(config);
        cookieCaller = new CookieParamService_RestCaller(config);
        formCaller = new FormParamService_RestCaller(config);
    }

    @AfterClass
    public static void stopServer() {
        if (server != null) {
            server.stop();
        }
    }

    @Test
    public void testGetById() {
        String[] result = new String[1];
        simpleCaller.call(r -> result[0] = (String) r).getById("42");
        assertEquals("item-42", result[0]);
    }

    @Test
    public void testPost() {
        boolean[] called = {false};
        simpleCaller.call(r -> called[0] = true).create("hello server");
        assertTrue(called[0]);
    }

    @Test
    public void testDelete() {
        boolean[] called = {false};
        simpleCaller.call(r -> called[0] = true).delete(99L);
        assertTrue(called[0]);
    }

    @Test
    public void testSearchWithQueryParams() {
        String[] result = new String[1];
        simpleCaller.call(r -> result[0] = (String) r).search("test query", 3);
        assertNotNull(result[0]);
        assertTrue(result[0].contains("q=test query"));
        assertTrue(result[0].contains("page=3"));
    }

    @Test
    public void testGetCount_int() {
        int[] result = new int[1];
        simpleCaller.call(r -> result[0] = (Integer) r).getCount();
        assertEquals(42, result[0]);
    }

    @Test
    public void testGetTotal_long() {
        long[] result = new long[1];
        simpleCaller.call(r -> result[0] = (Long) r).getTotal();
        assertEquals(1000000L, result[0]);
    }

    @Test
    public void testIsActive_boolean() {
        boolean[] result = new boolean[1];
        simpleCaller.call(r -> result[0] = (Boolean) r).isActive("abc");
        assertTrue(result[0]);
    }

    @Test
    public void testIncrement_int() {
        int[] result = new int[1];
        simpleCaller.call(r -> result[0] = (Integer) r).increment(42);
        assertEquals(43, result[0]);
    }

    @Test
    public void testToggle_boolean() {
        boolean[] result = {true};
        simpleCaller.call(r -> result[0] = (Boolean) r).toggle(true);
        assertEquals(false, result[0]);
    }

    @Test
    public void testScale_double() {
        double[] result = new double[1];
        simpleCaller.call(r -> result[0] = (Double) r).scale(3.14);
        assertEquals(6.28, result[0], 0.001);
    }

    @Test
    public void testGetUser_jsonRoundTrip() {
        User[] result = new User[1];
        userCaller.call(r -> result[0] = (User) r).getUser(42L);
        assertNotNull(result[0]);
        assertEquals(42L, result[0].getId());
        assertEquals("User42", result[0].getName());
        assertEquals("user42@test.com", result[0].getEmail());
    }

    @Test
    public void testCreateUser_jsonRoundTrip() {
        User input = new User(0, "NewUser", "new@test.com");
        User[] result = new User[1];
        userCaller.call(r -> result[0] = (User) r).createUser(input);
        assertNotNull(result[0]);
        assertEquals("NewUser", result[0].getName());
        assertEquals("new@test.com", result[0].getEmail());
    }

    @Test
    public void testUpdateUser_jsonRoundTrip() {
        User input = new User(5, "Updated", "updated@test.com");
        User[] result = new User[1];
        userCaller.call(r -> result[0] = (User) r).updateUser(5L, input);
        assertNotNull(result[0]);
        assertEquals(5L, result[0].getId());
        assertEquals("Updated", result[0].getName());
    }

    @Test
    public void testErrorCallback_404() {
        boolean[] errorCalled = {false};
        RestResponse[] errorResponse = new RestResponse[1];

        simpleCaller.onError((resp, err) -> {
                    errorCalled[0] = true;
                    errorResponse[0] = resp;
                })
                .call(r -> {})
                .getById("notfound");

        assertTrue(errorCalled[0]);
        assertNotNull(errorResponse[0]);
        assertEquals(404, errorResponse[0].getStatusCode());
    }

    @Test
    public void testBearerToken_serverReceivesHeader() {
        Caller<EchoHeadersService> tokenCaller = new EchoHeadersService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .bearerToken("my-token-123")
                        .build());

        String[] result = new String[1];
        tokenCaller.call(r -> result[0] = (String) r).getHeaders();
        assertNotNull(result[0]);
        assertTrue(result[0].contains("Bearer my-token-123"));
    }

    // --- List<User> round-trip ---

    @Test
    public void testListUsers_jsonListRoundTrip() {
        List<User>[] result = new List[1];
        userCaller.call(r -> result[0] = (List<User>) r).listUsers(0, 10);
        assertNotNull(result[0]);
        assertEquals(2, result[0].size());
        assertEquals("Alice", result[0].get(0).getName());
        assertEquals("Bob", result[0].get(1).getName());
    }

    // --- HeaderParam ---

    @Test
    public void testHeaderParam_single() {
        String[] result = new String[1];
        headerCaller.call(r -> result[0] = (String) r).withSingleHeader("hello-server");
        assertNotNull(result[0]);
        assertTrue(result[0].contains("X-Custom=hello-server"));
    }

    @Test
    public void testHeaderParam_multiple() {
        String[] result = new String[1];
        headerCaller.call(r -> result[0] = (String) r).withMultipleHeaders("first-val", 42);
        assertNotNull(result[0]);
        assertTrue(result[0].contains("X-First=first-val"));
        assertTrue(result[0].contains("X-Second=42"));
    }

    @Test
    public void testHeaderParam_authorization() {
        String[] result = new String[1];
        headerCaller.call(r -> result[0] = (String) r).withAuth("Bearer test-token");
        assertNotNull(result[0]);
        assertTrue(result[0].contains("Authorization=Bearer test-token"));
    }

    // --- Content-Type / Accept ---

    @Test
    public void testContentNegotiation_textPlain() {
        String[] result = new String[1];
        contentCaller.call(r -> result[0] = (String) r).getText();
        assertEquals("plain text response", result[0]);
    }

    @Test
    public void testContentNegotiation_json() {
        String[] result = new String[1];
        contentCaller.call(r -> result[0] = (String) r).getJson();
        assertTrue(result[0].contains("json response"));
    }

    @Test
    public void testContentNegotiation_postEchoesContentType() {
        String[] result = new String[1];
        contentCaller.call(r -> result[0] = (String) r).postJson("test-body");
        assertNotNull(result[0]);
        assertTrue(result[0].contains("application/json"));
    }

    // --- Filter chain ---

    @Test
    public void testRequestFilter_addsHeader_overRealHttp() {
        Caller<EchoHeadersService> filteredCaller = new EchoHeadersService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .requestFilter(ctx -> ctx.getHeaders().put("X-Filter", "injected"))
                        .build());

        String[] result = new String[1];
        filteredCaller.call(r -> result[0] = (String) r).getHeaders();
        assertNotNull(result[0]);
        assertTrue(result[0].contains("injected"));
    }

    @Test
    public void testRequestFilter_modifiesHeader_overRealHttp() {
        Caller<EchoHeadersService> filteredCaller = new EchoHeadersService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .bearerToken("original-token")
                        .requestFilter(ctx ->
                                ctx.getHeaders().put("Authorization", "Bearer replaced-token"))
                        .build());

        String[] result = new String[1];
        filteredCaller.call(r -> result[0] = (String) r).getHeaders();
        assertNotNull(result[0]);
        assertTrue(result[0].contains("Bearer replaced-token"));
    }

    @Test
    public void testResponseFilter_transformsBody_overRealHttp() {
        String[] result = new String[1];

        Caller<SimpleService> filteredCaller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .responseFilter((reqCtx, respCtx) ->
                                respCtx.setBody(respCtx.getBody().toUpperCase()))
                        .build());

        filteredCaller.call(r -> result[0] = (String) r).getById("test");
        assertEquals("ITEM-TEST", result[0]);
    }

    // --- Retry policy ---

    @Test
    public void testRetry_503ThenSuccess() {
        server.resetRetryCounter();

        Caller<RetryService> retryCaller = new RetryService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .retryPolicy(RetryPolicy.builder()
                                .maxRetries(3)
                                .delayMs(0)
                                .build())
                        .build());

        String[] result = new String[1];
        retryCaller.call(r -> result[0] = (String) r).get();
        assertEquals("recovered", result[0]);
    }

    // --- CookieParam ---

    @Test
    public void testCookieParam_single() {
        String[] result = new String[1];
        cookieCaller.call(r -> result[0] = (String) r).withCookie("abc123");
        assertNotNull(result[0]);
        assertTrue(result[0].contains("sessionId=abc123"));
    }

    // --- Promise API ---

    @Test
    public void testPromise_getUser() {
        User[] result = new User[1];
        Throwable[] error = new Throwable[1];

        UserService_RestCaller userRestCaller = new UserService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        RestPromise<User> promise = userRestCaller.promiseGetUser(7L);
        promise.then(u -> result[0] = u)
                .catchError(e -> error[0] = e);

        assertNotNull(result[0]);
        assertEquals(7L, result[0].getId());
        assertEquals("User7", result[0].getName());
        assertEquals("user7@test.com", result[0].getEmail());
    }

    @Test
    public void testPromise_getString() {
        String[] result = new String[1];

        SimpleService_RestCaller simpleRestCaller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        simpleRestCaller.promiseGetById("99")
                .then(s -> result[0] = s);

        assertEquals("item-99", result[0]);
    }

    // --- Default headers ---

    @Test
    public void testDefaultHeaders_reachServer() {
        Caller<EchoHeadersService> defaultHeaderCaller = new EchoHeadersService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .header("X-Default", "my-default-value")
                        .header("X-Another", "second-value")
                        .build());

        String[] result = new String[1];
        defaultHeaderCaller.call(r -> result[0] = (String) r).getHeaders();
        assertNotNull(result[0]);
        assertTrue(result[0].contains("my-default-value"));
        assertTrue(result[0].contains("second-value"));
    }

    // --- FullResponseCallback ---

    @Test
    public void testFullResponseCallback_statusAndHeaders() {
        User[] body = new User[1];
        int[] status = new int[1];
        boolean[] hasJsonContentType = {false};

        UserService_RestCaller fullCaller = new UserService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        fullCaller.call((User b, RestResponse resp) -> {
            body[0] = b;
            status[0] = resp.getStatusCode();
            for (java.util.Map.Entry<String, String> h : resp.getHeaders().entrySet()) {
                if (h.getKey().equalsIgnoreCase("Content-Type")
                        && h.getValue().contains("application/json")) {
                    hasJsonContentType[0] = true;
                }
            }
        }).getUser(10L);

        assertNotNull(body[0]);
        assertEquals(10L, body[0].getId());
        assertEquals("User10", body[0].getName());
        assertEquals(200, status[0]);
        assertTrue(hasJsonContentType[0]);
    }

    @Test
    public void testFullResponseCallback_stringBody() {
        String[] body = new String[1];
        int[] status = new int[1];

        SimpleService_RestCaller fullCaller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        fullCaller.call((String b, RestResponse resp) -> {
            body[0] = b;
            status[0] = resp.getStatusCode();
        }).getById("abc");

        assertEquals("item-abc", body[0]);
        assertEquals(200, status[0]);
    }

    // --- Promise catchError ---

    @Test
    public void testPromise_catchError_on404() {
        boolean[] errorCaught = {false};

        SimpleService_RestCaller promiseCaller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        promiseCaller.promiseGetById("notfound")
                .then(s -> {})
                .catchError(e -> errorCaught[0] = true);

        assertTrue(errorCaught[0]);
    }

    // --- @FormParam ---

    @Test
    public void testFormParam_urlEncoded() {
        String[] result = new String[1];
        formCaller.call(r -> result[0] = (String) r).submitForm("bob", "secret123");
        assertNotNull(result[0]);
        assertTrue(result[0].contains("bob"));
        assertTrue(result[0].contains("secret123"));
        assertTrue(result[0].contains("application/x-www-form-urlencoded"));
    }

    // --- PATCH method ---

    @Test
    public void testPatch_userPartialUpdate() {
        User patch = new User(42, "Patched", "patched@test.com");
        User[] result = new User[1];

        UserService_RestCaller patchCaller = new UserService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        patchCaller.call(r -> result[0] = (User) r).patchUser(42L, patch);
        assertNotNull(result[0]);
        assertEquals(42L, result[0].getId());
        assertEquals("Patched", result[0].getName());
        assertEquals("patched@test.com", result[0].getEmail());
    }

    // --- @DefaultValue ---

    @Test
    public void testDefaultValue_usesDefaultWhenNull() {
        DefaultValueService_RestCaller defaultsCaller = new DefaultValueService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        String[] result = new String[1];
        ((Caller) defaultsCaller).call(r -> result[0] = (String) r);
        defaultsCaller.search("hello", null, null);
        assertNotNull(result[0]);
        assertTrue(result[0].contains("\"q\":\"hello\""));
        assertTrue(result[0].contains("\"page\":\"1\""));
        assertTrue(result[0].contains("\"size\":\"20\""));
    }

    @Test
    public void testDefaultValue_overriddenWhenProvided() {
        DefaultValueService_RestCaller defaultsCaller = new DefaultValueService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        String[] result = new String[1];
        ((Caller) defaultsCaller).call(r -> result[0] = (String) r);
        defaultsCaller.search("hello", "5", "50");
        assertNotNull(result[0]);
        assertTrue(result[0].contains("\"page\":\"5\""));
        assertTrue(result[0].contains("\"size\":\"50\""));
    }

    // --- Sub-resource locators ---

    @Test
    public void testSubResource_userGet() {
        ParentResource_RestCaller parentCaller = new ParentResource_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        UserSubResource userSub = parentCaller.user(42);
        String[] result = new String[1];
        ((Caller) userSub).call(r -> result[0] = (String) r);
        userSub.get();

        assertNotNull(result[0]);
        assertTrue(result[0].contains("User42"));
    }

    @Test
    public void testSubResource_userDelete() {
        ParentResource_RestCaller parentCaller = new ParentResource_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        UserSubResource userSub = parentCaller.user(99);
        boolean[] called = {false};
        ((Caller) userSub).call(r -> called[0] = true);
        userSub.delete();

        assertTrue(called[0]);
    }

    @Test
    public void testSubResource_postsList() {
        ParentResource_RestCaller parentCaller = new ParentResource_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        PostSubResource postSub = parentCaller.posts(42);
        String[] result = new String[1];
        ((Caller) postSub).call(r -> result[0] = (String) r);
        postSub.list();

        assertNotNull(result[0]);
        assertTrue(result[0].contains("post-1"));
        assertTrue(result[0].contains("post-2"));
    }

    @Test
    public void testSubResource_postsGetById() {
        ParentResource_RestCaller parentCaller = new ParentResource_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        PostSubResource postSub = parentCaller.posts(42);
        String[] result = new String[1];
        ((Caller) postSub).call(r -> result[0] = (String) r);
        postSub.getById("7");

        assertNotNull(result[0]);
        assertTrue(result[0].contains("post-7"));
    }

    @Test
    public void testSubResource_inheritsConfig() {
        ParentResource_RestCaller parentCaller = new ParentResource_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .header("X-Custom-Header", "inherited-value")
                        .build());

        UserSubResource userSub = parentCaller.user(1);
        String[] result = new String[1];
        ((Caller) userSub).call(r -> result[0] = (String) r);
        userSub.get();

        assertNotNull(result[0]);
        assertTrue(result[0].contains("User1"));
    }

    // --- RestPromise<T> as interface return type ---

    @Test
    public void testPromiseReturnType_getString() {
        PromiseService_RestCaller promiseService = new PromiseService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        String[] result = new String[1];
        promiseService.getById("77")
                .then(s -> result[0] = s);

        assertEquals("item-77", result[0]);
    }

    @Test
    public void testPromiseReturnType_getUser() {
        PromiseService_RestCaller promiseService = new PromiseService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        User[] result = new User[1];
        promiseService.getUser(15L)
                .then(u -> result[0] = u);

        assertNotNull(result[0]);
        assertEquals(15L, result[0].getId());
        assertEquals("User15", result[0].getName());
    }

    @Test
    public void testPromiseReturnType_createUser() {
        PromiseService_RestCaller promiseService = new PromiseService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        User input = new User(0, "PromiseUser", "promise@test.com");
        User[] result = new User[1];
        promiseService.createUser(input)
                .then(u -> result[0] = u);

        assertNotNull(result[0]);
        assertEquals("PromiseUser", result[0].getName());
    }

    @Test
    public void testPromiseReturnType_catchError() {
        PromiseService_RestCaller promiseService = new PromiseService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .build());

        boolean[] errorCaught = {false};
        promiseService.getNotFound()
                .then(s -> {})
                .catchError(e -> errorCaught[0] = true);

        assertTrue(errorCaught[0]);
    }

    // --- ExceptionMapper ---

    @Test
    public void testExceptionMapper_callback_404() {
        Caller<SimpleService> mapperCaller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .exceptionMapper(response -> {
                            switch (response.getStatusCode()) {
                                case 404: return new NotFoundException(response);
                                case 401: return new UnauthorizedException(response);
                                case 403: return new ForbiddenException(response);
                                default:
                                    if (response.getStatusCode() >= 500) {
                                        return new ServerErrorException(response);
                                    }
                                    return null;
                            }
                        })
                        .build());

        Throwable[] caught = new Throwable[1];
        mapperCaller.onError((resp, err) -> caught[0] = err)
                .call(r -> {})
                .getById("notfound");

        assertNotNull(caught[0]);
        assertTrue(caught[0] instanceof NotFoundException);
        assertEquals(404, ((NotFoundException) caught[0]).getResponse().getStatusCode());
    }

    @Test
    public void testExceptionMapper_promise_404() {
        PromiseService_RestCaller promiseService = new PromiseService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .exceptionMapper(response -> {
                            if (response.getStatusCode() == 404) {
                                return new NotFoundException(response);
                            }
                            return null;
                        })
                        .build());

        Throwable[] caught = new Throwable[1];
        promiseService.getNotFound()
                .then(s -> {})
                .catchError(e -> caught[0] = e);

        assertNotNull(caught[0]);
        assertTrue(caught[0] instanceof NotFoundException);
    }

    @Test
    public void testExceptionMapper_nullFallsBackToRestException() {
        Caller<SimpleService> mapperCaller = new SimpleService_RestCaller(
                RestConfig.builder()
                        .baseUrl(server.getBaseUrl())
                        .transport(new JdkTransport())
                        .exceptionMapper(response -> null)
                        .build());

        Throwable[] caught = new Throwable[1];
        mapperCaller.onError((resp, err) -> caught[0] = err)
                .call(r -> {})
                .getById("notfound");

        assertNotNull(caught[0]);
        assertTrue(caught[0] instanceof RestException);
        assertTrue(caught[0].getMessage().contains("404"));
    }

    @Test
    public void testExceptionMapper_noMapperUsesDefault() {
        Throwable[] caught = new Throwable[1];
        simpleCaller.onError((resp, err) -> caught[0] = err)
                .call(r -> {})
                .getById("notfound");

        assertNotNull(caught[0]);
        assertTrue(caught[0] instanceof RestException);
        assertTrue(caught[0].getMessage().contains("HTTP 404"));
    }
}
