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

import javax.lang.model.element.TypeElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;

public class MapperRefResolver {

    public String resolveMapperRef(TypeMirror type) {
        if (type.getKind() == TypeKind.VOID) {
            return null;
        }
        if (isPrimitive(type) || isBoxedPrimitive(type) || isString(type)) {
            return null;
        }
        String fqcn = getQualifiedName(type);
        return fqcn + "_JsonMapperImpl.INSTANCE";
    }

    public String resolveListElementMapperRef(TypeMirror listType) {
        if (listType.getKind() != TypeKind.DECLARED) {
            return null;
        }
        DeclaredType declaredType = (DeclaredType) listType;
        if (declaredType.getTypeArguments().isEmpty()) {
            return null;
        }
        TypeMirror elementType = declaredType.getTypeArguments().get(0);
        return resolveMapperRef(elementType);
    }

    public boolean isList(TypeMirror type) {
        if (type.getKind() != TypeKind.DECLARED) {
            return false;
        }
        DeclaredType declaredType = (DeclaredType) type;
        TypeElement element = (TypeElement) declaredType.asElement();
        String name = element.getQualifiedName().toString();
        return name.equals("java.util.List") || name.equals("java.util.ArrayList");
    }

    public boolean isString(TypeMirror type) {
        return type.toString().equals("java.lang.String");
    }

    public boolean isByteArray(TypeMirror type) {
        return type.getKind() == TypeKind.ARRAY
                && ((ArrayType) type).getComponentType().getKind() == TypeKind.BYTE;
    }

    /** A {@link java.nio.ByteBuffer}: emulated by gwt-nio in J2CL and GWT2. */
    public boolean isByteBuffer(TypeMirror type) {
        return type.toString().equals("java.nio.ByteBuffer");
    }

    /** A browser {@code Blob}, which only a browser transport can produce. */
    public boolean isBlob(TypeMirror type) {
        return type.toString().equals("elemental2.dom.Blob");
    }

    /** A part of a multipart body that is a file: a browser Blob or File, or bytes. */
    public boolean isFilePart(TypeMirror type) {
        String name = type.toString();
        return isByteArray(type) || name.equals("elemental2.dom.Blob")
                || name.equals("elemental2.dom.File");
    }

    /** A type whose value is the body as bytes, not as text: such as a downloaded file. */
    public boolean isBinary(TypeMirror type) {
        return isByteArray(type) || isByteBuffer(type) || isBlob(type);
    }

    public boolean isPrimitive(TypeMirror type) {
        return type.getKind().isPrimitive();
    }

    public boolean isBoxedPrimitive(TypeMirror type) {
        String name = type.toString();
        return name.equals("java.lang.Integer")
                || name.equals("java.lang.Long")
                || name.equals("java.lang.Double")
                || name.equals("java.lang.Float")
                || name.equals("java.lang.Boolean")
                || name.equals("java.lang.Short")
                || name.equals("java.lang.Byte")
                || name.equals("java.lang.Character");
    }

    public boolean needsMapper(TypeMirror type) {
        if (type.getKind() == TypeKind.VOID) {
            return false;
        }
        if (isPrimitive(type) || isBoxedPrimitive(type) || isString(type)
                || isBinary(type)) {
            return false;
        }
        return true;
    }

    private String getQualifiedName(TypeMirror type) {
        if (type.getKind() == TypeKind.DECLARED) {
            DeclaredType declaredType = (DeclaredType) type;
            TypeElement element = (TypeElement) declaredType.asElement();
            return element.getQualifiedName().toString();
        }
        return type.toString();
    }
}
