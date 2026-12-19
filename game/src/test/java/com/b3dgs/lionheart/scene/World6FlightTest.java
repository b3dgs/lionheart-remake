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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.scroller.Mount;
import com.b3dgs.lionheart.actor.scroller.MountFireBall;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the flight of world 6 (hero.md, "8. Flight"; objects-castle-flight.md, "82 Flugdrache" and "86 Feuerball"): the
 * hero lands on the saddle of his dragon and flies, the orders move the dragon, it shoots its fire balls, the screen
 * scrolls by itself, and the switch to the metal dragon at 7777 gives a new dragon in its own map.
 */
final class World6FlightTest
{
    /** The first stage of the flight. */
    private static final ResourceKey FLIGHT = new ResourceKey("worlds/world-6/levels/6-1/stage.json");
    /** The metal dragon alone: 6_1 from its boss point. */
    private static final ResourceKey DRAGON = new ResourceKey("worlds/world-6/levels/6-e/stage.json");
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Steps to land on the saddle. */
    private static final int LAND = 30;
    /** Steps before the switch, at most. */
    private static final int SWITCH_STEPS = 400;
    /** The first picture of the flight. */
    private static final int FLYING = 117;
    /** Number of pictures of the flight. */
    private static final int FLYING_PICTURES = 4;
    /** Steps between two fire balls: the counter 20 down to -1. */
    private static final int SHOT_STEPS = 21;
    /** Width of the map of the metal dragon, pixels. */
    private static final int DRAGON_WIDTH = 800;

