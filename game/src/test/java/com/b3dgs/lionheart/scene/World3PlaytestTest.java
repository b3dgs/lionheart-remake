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

import java.util.Map;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Play the playtests of the stages of world 3 in their normal levels (3-1 so far; 3-2 and 3-3 have none yet), from their start to their exit: each stage ends
 * within the steps of its script, at 50 steps per second, with no restart, and the route meets the effects, poses,
 * rides and pickups its script expects (docs/levels.md, "What a playtest expects").
 */
final class World3PlaytestTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Most bytes of a script. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Size of the view, the one of the search of the playtests. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Name of the member of the step of an expectation. */
    private static final String BY = "by";
    /** Name of the member of the value of an expectation. */
    private static final String EQUALS = "equals";

    /**
     * Test that the script of a stage ends it and meets its expectations.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "3-1", "3-2", "3-3"
    })
    void testScriptEndsTheStage(String stage)
    {
        final ResourceKey key = new ResourceKey("playtests/stage-" + stage + ".json");
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(key, MAX_SCRIPT), key.path()).asObject();
        final ResourceKey level = new ResourceKey(script.get("level").asString());
        assertEquals(new ResourceKey("worlds/world-3/levels/" + stage + "/stage.json"), level);
        final int steps = script.get("steps").asInt();
        try (RouteSearch.Run run = new RouteSearch.Run(RouteSearch.create(level, SIZE)))
        {
            for (final RouteSearch.Hold hold : RouteSearch.read(script))
            {
                run.play(hold);
            }
            final StagePlay play = run.getPlay();
            assertTrue(play.isEnded(), () -> "Reached x " + Scale.toPixels(run.getX()));
            assertFalse(play.isGameOver());
            assertEquals(0, play.getRestarts(0));
            assertEquals(0, play.getProgress().getExitPlayer());
            assertTrue(play.getSimulation().getStepCount() <= steps);
            assertExpectations(script, run.getSeen());
        }
    }

    /**
     * Check the expectations of a script that are events against the probes met, and that it expects at least a
     * landing and a stroke.
     * 
     * @param script The script.
     * @param seen The first step of each event probe met.
     */
    private static void assertExpectations(JsonObject script, Map<String, Integer> seen)
    {
        final JsonArray expect = script.get("expect").asArray();
        int events = 0;
        for (int i = 0; i < expect.size(); i++)
        {
            final JsonObject expectation = expect.get(i).asObject();
            final String probe = expectation.get("probe").asString();
            if (expectation.has(EQUALS) && expectation.get(EQUALS).getKind() == JsonValue.Kind.BOOLEAN)
            {
                final boolean expected = expectation.get(EQUALS).asBoolean();
                final Integer step = seen.get(probe);
                assertEquals(expected, step != null && step.intValue() <= expectation.get(BY).asInt(), probe);
                events++;
            }
        }
        assertTrue(events > 0);
        assertTrue(seen.containsKey("sfx2"), "Landing");
        assertTrue(seen.containsKey("sfx6"), "Stroke");
    }
}
