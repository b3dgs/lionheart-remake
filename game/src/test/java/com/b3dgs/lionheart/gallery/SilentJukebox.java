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
 * A jukebox that plays nothing, for the tests of the gallery that hear nothing.
 */
final class SilentJukebox implements Jukebox
{
    /**
     * Create the jukebox.
     */
    SilentJukebox()
    {
        super();
    }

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
}
