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
package org.treblereel.gwt.rest.client.transport;

/** How a transport reads the body of a successful response. */
public enum ResponseType {

    /** As text, in {@link org.treblereel.gwt.rest.client.RestResponse#getBody()}. */
    TEXT,

    /**
     * As bytes: {@link org.treblereel.gwt.rest.client.RestResponse#getRawBody()} is a
     * {@link java.nio.ByteBuffer}. Every transport supports it, on the JVM and in the browser.
     */
    BINARY,

    /**
     * As a browser {@code Blob}: {@link org.treblereel.gwt.rest.client.RestResponse#getRawBody()}
     * is an {@code elemental2.dom.Blob}. Only a browser transport supports it.
     */
    BLOB
}
