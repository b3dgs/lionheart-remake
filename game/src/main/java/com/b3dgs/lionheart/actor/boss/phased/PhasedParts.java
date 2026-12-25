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

import java.util.Arrays;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.part.PassivePart;
import com.b3dgs.lionheart.core.Scale;

/**
 * The eight parts of the demon of boss 7 (docs/reference/specs/bosses.md, "Boss 7: the demon"): created as it stands
 * up, driven by it, erased in its jump and exploded at its death.
 */
final class PhasedParts
{
    /** The parts alive. */
    private long[] partIds = new long[0];

    /**
     * Create the parts, none yet.
     */
    PhasedParts()
    {
        super();
    }

    /**
     * Create the eight parts at its place, driven by it, playing its chunk.
     *
     * @param actors The actors of the play.
     * @param actor The trait of the demon.
     * @param x Its left, pixels.
     * @param y Its top, pixels from the top of the map.
     */
    void create(Actors actors, Actor actor, double x, double y)
    {
        final int[] range = actor.getKind().getInts(PhasedBoss.PARTS);
        if (range.length != 2 || range[1] < range[0])
        {
            return;
        }
        partIds = new long[range[1] - range[0] + 1];
        int count = 0;
        for (int enemy = range[0]; enemy <= range[1]; enemy++)
        {
            final ActorKind kind = actors.getSet().getEnemy(enemy);
            if (kind != null)
            {
                final long part = MapUnits.launch(actors, kind, x, y, Placed.LARGE_WINDOW);
                actors.get(part).getAnimation().start(PhasedBoss.DIE);
                if (actors.get(part).getBehaviour() instanceof final PassivePart driven)
                {
                    driven.setMarks(PassivePart.DRIVEN);
                }
                partIds[count] = part;
                count++;
            }
        }
        partIds = Arrays.copyOf(partIds, count);
    }

    /**
     * Give the parts the move of the demon and its offset.
     * 
     * @param actors The actors of the play.
     * @param moveX The move of the step, pixels.
     * @param lift The offset, meters up.
     */
    void drive(Actors actors, double moveX, double lift)
    {
        for (final long part : partIds)
        {
            if (actors.exists(part)
                && actors.get(part).getBehaviour() instanceof final PassivePart driven)
            {
                driven.setSpeed(Scale.toMeters(moveX), 0.0);
                driven.setPartOffset(0.0, lift);
            }
        }
    }

    /**
     * Start a chunk on the demon and its parts.
     * 
     * @param actors The actors of the play.
     * @param actor The trait of the demon.
     * @param chunk The chunk.
     * @param backward {@code true} to play it backwards.
     */
    void start(Actors actors, Actor actor, String chunk, boolean backward)
    {
        if (backward)
        {
            PhasedAnimations.startAllBackward(actors, actor, partIds, chunk);
        }
        else
        {
            PhasedAnimations.startAll(actors, actor, partIds, chunk);
        }
    }

    /**
     * Erase or explode the parts.
     *
     * @param actors The actors of the play.
     * @param explode {@code true} to explode them.
     */
    void erase(Actors actors, boolean explode)
    {
        for (final long part : partIds)
        {
            if (actors.exists(part) && !actors.get(part).isErased())
            {
                if (explode)
                {
                    actors.explode(part);
                }
                else
                {
                    actors.erase(part);
                }
            }
        }
        partIds = new long[0];
    }

    /**
     * Get the parts alive.
     * 
     * @return The count.
     */
    int getCount()
    {
        return partIds.length;
    }
}
