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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.weakpoint.DragonFight;
import com.b3dgs.lionheart.actor.boss.weakpoint.WeakPointRegistry;
import com.b3dgs.lionheart.actor.scroller.Mount;
import com.b3dgs.lionheart.actor.scroller.MountFireBall;
import com.b3dgs.lionheart.actor.thrower.ThrowerRegistry;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Play the playtests of world 6 in their normal levels at 50 steps per second, with no restart, and check the
 * expectations of their routes: the flight of 6_1 from its start to the switch to the metal dragon at the boss point
 * 7777, and the metal dragon 6_e played alone to its victory (hero.md, "8. Flight"; objects-castle-flight.md, "82
 * Flugdrache", "89 DracheHead", "101 Laterne").
 */
final class World6PlaytestTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Most bytes of a script. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps to land on the saddle, at most. */
    private static final int SADDLE = 4;
    /** The first picture of the flight. */
    private static final int FLYING = 117;
    /** Number of pictures of the flight. */
    private static final int FLYING_PICTURES = 4;
    /** Steps between two fire balls: the counter 20 down to -1. */
    private static final int SHOT_STEPS = 21;
    /** Most move of the dragon in a step, pixels: the orders up and down. */
    private static final double ORDER_MOVE = 2.0;
    /** Hits of the lantern. */
    private static final int LANTERN_HITS = 4;
    /** Steps of the pose of the victory over the metal dragon, before the end of the stage. */
    private static final int VICTORY_POSE = 200;
    /**
     * Most steps from a hit on the lantern to the hero on his dragon: without ground he falls through the deck, the
     * saddle 164 pixels under it, where the limit of the dragon near the metal dragon puts it (objects-castle-flight.md,
     * "82 Flugdrache", 2: the line 300; "101 Laterne": he lands on his dragon about 74 steps after the second hit of
     * {@code stage11_boss.avi}, while {@code noGround} lasts 106).
     */
    private static final int FALL_TO_DRAGON = 40;
    /** Steps checked after a restart. */
    private static final int RESTARTED_STEPS = 60;

    /**
     * Find an action by its name.
     *
     * @param name The name.
     * @return The action.
     */
    private static Action action(String name)
    {
        for (final Action action : Actions.LIST)
        {
            if (action.name().equals(name))
            {
                return action;
            }
        }
        throw new IllegalArgumentException(name);
    }

    /**
     * Read a script.
     *
     * @param file The script.
     * @param stageFile The stage the script must play.
     * @return The script.
     */
    private static JsonObject read(String file, String stageFile)
    {
        final ResourceKey key = new ResourceKey(file);
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(key, MAX_SCRIPT), key.path()).asObject();
        assertEquals(stageFile, script.get("level").asString());
        return script;
    }

    /**
     * Create the play of the stage of a script.
     *
     * @param script The script.
     * @return The play.
     */
    private static StagePlay create(JsonObject script)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(new ResourceKey(script.get("level").asString()),
                                            StageStart.NORMAL,
                                            1.0,
                                            LevelProgress.NO_ORDER,
                                            false),
                             Actions.createPlayers(1),
                             PlayTouch.split(SIZE, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Play the steps of a script, observing the route and calling a check after each step.
     *
     * @param script The script.
     * @param play The play.
     * @param route The route.
     * @param check The check after each step, given the step.
     */
    private static void play(JsonObject script, StagePlay play, PlaytestSearch.Route route, IntConsumer check)
    {
        final JsonArray events = script.get("input").asArray();
        final int steps = script.get("steps").asInt();
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        final boolean[] down = new boolean[Actions.LIST.size()];
        int next = 0;
        for (int step = 0; step < steps && !play.isEnded(); step++)
        {
            final boolean[] before = down.clone();
            while (next < events.size() && events.get(next).asObject().get("step").asInt() == step)
            {
                final JsonObject event = events.get(next).asObject();
                down[action(event.get("action").asString()).id()] = event.get("down").asBoolean();
                next++;
            }
            final ActionFrame input = inputs.get(0);
            input.clear();
            for (final Action action : Actions.LIST)
            {
                final int i = action.id();
                input.setDigital(action, down[i], down[i] && !before[i], !down[i] && before[i]);
            }
            play.step(inputs);
            route.observe(play, step);
            check.accept(step);
        }
    }

    /**
     * Find an actor whose behaviour is of a class, the last one in the order.
     *
     * @param actors The actors.
     * @param type The class of the behaviour.
     * @return The actor, {@link World#NO_OBJECT} for none.
     */
    private static long findBehaviour(Actors actors, Class<?> type)
    {
        long found = World.NO_OBJECT;
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && type.isInstance(actors.get(id).getBehaviour()))
            {
                found = id;
            }
        }
        return found;
    }

    /**
     * Find an actor of a type.
     *
     * @param actors The actors.
     * @param type The type.
     * @return The actor, {@link World#NO_OBJECT} for none.
     */
    private static long findType(Actors actors, int type)
    {
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getType() == type)
            {
                return id;
            }
        }
        return World.NO_OBJECT;
    }

    /**
     * Find the fire balls of the dragon.
     *
     * @param actors The actors.
     * @return Their objects.
     */
    private static Set<Long> findFireBalls(Actors actors)
    {
        final Set<Long> found = new HashSet<>();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getBehaviour() instanceof MountFireBall)
            {
                found.add(Long.valueOf(id));
            }
        }
        return found;
    }

    /**
     * Tell if the hero flies on the saddle of his dragon.
     *
     * @param hero The hero.
     * @return {@code true} on the saddle.
     */
    private static boolean isOnSaddle(Hero hero)
    {
        return hero.isFlying() && !hero.isInAir() && hero.getGround() < 0;
    }

    /**
     * Test that the script of 6_1 flies to the boss point 7777 with no restart and switches to the metal dragon: the
     * hero is on the saddle by step 4 and shows the pictures 117 to 120, the screen scrolls by itself half a pixel a
     * step, the dragon shoots a fire ball each 21 steps and its orders move it 2 pixels a step at most.
     */
    @Test
    void testStage61()
    {
        final JsonObject script = read("playtests/stage-6-1.json", "worlds/world-6/levels/6-1/stage.json");
        try (StagePlay play = create(script))
        {
            final PlaytestSearch.Route route = new PlaytestSearch.Route();
            final Actors actors = play.getActors();
            final StageCamera camera = play.getCamera(0);
            final boolean[] pictures = new boolean[FLYING_PICTURES];
            final int[] saddle = {-1};
            final int[] screen = {-1, -1, 0};
            final double[] mount = {Double.NaN};
            final int[] lastShot = {-1};
            final List<Integer> shots = new ArrayList<>();
            final Set<Long> balls = new HashSet<>();
            play(script, play, route, step ->
            {
                if (play.getBossSwitch().isSwitched())
                {
                    return;
                }
                final Hero hero = play.getHeroes().get(play.getHero(0));
                if (isOnSaddle(hero))
                {
                    if (saddle[0] < 0)
                    {
                        saddle[0] = step;
                    }
                    final int picture = hero.getPicture();
                    if (picture >= FLYING && picture < FLYING + FLYING_PICTURES)
                    {
                        pictures[picture - FLYING] = true;
                    }
                }
                if (camera.isForced())
                {
                    if (screen[0] < 0)
                    {
                        screen[0] = step;
                        screen[1] = camera.getScreenX();
                    }
                    screen[2] = step;
                    assertEquals((step - screen[0]) / 2.0, camera.getScreenX() - screen[1], 1.0, "the scrolling at " + step);
                }
                final long dragon = findBehaviour(actors, Mount.class);
                if (dragon != World.NO_OBJECT && saddle[0] >= 0)
                {
                    final double y = Scale.toPixels(actors.getTransformable(dragon).getY());
                    if (!Double.isNaN(mount[0]))
                    {
                        assertTrue(Math.abs(y - mount[0]) <= ORDER_MOVE + 0.01, "the move of the dragon at " + step);
                    }
                    mount[0] = y;
                }
                final Set<Long> now = findFireBalls(actors);
                for (final Long id : now)
                {
                    if (!balls.contains(id))
                    {
                        if (lastShot[0] >= 0)
                        {
                            shots.add(Integer.valueOf(step - lastShot[0]));
                        }
                        lastShot[0] = step;
                    }
                }
                balls.clear();
                balls.addAll(now);
            });
            assertTrue(play.getBossSwitch().isSwitched(), "switched to the metal dragon");
            assertFalse(play.isGameOver());
            assertEquals(0, play.getRestarts(0));
            assertTrue(saddle[0] >= 0 && saddle[0] <= SADDLE, "on the saddle by step 4: " + saddle[0]);
            for (int i = 0; i < pictures.length; i++)
            {
                assertTrue(pictures[i], "flight picture " + (FLYING + i));
            }
            assertTrue(screen[2] - screen[0] > 0, "the forced scrolling");
            assertFalse(shots.isEmpty(), "fire balls");
            for (final Integer interval : shots)
            {
                assertEquals(SHOT_STEPS, interval.intValue(), "steps between two fire balls");
            }
            World1PlaytestTest.assertExpectations(script, route.getSeen());
        }
    }

    /**
     * Test that the script of the metal dragon 6_e, played alone from the boss point of 6_1, beats it with no restart:
     * the new dragon never shoots, the head, the lantern and the thrower come after the switch (sooner than in the
     * original: the window of the logic of the base view is wider), the lantern takes four
     * hits, after the first one the hero without ground falls through the deck onto his dragon (no invented ground in
     * 6_e), the head explodes, and the victory pose lasts 200 steps and ends the stage.
     */
    @Test
    void testStage6e()
    {
        final JsonObject script = read("playtests/stage-6-e.json", "worlds/world-6/levels/6-e/stage.json");
        try (StagePlay play = create(script))
        {
            final PlaytestSearch.Route route = new PlaytestSearch.Route();
            final Actors actors = play.getActors();
            final int[] seen = {-1, -1, -1, -1, 0, 0};
            final int[] kept = {-1};
            final int[] hits = {0};
            final int[] fall = {-1, -1};
            play(script, play, route, step ->
            {
                if (seen[0] < 0 && play.getBossSwitch().isSwitched())
                {
                    seen[0] = step;
                }
                if (seen[1] < 0 && findType(actors, WeakPointRegistry.WEAK_POINT) != World.NO_OBJECT)
                {
                    seen[1] = step;
                }
                if (seen[2] < 0 && findType(actors, WeakPointRegistry.NECK_HEAD) != World.NO_OBJECT)
                {
                    seen[2] = step;
                }
                if (seen[3] < 0 && findType(actors, ThrowerRegistry.GRENADE_THROWER) != World.NO_OBJECT)
                {
                    seen[3] = step;
                }
                if (!findFireBalls(actors).isEmpty())
                {
                    seen[4]++;
                }
                if (Heroes.isHappy(play.getHeroes().get(play.getHero(0))))
                {
                    seen[5]++;
                }
                final int now = BossPart.get(actors).getKept();
                if (kept[0] >= 0 && now >= 0 && now < kept[0])
                {
                    hits[0] += kept[0] - now;
                }
                if (now >= 0)
                {
                    kept[0] = now;
                }
                if (hits[0] > 0 && fall[0] < 0)
                {
                    fall[0] = step;
                }
                if (fall[1] < 0
                    && hits[0] > 0
                    && DragonFight.get(actors).isNoGround()
                    && play.getHeroes().get(play.getHero(0)).isFlying())
                {
                    fall[1] = step;
                }
            });
            assertTrue(play.isEnded(), "the stage ends");
            assertTrue(play.getBossSwitch().isEnded(), "the metal dragon beaten");
            assertFalse(play.isGameOver());
            assertEquals(0, play.getRestarts(0));
            assertTrue(seen[0] >= 0, "switched to the map of the metal dragon");
            // The window of the logic of the base view creates them earlier than the original (owner, 2026-12-24), never
            // inside the frame (PlaytestViewsTest.testLargerViews); the view of the original keeps its timing
            // (PlaytestViewsTest.testOriginalUnchanged).
            assertTrue(seen[1] > seen[0], "the lantern comes after the switch: " + seen[1]);
            assertTrue(seen[2] > seen[0], "the head comes after the switch: " + seen[2]);
            assertTrue(seen[3] > seen[0], "the thrower comes after the switch: " + seen[3]);
            assertEquals(0, seen[4], "the new dragon does not shoot");
            assertEquals(LANTERN_HITS, hits[0], "the hits on the lantern");
            assertTrue(fall[1] >= 0 && fall[1] - fall[0] <= FALL_TO_DRAGON,
                       "through the deck onto his dragon without ground: " + fall[0] + " to " + fall[1]);
            assertEquals(World.NO_OBJECT, findType(actors, WeakPointRegistry.NECK_HEAD), "the head exploded");
            assertEquals(VICTORY_POSE, seen[5], "the steps of the victory pose");
            World1PlaytestTest.assertExpectations(script, route.getSeen());
        }
    }

    /**
     * Test that a hero who dies during the retreat of the metal dragon restarts the fight as it began: his ground, the
     * scrolling of the boss part and the shots that follow it, although the retreat was never ended.
     */
    @Test
    void testRestartDuringRetreat()
    {
        final JsonObject script = read("playtests/stage-6-e.json", "worlds/world-6/levels/6-e/stage.json");
        try (StagePlay play = create(script))
        {
            final Actors actors = play.getActors();
            final int[] force = {0, 0};
            final int[] restarted = {-1};
            play(script, play, new PlaytestSearch.Route(), step ->
            {
                if (restarted[0] >= 0)
                {
                    return;
                }
                if (play.getRestarts(0) > 0)
                {
                    restarted[0] = step;
                    checkStart(play, force[0]);
                    assertEquals(force[0], ShotField.get(actors).getForceX(), "the shots follow the boss part again");
                }
                else if (!DragonFight.get(actors).isControlled())
                {
                    force[0] = play.getCamera(0).getForce();
                    force[1] = ShotField.get(actors).getForceX();
                }
                else if (!play.getHeroes().get(play.getHero(0)).isDying())
                {
                    assertTrue(DragonFight.get(actors).isNoGround(), "the retreat is started");
                    play.getFights().kill(0);
                }
            });
            assertTrue(restarted[0] >= 0, "restarted");
            final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
            for (int step = 0; step < RESTARTED_STEPS; step++)
            {
                play.step(inputs);
                checkStart(play, force[0]);
            }
            assertEquals(force[1], ShotField.get(actors).getForceX(), "the scrolling the shots followed before the hit");
        }
    }

    /**
     * Check that the fight against the metal dragon is as before the first hit on its lantern.
     *
     * @param play The play.
     * @param force The scrolling of the boss part, 16.16 pixels by step.
     */
    private static void checkStart(StagePlay play, int force)
    {
        final DragonFight fight = DragonFight.get(play.getActors());
        assertFalse(fight.isControlled(), "the lantern gives no scrolling");
        assertFalse(fight.isNoGround(), "the deck is there");
        assertEquals(force, play.getCamera(0).getForce(), "the scrolling of the boss part");
    }
}