    /**
     * Create a play.
     * 
     * @param key The stage.
     * @return The play.
     */
    private static StagePlay create(ResourceKey key)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             StageStart.of(key),
                             Actions.createPlayers(1),
                             PlayTouch.split(new ViewSize(320, 240), 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Run steps, holding an action.
     * 
     * @param play The play.
     * @param steps The steps.
     * @param hold The action held, {@code null} for none.
     */
    private static void step(StagePlay play, int steps, Action hold)
    {
        final ActionFrame frame = new ActionFrame(Actions.LIST);
        final List<ActionFrame> inputs = new ArrayList<>(List.of(frame));
        for (int i = 0; i < steps; i++)
        {
            if (hold != null)
            {
                frame.setDigital(hold, true, i == 0, false);
            }
            play.step(inputs);
        }
    }

    /**
     * Find the dragon of the play.
     * 
     * @param actors The actors.
     * @return The dragon, {@link World#NO_OBJECT} for none.
     */
    private static long findMount(Actors actors)
    {
        long found = World.NO_OBJECT;
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getBehaviour() instanceof Mount)
            {
                found = id;
            }
        }
        return found;
    }

    /**
     * Find the fire balls of the play.
     * 
     * @param actors The actors.
     * @param found The fire balls found, completed.
     */
    private static void findFireBalls(Actors actors, Set<Long> found)
    {
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getBehaviour() instanceof MountFireBall)
            {
                found.add(Long.valueOf(id));
            }
        }
    }

    /**
     * Get the height of the dragon, pixels.
     * 
     * @param play The play.
     * @return Its y, up.
     */
    private static double getMountY(StagePlay play)
    {
        return Scale.toPixels(play.getActors().getTransformable(findMount(play.getActors())).getY());
    }

    /**
     * Assert the hero flies on his saddle, with a picture of the flight.
     * 
     * @param play The play.
     */
    private static void assertFlying(StagePlay play)
    {
        final Hero hero = play.getHeroes().get(play.getHero(0));
        assertTrue(hero.isFlying(), "flying");
        assertFalse(hero.isInAir(), "carried");
        assertEquals(-1, hero.getGround(), "on the saddle");
        assertTrue(hero.getPicture() >= FLYING && hero.getPicture() < FLYING + FLYING_PICTURES, "picture 117 to 120");
    }

    /**
     * Test the start of 6_1: the dragon is created above the hero, who lands on its saddle and flies, his pictures 117
     * to 120.
     */
    @Test
    void testSaddle()
    {
        try (StagePlay play = create(FLIGHT))
        {
            step(play, LAND, null);
            assertNotEquals(World.NO_OBJECT, findMount(play.getActors()));
            assertFlying(play);
            final Set<Integer> pictures = new HashSet<>();
            for (int i = 0; i < FLYING_PICTURES * 3 * 4; i++)
            {
                step(play, 1, null);
                assertFlying(play);
                pictures.add(Integer.valueOf(play.getHeroes().get(play.getHero(0)).getPicture()));
            }
            assertEquals(FLYING_PICTURES, pictures.size(), "117 + ((blowing >> 2) & 3)");
        }
    }

    /**
     * Test the orders: up and down move the dragon 2 pixels a step, one step later, and the hero with it; it stops at
     * its highest and lowest lines, and starts at the highest (the hero 72 lines under the line 83).
     */
    @Test
    void testOrders()
    {
        try (StagePlay play = create(FLIGHT))
        {
            step(play, LAND, null);
            final double start = getMountY(play);
            step(play, 10, Actions.UP);
            final double top = getMountY(play);
            assertEquals(start, top, 2.0, "created near its highest line");
            step(play, 10, Actions.DOWN);
            assertEquals(top - 2.0 * 9, getMountY(play), 2.0, "2 pixels a step down, one step later");
            assertFlying(play);
            final double down = getMountY(play);
            step(play, 10, Actions.UP);
            assertEquals(down + 2.0 * 9, getMountY(play), 2.0, "2 pixels a step up");
            assertFlying(play);

            step(play, 200, Actions.UP);
            final double highest = getMountY(play);
            step(play, 10, Actions.UP);
            assertEquals(highest, getMountY(play), 0.001, "stopped at the line 83");

            step(play, 300, Actions.DOWN);
            final double lowest = getMountY(play);
            step(play, 10, Actions.DOWN);
            assertEquals(lowest, getMountY(play), 0.001, "stopped at the line 324");
            assertEquals(324 - 83, highest - lowest, 4.0, "from the line 83 to the line 324");
        }
    }

    /**
     * Test the fire balls of the dragon in a stage: one each {@value #SHOT_STEPS} steps.
     */
    @Test
    void testFireBalls()
    {
        try (StagePlay play = create(FLIGHT))
        {
            final Set<Long> balls = new HashSet<>();
            final List<Integer> shots = new ArrayList<>();
            for (int i = 0; i < 100; i++)
            {
                final int before = balls.size();
                step(play, 1, null);
                findFireBalls(play.getActors(), balls);
                if (balls.size() > before)
                {
                    shots.add(Integer.valueOf(i));
                }
            }
            assertTrue(shots.size() >= 4, "fire balls shot: " + shots);
            for (int i = 1; i < shots.size(); i++)
            {
                assertEquals(SHOT_STEPS, shots.get(i).intValue() - shots.get(i - 1).intValue(), "shots " + shots);
            }
        }
    }

    /**
     * Test the screen of the flight: it scrolls by itself half a pixel a step, the hero with it.
     */
    @Test
    void testScroll()
    {
        try (StagePlay play = create(FLIGHT))
        {
            step(play, LAND, null);
            final int screen = play.getCamera(0).getScreenX();
            final double x = play.getPlace(0).getX();
            step(play, 100, null);
            assertEquals(50, play.getCamera(0).getScreenX() - screen, 1, "half a pixel a step");
            assertEquals(50.0, Scale.toPixels(play.getPlace(0).getX() - x), 1.0, "the hero with the screen");
            assertFlying(play);
        }
    }

    /**
     * Test the switch to the metal dragon at the boss point 7777: its own map, a new dragon, the hero flies on it and
     * the dragon does not shoot in the boss part.
     */
    @Test
    void testSwitch()
    {
        try (StagePlay play = create(DRAGON))
        {
            int steps = 0;
            while (!play.getBossSwitch().isSwitched() && steps < SWITCH_STEPS)
            {
                step(play, 1, null);
                steps++;
            }
            assertTrue(steps < SWITCH_STEPS, "switched at the boss point 7777");
            assertEquals(DRAGON_WIDTH, play.getStage().getWidthPixels(), "the map of 6_e");
            step(play, LAND, null);
            assertNotEquals(World.NO_OBJECT, findMount(play.getActors()));
            assertFlying(play);
            final Set<Long> balls = new HashSet<>();
            for (int i = 0; i < 50; i++)
            {
                step(play, 1, null);
                findFireBalls(play.getActors(), balls);
            }
            assertTrue(balls.isEmpty(), "no fire ball in the boss part");
            assertFlying(play);
        }
    }
}
