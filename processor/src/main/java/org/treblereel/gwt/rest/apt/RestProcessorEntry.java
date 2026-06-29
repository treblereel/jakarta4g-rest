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

package org.treblereel.gwt.rest.apt;

import java.util.Collections;
import java.util.Set;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.Filer;
import javax.annotation.processing.Messager;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import javax.tools.Diagnostic;

import com.google.auto.service.AutoService;

import org.treblereel.gwt.rest.apt.definition.RestInterfaceDefinition;
import org.treblereel.gwt.rest.apt.generator.RestCallerGenerator;
import org.treblereel.gwt.rest.apt.parser.InterfaceParser;
import org.treblereel.gwt.rest.apt.validation.InterfaceValidator;

@AutoService(javax.annotation.processing.Processor.class)
public class RestProcessorEntry extends AbstractProcessor {

    private Filer filer;
    private Messager messager;
    private InterfaceParser parser;
    private InterfaceValidator validator;
    private RestCallerGenerator generator;

    @Override
    public synchronized void init(ProcessingEnvironment processingEnv) {
        super.init(processingEnv);
        this.filer = processingEnv.getFiler();
        this.messager = processingEnv.getMessager();
        this.parser = new InterfaceParser();
        this.validator = new InterfaceValidator(messager);
        this.generator = new RestCallerGenerator(filer, messager);
    }

    @Override
    public Set<String> getSupportedAnnotationTypes() {
        return Collections.singleton("jakarta.ws.rs.Path");
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        if (roundEnv.processingOver()) {
            return false;
        }

        for (TypeElement annotation : annotations) {
            for (Element element : roundEnv.getElementsAnnotatedWith(annotation)) {
                if (element instanceof TypeElement) {
                    processInterface((TypeElement) element);
                }
            }
        }

        return false;
    }

    private void processInterface(TypeElement element) {
        try {
            RestInterfaceDefinition definition = parser.parse(element);

            if (!validator.validate(element, definition)) {
                return;
            }

            generator.generate(definition);

            messager.printMessage(Diagnostic.Kind.NOTE,
                    "Generated REST caller for " + element.getQualifiedName());
        } catch (Exception e) {
            messager.printMessage(Diagnostic.Kind.ERROR,
                    "Error processing " + element.getQualifiedName() + ": " + e.getMessage(),
                    element);
        }
    }
}
