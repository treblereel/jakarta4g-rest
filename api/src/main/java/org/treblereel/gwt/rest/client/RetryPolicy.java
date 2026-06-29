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

import java.util.function.Supplier;

public class RetryPolicy {

    @FunctionalInterface
    public interface RetryCondition {
        boolean shouldRetry(RestResponse response, Throwable error, int attempt);
    }

    private final int maxRetries;
    private final int delayMs;
    private final boolean exponentialBackoff;
    private final RetryCondition condition;

    private RetryPolicy(int maxRetries, int delayMs, boolean exponentialBackoff,
            RetryCondition condition) {
        this.maxRetries = maxRetries;
        this.delayMs = delayMs;
        this.exponentialBackoff = exponentialBackoff;
        this.condition = condition;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public int getDelayMs() {
        return delayMs;
    }

    public boolean isExponentialBackoff() {
        return exponentialBackoff;
    }

    public int getDelayForAttempt(int attempt) {
        if (exponentialBackoff) {
            return delayMs * (1 << (attempt - 1));
        }
        return delayMs;
    }

    public boolean shouldRetry(RestResponse response, Throwable error, int attempt) {
        if (attempt > maxRetries) {
            return false;
        }
        return condition.shouldRetry(response, error, attempt);
    }

    public static RetryPolicy defaultPolicy() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private int maxRetries = 3;
        private int delayMs = 1000;
        private boolean exponentialBackoff = false;
        private RetryCondition condition = DEFAULT_CONDITION;

        private Builder() {
        }

        public Builder maxRetries(int maxRetries) {
            this.maxRetries = maxRetries;
            return this;
        }

        public Builder delayMs(int delayMs) {
            this.delayMs = delayMs;
            return this;
        }

        public Builder exponentialBackoff(boolean enabled) {
            this.exponentialBackoff = enabled;
            return this;
        }

        public Builder condition(RetryCondition condition) {
            this.condition = condition;
            return this;
        }

        public RetryPolicy build() {
            return new RetryPolicy(maxRetries, delayMs, exponentialBackoff, condition);
        }
    }

    private static final RetryCondition DEFAULT_CONDITION = (response, error, attempt) -> {
        if (error != null) {
            return true;
        }
        if (response != null) {
            int status = response.getStatusCode();
            return status == 429 || status == 502 || status == 503 || status == 504;
        }
        return false;
    };
}
