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
package com.b3dgs.lionheart.actor.device;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Cells;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.CollisionLayers;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 15: a part to destroy, created by a destroy generator on a destructible cell (docs/reference/specs/
 * objects-common.md, "Type 15: destroy part"). It does not move. Any hit destroys it: the effect of a hit, the cell
 * loses its ground, its tile and the tiles above and below change by the tables of its type file, debris is thrown (as
 * on a fast Amiga everywhere, requirement P9), and it is removed. The changes last until the stage is loaded again,
 * also after a death (requirement B8).
 * 
 * <p>
 * Values of the type file: {@code "middle"}, {@code "above"}, {@code "below"}, lists of pairs of tiles, old then new.
 * The middle tile loses its marks and becomes the new one, or no tile when it is not in the table; a neighbour not in
 * its table, or without tile, does not change and keeps its marks.
 */
public final class BreakablePart implements ActorBehaviour
{
    /** Name of the table of the middle tile. */
    public static final String VALUE_MIDDLE = "middle";
    /** Name of the table of the tile above. */
    public static final String VALUE_ABOVE = "above";
    /** Name of the table of the tile below. */
    public static final String VALUE_BELOW = "below";
    /** Parameter 1 of a debris that goes to the left. */
    private static final int DEBRIS_LEFT = 1;
    /** Parameter 1 of a debris that goes to the right. */
    private static final int DEBRIS_RIGHT = 0;

    /** {@code true} once its cell is no more listed: removed at its next step. */
    private boolean dismissed;

    /**
     * Get the new tile of a table.
     * 
     * @param table The pairs of tiles, old then new.
     * @param tile The old tile.
     * @param missing The tile when it is not in the table.
     * @return The new tile.
     */
    static int change(int[] table, int tile, int missing)
    {
        int changed = missing;
        for (int i = 0; i + 1 < table.length; i += 2)
        {
            if (table[i] == tile)
            {
                changed = table[i + 1];
            }
        }
        return changed;
    }

    /**
     * Create the behaviour.
     */
    public BreakablePart()
    {
        super();
    }

    /**
     * Dismiss it: its cell is no more near a hero.
     */
    void dismiss()
    {
        dismissed = true;
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.STAR);
        actor.setBits(Actor.CHECKING | Actor.HITABLE);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (dismissed)
        {
            actors.erase(id);
        }
        else if (actor.getContacts().isGotHit())
        {
            actors.sound(id, HitCheck.SOUND_HIT);
            final Transformable transformable = actors.getTransformable(id);
            final int column = (int) Math.floor(transformable.getX());
            final int row = (int) Math.floor(transformable.getY() - Scale.TILE_METERS / 2.0);
            final Cells cells = actors.getCells();
            if (cells != null)
            {
                breakCell(cells, actor.getKind(), column, row);
            }
            debris(actors, transformable);
            actors.erase(id);
        }
    }

    /**
     * Break the cell and change the tiles around it.
     * 
     * @param cells The cells of the level.
     * @param kind The kind, with the tables.
     * @param column The column of the cell.
     * @param row The row of the cell.
     */
    private static void breakCell(Cells cells, ActorKind kind, int column, int row)
    {
        cells.clearGround(column, row);
        final int middle = change(kind.getInts(VALUE_MIDDLE), cells.getTile(column, row), Cells.NO_TILE);
        cells.setTile(column, row, middle, false);
        neighbour(cells, kind.getInts(VALUE_ABOVE), column, row + 1);
        neighbour(cells, kind.getInts(VALUE_BELOW), column, row - 1);
    }

    /**
     * Change a neighbour by its table.
     * 
     * @param cells The cells of the level.
     * @param table The table of the neighbour.
     * @param column The column of the neighbour.
     * @param row The row of the neighbour.
     */
    private static void neighbour(Cells cells, int[] table, int column, int row)
    {
        final int tile = cells.getTile(column, row);
        if (tile != Cells.NO_TILE)
        {
            final int changed = change(table, tile, tile);
            if (changed != tile)
            {
                cells.setTile(column, row, changed, true);
            }
        }
    }

    /**
     * Throw debris at its place: the first of the play to the left, then they alternate.
     * 
     * @param actors The actors of the play.
     * @param transformable Its position.
     */
    private static void debris(Actors actors, Transformable transformable)
    {
        final ActorKind kind = actors.getSet().getRole(ActorSet.PART_DESTROYED);
        if (kind != null)
        {
            final int way = actors.nextDebrisRight() ? DEBRIS_RIGHT : DEBRIS_LEFT;
            final double x = transformable.getX();
            final double top = transformable.getY();
            actors.create(kind, Placed.at(kind.getType(), x, top, 0, way), x, top);
        }
    }

    @Override
    public int getLayer()
    {
        return CollisionLayers.DEVICE;
    }
}
