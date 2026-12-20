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

package org.treblereel.gwt.rest.apt.server;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

public class EmbeddedTestServer {

    private HttpServer server;
    private int port;
    private final AtomicInteger retryCounter = new AtomicInteger(0);

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        port = server.getAddress().getPort();

        server.createContext("/api/simple", this::handleSimple);
        server.createContext("/api/users", this::handleUsers);
        server.createContext("/api/headers", this::handleHeaders);
        server.createContext("/api/content", this::handleContent);
        server.createContext("/api/echo-headers", this::handleEchoHeaders);
        server.createContext("/api/cookies", this::handleCookies);
        server.createContext("/api/retry", this::handleRetry);
        server.createContext("/api/form", this::handleForm);
        server.createContext("/api/defaults", this::handleDefaults);
        server.createContext("/api/download", this::handleDownload);
        server.createContext("/api/slow", this::handleSlow);
        server.createContext("/api/echo-bytes", this::handleEchoBytes);
        server.createContext("/api", this::handleApiRoot);

        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    public String getBaseUrl() {
        return "http://localhost:" + port;
    }

    private void handleSimple(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        URI uri = exchange.getRequestURI();
        String path = uri.getPath();
        String query = uri.getRawQuery();

        String subPath = path.substring("/api/simple".length());

        if ("GET".equals(method)) {
            if (subPath.equals("/search")) {
                Map<String, String> params = parseQuery(query);
                respond(exchange, 200, "q=" + params.get("q") + "&page=" + params.get("page"));
            } else if (subPath.equals("/count")) {
                respond(exchange, 200, "42");
            } else if (subPath.equals("/total")) {
                respond(exchange, 200, "1000000");
            } else if (subPath.startsWith("/active")) {
                respond(exchange, 200, "true");
            } else if (subPath.startsWith("/notfound")) {
                respond(exchange, 404, "");
            } else if (!subPath.isEmpty() && subPath.startsWith("/")) {
                String id = subPath.substring(1);
                respond(exchange, 200, "item-" + id);
            } else {
                respond(exchange, 404, "");
            }
        } else if ("POST".equals(method)) {
            String body = readBody(exchange);
            if (subPath.equals("/increment")) {
                int value = Integer.parseInt(body);
                respond(exchange, 200, String.valueOf(value + 1));
            } else if (subPath.equals("/toggle")) {
                boolean flag = Boolean.parseBoolean(body);
                respond(exchange, 200, String.valueOf(!flag));
            } else if (subPath.equals("/scale")) {
                double factor = Double.parseDouble(body);
                respond(exchange, 200, String.valueOf(factor * 2));
            } else {
                respond(exchange, 201, body);
            }
        } else if ("DELETE".equals(method)) {
            respond(exchange, 204, "");
        } else {
            respond(exchange, 405, "");
        }
    }

    private void handleUsers(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        URI uri = exchange.getRequestURI();
        String path = uri.getPath();
        String query = uri.getRawQuery();

        String subPath = path.substring("/api/users".length());

        if ("GET".equals(method)) {
            if (subPath.contains("/posts/")) {
                String postId = subPath.substring(subPath.lastIndexOf("/") + 1);
                if (postId.isEmpty()) {
                    respondJson(exchange, 200, "[\"post-1\",\"post-2\"]");
                    return;
                }
                respondJson(exchange, 200, "\"post-" + postId + "\"");
            } else if (subPath.contains("/posts")) {
                respondJson(exchange, 200, "[\"post-1\",\"post-2\"]");
            } else if (!subPath.isEmpty() && subPath.startsWith("/")) {
                String id = subPath.substring(1);
                String json = "{\"id\":" + id + ",\"name\":\"User" + id + "\",\"email\":\"user" + id + "@test.com\"}";
                respondJson(exchange, 200, json);
            } else {
                Map<String, String> params = parseQuery(query);
                String json = "[{\"id\":1,\"name\":\"Alice\",\"email\":\"alice@test.com\"},"
                        + "{\"id\":2,\"name\":\"Bob\",\"email\":\"bob@test.com\"}]";
                respondJson(exchange, 200, json);
            }
        } else if ("POST".equals(method)) {
            String body = readBody(exchange);
            if (subPath.contains("/posts")) {
                respond(exchange, 201, body);
            } else {
                respondJson(exchange, 200, body);
            }
        } else if ("PUT".equals(method)) {
            String body = readBody(exchange);
            respondJson(exchange, 200, body);
        } else if ("PATCH".equals(method)) {
            String body = readBody(exchange);
            respondJson(exchange, 200, body);
        } else if ("DELETE".equals(method)) {
            respond(exchange, 204, "");
        } else {
            respond(exchange, 405, "");
        }
    }

