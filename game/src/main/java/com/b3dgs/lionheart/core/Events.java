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
package com.b3dgs.lionheart.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.b3dgs.lionengine.ecs.World;

/**
 * The events of a step: posted by the systems during the step, then given by {@link #dispatch()} to every listener,
 * in the order of posting, after the systems of the world and before the cameras move. The queue is empty between two
 * steps. Its entries are kept from one step to the next, so a step allocates nothing once the queue has grown to the
 * busiest step.
 */
public final class Events
{
    /** Entries ready at the start. */
    private static final int INITIAL_CAPACITY = 64;

    /** The listeners, in the order they were added. */
    private final List<Consumer<Event>> listeners = new ArrayList<>();
    /** The entries, the first {@link #count} posted in this step. */
    private Event[] entries = new Event[INITIAL_CAPACITY];
    /** Number of events posted in this step. */
    private int count;
    /** The effects that the original never asks are asked. */
    private boolean newSounds;

    /**
     * Create an empty queue.
     */
    public Events()
    {
        super();
        for (int i = 0; i < entries.length; i++)
        {
            entries[i] = new Event();
        }
    }

    /**
     * Add a listener: the sound service, the panel, the flow of the stage.
     * 
     * @param listener The listener.
     */
    public void addListener(Consumer<Event> listener)
    {
        listeners.add(listener);
    }

    /**
     * Set if the effects that the original never asks, 9, 23 and 57, are asked. They are not: nothing of the game turns
     * them on (owner; docs/remake/sound.md, "The three effects").
     * 
     * @param newSounds {@code true} to ask them.
     */
    public void setNewSounds(boolean newSounds)
    {
        this.newSounds = newSounds;
    }

    /**
     * Post a sound effect.
     * 
     * @param effect The number of the effect (docs/reference/specs/audio.md).
     * @param x The horizontal place of the source, in meters.
     * @param y The vertical place of the source, in meters, y upwards.
     */
    public void sound(int effect, double x, double y)
    {
        post(EventKind.SOUND, Event.NONE, World.NO_OBJECT, World.NO_OBJECT, effect, x, y);
    }

    /**
     * Post a sound effect of a hero, heard in the middle by his player (docs/remake/sound.md, "Stereo").
     * 
     * @param player The index of the player.
     * @param effect The number of the effect (docs/reference/specs/audio.md).
     * @param x The horizontal place of the source, in meters.
     * @param y The vertical place of the source, in meters, y upwards.
     */
    public void heroSound(int player, int effect, double x, double y)
    {
        post(EventKind.SOUND, player, World.NO_OBJECT, World.NO_OBJECT, effect, x, y);
    }

    /**
     * Post a sound effect that the original never asks, nothing while they are off ({@link #setNewSounds(boolean)}).
     * 
     * @param player The index of the player for an effect of a hero, {@link Event#NONE} for another.
     * @param effect The number of the effect (docs/reference/specs/audio.md).
     * @param x The horizontal place of the source, in meters.
     * @param y The vertical place of the source, in meters, y upwards.
     */
    public void newSound(int player, int effect, double x, double y)
    {
        if (newSounds)
        {
            heroSound(player, effect, x, y);
        }
    }

    /**
     * Post a change of the note of the sound effect that waits for the end of the step.
     * 
     * @param notes The change, in half tones.
     * @param x The horizontal place of the object that asks it, in meters.
     * @param y The vertical place of the object that asks it, in meters, y upwards.
     */
    public void soundNote(int notes, double x, double y)
    {
        post(EventKind.SOUND_NOTE, Event.NONE, World.NO_OBJECT, World.NO_OBJECT, notes, x, y);
    }

    /**
     * Post a hit.
     * 
     * @param source The object that strikes.
     * @param target The object struck.
     * @param strength The hit points taken.
     */
    public void hit(long source, long target, int strength)
    {
        post(EventKind.HIT, Event.NONE, source, target, strength, 0.0, 0.0);
    }

    /**
     * Post a pickup.
     * 
     * @param player The index of the player who takes it.
     * @param actor The actor taken.
     * @param type The type of the actor.
     */
    public void pickup(int player, long actor, int type)
    {
        post(EventKind.PICKUP, player, actor, World.NO_OBJECT, type, 0.0, 0.0);
    }

    /**
     * Post the end of the stage.
     * 
     * @param player The index of the player who ends it.
     * @param exit The number of the exit taken, a link of the story.
     */
    public void stageEnd(int player, int exit)
    {
        post(EventKind.STAGE_END, player, World.NO_OBJECT, World.NO_OBJECT, exit, 0.0, 0.0);
    }

    /**
     * Post a checkpoint reached (requirement P3): the stage restarts there. Posted by the rules of the stage when a
     * hero reaches a checkpoint of the level farther than the one kept, so each checkpoint once.
     *
     * @param player The index of the player who reaches it.
     * @param order The order of the checkpoint in the level file, the value of the event; the source is none, a
     *            checkpoint of the level file is not an object.
     */
    public void checkpoint(int player, int order)
    {
        post(EventKind.CHECKPOINT, player, World.NO_OBJECT, World.NO_OBJECT, order, 0.0, 0.0);
    }

    /**
     * Post a hero eaten by a plant (objects-common.md, "Type 8"): the fight makes him sink, then die.
     * 
     * @param player The index of the player eaten.
     * @param plant The plant that eats him.
     */
    public void eaten(int player, long plant)
    {
        post(EventKind.EATEN, player, plant, World.NO_OBJECT, 0, 0.0, 0.0);
    }

    /**
     * Give each event of the step to each listener, in the order of posting, then empty the queue. An event posted by
     * a listener is given in the same call.
     */
    public void dispatch()
    {
        for (int i = 0; i < count; i++)
        {
            final Event event = entries[i];
            for (int j = 0; j < listeners.size(); j++)
            {
                listeners.get(j).accept(event);
            }
        }
        count = 0;
    }

    /**
     * Get the number of events posted and not yet dispatched.
     * 
     * @return The number of events.
     */
    int getCount()
    {
        return count;
    }

    /**
     * Get an event posted and not yet dispatched.
     * 
     * @param index The rank of the event, in the order of posting.
     * @return The event, valid until the dispatch.
     * @throws IndexOutOfBoundsException If no event has this rank.
     */
    Event get(int index)
    {
        if (index < 0 || index >= count)
        {
            throw new IndexOutOfBoundsException("Event " + index + " of " + count);
        }
        return entries[index];
    }

    /**
     * Post an event.
     * 
     * @param kind The kind.
     * @param player The index of the player, {@link Event#NONE} if none.
     * @param source The object at the origin, {@link World#NO_OBJECT} if none.
     * @param target The object concerned, {@link World#NO_OBJECT} if none.
     * @param value The number carried.
     * @param x The horizontal place, in meters.
     * @param y The vertical place, in meters, y upwards.
     */
    private void post(EventKind kind, int player, long source, long target, int value, double x, double y)
    {
        if (count == entries.length)
        {
            final Event[] grown = new Event[entries.length * 2];
            System.arraycopy(entries, 0, grown, 0, entries.length);
            for (int i = entries.length; i < grown.length; i++)
            {
                grown[i] = new Event();
            }
            entries = grown;
        }
        entries[count].set(kind, player, source, target, value, x, y);
        count++;
    }
}
