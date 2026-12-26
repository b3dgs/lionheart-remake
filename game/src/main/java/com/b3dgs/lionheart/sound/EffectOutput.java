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

/**
 * Where the effects chosen by {@link EffectService} are played.
 */
@FunctionalInterface
public interface EffectOutput
{
    /**
     * Play an effect.
     * 
     * @param effect The effect, with a sample.
     * @param notes The change of its note, in half tones (0 for its own note, docs/reference/specs/audio.md,
     *            "Sound effects").
     * @param pan Where it is heard ({@link SoundPan}).
     */
    void play(SoundEffect effect, int notes, double pan);

    /**
     * Tell if the last effect played is not over. {@code false} by default.
     * 
     * @return {@code true} if it sounds.
     */
    default boolean isPlaying()
    {
        return false;
    }

    /**
     * Read the sample of an effect that plays later, so that it is played without reading a file. Nothing by default.
     * 
     * @param effect The effect, with a sample.
     */
    default void prepare(SoundEffect effect)
    {
        // Read when played.
    }

    /**
     * Cut the effect that plays, if any. Nothing by default.
     */
    default void stop()
    {
        // Nothing to cut.
    }
}
