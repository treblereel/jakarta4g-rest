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

import javax.lang.model.type.TypeMirror;

public class RestParamDefinition {

    private final String name;
    private final ParamType paramType;
    private final TypeMirror type;
    private final String defaultValue;
    private final String parameterName;

    public RestParamDefinition(String name, ParamType paramType, TypeMirror type,
            String defaultValue, String parameterName) {
        this.name = name;
        this.paramType = paramType;
        this.type = type;
        this.defaultValue = defaultValue;
        this.parameterName = parameterName;
    }

    public String getName() {
        return name;
    }

    public ParamType getParamType() {
        return paramType;
    }

    public TypeMirror getType() {
        return type;
    }

    public String getDefaultValue() {
        return defaultValue;
    }

    public String getParameterName() {
        return parameterName;
    }

    public boolean hasDefaultValue() {
        return defaultValue != null;
    }
}
