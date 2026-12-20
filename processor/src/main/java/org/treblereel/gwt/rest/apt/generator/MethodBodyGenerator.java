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

package org.treblereel.gwt.rest.apt.generator;

import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;

import org.treblereel.gwt.rest.apt.definition.ParamType;
import org.treblereel.gwt.rest.apt.definition.RestMethodDefinition;
import org.treblereel.gwt.rest.apt.definition.RestParamDefinition;

import jakarta.ws.rs.core.MediaType;

public class MethodBodyGenerator {

    /** The content type of a {@code byte[]} body when the method declares none. */
    private static final String OCTET_STREAM = "application/octet-stream";

    private final MapperRefResolver mapperResolver = new MapperRefResolver();

    public String generate(RestMethodDefinition method, String basePath) {
        boolean isMultipart = "multipart/form-data".equals(method.getConsumes());
        if (isMultipart) {
            return generateMultipart(method, basePath);
        }

        StringBuilder sb = new StringBuilder();

        String fullPath = combinePaths(basePath, method.getPath());

        sb.append("java.util.Map<String, String> _pathParams = new java.util.LinkedHashMap<>();\n");
        sb.append("java.util.Map<String, String> _queryParams = new java.util.LinkedHashMap<>();\n");
        sb.append("java.util.Map<String, String> _headerParams = new java.util.LinkedHashMap<>();\n");
        sb.append("java.util.Map<String, String> _formParams = new java.util.LinkedHashMap<>();\n");
        sb.append("String _body = null;\n");
        boolean hasRawBody = hasRawBody(method);
        if (hasRawBody) {
            sb.append("Object _rawBody = null;\n");
        }

        for (RestParamDefinition param : method.getParams()) {
            generateParamBinding(sb, param);
        }

        boolean hasFormParams = method.getParams().stream()
                .anyMatch(p -> p.getParamType() == ParamType.FORM);
        if (hasFormParams) {
            sb.append("_body = org.treblereel.gwt.rest.client.proxy.FormBodyEncoder.encode(_formParams);\n");
        }

        if (method.getConsumes() != null) {
            sb.append("_headerParams.put(\"Content-Type\", \"")
                    .append(method.getConsumes()).append("\");\n");
        } else if (hasFormParams) {
            sb.append("_headerParams.put(\"Content-Type\", \"")
                    .append(MediaType.APPLICATION_FORM_URLENCODED).append("\");\n");
        } else if (hasRawBody) {
            sb.append("_headerParams.put(\"Content-Type\", \"")
                    .append(OCTET_STREAM).append("\");\n");
        }

        generateAccept(sb, method);

        sb.append("String _url = org.treblereel.gwt.rest.client.proxy.UrlBuilder.resolvePathParams(\"")
                .append(fullPath).append("\", _pathParams);\n");

        sb.append("doSend(\"").append(method.getHttpMethod())
                .append("\", _url, _headerParams, _queryParams, _body, ")
                .append(hasRawBody ? "_rawBody, " : "");

        generateResponseHandler(sb, method);

        sb.append(");\n");

        generateReturnStatement(sb, method);

        return sb.toString();
    }

    private String generateMultipart(RestMethodDefinition method, String basePath) {
        StringBuilder sb = new StringBuilder();
        String fullPath = combinePaths(basePath, method.getPath());

        sb.append("java.util.Map<String, String> _pathParams = new java.util.LinkedHashMap<>();\n");
        sb.append("java.util.Map<String, String> _queryParams = new java.util.LinkedHashMap<>();\n");
        sb.append("java.util.Map<String, String> _headerParams = new java.util.LinkedHashMap<>();\n");
        sb.append("org.treblereel.gwt.rest.client.proxy.MultipartBody _multipart = ")
                .append("new org.treblereel.gwt.rest.client.proxy.MultipartBody();\n");

        for (RestParamDefinition param : method.getParams()) {
            switch (param.getParamType()) {
                case PATH:
                    sb.append("_pathParams.put(\"").append(param.getName())
                            .append("\", String.valueOf(").append(param.getParameterName())
                            .append("));\n");
                    break;
                case QUERY:
                    generateQueryParamBinding(sb, param);
                    break;
                case HEADER:
                    generateHeaderParamBinding(sb, param);
                    break;
                case FORM:
                    if (mapperResolver.isBinary(param.getType())) {
                        // A file goes as it is, not as the text of its toString().
                        sb.append("_multipart.addFile(\"").append(param.getName())
                                .append("\", ").append(param.getParameterName()).append(");\n");
                    } else {
                        sb.append("_multipart.addField(\"").append(param.getName())
                                .append("\", String.valueOf(").append(param.getParameterName())
                                .append("));\n");
                    }
                    break;
                case BODY:
                    sb.append("_multipart.addField(\"body\", String.valueOf(")
                            .append(param.getParameterName()).append("));\n");
                    break;
                default:
                    break;
            }
        }

        generateAccept(sb, method);

        sb.append("String _url = org.treblereel.gwt.rest.client.proxy.UrlBuilder.resolvePathParams(\"")
                .append(fullPath).append("\", _pathParams);\n");

        sb.append("doSendMultipart(\"").append(method.getHttpMethod())
                .append("\", _url, _headerParams, _queryParams, _multipart, ");

        generateResponseHandler(sb, method);
        sb.append(");\n");

        generateReturnStatement(sb, method);
        return sb.toString();
    }

