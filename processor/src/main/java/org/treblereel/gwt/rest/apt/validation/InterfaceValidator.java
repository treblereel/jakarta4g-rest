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

package org.treblereel.gwt.rest.apt.validation;

import javax.annotation.processing.Messager;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.tools.Diagnostic;

import org.treblereel.gwt.rest.apt.definition.ParamType;
import org.treblereel.gwt.rest.apt.definition.RestInterfaceDefinition;
import org.treblereel.gwt.rest.apt.definition.RestMethodDefinition;
import org.treblereel.gwt.rest.apt.definition.RestParamDefinition;
import org.treblereel.gwt.rest.apt.generator.MapperRefResolver;

public class InterfaceValidator {

    /** What a body or a result can be, for the error that names a type outside it. */
    static final String SUPPORTED = "void, a primitive or its wrapper, String, byte[],"
            + " a JSON model class, or a List of a JSON model class";

    /** Packages whose classes are not JSON models: the JSON mapper cannot read or write them. */
    private static final String[] NOT_MODELS = {
            "java.", "javax.", "jakarta.", "elemental2.", "jsinterop.", "com.google.gwt."};

    private final Messager messager;
    private final MapperRefResolver types = new MapperRefResolver();

    public InterfaceValidator(Messager messager) {
        this.messager = messager;
    }

    public boolean validate(TypeElement element, RestInterfaceDefinition definition) {
        boolean valid = true;

        if (element.getKind() != ElementKind.INTERFACE) {
            messager.printMessage(Diagnostic.Kind.ERROR,
                    "@Path target must be an interface: " + element.getQualifiedName(),
                    element);
            valid = false;
        }

        for (RestMethodDefinition method : definition.getMethods()) {
            if (method.getHttpMethod() == null && !method.isSubResourceLocator()) {
                messager.printMessage(Diagnostic.Kind.ERROR,
                        "Method '" + method.getName()
                                + "' must have an HTTP method annotation "
                                + "(@GET, @POST, @PUT, @DELETE, @PATCH, @HEAD)",
                        element);
                valid = false;
            }
            if (!method.isSubResourceLocator()) {
                valid &= validateTypes(element, method);
            }
        }

        return valid;
    }

    private boolean validateTypes(TypeElement owner, RestMethodDefinition method) {
        Element at = method.getElement() != null ? method.getElement() : owner;
        boolean valid = true;
        if (!method.isVoidReturn()) {
            valid &= check(at, method, "result", method.getEffectiveReturnType());
        }
        for (RestParamDefinition param : method.getParams()) {
            if (param.getParamType() == ParamType.BODY) {
                valid &= check(at, method, "body", param.getType());
            }
        }
        return valid;
    }

    private boolean check(Element at, RestMethodDefinition method, String role, TypeMirror type) {
        String reason = reasonAgainst(type);
        if (reason == null) {
            return true;
        }
        error(at, "Method '" + method.getName() + "': the " + role + " " + type
                + " is not supported: it " + reason + ". The " + role + " can be " + SUPPORTED
                + ".");
        return false;
    }

    /** Why the type cannot be a body or a result; null when it can. */
    private String reasonAgainst(TypeMirror type) {
        if (type.toString().equals("java.lang.Void")) {
            return "is Void";
        }
        if (types.isPrimitive(type) || types.isBoxedPrimitive(type) || types.isString(type)
                || types.isBinary(type)) {
            return null;
        }
        if (types.isList(type)) {
            DeclaredType list = (DeclaredType) type;
            if (list.getTypeArguments().isEmpty()) {
                return "does not name the type of its elements";
            }
            TypeMirror element = list.getTypeArguments().get(0);
            String problem = modelProblem(element);
            return problem == null ? null : "holds " + element + ", which " + problem;
        }
        return modelProblem(type);
    }

    /** Why the type is not a JSON model class; null when it is one. */
    private String modelProblem(TypeMirror type) {
        if (type.getKind() == TypeKind.ARRAY) {
            return "is an array";
        }
        if (type.getKind() != TypeKind.DECLARED) {
            return "is not a class";
        }
        DeclaredType declared = (DeclaredType) type;
        TypeElement element = (TypeElement) declared.asElement();
        String name = element.getQualifiedName().toString();
        for (String prefix : NOT_MODELS) {
            if (name.startsWith(prefix)) {
                return "is not a JSON model class";
            }
        }
        if (element.getKind() != ElementKind.CLASS) {
            return "is not a class";
        }
        if (element.getModifiers().contains(Modifier.ABSTRACT)) {
            return "is abstract";
        }
        if (!declared.getTypeArguments().isEmpty()) {
            return "is generic";
        }
        return null;
    }

    private void error(Element at, String message) {
        messager.printMessage(Diagnostic.Kind.ERROR, message, at);
    }
}
