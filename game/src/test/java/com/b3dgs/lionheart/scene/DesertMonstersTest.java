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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The monsters of the Desert in the play of {@code d-1} (docs/remake/desert.md, "Actors"): the hero hit by each one,
 * each one hit by each stroke that reaches it.
 */
final class DesertMonstersTest
{
    /** The stage. */
    private static final ResourceKey STAGE = new ResourceKey("worlds/desert/levels/d-1/stage.json");
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Type of the sting of the scorpion. */
    private static final int STING = 25;
    /** Type of the scorpion. */
    private static final int SCORPION = 105;
    /** Steps for the actors near the camera to appear. */
    private static final int APPEAR = 2;
    /** Steps of the wait for a hit taken. */
    private static final int WAIT = 400;
    /** Places of the hero beside a monster, pixels from the middle of its box. */
    private static final int[] BESIDE =
    {
        -40, -32, -24, -16, -8, 8, 16, 24, 32, 40
    };

    /**
     * Create the run of the stage, the hero placed.
     * 
     * @param x The middle of the hero, meters.
     * @param feet His feet, meters.
     * @param hits The types of the hits given and taken, {@link HitProbes} names.
     * @return The run.
     */
    private static RouteSearch.Run create(double x, double feet, List<String> hits)
    {
        final StagePlay play = RouteSearch.create(STAGE, SIZE);
        final RouteSearch.Run run = new RouteSearch.Run(play);
        HitProbes.listen(play, hits::add);
        run.step(0);
        play.place(0, x, feet);
        for (int i = 0; i < APPEAR; i++)
        {
            run.step(0);
        }
        return run;
    }

    /**
     * Get the keys of actions.
     * 
     * @param actions The actions.
     * @return The bits.
     */
    private static int keys(Action... actions)
    {
        int keys = 0;
        for (final Action action : actions)
        {
            keys |= RouteSearch.bit(action);
        }
        return keys;
    }

    /**
     * Find the nearest living actor of a type.
     * 
     * @param actors The actors.
     * @param type The type.
     * @param x The place to be near, meters.
     * @return The actor, {@link World#NO_OBJECT} for none.
     */
    private static long find(Actors actors, int type, double x)
    {
        long found = World.NO_OBJECT;
        double best = Double.POSITIVE_INFINITY;
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getType() == type && !actors.get(id).isDead())
            {
                final double distance = Math.abs(actors.getCenterX(id) - x);
                if (distance < best)
                {
                    best = distance;
                    found = id;
                }
            }
        }
        return found;
    }

    /**
     * Test that a monster hurts the hero standing in its way.
     * 
     * @param type The type of the monster.
     * @param x The middle of the hero, meters.
     * @param feet His feet, meters.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "3, 15.0, 6", "105, 24.5, 8", "106, 50.5, 6", "107, 35.5, 7"
    })
    void testHurts(int type, double x, double feet)
    {
        final List<String> hits = new ArrayList<>();
        try (RouteSearch.Run run = create(x, feet, hits))
        {
            for (int i = 0; i < WAIT && !hits.contains(HitProbes.HURT + type); i++)
            {
                run.step(0);
            }
        }
        assertTrue(hits.contains(HitProbes.HURT + type) || type == SCORPION && hits.contains(HitProbes.HURT + STING),
                   hits::toString);
    }

    /**
     * Test which strokes reach a monster: the hero beside it, at each place of {@link #BESIDE}, looking at it, strokes
     * three times. The scarab is too low for the strokes that start above the knees (spin, up, jump); the scorpion is
     * too low for the up stroke, and its sting hurts the hero who jumps at its front; the vulture flies over the leg
     * sweep.
     * 
     * @param type The type of the monster.
     * @param x The middle of the hero at the start, meters.
     * @param feet His feet, meters.
     * @param expected The strokes that hit it, as {@code forward spin up sweep jump downward}, one letter each:
     *            {@code y} for a hit, {@code n} for none.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "3, 15.0, 6, ynyyny", "105, 24.5, 8, yynyny", "106, 50.5, 6, yyyyyy", "107, 35.5, 7, yyynyy"
    })
    void testStrokes(int type, double x, double feet, String expected)
    {
        final StringBuilder found = new StringBuilder();
        for (int stroke = 0; stroke < 6; stroke++)
        {
            found.append(isHit(type, x, feet, stroke) ? 'y' : 'n');
        }
        assertEquals(expected, found.toString());
    }

    /**
     * Tell if a stroke hits a monster from one of the places beside it.
     * 
     * @param type The type of the monster.
     * @param x The middle of the hero at the start, meters.
     * @param feet His feet, meters.
     * @param stroke The stroke: 0 forward, 1 spin, 2 up, 3 leg sweep, 4 jump, 5 downward.
     * @return {@code true} if one hits it.
     */
    private static boolean isHit(int type, double x, double feet, int stroke)
    {
        for (final int beside : BESIDE)
        {
            final List<String> hits = new ArrayList<>();
            try (RouteSearch.Run run = create(x, feet, hits))
            {
                final StagePlay play = run.getPlay();
                for (int i = 0; i < 3 && !hits.contains(HitProbes.HIT + type); i++)
                {
                    final long monster = find(play.getActors(), type, x);
                    if (monster == World.NO_OBJECT)
                    {
                        break;
                    }
                    final double middle = play.getActors().getCenterX(monster);
                    final double heroX = middle + Scale.toMeters(beside);
                    final boolean right = beside < 0;
                    if (stroke == 5)
                    {
                        play.place(0, heroX, play.getActors().getTop(monster) + Scale.toMeters(8.0));
                    }
                    else
                    {
                        play.place(0, heroX, feet);
                    }
                    play.getHeroes().get(play.getHero(0)).setRight(right);
                    play.getStock(0).setHitPoints(play.getStock(0).getHearts());
                    strike(run, stroke, right);
                }
            }
            if (hits.contains(HitProbes.HIT + type))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Play a stroke, then release the keys.
     * 
     * @param run The run.
     * @param stroke The stroke: 0 forward, 1 spin, 2 up, 3 leg sweep, 4 jump, 5 downward.
     * @param right {@code true} if the monster is on the right.
     */
    private static void strike(RouteSearch.Run run, int stroke, boolean right)
    {
        final Action toward = right ? Actions.RIGHT : Actions.LEFT;
        final Action away = right ? Actions.LEFT : Actions.RIGHT;
        final int[][] script = switch (stroke)
        {
            case 0 -> new int[][]
            {
                {
                    24, keys(toward, Actions.ATTACK)
                }
            };
            case 1 -> new int[][]
            {
                {
                    28, keys(away, Actions.ATTACK)
                }
            };
            case 2 -> new int[][]
            {
                {
                    24, keys(Actions.UP, Actions.ATTACK)
                }
            };
            case 3 -> new int[][]
            {
                {
                    4, keys(Actions.DOWN)
                },
                {
                    26, keys(Actions.DOWN, toward, Actions.ATTACK)
                }
            };
            case 4 -> new int[][]
            {
                {
                    1, keys(Actions.JUMP)
                },
                {
                    29, keys(Actions.JUMP, Actions.ATTACK)
                }
            };
            default -> new int[][]
            {
                {
                    30, keys(Actions.DOWN, Actions.ATTACK)
                }
            };
        };
        for (final int[] hold : script)
        {
            for (int i = 0; i < hold[0]; i++)
            {
                run.step(hold[1]);
            }
        }
        for (int i = 0; i < 12; i++)
        {
            run.step(0);
        }
    }
}