    private void generateQueryParamBinding(StringBuilder sb, RestParamDefinition param) {
        String varName = param.getParameterName();
        boolean primitive = mapperResolver.isPrimitive(param.getType());
        if (primitive) {
            sb.append("_queryParams.put(\"").append(param.getName())
                    .append("\", String.valueOf(").append(varName).append("));\n");
        } else {
            sb.append("if (").append(varName).append(" != null) {\n");
            sb.append("  _queryParams.put(\"").append(param.getName())
                    .append("\", String.valueOf(").append(varName).append("));\n");
            sb.append("}\n");
        }
    }

    private void generateHeaderParamBinding(StringBuilder sb, RestParamDefinition param) {
        String varName = param.getParameterName();
        boolean primitive = mapperResolver.isPrimitive(param.getType());
        if (primitive) {
            sb.append("_headerParams.put(\"").append(param.getName())
                    .append("\", String.valueOf(").append(varName).append("));\n");
        } else {
            sb.append("if (").append(varName).append(" != null) {\n");
            sb.append("  _headerParams.put(\"").append(param.getName())
                    .append("\", String.valueOf(").append(varName).append("));\n");
            sb.append("}\n");
        }
    }

    private void generateParamBinding(StringBuilder sb, RestParamDefinition param) {
        String varName = param.getParameterName();
        boolean primitive = mapperResolver.isPrimitive(param.getType());

        switch (param.getParamType()) {
            case PATH:
                sb.append("_pathParams.put(\"").append(param.getName())
                        .append("\", String.valueOf(").append(varName).append("));\n");
                break;
            case QUERY:
                if (primitive) {
                    sb.append("_queryParams.put(\"").append(param.getName())
                            .append("\", String.valueOf(").append(varName).append("));\n");
                } else if (param.hasDefaultValue()) {
                    sb.append("_queryParams.put(\"").append(param.getName())
                            .append("\", ").append(varName).append(" != null ? String.valueOf(")
                            .append(varName).append(") : \"").append(param.getDefaultValue()).append("\");\n");
                } else {
                    sb.append("if (").append(varName).append(" != null) {\n");
                    sb.append("  _queryParams.put(\"").append(param.getName())
                            .append("\", String.valueOf(").append(varName).append("));\n");
                    sb.append("}\n");
                }
                break;
            case HEADER:
                if (primitive) {
                    sb.append("_headerParams.put(\"").append(param.getName())
                            .append("\", String.valueOf(").append(varName).append("));\n");
                } else {
                    sb.append("if (").append(varName).append(" != null) {\n");
                    sb.append("  _headerParams.put(\"").append(param.getName())
                            .append("\", String.valueOf(").append(varName).append("));\n");
                    sb.append("}\n");
                }
                break;
            case FORM:
                if (primitive) {
                    sb.append("_formParams.put(\"").append(param.getName())
                            .append("\", String.valueOf(").append(varName).append("));\n");
                } else {
                    sb.append("if (").append(varName).append(" != null) {\n");
                    sb.append("  _formParams.put(\"").append(param.getName())
                            .append("\", String.valueOf(").append(varName).append("));\n");
                    sb.append("}\n");
                }
                break;
            case COOKIE:
                if (primitive) {
                    sb.append("_headerParams.put(\"Cookie\", \"")
                            .append(param.getName()).append("=\" + String.valueOf(")
                            .append(varName).append("));\n");
                } else {
                    sb.append("if (").append(varName).append(" != null) {\n");
                    sb.append("  _headerParams.put(\"Cookie\", \"")
                            .append(param.getName()).append("=\" + String.valueOf(")
                            .append(varName).append("));\n");
                    sb.append("}\n");
                }
                break;
            case BODY:
                generateBodySerialization(sb, param);
                break;
            case BEAN:
                break;
        }
    }

