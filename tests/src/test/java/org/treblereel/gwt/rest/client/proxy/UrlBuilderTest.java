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

package org.treblereel.gwt.rest.client.proxy;

import static org.junit.Assert.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

public class UrlBuilderTest {

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
    }

    @Test
    public void testResolvePathParams_single() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("id", "42");
        assertEquals("/users/42", UrlBuilder.resolvePathParams("/users/{id}", params));
    }

    @Test
    public void testResolvePathParams_multiple() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("org", "acme");
        params.put("repo", "project");
        assertEquals("/orgs/acme/repos/project",
                UrlBuilder.resolvePathParams("/orgs/{org}/repos/{repo}", params));
    }

    @Test
    public void testResolvePathParams_empty() {
        Map<String, String> params = new LinkedHashMap<>();
        assertEquals("/users", UrlBuilder.resolvePathParams("/users", params));
    }

    @Test
    public void testBuildQueryString_single() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("q", "hello");
        assertEquals("?q=hello", UrlBuilder.buildQueryString(params));
    }

    @Test
    public void testBuildQueryString_multiple() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("page", "1");
        params.put("size", "20");
        assertEquals("?page=1&size=20", UrlBuilder.buildQueryString(params));
    }

    @Test
    public void testBuildQueryString_empty() {
        assertEquals("", UrlBuilder.buildQueryString(new LinkedHashMap<>()));
    }

    @Test
    public void testBuildQueryString_null() {
        assertEquals("", UrlBuilder.buildQueryString(null));
    }
}