    private void handleHeaders(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String subPath = path.substring("/api/headers".length());

        if ("GET".equals(exchange.getRequestMethod())) {
            if (subPath.equals("/single")) {
                String custom = exchange.getRequestHeaders().getFirst("X-Custom");
                respondJson(exchange, 200, "\"X-Custom=" + custom + "\"");
            } else if (subPath.equals("/multiple")) {
                String first = exchange.getRequestHeaders().getFirst("X-First");
                String second = exchange.getRequestHeaders().getFirst("X-Second");
                respondJson(exchange, 200, "\"X-First=" + first + ",X-Second=" + second + "\"");
            } else if (subPath.equals("/auth")) {
                String auth = exchange.getRequestHeaders().getFirst("Authorization");
                respondJson(exchange, 200, "\"Authorization=" + auth + "\"");
            } else {
                respond(exchange, 404, "");
            }
        } else {
            respond(exchange, 405, "");
        }
    }

    private void handleContent(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String subPath = path.substring("/api/content".length());
        String method = exchange.getRequestMethod();

        if ("GET".equals(method)) {
            if (subPath.equals("/text")) {
                exchange.getResponseHeaders().set("Content-Type", "text/plain");
                respond(exchange, 200, "plain text response");
            } else if (subPath.equals("/json")) {
                respondJson(exchange, 200, "\"json response\"");
            } else {
                respond(exchange, 404, "");
            }
        } else if ("POST".equals(method)) {
            String contentType = exchange.getRequestHeaders().getFirst("Content-type");
            String accept = exchange.getRequestHeaders().getFirst("Accept");
            String body = readBody(exchange);

            String echo = "{\"body\":\"" + escapeJson(body) + "\","
                    + "\"contentType\":\"" + escapeJson(contentType != null ? contentType : "") + "\","
                    + "\"accept\":\"" + escapeJson(accept != null ? accept : "") + "\"}";

            if (subPath.equals("/text") || subPath.equals("/json") || subPath.equals("/form")) {
                respondJson(exchange, 200, echo);
            } else {
                respond(exchange, 404, "");
            }
        } else {
            respond(exchange, 405, "");
        }
    }

