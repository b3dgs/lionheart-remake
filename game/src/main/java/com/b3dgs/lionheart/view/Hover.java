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
package com.b3dgs.lionheart.view;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.scroller.Mount;

/**
 * The hover of the airship of 5_e and of the metal dragon of 6_e ({@code realSchweben}: hero.md, "1. Hover";
 * camera-display.md, "What is shown"): the tiles and the objects on them are drawn 0 to {@value #LINES_MAX} lines
 * higher than their place, and so is a hero who stands on them. A hero carried by his mount or by his dragon, the mount
 * and the dragon are drawn at their place.
 * 
 * <p>
 * The height goes by 1/{@value #PARTS} line at each step to a target, drawn at random once the one before is reached.
 * It is a matter of drawing only: the rules of the play do not read it, and its random source is its own, so a recorded
 * play does not change with it. It depends on the number of steps of the play alone, so the views of both sides of a
 * network game show the same. Allocates nothing but its random source at a restart of the steps.
 * </p>
 */
public final class Hover
{
    /** Parts of a line: the change of the height by step is one of them. */
    static final int PARTS = 8;
    /** Highest place, lines. */
    static final int LINES_MAX = 7;
    /** Number of targets, parts of a line from 0. */
    static final int TARGETS = PARTS * (LINES_MAX + 1);
    /** Seed of the random source of the drawing. */
    private static final long SEED = 5L;

    /**
     * Get the kinds drawn at their place on a map that hovers: the dragon of the hero and its parts, whose pictures
     * take the hover off again (objects-castle-flight.md, "82 Flugdrache", 5; objects-swamp-tower.md, "Flying
     * dragon", 6).
     * 
     * @param set The kinds of the map.
     * @return The kinds that do not hover, empty without a dragon.
     */
    static Set<ActorKind> getStill(ActorSet set)
    {
        final Set<ActorKind> still = Collections.newSetFromMap(new IdentityHashMap<>());
        final ActorKind mount = Mount.findKind(set);
        if (mount != null)
        {
            still.add(mount);
            for (final int part : mount.getInts(Mount.PARTS))
            {
                still.add(set.getEnemy(part));
            }
        }
        return still;
    }

    /** The random source of the drawing. */
    private RandomSource random = new RandomSource(SEED);
    /** The lines each hero is drawn higher, by index of player. */
    private final int[] heroes;
    /** Height of the map ({@code currSchwebenY}), parts of a line. */
    private int height;
    /** Target of the height ({@code schwebenY}), parts of a line. */
    private int target;
    /** Steps done. */
    private long clock;
    /** Lines the map is drawn higher. */
    private int lines;
    /** {@code true} on a map that hovers. */
    private boolean hovering;

    /**
     * Create the hover, at rest.
     * 
     * @param players The number of players.
     */
    public Hover(int players)
    {
        super();

        heroes = new int[players];
    }

    /**
     * Set if the map hovers from the next step on.
     * 
     * @param hovering {@code true} on the map of the airship or of the metal dragon, else it stays at its place.
     */
    public void setHovering(boolean hovering)
    {
        this.hovering = hovering;
    }

    /**
     * Move the map to a step of the play. Once it hovers its lines go to the height by one at most.
     * 
     * @param steps The steps of the play.
     */
    public void step(long steps)
    {
        if (steps < clock)
        {
            random = new RandomSource(SEED);
            clock = 0L;
            height = 0;
            target = 0;
        }
        while (clock < steps)
        {
            advance();
            clock++;
        }
        lines += Integer.signum((hovering ? height / PARTS : 0) - lines);
    }

    /**
     * Do a step: a new target when the one before is reached, else 1/{@value #PARTS} line to it.
     */
    private void advance()
    {
        if (height == target)
        {
            target = random.nextInt(TARGETS);
        }
        else
        {
            height += Integer.signum(target - height);
        }
    }

    /**
     * Move a hero by one step to a height, by a line at most, so that he leaves his mount and lands on it without a
     * jolt.
     * 
     * @param player The player of the hero.
     * @param to The height of the map ({@link #getLines()}), 0 on his mount or his dragon.
     */
    public void stepHero(int player, int to)
    {
        heroes[player] += Integer.signum(to - heroes[player]);
    }

    /**
     * Get the height of the map ({@code realSchweben}).
     * 
     * @return The lines the tiles and the objects are drawn higher, 0 to {@value #LINES_MAX}.
     */
    public int getLines()
    {
        return lines;
    }

    /**
     * Get the height of a hero.
     * 
     * @param player The player of the hero.
     * @return The lines he is drawn higher, 0 to {@value #LINES_MAX}.
     */
    public int getHeroLines(int player)
    {
        return heroes[player];
    }
}
