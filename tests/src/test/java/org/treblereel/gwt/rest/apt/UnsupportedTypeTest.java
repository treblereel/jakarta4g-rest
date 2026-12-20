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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

import org.junit.Test;

/** The processor refuses, with an error on the method, a body or a result it cannot map. */
public class UnsupportedTypeTest {

    private static final String MODEL = "package p;\n"
            + "public class M {\n"
            + "  private String name;\n"
            + "  public String getName() { return name; }\n"
            + "  public void setName(String name) { this.name = name; }\n"
            + "}\n";

    /** The errors of compiling a service whose single method is the given one. */
    private static List<Diagnostic<? extends JavaFileObject>> compile(String method)
            throws IOException {
        String service = "package p;\n"
                + "import java.util.*;\n"
                + "import jakarta.ws.rs.*;\n"
                + "import org.treblereel.gwt.rest.client.RestPromise;\n"
                + "@Path(\"/s\")\n"
                + "public interface S {\n"
                + "  @POST\n"
                + "  " + method + ";\n"
                + "}\n";
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        File empty = Files.createTempDirectory("unsupported-type").toFile();
        List<String> options = Arrays.asList(
                "-proc:only", "-implicit:none",
                "-processor", "org.treblereel.gwt.rest.apt.RestProcessorEntry",
                "-classpath", System.getProperty("java.class.path"),
                "-sourcepath", empty.getPath(),
                "-s", empty.getPath());
        boolean ok = compiler.getTask(null, null, diagnostics, options, null,
                Arrays.asList(source("p/M", MODEL), source("p/S", service))).call();
        List<Diagnostic<? extends JavaFileObject>> errors = new ArrayList<>();
        for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) {
            if (d.getKind() == Diagnostic.Kind.ERROR) {
                errors.add(d);
            }
        }
        assertEquals(errors.toString(), errors.isEmpty(), ok);
        return errors;
    }

    private static JavaFileObject source(String name, String code) {
        return new SimpleJavaFileObject(URI.create("string:///" + name + ".java"),
                JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return code;
            }
        };
    }

    /** The single error of the method, which must point at the method's line. */
    private static String errorOf(String method) throws IOException {
        List<Diagnostic<? extends JavaFileObject>> errors = compile(method);
        assertEquals(errors.stream().map(d -> d.getMessage(Locale.ROOT))
                .collect(Collectors.joining("\n")), 1, errors.size());
        assertEquals("on the method", 8, errors.get(0).getLineNumber());
        return errors.get(0).getMessage(Locale.ROOT);
    }

    private static void assertRefused(String method, String... parts) throws IOException {
        String message = errorOf(method);
        for (String part : parts) {
            assertTrue(message, message.contains(part));
        }
        assertTrue(message, message.contains("a JSON model class, or a List of a JSON model class"));
    }

    @Test
    public void testSupportedTypesCompile() throws IOException {
        for (String method : new String[] {
                "void a()", "Void a()", "RestPromise<Void> a()", "int a(int b)",
                "Integer a(Long b)", "String a(String b)", "byte[] a(byte[] b)", "M a(M b)",
                "List<M> a(List<M> b)", "RestPromise<List<M>> a(M b)", "ArrayList<M> a()"}) {
            assertEquals(method, 0, compile(method).size());
        }
    }

    @Test
    public void testMap() throws IOException {
        assertRefused("Map<String, M> a()", "Method 'a': the result java.util.Map",
                "is not a JSON model class");
    }

    @Test
    public void testListOfStrings() throws IOException {
        assertRefused("List<String> a()", "holds java.lang.String, which is not a JSON model class");
    }

    @Test
    public void testListWithoutElementType() throws IOException {
        assertRefused("List a()", "does not name the type of its elements");
    }

    @Test
    public void testArrayAsBody() throws IOException {
        assertRefused("String a(M[] b)", "the body p.M[]", "is an array");
    }

    @Test
    public void testBrowserAndJdkTypes() throws IOException {
        assertRefused("elemental2.dom.Blob a()", "elemental2.dom.Blob");
        assertRefused("String a(java.nio.ByteBuffer b)", "the body java.nio.ByteBuffer");
        assertRefused("RestPromise<Object> a()", "java.lang.Object");
        assertRefused("java.math.BigDecimal a()", "java.math.BigDecimal");
    }

    @Test
    public void testInterfaceAndVoidBody() throws IOException {
        assertRefused("Runnable a()", "is not a JSON model class");
        assertRefused("String a(Void b)", "the body java.lang.Void", "is Void");
    }
}
