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

package org.treblereel.gwt.rest.apt.definition;

import java.util.ArrayList;
import java.util.List;

import javax.lang.model.element.TypeElement;

public class RestInterfaceDefinition {

    private final TypeElement typeElement;
    private final String basePath;
    private final String produces;
    private final String consumes;
    private final List<RestMethodDefinition> methods = new ArrayList<>();

    public RestInterfaceDefinition(TypeElement typeElement, String basePath,
            String produces, String consumes) {
        this.typeElement = typeElement;
        this.basePath = basePath;
        this.produces = produces;
        this.consumes = consumes;
    }

    public TypeElement getTypeElement() {
        return typeElement;
    }

    public String getBasePath() {
        return basePath;
    }

    public String getProduces() {
        return produces;
    }

    public String getConsumes() {
        return consumes;
    }

    public List<RestMethodDefinition> getMethods() {
        return methods;
    }

    public void addMethod(RestMethodDefinition method) {
        methods.add(method);
    }

    public String getPackageName() {
        String qualifiedName = typeElement.getQualifiedName().toString();
        int lastDot = qualifiedName.lastIndexOf('.');
        return lastDot > 0 ? qualifiedName.substring(0, lastDot) : "";
    }

    public String getSimpleName() {
        return typeElement.getSimpleName().toString();
    }

    public String getQualifiedName() {
        return typeElement.getQualifiedName().toString();
    }
}
