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
package com.b3dgs.lionheart.actor.boss.phased;

import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Cells;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.core.Scale;

/**
 * Statue of the last boss in the map, and the lava.
 */
final class PhasedStatue
{
    /** Index of the column. */
    private static final int COLUMN = 0;
    /** Index of the row. */
    private static final int ROW = 1;
    /** Index of the columns. */
    private static final int COLUMNS = 2;
    /** Index of the rows. */
    private static final int ROWS = 3;
    /** Index of the first tile. */
    private static final int FIRST = 4;
    /** Values of the statue. */
    private static final int STATUE_VALUES = 5;

    /**
     * Write the statue or its empty place in the map (bosses.md, "The statue in colours 3, 4, 5").
     *
     * @param actors The actors of the play.
     * @param statue The value {@code statue}.
     * @param empty The value {@code empty}: its first tile and the tiles of a row of the tileset.
     * @param shown {@code true} for the statue, {@code false} for the empty place.
     */
    static void write(Actors actors, int[] statue, int[] empty, boolean shown)
    {
        if (statue.length != STATUE_VALUES || !shown && empty.length != 2)
        {
            return;
        }
        final Cells cells = actors.getCells();
        final int mapRows = (int) Math.round(MapUnits.mapHeight(actors) / Scale.TILE_PIXELS);
        for (int row = 0; row < statue[ROWS]; row++)
        {
            for (int column = 0; column < statue[COLUMNS]; column++)
            {
                final int tile;
                if (shown)
                {
                    tile = statue[FIRST] + row * statue[COLUMNS] + column;
                }
                else
                {
                    tile = empty[0] + row * empty[1] + column;
                }
                cells.setTile(statue[COLUMN] + column, mapRows - 1 - (statue[ROW] + row), tile, false);
            }
        }
    }

    /**
     * Set the lava counter and the rest line of the lava: the bottom of the map less the counter.
     *
     * @param actors The actors of the play.
     * @param lava The counter.
     */
    static void setLava(Actors actors, int lava)
    {
        PhasedFight.get(actors).setLava(lava);
        final WaterLine line = WaterLine.get(actors);
        line.setRest((int) Math.round(MapUnits.mapHeight(actors)) - lava);
    }

    /**
     * Hidden constructor.
     */
    private PhasedStatue()
    {
        throw new java.lang.UnsupportedOperationException();
    }
}
