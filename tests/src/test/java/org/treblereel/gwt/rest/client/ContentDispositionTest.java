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
package org.treblereel.gwt.rest.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Collections;

import org.junit.Test;

public class ContentDispositionTest {

    @Test
    public void testQuotedName() {
        assertEquals("report.pdf", ContentDisposition.fileName("attachment; filename=\"report.pdf\""));
    }

    @Test
    public void testTokenName() {
        assertEquals("report.pdf", ContentDisposition.fileName("attachment;filename=report.pdf"));
    }

    @Test
    public void testSemicolonAndEscapedQuoteInsideQuotes() {
        assertEquals("a;b \"c\".txt",
                ContentDisposition.fileName("attachment; filename=\"a;b \\\"c\\\".txt\"; size=3"));
    }

    @Test
    public void testExtendedNameWins() {
        assertEquals("€ rates.txt", ContentDisposition.fileName(
                "attachment; filename=\"EURO rates.txt\"; filename*=UTF-8''%e2%82%ac%20rates.txt"));
    }

    @Test
    public void testExtendedNameWithLanguageAndLatin1() {
        assertEquals("naïve.txt",
                ContentDisposition.fileName("attachment; FILENAME*=iso-8859-1'en'na%EFve.txt"));
    }

    @Test
    public void testBadExtendedNameFallsBackToThePlainOne() {
        assertEquals("plain.txt", ContentDisposition.fileName(
                "attachment; filename*=UTF-8''bad%zz; filename=plain.txt"));
        assertEquals("plain.txt", ContentDisposition.fileName(
                "attachment; filename*=KOI8-R''%C1; filename=plain.txt"));
    }

    @Test
    public void testNoName() {
        assertNull(ContentDisposition.fileName("inline"));
        assertNull(ContentDisposition.fileName("attachment; filename=\"\""));
    }

    @Test
    public void testHeaderIsFoundWhateverItsCase() {
        RestResponse response = new RestResponse(200, "OK", null,
                Collections.singletonMap("content-disposition", "attachment; filename=a.png"));
        assertEquals("a.png", ContentDisposition.fileName(response));
        assertNull(ContentDisposition.fileName(
                new RestResponse(200, "OK", null, Collections.emptyMap())));
    }
}
