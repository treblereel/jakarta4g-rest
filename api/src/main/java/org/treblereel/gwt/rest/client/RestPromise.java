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

package org.treblereel.gwt.rest.client;

import java.util.function.Consumer;

public class RestPromise<T> {

    private T value;
    private Throwable error;
    private boolean resolved;
    private boolean rejected;
    private Consumer<T> thenCallback;
    private Consumer<Throwable> catchCallback;

    public RestPromise<T> then(Consumer<T> callback) {
        this.thenCallback = callback;
        if (resolved) {
            callback.accept(value);
        }
        return this;
    }

    public RestPromise<T> catchError(Consumer<Throwable> callback) {
        this.catchCallback = callback;
        if (rejected) {
            callback.accept(error);
        }
        return this;
    }

    public void resolve(T value) {
        this.value = value;
        this.resolved = true;
        if (thenCallback != null) {
            thenCallback.accept(value);
        }
    }

    public void reject(Throwable error) {
        this.error = error;
        this.rejected = true;
        if (catchCallback != null) {
            catchCallback.accept(error);
        }
    }
}