    private void generateBodySerialization(StringBuilder sb, RestParamDefinition param) {
        String varName = param.getParameterName();
        if (mapperResolver.isBinary(param.getType())) {
            // Sent as it is: the transport turns the bytes into the request body.
            sb.append("_rawBody = ").append(varName).append(";\n");
        } else if (mapperResolver.isString(param.getType())) {
            sb.append("_body = ").append(varName).append(";\n");
        } else if (mapperResolver.isList(param.getType())) {
            sb.append("if (").append(varName).append(" != null) {\n");
            sb.append("  _body = new org.treblereel.gwt.rest.client.mapper.ListMapper<>(")
                    .append(mapperResolver.resolveListElementMapperRef(param.getType()))
                    .append(").toJSON(").append(varName).append(");\n");
            sb.append("}\n");
        } else if (mapperResolver.needsMapper(param.getType())) {
            String mapperRef = mapperResolver.resolveMapperRef(param.getType());
            if (mapperRef != null) {
                sb.append("if (").append(varName).append(" != null) {\n");
                sb.append("  _body = ").append(mapperRef)
                        .append(".toJSON(").append(varName).append(");\n");
                sb.append("}\n");
            }
        } else {
            sb.append("_body = String.valueOf(").append(varName).append(");\n");
        }
    }

    /**
     * The Accept header: from {@code @Produces}, or any type for a method that downloads a file
     * and declares none.
     */
    private void generateAccept(StringBuilder sb, RestMethodDefinition method) {
        String accept = method.getProduces();
        if (accept == null && !method.isVoidReturn()
                && mapperResolver.isBinary(method.getEffectiveReturnType())) {
            accept = MediaType.WILDCARD;
        }
        if (accept != null) {
            sb.append("_headerParams.put(\"Accept\", \"").append(accept).append("\");\n");
        }
    }

    /**
     * Whether the method sends binary content as its body, such as a file: a {@code byte[]}.
     */
    private boolean hasRawBody(RestMethodDefinition method) {
        return method.getParams().stream()
                .anyMatch(p -> p.getParamType() == ParamType.BODY
                        && mapperResolver.isBinary(p.getType()));
    }

    private void generateResponseHandler(StringBuilder sb, RestMethodDefinition method) {
        TypeMirror effectiveReturn = method.getEffectiveReturnType();
        if (method.isVoidReturn()) {
            sb.append("new org.treblereel.gwt.rest.client.proxy.ResponseHandler<Void>() {\n");
            sb.append("  @Override public Void deserialize(String body) { return null; }\n");
            sb.append("  @Override public boolean isVoid() { return true; }\n");
            sb.append("}");
        } else if (mapperResolver.isBinary(effectiveReturn)) {
            generateBinaryResponseHandler(sb, effectiveReturn);
        } else if (mapperResolver.isString(effectiveReturn)) {
            sb.append("new org.treblereel.gwt.rest.client.proxy.ResponseHandler<String>() {\n");
            sb.append("  @Override public String deserialize(String body) { return body; }\n");
            sb.append("  @Override public boolean isVoid() { return false; }\n");
            sb.append("}");
        } else if (mapperResolver.isList(effectiveReturn)) {
            String elementMapper = mapperResolver.resolveListElementMapperRef(effectiveReturn);
            if (elementMapper != null) {
                sb.append("new org.treblereel.gwt.rest.client.proxy.ResponseHandler<")
                        .append(effectiveReturn).append(">() {\n");
                sb.append("  @Override public ").append(effectiveReturn)
                        .append(" deserialize(String body) {\n");
                sb.append("    return new org.treblereel.gwt.rest.client.mapper.ListMapper<>(")
                        .append(elementMapper).append(").fromJSON(body);\n");
                sb.append("  }\n");
                sb.append("  @Override public boolean isVoid() { return false; }\n");
                sb.append("}");
            }
        } else if (mapperResolver.needsMapper(effectiveReturn)) {
            String mapperRef = mapperResolver.resolveMapperRef(effectiveReturn);
            sb.append("new org.treblereel.gwt.rest.client.proxy.ResponseHandler<")
                    .append(effectiveReturn).append(">() {\n");
            sb.append("  @Override public ").append(effectiveReturn)
                    .append(" deserialize(String body) {\n");
            sb.append("    return ").append(mapperRef).append(".fromJSON(body);\n");
            sb.append("  }\n");
            sb.append("  @Override public boolean isVoid() { return false; }\n");
            sb.append("}");
        } else if (mapperResolver.isPrimitive(effectiveReturn)
                || mapperResolver.isBoxedPrimitive(effectiveReturn)) {
            generatePrimitiveResponseHandler(sb, effectiveReturn);
        } else {
            sb.append("new org.treblereel.gwt.rest.client.proxy.ResponseHandler<")
                    .append(effectiveReturn).append(">() {\n");
            sb.append("  @Override public ").append(effectiveReturn)
                    .append(" deserialize(String body) { return null; }\n");
            sb.append("  @Override public boolean isVoid() { return false; }\n");
            sb.append("}");
        }
    }

