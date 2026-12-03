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
package org.xwiki.contrib.securityadvisory.internal;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.xwiki.contrib.securityadvisory.SecurityAdvisoriesManager;
import org.xwiki.contrib.securityadvisory.SecurityAdvisoryException;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.LocalDocumentReference;
import org.xwiki.test.LogLevel;
import org.xwiki.test.junit5.LogCaptureExtension;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.internal.event.XObjectUpdatedEvent;
import com.xpn.xwiki.objects.BaseObject;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link VersionReleasedListener}.
 *
 * @version $Id$
 */
@ComponentTest
class VersionReleasedListenerTest
{
    @InjectMockComponents
    private VersionReleasedListener listener;

    @MockComponent
    private SecurityAdvisoriesManager securityAdvisoriesManager;

    @RegisterExtension
    private LogCaptureExtension logCapture = new LogCaptureExtension(LogLevel.WARN);

    private static XWikiDocument releaseNoteDocument(List<String> spaces, int... releasedValues)
    {
        XWikiDocument document = mock(XWikiDocument.class);
        when(document.getDocumentReference()).thenReturn(new DocumentReference("xwiki", spaces, "WebHome"));
        // A document's list of xobjects has a null entry for each removed xobject.
        List<BaseObject> releaseNotes = Arrays.asList(new BaseObject[releasedValues.length + 1]);
        for (int i = 0; i < releasedValues.length; i++) {
            BaseObject releaseNote = new BaseObject();
            releaseNote.setIntValue("released", releasedValues[i]);
            releaseNotes.set(i + 1, releaseNote);
        }
        when(document.getXObjects(new LocalDocumentReference(List.of("ReleaseNotes", "Code"), "ReleaseNoteClass")))
            .thenReturn(releaseNotes);
        return document;
    }

    @Test
    void onEventForReleaseNoteInReleaseNotesData() throws Exception
    {
        this.listener.onEvent(new XObjectUpdatedEvent(),
            releaseNoteDocument(List.of("ReleaseNotes", "Data", "XWiki", "17.10.1")), null);

        verify(this.securityAdvisoriesManager).computeEmbargoDates();
    }

    @Test
    void onEventForUnreleasedReleaseNoteOutsideOfReleaseNotesData() throws Exception
    {
        this.listener.onEvent(new XObjectUpdatedEvent(), releaseNoteDocument(List.of("Sandbox"), 0), null);

        verify(this.securityAdvisoriesManager, never()).computeEmbargoDates();
        // No warning is logged for a release note that is not released yet.
        assertEquals(0, this.logCapture.size());
    }

    @Test
    void onEventForReleasedReleaseNoteOutsideOfReleaseNotesData() throws Exception
    {
        this.listener.onEvent(new XObjectUpdatedEvent(), releaseNoteDocument(List.of("Sandbox"), 0, 1), null);

        verify(this.securityAdvisoriesManager, never()).computeEmbargoDates();
        assertEquals("The release note of [xwiki:Sandbox.WebHome] is ignored when computing the embargo dates of the "
            + "security advisories since it's not located below the [ReleaseNotes.Data] space.",
            this.logCapture.getMessage(0));
    }

    @Test
    void onEventWhenComputationFails() throws Exception
    {
        doThrow(new SecurityAdvisoryException("error")).when(this.securityAdvisoriesManager).computeEmbargoDates();

        this.listener.onEvent(new XObjectUpdatedEvent(),
            releaseNoteDocument(List.of("ReleaseNotes", "Data", "XWiki", "17.10.1")), null);

        assertEquals("Error when computing embargo dates", this.logCapture.getMessage(0));
    }
}
