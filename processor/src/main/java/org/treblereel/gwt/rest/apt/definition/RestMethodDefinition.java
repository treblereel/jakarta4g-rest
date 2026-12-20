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

import javax.lang.model.type.TypeMirror;

public class RestMethodDefinition {

    private final String name;
    private final String httpMethod;
    private final String path;
    private final TypeMirror returnType;
    private final String produces;
    private final String consumes;
    private final boolean subResourceLocator;
    private final boolean promiseReturn;
    private final TypeMirror promiseInnerType;
    private final List<RestParamDefinition> params = new ArrayList<>();
    private javax.lang.model.element.ExecutableElement element;

    public RestMethodDefinition(String name, String httpMethod, String path,
            TypeMirror returnType, String produces, String consumes) {
        this(name, httpMethod, path, returnType, produces, consumes, false, false, null);
    }

    public RestMethodDefinition(String name, String httpMethod, String path,
            TypeMirror returnType, String produces, String consumes,
            boolean subResourceLocator) {
        this(name, httpMethod, path, returnType, produces, consumes,
                subResourceLocator, false, null);
    }

    public RestMethodDefinition(String name, String httpMethod, String path,
            TypeMirror returnType, String produces, String consumes,
            boolean subResourceLocator, boolean promiseReturn,
            TypeMirror promiseInnerType) {
        this.name = name;
        this.httpMethod = httpMethod;
        this.path = path;
        this.returnType = returnType;
        this.produces = produces;
        this.consumes = consumes;
        this.subResourceLocator = subResourceLocator;
        this.promiseReturn = promiseReturn;
        this.promiseInnerType = promiseInnerType;
    }

    public String getName() {
        return name;
    }

    public String getHttpMethod() {
        return httpMethod;
    }

    public String getPath() {
        return path;
    }

    public TypeMirror getReturnType() {
        return returnType;
    }

    public String getProduces() {
        return produces;
    }

    public String getConsumes() {
        return consumes;
    }

    public List<RestParamDefinition> getParams() {
        return params;
    }

    public void addParam(RestParamDefinition param) {
        params.add(param);
    }

    public boolean isSubResourceLocator() {
        return subResourceLocator;
    }

    public boolean isPromiseReturn() {
        return promiseReturn;
    }

    public TypeMirror getPromiseInnerType() {
        return promiseInnerType;
    }

    public TypeMirror getEffectiveReturnType() {
        return promiseReturn && promiseInnerType != null ? promiseInnerType : returnType;
    }

    /** No result: {@code void}, {@code Void} or {@code RestPromise<Void>}. */
    public boolean isVoidReturn() {
        TypeMirror type = promiseReturn && promiseInnerType != null ? promiseInnerType : returnType;
        return type.getKind().name().equals("VOID") || type.toString().equals("java.lang.Void");
    }

    /** The method, for errors that point at it; null when it was not parsed from source. */
    public javax.lang.model.element.ExecutableElement getElement() {
        return element;
    }

    public void setElement(javax.lang.model.element.ExecutableElement element) {
        this.element = element;
    }
}
