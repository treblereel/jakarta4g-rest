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

package org.treblereel.gwt.rest.apt.parser;

import java.lang.annotation.Annotation;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;

import org.treblereel.gwt.rest.apt.definition.RestMethodDefinition;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HEAD;
import jakarta.ws.rs.OPTIONS;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;

public class MethodParser {

    private static final Map<Class<? extends Annotation>, String> HTTP_METHODS = new LinkedHashMap<>();

    static {
        HTTP_METHODS.put(GET.class, "GET");
        HTTP_METHODS.put(POST.class, "POST");
        HTTP_METHODS.put(PUT.class, "PUT");
        HTTP_METHODS.put(DELETE.class, "DELETE");
        HTTP_METHODS.put(PATCH.class, "PATCH");
        HTTP_METHODS.put(HEAD.class, "HEAD");
        HTTP_METHODS.put(OPTIONS.class, "OPTIONS");
    }

    private final ParamParser paramParser = new ParamParser();

    public RestMethodDefinition parse(ExecutableElement method,
            String interfaceProduces, String interfaceConsumes) {

        String httpMethod = resolveHttpMethod(method);
        String path = resolvePath(method);
        String produces = resolveProduces(method, interfaceProduces);
        String consumes = resolveConsumes(method, interfaceConsumes);
        boolean subResource = httpMethod == null && !path.isEmpty()
                && isPathAnnotatedReturnType(method);

        boolean isPromise = false;
        TypeMirror promiseInner = null;
        TypeMirror returnType = method.getReturnType();
        if (returnType.getKind() == TypeKind.DECLARED) {
            DeclaredType declared = (DeclaredType) returnType;
            String qualifiedName = declared.asElement().toString();
            if ("org.treblereel.gwt.rest.client.RestPromise".equals(qualifiedName)) {
                isPromise = true;
                if (!declared.getTypeArguments().isEmpty()) {
                    promiseInner = declared.getTypeArguments().get(0);
                }
            }
        }

        RestMethodDefinition definition = new RestMethodDefinition(
                method.getSimpleName().toString(),
                httpMethod, path, method.getReturnType(),
                produces, consumes, subResource, isPromise, promiseInner);
        definition.setElement(method);

        for (VariableElement param : method.getParameters()) {
            definition.addParam(paramParser.parse(param));
        }

        return definition;
    }

    private String resolveHttpMethod(ExecutableElement method) {
        for (Map.Entry<Class<? extends Annotation>, String> entry : HTTP_METHODS.entrySet()) {
            if (method.getAnnotation(entry.getKey()) != null) {
                return entry.getValue();
            }
        }
        return null;
    }

    private String resolvePath(ExecutableElement method) {
        Path pathAnnotation = method.getAnnotation(Path.class);
        return pathAnnotation != null ? pathAnnotation.value() : "";
    }

    private String resolveProduces(ExecutableElement method, String interfaceProduces) {
        Produces produces = method.getAnnotation(Produces.class);
        if (produces != null && produces.value().length > 0) {
            return produces.value()[0];
        }
        return interfaceProduces;
    }

    private boolean isPathAnnotatedReturnType(ExecutableElement method) {
        TypeMirror returnType = method.getReturnType();
        if (returnType.getKind() != TypeKind.DECLARED) {
            return false;
        }
        Element returnElement = ((DeclaredType) returnType).asElement();
        return returnElement.getAnnotation(Path.class) != null;
    }

    private String resolveConsumes(ExecutableElement method, String interfaceConsumes) {
        Consumes consumes = method.getAnnotation(Consumes.class);
        if (consumes != null && consumes.value().length > 0) {
            return consumes.value()[0];
        }
        return interfaceConsumes;
    }
}
