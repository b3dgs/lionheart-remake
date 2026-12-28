/*
 * Copyright (C) 2013-2026 Byron 3D Games Studio (www.b3dgs.com) Pierre-Alexandre (contact@b3dgs.com)
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.b3dgs.lionheart.scene;

import java.util.ArrayDeque;
import java.util.Queue;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.InboxEvent;

/**
 * The ends of the work of a passage, posted by the workers and delivered in the step of the play that asks for them, so
 * that a play stepped without the loop (a test, the editor) receives them too.
 */
final class PassageInbox implements Inbox
{
    /** The events posted, guarded by itself: the library of the web edition has no concurrent queue. */
    private final Queue<InboxEvent> events = new ArrayDeque<>();

    /**
     * Create an empty inbox.
     */
    PassageInbox()
    {
        super();
    }

    @Override
    public boolean post(InboxEvent event)
    {
        synchronized (events)
        {
            return events.add(event);
        }
    }

    /**
     * Take the next event.
     * 
     * @return The event, {@code null} if none is left.
     */
    private InboxEvent poll()
    {
        synchronized (events)
        {
            return events.poll();
        }
    }

    @Override
    public void deliverAll()
    {
        InboxEvent event = poll();
        while (event != null)
        {
            event.deliver();
            event = poll();
        }
    }

    @Override
    public long getDroppedCount()
    {
        return 0L;
    }
}
