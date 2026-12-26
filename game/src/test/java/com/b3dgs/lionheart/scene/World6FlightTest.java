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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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
    /** The effect of the dragon of the hero who spits (audio.md, "Which instrument"). */
    private static final int DRAGON_SPITS = 57;
    /** Steps before the switch, at most. */
    private static final int SWITCH_STEPS = 400;
    /** The first picture of the flight. */
    private static final int FLYING = 117;
    /** Number of pictures of the flight. */
    private static final int FLYING_PICTURES = 4;
    /** Steps between two fire balls: the counter 20 down to -1. */
    private static final int SHOT_STEPS = 21;
    /** Steps of a cycle of the saddle: 13 pictures of 3 steps. */
    private static final int SADDLE_CYCLE = 39;
    /** Heights of the hero bobbed by the saddle without input: -1 to 5 pixels. */
    private static final int SADDLE_HEIGHTS = 7;
    /** Most difference of the height of the hero over his dragon between two steps, pixels: the saddle bobs by 6. */
    private static final double SADDLE_SLACK = 6.0;
    /** Steps holding down to bring the dragon under the line 128 over the bottom of the map. */
    private static final int LOW_STEPS = 150;
    /** The line 128 pixels over the bottom of the map: {@code fakeGround} at the start of the flight. */
    private static final double FLIGHT_LINE = 128.0;
    /** Vertical speed of a hit, pixels by step. */
    private static final double HIT_UP = 6.0;
    /** Horizontal speed of a hit, pixels by step. */
    private static final double HIT_ASIDE = 2.0;
    /** Invincibility of a hit, steps. */
    private static final int HIT_PUSHED = 135;
    /** Most steps from the hit to the landing. */
    private static final int HIT_STEPS = 100;
    /** Steps of the flight before the hit of the jump, the dragon brought down so the camera can follow him up. */
    private static final int JUMP_BEFORE = 170;
    /** Steps holding down before the hit of the jump. */
    private static final int JUMP_DOWN = 80;
    /**
     * Rise of the feet of a hero hurt on his dragon over his saddle, pixels: 1 of the lift and 44 of the throw (6_1
     * recording: 34 from the first picture of the hit, frame 8868, to the top, frame 8880, after a first step of 7 to 11).
     */
    private static final double JUMP_RISE = 45.0;
    /** Error of the measure of the rise in the recording, pixels. */
    private static final double JUMP_RISE_SLACK = 2.0;
    /** Steps from the hit to the top of the jump (recording: frames 8880 to 8882, 13 to 15 steps after the hit). */
    private static final int JUMP_APEX = 14;
    /** Most steps from the hit to the saddle (recording: 26 frames, 8868 to 8894, the dragon some pixels higher). */
    private static final int JUMP_LANDING = 29;
    /** Fewest pixels aside with his dragon (recording: 17 pixels from frame 8866 to 8894). */
    private static final double JUMP_ASIDE_MIN = 14.0;
    /** Most pixels aside with his dragon. */
    private static final double JUMP_ASIDE_MAX = 18.0;
    /** Fewest pixels the camera follows him up: 85 % of his rise, the drop of the saddle apart (recording: 43). */
    private static final int JUMP_CAMERA = 30;
    /**
     * Steps of a picture of the saddle: in the boss part it sets {@code flying} in the first step of each, and the
     * picture of the flight comes one step later.
     */
    private static final int SADDLE_STEP = 3;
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
     * Test the fire balls of the dragon in a stage: one each {@value #SHOT_STEPS} steps, each with the sound 57
     * only once it is turned on.
     * 
     * @param sounds {@code true} to turn on the effects that the original never asks.
     */
    @ParameterizedTest
    @ValueSource(booleans =
    {
        false, true
    })
    void testFireBalls(boolean sounds)
    {
        try (StagePlay play = create(FLIGHT))
        {
            play.getSimulation().getEvents().setNewSounds(sounds);
            final Set<Long> balls = new HashSet<>();
            final List<Integer> shots = new ArrayList<>();
            final List<Integer> heard = new ArrayList<>();
            for (int i = 0; i < 100; i++)
            {
                final int before = balls.size();
                step(play, 1, null);
                findFireBalls(play.getActors(), balls);
                if (play.getLog().isHeard(DRAGON_SPITS))
                {
                    heard.add(Integer.valueOf(i));
                }
                if (balls.size() > before)
                {
                    shots.add(Integer.valueOf(i));
                }
            }
            assertTrue(shots.size() >= 4, "fire balls shot: " + shots);
            assertEquals(sounds ? shots : List.of(), heard);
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
     * Test the vertical camera of the flight without input: {@code (heroY - heroCenter + dracheOffset) x 85 / 100}
     * (camera-display.md, "Camera, vertical") does not move while the saddle bobs the hero by -1 to 5 pixels, because
     * its {@code dracheOffset} is the one of the same step (objects-castle-flight.md, "82 Flugdrache", parts: every
     * step, {@code dracheOffset} = {@code offsets[k]}); one step late it shook the screen by a pixel (owner,
     * 2026-12-21). Two cycles of the saddle, before the first wave flyers reach the hero (step 146, created by the
     * window of the logic, docs/remake/views.md, "Decisions", 1).
     */
    @Test
    void testCameraStill()
    {
        try (StagePlay play = create(FLIGHT))
        {
            step(play, LAND, null);
            final int screenY = play.getCamera(0).getScreenY();
            final Set<Double> feet = new HashSet<>();
            for (int i = 0; i < SADDLE_CYCLE * 2; i++)
            {
                step(play, 1, null);
                assertFlying(play);
                assertEquals(screenY, play.getCamera(0).getScreenY(), "the camera at " + i);
                feet.add(Double.valueOf(Scale.toPixels(play.getPlace(0).getY())));
            }
            assertEquals(SADDLE_HEIGHTS, feet.size(), "the saddle bobs the hero by -1 to 5 pixels");
        }
    }

    /**
     * Test a hit on the dragon low in the map, under the line 128 pixels over the bottom of the map: thrown up by 6
     * pixels a step and 2 aside (hero-fight.md, "Sources of damage"), the hero falls back on his saddle, which the
     * dragon keeps under him. The flight has no invented ground ({@code fakeGround} = 16384 from the first step of the
     * dragon, objects-castle-flight.md, "82 Flugdrache"): he used to land on the line 128 and stay above his dragon
     * (owner, 2026-12-21).
     */
    @Test
    void testHitLow()
    {
        try (StagePlay play = create(FLIGHT))
        {
            step(play, LAND, null);
            step(play, LOW_STEPS, Actions.DOWN);
            step(play, 1, null);
            assertFlying(play);
            final double onSaddle = Scale.toPixels(play.getPlace(0).getY()) - getMountY(play);
            assertTrue(Scale.toPixels(play.getPlace(0).getY()) < FLIGHT_LINE, "the hero under the line 128");

            final Hero hero = play.getHeroes().get(play.getHero(0));
            hero.throwBack(play.getPlace(0), -Scale.toSpeed(HIT_ASIDE), Scale.toSpeed(HIT_UP), Scale.toMeters(1.0));
            hero.setPushed(HIT_PUSHED);
            int steps = 0;
            do
            {
                step(play, 1, null);
                steps++;
            }
            while (play.getHeroes().get(play.getHero(0)).isInAir() && steps < HIT_STEPS);
            assertTrue(steps < HIT_STEPS, "landed after the hit");
            assertFlying(play);
            assertEquals(onSaddle,
                         Scale.toPixels(play.getPlace(0).getY()) - getMountY(play),
                         SADDLE_SLACK,
                         "back on his saddle");
        }
    }

    /**
     * Test a hit on the dragon against the recording of 6_1 of the owner (2 min 57 s, frames 8864 to 8994, two steps of
     * the hero per picture): a slight jump, thrown up by 6 pixels a step and 2 aside (hero-fight.md, "Sources of
     * damage"), 45 pixels up at the 14th step, the camera following him up, the dragon aligned under him and back on
     * the saddle; hit on his dragon he blinks, in the air and back on his saddle, two steps hidden out of eight, by the
     * pictures of the flight ({@link PlayDrawing#isHidden(Hero, boolean)}, owner, 2026-12-24), though the stage rule
     * {@code blink} of 6_1 is off.
     */
    @Test
    void testHitJump()
    {
        try (StagePlay play = create(FLIGHT))
        {
            step(play, LAND, null);
            step(play, JUMP_BEFORE, null);
            step(play, JUMP_DOWN, Actions.DOWN);
            step(play, 1, null);
            assertFlying(play);
            final double feet = Scale.toPixels(play.getPlace(0).getY());
            final double x = Scale.toPixels(play.getPlace(0).getX());
            final int camera = play.getCamera(0).getScreenY();

            final Hero hero = play.getHeroes().get(play.getHero(0));
            hero.throwBack(play.getPlace(0), -Scale.toSpeed(HIT_ASIDE), Scale.toSpeed(HIT_UP), Scale.toMeters(1.0));
            hero.setPushed(HIT_PUSHED);
            double top = feet;
            int apex = 0;
            int highest = camera;
            int steps = 0;
            int hiddenInAir = 0;
            final boolean rule = play.getBossSwitch().getFile().rules().blink();
            assertFalse(rule, "6_1 has no blink by its rule");
            do
            {
                step(play, 1, null);
                steps++;
                final double now = Scale.toPixels(play.getPlace(0).getY());
                if (now > top)
                {
                    top = now;
                    apex = steps;
                }
                highest = Math.min(highest, play.getCamera(0).getScreenY());
                assertEquals(hero.getPushed() / 2 % PlayDrawing.BLINK == 0,
                             PlayDrawing.isHidden(hero, rule),
                             "blink in the air at " + steps);
                hiddenInAir += PlayDrawing.isHidden(hero, rule) ? 1 : 0;
            }
            while (hero.isInAir() && steps < HIT_STEPS);

            assertEquals(JUMP_RISE, top - feet, JUMP_RISE_SLACK, "rise");
            assertEquals(JUMP_APEX, apex, "top of the jump");
            assertTrue(steps <= JUMP_LANDING, "back on the saddle after " + steps);
            assertFlying(play);
            final double aside = x - Scale.toPixels(play.getPlace(0).getX());
            assertTrue(aside >= JUMP_ASIDE_MIN && aside <= JUMP_ASIDE_MAX, "aside " + aside);
            assertTrue(camera - highest >= JUMP_CAMERA, "the camera follows him up by " + (camera - highest));
            assertTrue(hiddenInAir > 0, "he blinks in the air");
            int hiddenOnSaddle = 0;
            for (int i = steps; i < HIT_PUSHED; i++)
            {
                step(play, 1, null);
                if (hero.getPushed() != 0)
                {
                    assertEquals(hero.getPushed() / 2 % PlayDrawing.BLINK == 0,
                                 PlayDrawing.isHidden(hero, rule),
                                 "blink on the saddle at " + i);
                }
                hiddenOnSaddle += PlayDrawing.isHidden(hero, rule) ? 1 : 0;
            }
            assertEquals(0, hero.getPushed(), "invincibility over");
            assertFalse(PlayDrawing.isHidden(hero, rule), "shown once invincible no more");
            assertTrue(hiddenOnSaddle >= (HIT_PUSHED - JUMP_LANDING) / PlayDrawing.BLINK - 2,
                       "he blinks on his saddle, a quarter of the steps: " + hiddenOnSaddle);
        }
    }

    /**
     * Test a hit on the dragon low in the map of the metal dragon, 6_e: as in 6_1 the first step of the dragon clears
     * {@code fakeGround} (objects-castle-flight.md, "82 Flugdrache": created once by the switch to 6_e), so the hurt
     * hero falls back on his saddle, not on the line 128 pixels over the bottom of the map; there the saddle decides
     * that he flies, in the first step of its next picture.
     */
    @Test
    void testHitLowBossPart()
    {
        try (StagePlay play = create(DRAGON))
        {
            int steps = 0;
            while (!play.getBossSwitch().isSwitched() && steps < SWITCH_STEPS)
            {
                step(play, 1, null);
                steps++;
            }
            step(play, LAND, null);
            assertFlying(play);
            assertTrue(Double.isNaN(play.getHeroes().getRideGround()), "no invented ground in 6_e");
            step(play, LOW_STEPS, Actions.DOWN);
            step(play, 1, null);
            assertFlying(play);
            assertTrue(Scale.toPixels(play.getPlace(0).getY()) < FLIGHT_LINE, "the hero under the line 128");
            final double onSaddle = Scale.toPixels(play.getPlace(0).getY()) - getMountY(play);
            final Hero hero = play.getHeroes().get(play.getHero(0));
            hero.throwBack(play.getPlace(0), -Scale.toSpeed(HIT_ASIDE), Scale.toSpeed(HIT_UP), Scale.toMeters(1.0));
            hero.setPushed(HIT_PUSHED);
            steps = 0;
            do
            {
                step(play, 1, null);
                steps++;
            }
            while (hero.isInAir() && steps < HIT_STEPS);
            assertTrue(steps < HIT_STEPS, "landed after the hit");
            step(play, SADDLE_STEP + 1, null);
            assertFlying(play);
            assertEquals(onSaddle,
                         Scale.toPixels(play.getPlace(0).getY()) - getMountY(play),
                         SADDLE_SLACK,
                         "back on his saddle");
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
