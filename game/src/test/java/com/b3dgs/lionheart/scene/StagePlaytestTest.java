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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Play the playtest of the stage 1_1 in its normal levels, from its start to its exit: the stage ends within the
 * steps of the script, at 50 steps per second, and the hero passes the checkpoints of the level in their order.
 */
final class StagePlaytestTest
{
    /** The playtest of 1_1. */
    static final ResourceKey SCRIPT = new ResourceKey("playtests/stage-1-1.json");
    /** The playtest of 1_1 that takes the crystals and the potions. */
    static final ResourceKey PICKUPS = new ResourceKey("playtests/stage-1-1-pickups.json");
    /** Key of the number of pickups taken at the end, in the map of the probes met. */
    private static final String TAKEN = "taken";
    /** Least pickups taken by the second playtest of 1_1. */
    private static final int PICKUPS_TAKEN = 6;
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Most bytes of a script. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);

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
     * Test that the script ends 1_1 and meets its expectations.
     */
    @Test
    void testScriptEndsTheStage()
    {
        final Map<String, Integer> seen = new HashMap<>();
        assertExpectations(play(SCRIPT, seen), seen);
    }

    /**
     * Test that the second script of 1_1 takes the crystals and the potions, is heard taking them and ends the stage.
     */
    @Test
    void testPickupsScriptEndsTheStage()
    {
        final Map<String, Integer> seen = new HashMap<>();
        assertExpectations(play(PICKUPS, seen), seen);

        assertTrue(seen.containsKey("sfx0"), "The crystal is heard");
        assertTrue(seen.containsKey("pickups"));
        assertTrue(seen.get(TAKEN).intValue() >= PICKUPS_TAKEN, () -> "Taken " + seen.get(TAKEN));
    }

    /**
     * Check the boolean expectations of a script against the probes met.
     * 
     * @param script The script.
     * @param seen The first step of each event probe met.
     */
    private static void assertExpectations(JsonObject script, Map<String, Integer> seen)
    {
        final JsonArray expect = script.get("expect").asArray();
        for (int i = 0; i < expect.size(); i++)
        {
            final JsonObject expectation = expect.get(i).asObject();
            final String probe = expectation.get("probe").asString();
            if (expectation.has("equals") && expectation.get("equals").getKind() == JsonValue.Kind.BOOLEAN)
            {
                final boolean expected = expectation.get("equals").asBoolean();
                final Integer step = seen.get(probe);
                assertEquals(expected, step != null && step <= expectation.get("by").asInt(), probe);
            }
        }
    }

    /**
     * Test that an effect the route never meets is not seen, so a script expecting it would fail.
     */
    @Test
    void testEffectNotMetIsMissing()
    {
        final Map<String, Integer> seen = new HashMap<>();
        play(SCRIPT, seen);

        assertTrue(seen.containsKey("sfx6"), "The stroke is met");
        assertFalse(seen.containsKey("sfx0"), "No pickup is taken on the route");
        assertFalse(seen.containsKey("pickups"));
    }

    /**
     * Get the name of the event probe of a pose, as the playtest hook of the editor names it.
     * 
     * @param pose The pose.
     * @return The probe.
     */
    private static String poseProbe(String pose)
    {
        final StringBuilder name = new StringBuilder("became");
        for (final String word : pose.split("-"))
        {
            if (!word.isEmpty())
            {
                name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return name.toString();
    }

    /**
     * Play a script of 1_1 to its end, and keep the first step of each effect, pose, contact and pickup met, and the
     * number of pickups taken.
     * 
     * @param key The script.
     * @param seen The first step of each event probe met, filled, and the pickups taken under {@link #TAKEN}.
     * @return The script.
     */
    private static JsonObject play(ResourceKey key, Map<String, Integer> seen)
    {
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(key, MAX_SCRIPT), key.path())
                                                  .asObject();
        final ResourceKey stage = new ResourceKey(script.get("level").asString());
        assertEquals(StoryPlayTest.STAGE, stage);
        final JsonArray events = script.get("input").asArray();
        final int steps = script.get("steps").asInt();
        try (StagePlay play = new StagePlay(RESOURCES,
                                            new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                                            new StageStart(stage,
                                                           StageStart.NORMAL,
                                                           1.0,
                                                           LevelProgress.NO_ORDER,
                                                           false),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(SIZE, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE)))
        {
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            final boolean[] down = new boolean[Actions.LIST.size()];
            int next = 0;
            int order = LevelProgress.NO_ORDER;
            String pose = "";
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
                assertTrue(play.getProgress().getOrder() >= order);
                order = play.getProgress().getOrder();
                final String now = play.getHeroes().getPose(play.getHeroes().get(play.getHero(0)));
                if (!now.equals(pose))
                {
                    seen.putIfAbsent(poseProbe(now), step);
                    pose = now;
                }
                for (int effect = 0; effect < StagePlay.EFFECTS; effect++)
                {
                    if (play.getLog().isHeard(effect))
                    {
                        seen.putIfAbsent("sfx" + effect, step);
                    }
                }
                if (play.isCarried(0))
                {
                    seen.putIfAbsent("carried", step);
                }
                if (play.getLog().getPickups() > 0)
                {
                    seen.putIfAbsent("pickups", step);
                }
            }
            assertTrue(play.isEnded(), () -> "Reached x " + Scale.toPixels(play.getPlace(0).getX()));
            assertFalse(play.isGameOver());
            assertEquals(0, play.getRestarts(0));
            assertEquals(0, play.getProgress().getExitPlayer());
            assertTrue(play.getSimulation().getStepCount() <= steps);
            seen.put(TAKEN, Integer.valueOf(play.getLog().getPickups()));
        }
        return script;
    }
}
