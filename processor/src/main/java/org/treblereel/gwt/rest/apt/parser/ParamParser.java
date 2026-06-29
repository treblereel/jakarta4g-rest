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

import javax.lang.model.element.VariableElement;

import org.treblereel.gwt.rest.apt.definition.ParamType;
import org.treblereel.gwt.rest.apt.definition.RestParamDefinition;

import jakarta.ws.rs.CookieParam;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.BeanParam;

public class ParamParser {

    public RestParamDefinition parse(VariableElement param) {
        String parameterName = param.getSimpleName().toString();
        String defaultValue = null;

        DefaultValue dv = param.getAnnotation(DefaultValue.class);
        if (dv != null) {
            defaultValue = dv.value();
        }

        PathParam pathParam = param.getAnnotation(PathParam.class);
        if (pathParam != null) {
            return new RestParamDefinition(pathParam.value(), ParamType.PATH,
                    param.asType(), defaultValue, parameterName);
        }

        QueryParam queryParam = param.getAnnotation(QueryParam.class);
        if (queryParam != null) {
            return new RestParamDefinition(queryParam.value(), ParamType.QUERY,
                    param.asType(), defaultValue, parameterName);
        }

        HeaderParam headerParam = param.getAnnotation(HeaderParam.class);
        if (headerParam != null) {
            return new RestParamDefinition(headerParam.value(), ParamType.HEADER,
                    param.asType(), defaultValue, parameterName);
        }

        FormParam formParam = param.getAnnotation(FormParam.class);
        if (formParam != null) {
            return new RestParamDefinition(formParam.value(), ParamType.FORM,
                    param.asType(), defaultValue, parameterName);
        }

        CookieParam cookieParam = param.getAnnotation(CookieParam.class);
        if (cookieParam != null) {
            return new RestParamDefinition(cookieParam.value(), ParamType.COOKIE,
                    param.asType(), defaultValue, parameterName);
        }

        BeanParam beanParam = param.getAnnotation(BeanParam.class);
        if (beanParam != null) {
            return new RestParamDefinition(parameterName, ParamType.BEAN,
                    param.asType(), defaultValue, parameterName);
        }

        return new RestParamDefinition(parameterName, ParamType.BODY,
                param.asType(), defaultValue, parameterName);
    }
}
