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

package org.treblereel.gwt.rest.client.mapper;

import java.util.ArrayList;
import java.util.List;

import org.treblereel.gwt.json.mapper.AbstractObjectMapper;

public class ListMapper<T> {

    private final AbstractObjectMapper<T> elementMapper;

    public ListMapper(AbstractObjectMapper<T> elementMapper) {
        this.elementMapper = elementMapper;
    }

    public List<T> fromJSON(String json) {
        List<T> result = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) {
            return result;
        }
        String trimmed = json.trim();
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
            result.add(elementMapper.fromJSON(json));
            return result;
        }
        String inner = trimmed.substring(1, trimmed.length() - 1).trim();
        if (inner.isEmpty()) {
            return result;
        }
        for (String element : splitJsonArray(inner)) {
            result.add(elementMapper.fromJSON(element.trim()));
        }
        return result;
    }

    public String toJSON(List<T> list) {
        if (list == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(elementMapper.toJSON(list.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    private List<String> splitJsonArray(String inner) {
        List<String> elements = new ArrayList<>();
        int depth = 0;
        int start = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = 0; i < inner.length(); i++) {
            char c = inner.charAt(i);
            if (escaped) {
                escaped = false;
                continue;
            }
            if (c == '\\') {
                escaped = true;
                continue;
            }
            if (c == '"') {
                inString = !inString;
                continue;
            }
            if (inString) {
                continue;
            }
            if (c == '{' || c == '[') {
                depth++;
            } else if (c == '}' || c == ']') {
                depth--;
            } else if (c == ',' && depth == 0) {
                elements.add(inner.substring(start, i));
                start = i + 1;
            }
        }
        if (start < inner.length()) {
            elements.add(inner.substring(start));
        }
        return elements;
    }
}
