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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionheart.view.ActorSprites;
import com.b3dgs.lionheart.view.SpriteWater;
import com.b3dgs.lionheart.view.StagePicture;

/**
 * What draws a map of a play: its actors in the colours of its tiles, the picture of each view and the colours of the
 * heroes in its water. The one of a boss part with a map of its own is made with the stage, before it is shown.
 * 
 * @param actors The actors.
 * @param pictures The picture of each view.
 * @param waters The colours of the heroes in the water of each view, {@code null} without water.
 */
record DrawnMap(ActorSprites actors, List<StagePicture> pictures, List<SpriteWater> waters)
{
    /**
     * Get the releases of all it holds.
     * 
     * @return The releases, to run once it is no more drawn.
     */
    List<Runnable> getReleases()
    {
        final List<Runnable> releases = new ArrayList<>();
        for (final StagePicture picture : pictures)
        {
            releases.add(picture::close);
        }
        for (final SpriteWater water : waters)
        {
            if (water != null)
            {
                releases.add(water::close);
            }
        }
        releases.addAll(actors.takeReleases());
        return releases;
    }
}
