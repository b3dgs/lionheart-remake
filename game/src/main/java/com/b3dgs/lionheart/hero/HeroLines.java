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
package com.b3dgs.lionheart.hero;

import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.MarkQuery;
import com.b3dgs.lionengine.physics.Slope;
import com.b3dgs.lionengine.physics.TileShapes;
import com.b3dgs.lionengine.traits.CollisionSystem;

/**
 * The cells of the stage as the ropes and the ledges read them: their marks and their slopes, those the collision has
 * at the time. No cell is solid: nothing refuses a climb in the original (hero.md, "Climb").
 * 
 * @param collision The collision of the play, whose tiles change with the stage.
 */
record HeroLines(CollisionSystem collision) implements TileShapes, MarkQuery
{
    @Override
    public int query(Box area, Box[] results)
    {
        return 0;
    }

    @Override
    public int querySlopes(Box area, Slope[] results)
    {
        return collision.getTiles() instanceof final TileShapes tiles ? tiles.querySlopes(area, results) : 0;
    }

    @Override
    public int getMarks(double x, double y)
    {
        final MarkQuery marks = collision.getMarkQuery();
        return marks == null ? 0 : marks.getMarks(x, y);
    }

    @Override
    public int query(Box area, int mask, Box[] results)
    {
        final MarkQuery marks = collision.getMarkQuery();
        return marks == null ? 0 : marks.query(area, mask, results);
    }
}
