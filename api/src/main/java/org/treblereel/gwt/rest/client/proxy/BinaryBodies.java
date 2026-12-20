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

import java.nio.ByteBuffer;

import org.treblereel.gwt.rest.client.RestResponse;

/** Turns the binary body of a response into what a generated method returns. */
public final class BinaryBodies {

    private BinaryBodies() {
    }

    /** The body as a buffer, or an empty one if the response has none. */
    public static ByteBuffer toByteBuffer(RestResponse response) {
        Object raw = response.getRawBody();
        if (raw == null) {
            return ByteBuffer.allocate(0);
        }
        if (raw instanceof ByteBuffer) {
            return (ByteBuffer) raw;
        }
        throw new IllegalStateException("The transport did not read the body as bytes");
    }

    /** A copy of the remaining bytes of the body; the buffer itself is not moved. */
    public static byte[] toBytes(RestResponse response) {
        ByteBuffer buffer = toByteBuffer(response).duplicate();
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        return bytes;
    }
}
