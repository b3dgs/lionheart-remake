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

import java.util.function.Consumer;

import com.b3dgs.lionheart.core.Event;
import com.b3dgs.lionheart.core.EventKind;

/**
 * The service that plays the sound effects. The logic never plays a sound: a system posts a
 * {@link EventKind#SOUND} event, and the service, a listener of the events of the
 * {@link com.b3dgs.lionheart.core.Simulation}, plays it after the systems of the step. {@link EffectService} plays
 * them over the audio of the engine, with the priorities of the original; {@link #SILENT} serves the tests and a game
 * without a sound device.
 */
public interface SoundService extends Consumer<Event>
{
    /** A service that plays nothing. */
    SoundService SILENT = (effect, x, y) ->
    {
        // Nothing to play.
    };

    /**
     * Play an effect.
     * 
     * @param effect The number of the effect (docs/reference/specs/audio.md).
     * @param x The horizontal place of the source, in meters, for the stereo.
     * @param y The vertical place of the source, in meters, y upwards.
     */
    void play(int effect, double x, double y);

    /**
     * Change the note of the effect that waits for the end of the step, the last accepted one of this step: the
     * original adds to {@code fxFreq} after {@code PlayFX}, so the change also falls on an effect accepted before
     * when the one just asked was refused (objects-common.md "Type 10", 2.2). Nothing if no effect waits. Nothing by
     * default.
     * 
     * @param notes The change, in half tones (the periods of the table of the original are about 2^(1/12) apart).
     */
    default void shift(int notes)
    {
        // No note.
    }

    /**
     * End the step, after the dispatch of its events: play what was kept. Nothing by default.
     */
    default void step()
    {
        // Played at once.
    }

    /**
     * Play the effect of a {@link EventKind#SOUND} event, change its note by a {@link EventKind#SOUND_NOTE} event,
     * ignore the other kinds.
     * 
     * @param event The event.
     */
    @Override
    default void accept(Event event)
    {
        if (event.getKind() == EventKind.SOUND)
        {
            play(event.getValue(), event.getX(), event.getY());
        }
        else if (event.getKind() == EventKind.SOUND_NOTE)
        {
            shift(event.getValue());
        }
    }
}
