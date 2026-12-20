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

import org.treblereel.gwt.rest.client.RestResponse;
import org.treblereel.gwt.rest.client.transport.ResponseType;

public interface ResponseHandler<R> {
    R deserialize(String body);
    boolean isVoid();

    /** Turns a successful response into the result; by default, from its text body. */
    default R deserialize(RestResponse response) {
        return deserialize(response.getBody());
    }

    /** How the transport must read the body of a successful response. */
    default ResponseType responseType() {
        return ResponseType.TEXT;
    }
}
