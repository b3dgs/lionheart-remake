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
package com.b3dgs.lionheart.sound;

import java.util.ArrayDeque;
import java.util.Queue;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.InboxEvent;

/**
 * An inbox that delivers what it has when the test says so: the ends of the sounds of a test backend.
 */
public final class QueuedInbox implements Inbox
{
    /** What waits, the oldest first. */
    private final Queue<InboxEvent> waiting = new ArrayDeque<>();

    /**
     * Create the inbox.
     */
    public QueuedInbox()
    {
        super();
    }

    @Override
    public boolean post(InboxEvent event)
    {
        return waiting.add(event);
    }

    @Override
    public void deliverAll()
    {
        while (!waiting.isEmpty())
        {
            waiting.remove().deliver();
        }
    }

    @Override
    public long getDroppedCount()
    {
        return 0L;
    }
}
