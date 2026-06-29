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
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.TypeElement;
import javax.tools.Diagnostic;

import org.treblereel.gwt.rest.apt.definition.RestInterfaceDefinition;
import org.treblereel.gwt.rest.apt.definition.RestMethodDefinition;

public class InterfaceValidator {

    private final Messager messager;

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
        }

        return valid;
    }
}
