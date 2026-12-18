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

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * An effect of a module of sounds, a row of {@code sounds/sounds.json} (audio.md, "Which instrument").
 * 
 * @param effect The number of the effect.
 * @param lock The ticks the song does not use the voice of the effect, and during which a lower priority is refused.
 * @param priority The priority, signed.
 * @param file The sample, {@code null} for a synthetic effect, which has no sample (the game plays nothing for it).
 */
public record SoundEffect(int effect, int lock, int priority, ResourceKey file)
{
    /**
     * Check that the effect has a sample to play.
     * 
     * @return {@code true} if it plays something.
     */
    public boolean isAudible()
    {
        return file != null;
    }
}
