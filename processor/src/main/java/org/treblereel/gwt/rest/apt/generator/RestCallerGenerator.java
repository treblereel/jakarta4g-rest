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

import java.io.IOException;
import java.io.PrintWriter;
import java.util.LinkedHashSet;
import java.util.Set;

import javax.annotation.processing.Filer;
import javax.annotation.processing.Messager;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;

import org.treblereel.gwt.rest.apt.definition.ParamType;
import org.treblereel.gwt.rest.apt.definition.RestInterfaceDefinition;
import org.treblereel.gwt.rest.apt.definition.RestMethodDefinition;
import org.treblereel.gwt.rest.apt.definition.RestParamDefinition;

public class RestCallerGenerator {

    private final Filer filer;
    private final Messager messager;
    private final MethodBodyGenerator methodBodyGenerator = new MethodBodyGenerator();
    private final MapperRefResolver mapperRefResolver = new MapperRefResolver();

    public RestCallerGenerator(Filer filer, Messager messager) {
        this.filer = filer;
        this.messager = messager;
    }

    public void generate(RestInterfaceDefinition definition) {
        String packageName = definition.getPackageName();
        String simpleName = definition.getSimpleName();
        String callerClassName = simpleName + "_RestCaller";
        String qualifiedCallerName = packageName.isEmpty()
                ? callerClassName : packageName + "." + callerClassName;
        String interfaceName = definition.getQualifiedName();

        try {
            JavaFileObject sourceFile = filer.createSourceFile(qualifiedCallerName);
            try (PrintWriter out = new PrintWriter(sourceFile.openWriter())) {
                if (!packageName.isEmpty()) {
                    out.println("package " + packageName + ";");
                    out.println();
                }

                out.println("import org.treblereel.gwt.rest.client.Caller;");
                out.println("import org.treblereel.gwt.rest.client.ErrorCallback;");
                out.println("import org.treblereel.gwt.rest.client.FullResponseCallback;");
                out.println("import org.treblereel.gwt.rest.client.ResponseCallback;");
                out.println("import org.treblereel.gwt.rest.client.RestConfig;");
                out.println("import org.treblereel.gwt.rest.client.proxy.AbstractRestProxy;");
                out.println();

                Set<String> pojoTypes = collectPojoTypes(definition);
                if (!pojoTypes.isEmpty()) {
                    StringBuilder annotation = new StringBuilder(
                            "@org.treblereel.gwt.json.mapper.annotation.JSONMappers({");
                    boolean first = true;
                    for (String pojo : pojoTypes) {
                        if (!first) {
                            annotation.append(", ");
                        }
                        annotation.append(pojo).append(".class");
                        first = false;
                    }
                    annotation.append("})");
                    out.println(annotation.toString());
                }

                out.println("public class " + callerClassName
                        + " extends AbstractRestProxy implements Caller<"
                        + simpleName + ">, " + simpleName + " {");
                out.println();

                generateConstructor(out, callerClassName);
                out.println();

                generateCallerMethods(out, simpleName);
                out.println();

                for (RestMethodDefinition method : definition.getMethods()) {
                    if (method.isSubResourceLocator()) {
                        generateSubResourceMethod(out, method, definition.getBasePath());
                    } else {
                        generateProxyMethod(out, method, definition.getBasePath());
                    }
                    out.println();
                }

                for (RestMethodDefinition method : definition.getMethods()) {
                    if (!method.isSubResourceLocator() && !method.isPromiseReturn()) {
                        generatePromiseMethod(out, method, definition.getBasePath());
                        out.println();
                    }
                }

                out.println("}");
            }
        } catch (IOException e) {
            messager.printMessage(Diagnostic.Kind.ERROR,
                    "Failed to generate " + callerClassName + ": " + e.getMessage());
        }
    }

    private void generateConstructor(PrintWriter out, String className) {
        out.println("    public " + className + "(RestConfig config) {");
        out.println("        super(config);");
        out.println("    }");
    }

