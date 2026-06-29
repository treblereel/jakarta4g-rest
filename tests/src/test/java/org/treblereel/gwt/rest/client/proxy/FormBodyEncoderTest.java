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

public class FormBodyEncoderTest {

    @Before
    public void setUp() {
        UrlBuilder.setEncoder(value -> value);
    }

    @Test
    public void testEncode_single() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("name", "Alice");
        assertEquals("name=Alice", FormBodyEncoder.encode(params));
    }

    @Test
    public void testEncode_multiple() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("username", "bob");
        params.put("password", "secret");
        assertEquals("username=bob&password=secret", FormBodyEncoder.encode(params));
    }

    @Test
    public void testEncode_empty() {
        assertEquals("", FormBodyEncoder.encode(new LinkedHashMap<>()));
    }
}