    /**
     * A handler for a downloaded file: the transport reads the body as bytes, and the handler
     * returns them without reading them as text.
     */
    private void generateBinaryResponseHandler(StringBuilder sb, TypeMirror returnType) {
        String type = returnType.toString();
        String responseType = "BINARY";
        String result = "org.treblereel.gwt.rest.client.proxy.BinaryBodies.toBytes(response)";
        sb.append("new org.treblereel.gwt.rest.client.proxy.ResponseHandler<")
                .append(type).append(">() {\n");
        sb.append("  @Override public ").append(type)
                .append(" deserialize(String body) { return null; }\n");
        sb.append("  @Override public ").append(type)
                .append(" deserialize(org.treblereel.gwt.rest.client.RestResponse response) {\n");
        sb.append("    return ").append(result).append(";\n");
        sb.append("  }\n");
        sb.append("  @Override public org.treblereel.gwt.rest.client.transport.ResponseType")
                .append(" responseType() {\n");
        sb.append("    return org.treblereel.gwt.rest.client.transport.ResponseType.")
                .append(responseType).append(";\n");
        sb.append("  }\n");
        sb.append("  @Override public boolean isVoid() { return false; }\n");
        sb.append("}");
    }

    private void generatePrimitiveResponseHandler(StringBuilder sb, TypeMirror returnType) {
        String typeName = returnType.toString();
        String boxed = toBoxed(typeName);
        String parseExpr = parseExpression(typeName);

        sb.append("new org.treblereel.gwt.rest.client.proxy.ResponseHandler<")
                .append(boxed).append(">() {\n");
        sb.append("  @Override public ").append(boxed)
                .append(" deserialize(String body) {\n");
        sb.append("    return ").append(parseExpr).append(";\n");
        sb.append("  }\n");
        sb.append("  @Override public boolean isVoid() { return false; }\n");
        sb.append("}");
    }

    private String toBoxed(String typeName) {
        switch (typeName) {
            case "int": return "Integer";
            case "long": return "Long";
            case "double": return "Double";
            case "float": return "Float";
            case "boolean": return "Boolean";
            case "short": return "Short";
            case "byte": return "Byte";
            case "char": return "Character";
            default: return typeName;
        }
    }

    private String parseExpression(String typeName) {
        switch (typeName) {
            case "int":
            case "java.lang.Integer":
                return "Integer.parseInt(body.trim())";
            case "long":
            case "java.lang.Long":
                return "Long.parseLong(body.trim())";
            case "double":
            case "java.lang.Double":
                return "Double.parseDouble(body.trim())";
            case "float":
            case "java.lang.Float":
                return "Float.parseFloat(body.trim())";
            case "boolean":
            case "java.lang.Boolean":
                return "Boolean.parseBoolean(body.trim())";
            case "short":
            case "java.lang.Short":
                return "Short.parseShort(body.trim())";
            case "byte":
            case "java.lang.Byte":
                return "Byte.parseByte(body.trim())";
            case "char":
            case "java.lang.Character":
                return "body.trim().charAt(0)";
            default:
                return "null";
        }
    }

