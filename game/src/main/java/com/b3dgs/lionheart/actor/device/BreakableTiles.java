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

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.physics.MarkQuery;
import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.CollisionLayers;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;

/**
 * Type 14: a destroy generator, invisible, keeping one part to destroy ({@link BreakablePart}) on each destructible
 * cell near each hero (docs/reference/specs/objects-common.md, "Type 14: destroy generator"). Several can be active:
 * only the first created works in a step. Its position has no meaning beyond its window.
 * 
 * <p>
 * The area near a hero: 4 columns from 22 pixels left of his middle (the {@code heroX - 6} of the original, whose
 * {@code heroX} is 16 pixels left of the middle), and 7 rows from the row under his feet upwards. The cells marked
 * {@link Marks#DESTRUCTIBLE} are listed from the bottom row up, left to right; a part on a cell no more listed is
 * removed, a listed cell without part gets one. A cell of column 0 is never covered, as in the original.
 */
public final class BreakableTiles implements ActorBehaviour
{
    /** Columns of the area. */
    public static final int AREA_COLUMNS = 4;
    /** Rows of the area. */
    public static final int AREA_ROWS = 7;
    /** Distance from the middle of the hero to the left of the area, 22 pixels. */
    private static final double LEFT = Scale.toMeters(22.0);
    /** Most cells of the area of the heroes. */
    private static final int CELLS = AREA_COLUMNS * AREA_ROWS * 2;

    /** The columns of the cells listed. */
    private final int[] columns = new int[CELLS];
    /** The rows of the cells listed. */
    private final int[] rows = new int[CELLS];
    /** Number of cells listed. */
    private int listed;

    /**
     * Create the behaviour.
     */
    public BreakableTiles()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.STAR);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final Simulation simulation = actors.getSimulation();
        final Parts parts = actors.getShared(Parts.class, Parts::new);
        final MarkQuery marks = simulation.getCollision().getMarkQuery();
        if (marks == null || !parts.claim(simulation.getStepCount()))
        {
            return;
        }
        listed = 0;
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final long hero = simulation.getHero(player);
            if (hero != World.NO_OBJECT && simulation.getWorld().isAlive(hero))
            {
                list(simulation, hero, marks);
            }
        }
        keep(actors, parts);
        final ActorKind kind = actors.getSet().getRole(ActorSet.PART);
        for (int i = 0; kind != null && i < listed; i++)
        {
            final double x = columns[i];
            final double top = rows[i] + Scale.TILE_METERS;
            parts.add(actors.create(kind, Placed.at(kind.getType(), x, top, 0), x, top));
        }
    }

    /**
     * List the destructible cells near a hero.
     * 
     * @param simulation The play.
     * @param hero The hero.
     * @param marks The marks of the cells.
     */
    private void list(Simulation simulation, long hero, MarkQuery marks)
    {
        final Transformable transformable = simulation.getTransformables().get(hero);
        final Collidable box = simulation.getCollidables().get(hero);
        final double middle = transformable.getX() + box.getOffsetX();
        final double feet = transformable.getY() + box.getOffsetY() - box.getHeight() / 2.0;
        final int left = (int) Math.floor(middle - LEFT);
        final int bottom = (int) Math.floor(feet - Scale.TILE_METERS);
        for (int row = bottom; row < bottom + AREA_ROWS; row++)
        {
            for (int column = Math.max(1, left); column < left + AREA_COLUMNS; column++)
            {
                final double half = Scale.TILE_METERS / 2.0;
                if ((marks.getMarks(column + half, row + half) & Marks.DESTRUCTIBLE) != 0 && !isListed(column, row))
                {
                    columns[listed] = column;
                    rows[listed] = row;
                    listed++;
                }
            }
        }
    }

    /**
     * Tell if a cell is listed.
     * 
     * @param column The column.
     * @param row The row.
     * @return {@code true} if listed.
     */
    private boolean isListed(int column, int row)
    {
        return find(column, row) >= 0;
    }

    /**
     * Find a cell in the list.
     * 
     * @param column The column.
     * @param row The row.
     * @return The index, -1 if not listed.
     */
    private int find(int column, int row)
    {
        int found = -1;
        for (int i = 0; found < 0 && i < listed; i++)
        {
            if (columns[i] == column && rows[i] == row)
            {
                found = i;
            }
        }
        return found;
    }

    /**
     * Keep the parts on the cells listed, take their cells out of the list, dismiss the others.
     * 
     * @param actors The actors of the play.
     * @param parts The parts.
     */
    private void keep(Actors actors, Parts parts)
    {
        final World world = actors.getSimulation().getWorld();
        int i = 0;
        while (i < parts.size())
        {
            final long part = parts.get(i);
            if (world.isAlive(part) || world.isPending(part))
            {
                final int index = world.isAlive(part) ? findPart(actors, part) : -1;
                if (index >= 0)
                {
                    remove(index);
                    i++;
                }
                else if (world.isAlive(part))
                {
                    ((BreakablePart) actors.get(part).getBehaviour()).dismiss();
                    parts.removeAt(i);
                }
                else
                {
                    i++;
                }
            }
            else
            {
                parts.removeAt(i);
            }
        }
    }

    /**
     * Find the cell of a part in the list.
     * 
     * @param actors The actors of the play.
     * @param part The part, alive.
     * @return The index in the list, -1 if not listed.
     */
    private int findPart(Actors actors, long part)
    {
        final Transformable transformable = actors.getTransformable(part);
        final int column = (int) Math.floor(transformable.getX());
        final int row = (int) Math.floor(transformable.getY() - Scale.TILE_METERS / 2.0);
        return find(column, row);
    }

    /**
     * Take a cell out of the list.
     * 
     * @param index The index of the cell.
     */
    private void remove(int index)
    {
        System.arraycopy(columns, index + 1, columns, index, listed - index - 1);
        System.arraycopy(rows, index + 1, rows, index, listed - index - 1);
        listed--;
    }

    @Override
    public int getLayer()
    {
        return CollisionLayers.DEVICE;
    }
}
