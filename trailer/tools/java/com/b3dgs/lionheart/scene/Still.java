package com.b3dgs.lionheart.scene;

import java.util.ArrayDeque;
import java.util.Deque;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.InboxEvent;
import com.b3dgs.lionengine.LoopDriver;

/** A loop that runs nothing and an inbox delivered by hand: what a platform asks to start, for a recorder stepped by itself. */
final class Still implements LoopDriver, Inbox
{
    private final Deque<InboxEvent> events = new ArrayDeque<>();

    @Override
    public void pause()
    {
        // Nothing to pause
    }

    @Override
    public void resume()
    {
        // Nothing to resume
    }

    @Override
    public void dropLag()
    {
        // No lag
    }

    @Override
    public void stop()
    {
        // Nothing to stop
    }

    @Override
    public void setTimeScale(double scale)
    {
        // No time
    }

    @Override
    public void iterate()
    {
        // Stepped by the recorder
    }

    @Override
    public boolean isRunning()
    {
        return true;
    }

    @Override
    public boolean post(InboxEvent event)
    {
        return events.add(event);
    }

    @Override
    public void deliverAll()
    {
        while (!events.isEmpty())
        {
            events.poll().deliver();
        }
    }

    @Override
    public long getDroppedCount()
    {
        return 0;
    }
}