    public String generatePromise(RestMethodDefinition method, String basePath) {
        StringBuilder sb = new StringBuilder();
        String fullPath = combinePaths(basePath, method.getPath());

        sb.append("java.util.Map<String, String> _pathParams = new java.util.LinkedHashMap<>();\n");
        sb.append("java.util.Map<String, String> _queryParams = new java.util.LinkedHashMap<>();\n");
        sb.append("java.util.Map<String, String> _headerParams = new java.util.LinkedHashMap<>();\n");
        sb.append("java.util.Map<String, String> _formParams = new java.util.LinkedHashMap<>();\n");
        sb.append("String _body = null;\n");
        boolean hasRawBody = hasRawBody(method);
        if (hasRawBody) {
            sb.append("Object _rawBody = null;\n");
        }

        for (RestParamDefinition param : method.getParams()) {
            generateParamBinding(sb, param);
        }

        boolean hasFormParams = method.getParams().stream()
                .anyMatch(p -> p.getParamType() == ParamType.FORM);
        if (hasFormParams) {
            sb.append("_body = org.treblereel.gwt.rest.client.proxy.FormBodyEncoder.encode(_formParams);\n");
        }

        if (method.getConsumes() != null) {
            sb.append("_headerParams.put(\"Content-Type\", \"")
                    .append(method.getConsumes()).append("\");\n");
        } else if (hasFormParams) {
            sb.append("_headerParams.put(\"Content-Type\", \"")
                    .append(MediaType.APPLICATION_FORM_URLENCODED).append("\");\n");
        } else if (hasRawBody) {
            sb.append("_headerParams.put(\"Content-Type\", \"")
                    .append(OCTET_STREAM).append("\");\n");
        }

        generateAccept(sb, method);

        sb.append("String _url = org.treblereel.gwt.rest.client.proxy.UrlBuilder.resolvePathParams(\"")
                .append(fullPath).append("\", _pathParams);\n");

        sb.append("return doSendWithPromise(\"").append(method.getHttpMethod())
                .append("\", _url, _headerParams, _queryParams, _body, ")
                .append(hasRawBody ? "_rawBody, " : "");
        generateResponseHandler(sb, method);
        sb.append(");\n");

        return sb.toString();
    }

    public String generateSubResourceLocator(RestMethodDefinition method, String basePath) {
        StringBuilder sb = new StringBuilder();
        String fullPath = combinePaths(basePath, method.getPath());

        sb.append("java.util.Map<String, String> _pathParams = new java.util.LinkedHashMap<>();\n");

        for (RestParamDefinition param : method.getParams()) {
            if (param.getParamType() == ParamType.PATH) {
                sb.append("_pathParams.put(\"").append(param.getName())
                        .append("\", String.valueOf(").append(param.getParameterName())
                        .append("));\n");
            }
        }

        sb.append("String _subPath = org.treblereel.gwt.rest.client.proxy.UrlBuilder.resolvePathParams(\"")
                .append(fullPath).append("\", _pathParams);\n");

        String returnTypeName = method.getReturnType().toString();
        sb.append("return new ").append(returnTypeName).append("_RestCaller(")
                .append("getConfig().withBaseUrl(org.treblereel.gwt.rest.client.proxy.UrlBuilder.combinePaths(getConfig().getBaseUrl(), _subPath)));\n");

        return sb.toString();
    }

    public String promiseReturnType(RestMethodDefinition method) {
        if (method.isPromiseReturn()) {
            return method.getReturnType().toString();
        }
        if (method.isVoidReturn()) {
            return "org.treblereel.gwt.rest.client.RestPromise<Void>";
        }
        String returnType = method.getReturnType().toString();
        String boxed = toBoxed(returnType);
        if (boxed.equals(returnType)) {
            return "org.treblereel.gwt.rest.client.RestPromise<" + returnType + ">";
        }
        return "org.treblereel.gwt.rest.client.RestPromise<" + boxed + ">";
    }

    private void generateReturnStatement(StringBuilder sb, RestMethodDefinition method) {
        if (method.getReturnType().getKind() == TypeKind.VOID) {
            return;
        }
        String returnType = method.getReturnType().toString();
        switch (returnType) {
            case "boolean":
                sb.append("return false;\n");
                break;
            case "int":
            case "long":
            case "short":
            case "byte":
            case "float":
            case "double":
                sb.append("return 0;\n");
                break;
            case "char":
                sb.append("return '\\0';\n");
                break;
            default:
                sb.append("return null;\n");
                break;
        }
    }

    private String combinePaths(String base, String method) {
        if (base == null) {
            base = "";
        }
        if (method == null || method.isEmpty()) {
            return base;
        }
        if (base.endsWith("/") && method.startsWith("/")) {
            return base + method.substring(1);
        }
        if (!base.endsWith("/") && !method.startsWith("/")) {
            return base + "/" + method;
        }
        return base + method;
    }
}
