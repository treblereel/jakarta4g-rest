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

import java.util.ArrayList;
import java.util.List;

public class MultipartBody {

    private final List<Part> parts = new ArrayList<>();

    public MultipartBody addField(String name, String value) {
        parts.add(new Part(name, value, false));
        return this;
    }

    public MultipartBody addFile(String name, Object blob) {
        parts.add(new Part(name, blob, true));
        return this;
    }

    public List<Part> getParts() {
        return parts;
    }

    public static class Part {
        private final String name;
        private final Object value;
        private final boolean file;

        public Part(String name, Object value, boolean file) {
            this.name = name;
            this.value = value;
            this.file = file;
        }

        public String getName() {
            return name;
        }

        public Object getValue() {
            return value;
        }

        public boolean isFile() {
            return file;
        }

        public String getStringValue() {
            return value != null ? value.toString() : "";
        }
    }
}
