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
package com.b3dgs.lionheart.gallery;

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * What plays the sounds and the music of the gallery. The launcher owns the audio (a backend per platform, and the
 * decoder of the music, which needs natives), so it gives the gallery a jukebox, or none: {@link #SILENT}.
 */
public interface Jukebox
{
    /** A jukebox that plays nothing. */
    Jukebox SILENT = new Jukebox()
    {
        @Override
        public void play(ResourceKey file)
        {
            // Nothing to play.
        }

        @Override
        public void stop()
        {
            // Nothing is playing.
        }

        @Override
        public boolean isPlaying(ResourceKey file)
        {
            return false;
        }
    };

    /**
     * Play a file, the one that plays stopped first.
     * 
     * @param file The sound ({@code wav}) or the music ({@code sa}).
     */
    void play(ResourceKey file);

    /**
     * Stop what plays.
     */
    void stop();

    /**
     * Check what plays.
     * 
     * @param file The file.
     * @return {@code true} if this file plays.
     */
    boolean isPlaying(ResourceKey file);
}
