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
import java.util.List;
import java.util.function.IntConsumer;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.composition.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Play the playtests of world 5 in their normal levels at 50 steps per second, with no restart, and check the
 * expectations of their routes: the ride of 5_1 from its start to the switch to the airship at the boss point 7777
 * (hero.md, "Ride, world 5"; bosses.md, "Metal dragon and airship"; batch G18c).
 */
final class World5PlaytestTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Most bytes of a script. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** First picture of the rider (hero.md, "Ride, world 5"). */
    private static final int RIDER_FIRST = 109;
    /** Last picture of the rider. */
    private static final int RIDER_LAST = 112;
    /** First picture of the stroke 10 on the mount (hero/strokes.json). */
    private static final int MOUNT_STROKE_FIRST = 113;
    /** Last picture of the stroke 10 on the mount. */
    private static final int MOUNT_STROKE_LAST = 116;
    /** Pictures of the mount. */
    private static final int MOUNT_PICTURES = 14;
    /** Forced scrolling of the ride, pixels per step. */
    private static final int RIDE_SCROLL = 3;
    /** Steps of the pose of the victory over the helmsman, before the end of the stage. */
    private static final int VICTORY_POSE = 150;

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
     * Test that the script of 5_1 rides to the boss point 7777 with no restart and switches to the airship: the rider
     * shows the pictures 109 to 112 over the 14 pictures of the mount, strikes with the stroke 10 while carried,
     * never kneels, and the forced scrolling carries the camera by 3 pixels per step.
     */
    @Test
    void testStage51()
    {
        final JsonObject script = read("playtests/stage-5-1.json", "worlds/world-5/levels/5-1/stage.json");
        try (StagePlay play = create(script))
        {
            final PlaytestSearch.Route route = new PlaytestSearch.Route();
            final Hero hero = play.getHeroes().get(play.getHero(0));
            final StageCamera camera = play.getCamera(0);
            final boolean[] riders = new boolean[RIDER_LAST - RIDER_FIRST + 1];
            final boolean[] mounts = new boolean[MOUNT_PICTURES];
            final int[] seen = new int[3];
            final int[] screen = {camera.getScreenX(), 0};
            play(script, play, route, step ->
            {
                if (play.getBossSwitch().isSwitched())
                {
                    return;
                }
                final int picture = hero.getPicture();
                if (hero.isRiding() && !hero.isInAir())
                {
                    mounts[hero.getSteed().getMount()] = true;
                    if (picture >= RIDER_FIRST && picture <= RIDER_LAST)
                    {
                        riders[picture - RIDER_FIRST] = true;
                    }
                    else if (picture >= MOUNT_STROKE_FIRST && picture <= MOUNT_STROKE_LAST)
                    {
                        seen[0]++;
                    }
                }
                if (hero.isKneeling())
                {
                    seen[1]++;
                }
                if (camera.isForced())
                {
                    assertEquals(screen[0] + RIDE_SCROLL, camera.getScreenX(), "the forced scrolling at " + step);
                    seen[2]++;
                }
                screen[0] = camera.getScreenX();
            });
            assertTrue(play.getBossSwitch().isSwitched(), "switched to the airship");
            assertFalse(play.isGameOver());
            assertEquals(0, play.getRestarts(0));
            for (int i = 0; i < riders.length; i++)
            {
                assertTrue(riders[i], "rider picture " + (RIDER_FIRST + i));
            }
            for (int i = 0; i < mounts.length; i++)
            {
                assertTrue(mounts[i], "mount picture " + i);
            }
            assertTrue(seen[0] > 0, "the stroke 10 on the mount");
            assertEquals(0, seen[1], "never kneels");
            assertTrue(seen[2] > 0, "the forced scrolling");
            World1PlaytestTest.assertExpectations(script, route.getSeen());
        }
    }

    /**
     * Test that the script of the airship 5_e, played alone from its start on the mount, beats the helmsman with no
     * restart: the victory pose lasts 150 steps and ends the stage. The forced scrolling ({@code forceX} 0.5) acts only
     * while the hero sits on his mount: on the deck nothing scrolls by itself and the screen follows the hero
     * (objects-castle-flight.md, {@code forceX}: {@code dir_flag}, 27047-27063; camera-display.md, world 5).
     */
    @Test
    void testStage5e()
    {
        final JsonObject script = read("playtests/stage-5-e.json", "worlds/world-5/levels/5-e/stage.json");
        try (StagePlay play = create(script))
        {
            final PlaytestSearch.Route route = new PlaytestSearch.Route();
            final Hero hero = play.getHeroes().get(play.getHero(0));
            final StageCamera camera = play.getCamera(0);
            final int[] pose = new int[3];
            play(script, play, route, step ->
            {
                if (Heroes.isHappy(hero))
                {
                    pose[0]++;
                }
                if (play.getBossSwitch().isSwitched() && !hero.isInAir())
                {
                    if (hero.isRiding())
                    {
                        assertTrue(camera.isForced(), "forced on the mount at " + step);
                        pose[1]++;
                    }
                    else
                    {
                        assertFalse(camera.isForced(), "nothing scrolls by itself on the deck at " + step);
                        pose[2]++;
                    }
                }
            });
            assertTrue(pose[1] > 0, "on the mount");
            assertTrue(pose[2] > 0, "on the deck");
            assertTrue(play.isEnded(), "the stage ends");
            assertTrue(play.isBossVictory(), "the helmsman beaten");
            assertFalse(play.isGameOver());
            assertEquals(0, play.getRestarts(0));
            assertEquals(VICTORY_POSE, pose[0], "the steps of the victory pose");
            World1PlaytestTest.assertExpectations(script, route.getSeen());
        }
    }
}
