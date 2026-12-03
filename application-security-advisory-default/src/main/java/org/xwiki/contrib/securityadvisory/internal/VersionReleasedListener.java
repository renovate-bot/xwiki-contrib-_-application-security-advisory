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

import java.util.Collections;
import java.util.List;
import java.util.Objects;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;

import org.slf4j.Logger;
import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.securityadvisory.SecurityAdvisoriesManager;
import org.xwiki.contrib.securityadvisory.SecurityAdvisoryException;
import org.xwiki.model.reference.LocalDocumentReference;
import org.xwiki.observation.AbstractEventListener;
import org.xwiki.observation.event.Event;

import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.internal.event.XObjectUpdatedEvent;
import com.xpn.xwiki.objects.BaseObjectReference;

/**
 * Listener for changes in release note xobjects to trigger embargo date computation.
 *
 * @version $Id$
 * @since 1.0
 */
@Component
@Singleton
@Named(VersionReleasedListener.NAME)
public class VersionReleasedListener extends AbstractEventListener
{
    static final String NAME = "VersionReleasedListener";

    private static final LocalDocumentReference RELEASE_NOTE_CLASS_REFERENCE =
        new LocalDocumentReference(List.of("ReleaseNotes", "Code"), "ReleaseNoteClass");

    private static final String RELEASED = "released";

    @Inject
    private SecurityAdvisoriesManager securityAdvisoriesManager;

    @Inject
    private Logger logger;

    /**
     * Default constructor.
     */
    public VersionReleasedListener()
    {
        super(NAME, Collections.singletonList(
            new XObjectUpdatedEvent(BaseObjectReference.any(DefaultVersionReleasedManager.RELEASE_NOTE_CLASS))));
    }

    @Override
    public void onEvent(Event event, Object source, Object data)
    {
        // The release notes located elsewhere are ignored when computing the embargo dates: no need to recompute them.
        XWikiDocument document = (XWikiDocument) source;
        if (!DefaultVersionReleasedManager.isReleaseNotesDataLocation(document.getDocumentReference())) {
            if (isReleased(document)) {
                this.logger.warn("The release note of [{}] is ignored when computing the embargo dates of the security "
                    + "advisories since it's not located below the [ReleaseNotes.Data] space.",
                    document.getDocumentReference());
            }
            return;
        }
        try {
            this.securityAdvisoriesManager.computeEmbargoDates();
        } catch (SecurityAdvisoryException e) {
            this.logger.error("Error when computing embargo dates", e);
        }
    }

    private boolean isReleased(XWikiDocument document)
    {
        return document.getXObjects(RELEASE_NOTE_CLASS_REFERENCE).stream()
            .filter(Objects::nonNull)
            .anyMatch(releaseNote -> releaseNote.getIntValue(RELEASED) == 1);
    }
}
