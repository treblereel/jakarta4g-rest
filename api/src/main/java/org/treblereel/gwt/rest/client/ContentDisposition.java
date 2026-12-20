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

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Reads the {@code Content-Disposition} header of a response, as RFC 6266 describes it: the
 * name of a downloaded file. Plain Java, so that it works on the JVM, in J2CL and in GWT2.
 */
public final class ContentDisposition {

    private static final String HEADER = "Content-Disposition";

    private ContentDisposition() {
    }

    /**
     * The name of the file the response carries, or null if it names none. An extended
     * {@code filename*=UTF-8''...} wins over a plain {@code filename=...}, as the RFC says.
     */
    public static String fileName(RestResponse response) {
        String value = header(response.getHeaders());
        return value == null ? null : fileName(value);
    }

    /** The file name of a {@code Content-Disposition} value, or null if it names none. */
    public static String fileName(String headerValue) {
        String plain = null;
        String extended = null;
        for (String parameter : splitParameters(headerValue)) {
            int equals = parameter.indexOf('=');
            if (equals < 0) {
                continue;
            }
            String name = parameter.substring(0, equals).trim().toLowerCase();
            String value = parameter.substring(equals + 1).trim();
            if (name.equals("filename*")) {
                extended = decodeExtended(value);
            } else if (name.equals("filename")) {
                plain = unquote(value);
            }
        }
        String result = extended != null ? extended : plain;
        return result == null || result.isEmpty() ? null : result;
    }

    private static String header(Map<String, String> headers) {
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if (HEADER.equalsIgnoreCase(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    /** The parameters, split at the semicolons that are not inside quotes. */
    private static java.util.List<String> splitParameters(String value) {
        java.util.List<String> parameters = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' && quoted && i + 1 < value.length()) {
                current.append(c).append(value.charAt(++i));
            } else if (c == '"') {
                quoted = !quoted;
                current.append(c);
            } else if (c == ';' && !quoted) {
                parameters.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        parameters.add(current.toString());
        return parameters;
    }

    private static String unquote(String value) {
        if (value.length() < 2 || value.charAt(0) != '"' || value.charAt(value.length() - 1) != '"') {
            return value;
        }
        StringBuilder result = new StringBuilder();
        for (int i = 1; i < value.length() - 1; i++) {
            char c = value.charAt(i);
            if (c == '\\' && i + 1 < value.length() - 1) {
                c = value.charAt(++i);
            }
            result.append(c);
        }
        return result.toString();
    }

    /** {@code charset'language'percent-encoded}, of which only UTF-8 and ISO-8859-1 are read. */
    private static String decodeExtended(String value) {
        int first = value.indexOf('\'');
        int second = first < 0 ? -1 : value.indexOf('\'', first + 1);
        if (second < 0) {
            return null;
        }
        String charset = value.substring(0, first).trim();
        String encoded = value.substring(second + 1);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        for (int i = 0; i < encoded.length(); i++) {
            char c = encoded.charAt(i);
            if (c == '%' && i + 2 < encoded.length()) {
                int high = Character.digit(encoded.charAt(i + 1), 16);
                int low = Character.digit(encoded.charAt(i + 2), 16);
                if (high < 0 || low < 0) {
                    return null;
                }
                bytes.write(high * 16 + low);
                i += 2;
            } else if (c == '%') {
                return null;
            } else {
                bytes.write(c);
            }
        }
        if (charset.equalsIgnoreCase("UTF-8")) {
            return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        }
        if (charset.equalsIgnoreCase("ISO-8859-1")) {
            return new String(bytes.toByteArray(), StandardCharsets.ISO_8859_1);
        }
        return null;
    }
}