    private void handleEchoHeaders(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "");
            return;
        }
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, java.util.List<String>> entry
                : exchange.getRequestHeaders().entrySet()) {
            if (!first) {
                json.append(",");
            }
            json.append("\"").append(escapeJson(entry.getKey())).append("\":\"")
                    .append(escapeJson(entry.getValue().get(0))).append("\"");
            first = false;
        }
        json.append("}");
        respondJson(exchange, 200, json.toString());
    }

    private void handleCookies(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String subPath = path.substring("/api/cookies".length());

        if (!"GET".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "");
            return;
        }

        String cookieHeader = exchange.getRequestHeaders().getFirst("Cookie");
        if (subPath.equals("/session") || subPath.equals("/prefs")) {
            respondJson(exchange, 200, "\"" + escapeJson(cookieHeader) + "\"");
        } else {
            respond(exchange, 404, "");
        }
    }

    private void handleRetry(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "");
            return;
        }

        int count = retryCounter.incrementAndGet();
        if (count <= 2) {
            respond(exchange, 503, "Service Unavailable");
        } else {
            respond(exchange, 200, "recovered");
        }
    }

    private void handleForm(HttpExchange exchange) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "");
            return;
        }
        String contentType = exchange.getRequestHeaders().getFirst("Content-type");
        String body = readBody(exchange);
        Map<String, String> params = parseQuery(body);
        String json = "{\"username\":\"" + escapeJson(params.getOrDefault("username", ""))
                + "\",\"password\":\"" + escapeJson(params.getOrDefault("password", ""))
                + "\",\"contentType\":\"" + escapeJson(contentType != null ? contentType : "")
                + "\"}";
        respondJson(exchange, 200, json);
    }

    private void handleDefaults(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            respond(exchange, 405, "");
            return;
        }
        String query = exchange.getRequestURI().getRawQuery();
        Map<String, String> params = parseQuery(query);
        String json = "{\"q\":\"" + escapeJson(params.getOrDefault("q", ""))
                + "\",\"page\":\"" + escapeJson(params.getOrDefault("page", ""))
                + "\",\"size\":\"" + escapeJson(params.getOrDefault("size", ""))
                + "\"}";
        respondJson(exchange, 200, json);
    }

    private void handleApiRoot(HttpExchange exchange) throws IOException {
        if ("GET".equals(exchange.getRequestMethod())) {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/api") || path.equals("/api/")) {
                respondJson(exchange, 200, "\"api-root\"");
            } else {
                respond(exchange, 404, "");
            }
        } else {
            respond(exchange, 405, "");
        }
    }

    public void resetRetryCounter() {
        retryCounter.set(0);
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes("UTF-8");
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
        exchange.close();
    }

    /** Every byte value, so that a test sees that no byte was read as text. */
    public static byte[] downloadContent() {
        byte[] bytes = new byte[256];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) i;
        }
        return bytes;
    }

    private void handleDownload(HttpExchange exchange) throws IOException {
        String name = exchange.getRequestURI().getPath().substring("/api/download/".length());
        if (name.equals("missing.bin")) {
            respond(exchange, 404, "no such file: " + name);
            return;
        }
        byte[] bytes = name.equals("empty.bin") ? new byte[0] : downloadContent();
        exchange.getResponseHeaders().set("Content-Type", "application/octet-stream");
        exchange.getResponseHeaders().set("Content-Disposition",
                "attachment; filename=\"" + name + "\"");
        exchange.sendResponseHeaders(200, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
        exchange.close();
    }

    /** Answers with the bytes it received, in hexadecimal, and the content type. */
    private void handleEchoBytes(HttpExchange exchange) throws IOException {
        byte[] bytes;
        try (InputStream is = exchange.getRequestBody()) {
            bytes = is.readAllBytes();
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : bytes) {
            hex.append(String.format("%02x", b));
        }
        respond(exchange, 200, exchange.getRequestHeaders().getFirst("Content-Type") + " " + hex);
    }

    /** Answers after a second, for a client that gives up before. */
    private void handleSlow(HttpExchange exchange) throws IOException {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        respond(exchange, 200, "late");
    }

    private void respondJson(HttpExchange exchange, int status, String body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        respond(exchange, status, body);
    }

    private String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            ByteArrayOutputStream result = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int length;
            while ((length = is.read(buffer)) != -1) {
                result.write(buffer, 0, length);
            }
            return result.toString("UTF-8");
        }
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null || query.isEmpty()) {
            return params;
        }
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                try {
                    String key = URLDecoder.decode(pair.substring(0, eq), "UTF-8");
                    String val = URLDecoder.decode(pair.substring(eq + 1), "UTF-8");
                    params.put(key, val);
                } catch (Exception e) {
                    params.put(pair.substring(0, eq), pair.substring(eq + 1));
                }
            }
        }
        return params;
    }
}
