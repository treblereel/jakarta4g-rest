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

package org.treblereel.gwt.rest.apt.mock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.treblereel.gwt.rest.client.RestResponse;
import org.treblereel.gwt.rest.client.transport.RestRequest;
import org.treblereel.gwt.rest.client.transport.RestTransport;
import org.treblereel.gwt.rest.client.transport.TransportCallback;

public class MockTransport implements RestTransport {

    private RestRequest lastRequest;
    private RestResponse cannedResponse;
    private Throwable cannedError;
    private int callCount;
    private final List<Object> responseSequence = new ArrayList<>();
    private final List<Map<String, String>> capturedHeaders = new ArrayList<>();
    private int sequenceIndex;

    public void setResponse(int status, String body) {
        this.cannedResponse = new RestResponse(status, "OK", body, Collections.emptyMap());
        this.cannedError = null;
    }

    public void setResponse(int status, String statusText, String body) {
        this.cannedResponse = new RestResponse(status, statusText, body, Collections.emptyMap());
        this.cannedError = null;
    }

    public void setResponse(int status, String statusText, String body,
            Map<String, String> headers) {
        this.cannedResponse = new RestResponse(status, statusText, body, headers);
        this.cannedError = null;
    }

    /** A successful response whose body was read as bytes, as for a downloaded file. */
    public void setBinaryResponse(int status, byte[] body, Map<String, String> headers) {
        this.cannedResponse = new RestResponse(status, "OK", null, headers,
                java.nio.ByteBuffer.wrap(body));
        this.cannedError = null;
    }

    public void setError(Throwable error) {
        this.cannedError = error;
        this.cannedResponse = null;
    }

    public void addSequenceResponse(int status, String body) {
        responseSequence.add(new RestResponse(status, "OK", body, Collections.emptyMap()));
    }

    public void addSequenceResponse(int status, String statusText, String body) {
        responseSequence.add(new RestResponse(status, statusText, body, Collections.emptyMap()));
    }

    public void addSequenceError(Throwable error) {
        responseSequence.add(error);
    }

    public RestRequest getLastRequest() {
        return lastRequest;
    }

    public int getCallCount() {
        return callCount;
    }

    public List<Map<String, String>> getCapturedHeaders() {
        return capturedHeaders;
    }

    @Override
    public void send(RestRequest request, TransportCallback callback) {
        this.lastRequest = request;
        this.callCount++;
        this.capturedHeaders.add(new LinkedHashMap<>(request.getHeaders()));

        if (!responseSequence.isEmpty()) {
            if (sequenceIndex < responseSequence.size()) {
                Object item = responseSequence.get(sequenceIndex++);
                if (item instanceof Throwable) {
                    callback.onError((Throwable) item);
                } else {
                    callback.onSuccess((RestResponse) item);
                }
            }
            return;
        }

        if (cannedError != null) {
            callback.onError(cannedError);
        } else if (cannedResponse != null) {
            callback.onSuccess(cannedResponse);
        }
    }
}