    private void generateCallerMethods(PrintWriter out, String interfaceName) {
        out.println("    @Override");
        out.println("    public " + interfaceName + " call(ResponseCallback<?> callback) {");
        out.println("        this.successCallback = callback;");
        out.println("        return this;");
        out.println("    }");
        out.println();
        out.println("    @Override");
        out.println("    public " + interfaceName + " call(FullResponseCallback<?> callback) {");
        out.println("        this.fullResponseCallback = callback;");
        out.println("        return this;");
        out.println("    }");
        out.println();
        out.println("    @Override");
        out.println("    public Caller<" + interfaceName + "> onError(ErrorCallback callback) {");
        out.println("        this.errorCallback = callback;");
        out.println("        return this;");
        out.println("    }");
    }

    private void generateSubResourceMethod(PrintWriter out, RestMethodDefinition method,
            String basePath) {
        StringBuilder sig = new StringBuilder();
        sig.append("    @Override\n");
        sig.append("    public ").append(method.getReturnType()).append(" ")
                .append(method.getName()).append("(");

        boolean first = true;
        for (RestParamDefinition param : method.getParams()) {
            if (!first) {
                sig.append(", ");
            }
            sig.append(param.getType()).append(" ").append(param.getParameterName());
            first = false;
        }
        sig.append(") {");
        out.println(sig.toString());

        String body = methodBodyGenerator.generateSubResourceLocator(method, basePath);
        for (String line : body.split("\n")) {
            out.println("        " + line);
        }

        out.println("    }");
    }

    private void generatePromiseMethod(PrintWriter out, RestMethodDefinition method,
            String basePath) {
        String promiseName = "promise" + capitalize(method.getName());
        String returnType = methodBodyGenerator.promiseReturnType(method);

        StringBuilder sig = new StringBuilder();
        sig.append("    public ").append(returnType).append(" ")
                .append(promiseName).append("(");

        boolean first = true;
        for (RestParamDefinition param : method.getParams()) {
            if (!first) {
                sig.append(", ");
            }
            sig.append(param.getType()).append(" ").append(param.getParameterName());
            first = false;
        }
        sig.append(") {");
        out.println(sig.toString());

        String body = methodBodyGenerator.generatePromise(method, basePath);
        for (String line : body.split("\n")) {
            out.println("        " + line);
        }

        out.println("    }");
    }

    private String capitalize(String name) {
        if (name == null || name.isEmpty()) {
            return name;
        }
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private Set<String> collectPojoTypes(RestInterfaceDefinition definition) {
        Set<String> pojoTypes = new LinkedHashSet<>();
        for (RestMethodDefinition method : definition.getMethods()) {
            if (method.isSubResourceLocator()) {
                continue;
            }
            collectType(method.getEffectiveReturnType(), pojoTypes);
            for (RestParamDefinition param : method.getParams()) {
                if (param.getParamType() == ParamType.BODY) {
                    collectType(param.getType(), pojoTypes);
                }
            }
        }
        return pojoTypes;
    }

    private void collectType(TypeMirror type, Set<String> pojoTypes) {
        if (type == null || type.getKind() == TypeKind.VOID
                || type.toString().equals("java.lang.Void")) {
            return;
        }
        if (mapperRefResolver.isList(type)) {
            DeclaredType declaredType = (DeclaredType) type;
            if (!declaredType.getTypeArguments().isEmpty()) {
                collectType(declaredType.getTypeArguments().get(0), pojoTypes);
            }
            return;
        }
        if (mapperRefResolver.needsMapper(type)) {
            pojoTypes.add(type.toString());
        }
    }

    private void generateProxyMethod(PrintWriter out, RestMethodDefinition method,
            String basePath) {
        StringBuilder sig = new StringBuilder();
        sig.append("    @Override\n");
        sig.append("    public ").append(method.getReturnType()).append(" ")
                .append(method.getName()).append("(");

        boolean first = true;
        for (RestParamDefinition param : method.getParams()) {
            if (!first) {
                sig.append(", ");
            }
            sig.append(param.getType()).append(" ").append(param.getParameterName());
            first = false;
        }
        sig.append(") {");
        out.println(sig.toString());

        String body;
        if (method.isPromiseReturn()) {
            body = methodBodyGenerator.generatePromise(method, basePath);
        } else {
            body = methodBodyGenerator.generate(method, basePath);
        }
        for (String line : body.split("\n")) {
            out.println("        " + line);
        }

        out.println("    }");
    }
}
