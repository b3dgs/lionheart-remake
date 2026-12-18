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
 * Where the music is played: one song at a time. There is no fade, no master volume and the filter of the original is
 * never on while something is heard (audio.md, "Stop, fade, filter"), so a port has nothing more to offer.
 */
public interface MusicOutput
{
    /**
     * Play a song from its start, looping, the one that plays stopped first.
     * 
     * @param file The module.
     * @param track The track of the song in the module, from 1.
     */
    void play(ResourceKey file, int track);

    /**
     * Stop the music.
     */
    void stop();
}
