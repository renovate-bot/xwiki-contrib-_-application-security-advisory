/*
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package org.xwiki.contrib.securityadvisory;

import java.util.List;

import org.jsoup.nodes.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.xwiki.localization.Translation;
import org.xwiki.localization.script.LocalizationScriptService;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.script.service.ScriptService;
import org.xwiki.test.page.HTML50ComponentList;
import org.xwiki.test.page.PageTest;
import org.xwiki.test.page.XWikiSyntax21ComponentList;

import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.objects.BaseObject;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Page test for {@code SecurityAdvisoryApplication.Code.SecurityAdvisoryApplicationSheet}.
 *
 * @version $Id$
 */
@HTML50ComponentList
@XWikiSyntax21ComponentList
class SecurityAdvisoryApplicationSheetPageTest extends PageTest
{
    private static final List<String> CODE_SPACE = List.of("SecurityAdvisoryApplication", "Code");

    private static final DocumentReference ADVISORY_CLASS =
        new DocumentReference("xwiki", CODE_SPACE, "SecurityAdvisoryApplicationClass");

    private static final DocumentReference SHEET =
        new DocumentReference("xwiki", CODE_SPACE, "SecurityAdvisoryApplicationSheet");

    private static final DocumentReference ADVISORY =
        new DocumentReference("xwiki", List.of("SecurityAdvisoryApplication", "Data"), "Advisory");

    private static final String NEXT_STEP_KEY_PREFIX = "securityadvisoryapplication.sheet.nextstep.";

    private static final String NEXT_STEP_SELECTOR = ".box.infomessage";

    private LocalizationScriptService localizationScriptService;

    @BeforeEach
    void setUp() throws Exception
    {
        this.componentManager.registerMockComponent(ScriptService.class, "securityadvisory");
        this.localizationScriptService = this.componentManager.getInstance(ScriptService.class, "localization");

        loadPage(new DocumentReference("xwiki", CODE_SPACE, "SecurityAdvisoryMacros"));
        loadPage(SHEET);
    }

    @Test
    void displayNextStepOfStatus() throws Exception
    {
        String nextStepKey = NEXT_STEP_KEY_PREFIX + "DRAFT";
        when(this.localizationScriptService.get(nextStepKey)).thenReturn(mock(Translation.class));

        Document html = renderAdvisory("DRAFT");

        assertEquals(nextStepKey, html.select(NEXT_STEP_SELECTOR).text());
    }

    @Test
    void displayNoNextStepForStatusWithoutMessage() throws Exception
    {
        Document html = renderAdvisory("UNKNOWN");

        assertEquals(List.of(), html.select(NEXT_STEP_SELECTOR).eachText());
    }

    @Test
    void displayNextStepAsText() throws Exception
    {
        when(this.localizationScriptService.get(anyString())).thenReturn(mock(Translation.class));
        String status = "DRAFT {{/html}}**bold**<em>emphasis</em>{{html}}";

        Document html = renderAdvisory(status);

        assertEquals(NEXT_STEP_KEY_PREFIX + status, html.select(NEXT_STEP_SELECTOR).text());
        assertEquals(List.of(), html.select("strong, em").eachText());
    }

    private Document renderAdvisory(String status) throws Exception
    {
        XWikiDocument advisory = new XWikiDocument(ADVISORY);
        BaseObject advisoryObject = advisory.newXObject(ADVISORY_CLASS, this.context);
        advisoryObject.setStringValue("status", status);
        // The sheet is included with the advisory as the current document, which is what the sheet mechanism does
        // and what the sheet relies on to find the advisory object.
        advisory.setContent("{{include reference=\"SecurityAdvisoryApplication.Code.SecurityAdvisoryApplicationSheet\" "
            + "context=\"current\"/}}");
        this.xwiki.saveDocument(advisory, this.context);
        this.context.setDoc(advisory);

        return renderHTMLPage(advisory);
    }
}
