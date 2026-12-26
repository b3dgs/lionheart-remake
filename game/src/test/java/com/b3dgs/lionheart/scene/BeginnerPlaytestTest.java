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

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Play the playtests of the beginner levels at 50 steps per second, with no restart, to the end of each stage
 * (docs/levels.md, "The beginner routes"): its exit, the switch to its boss part, the victory over its boss or the
 * amulet. The last boss of the dragonfly and Norka are those of the original, played by the tests of their worlds.
 */
final class BeginnerPlaytestTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Most bytes of a script. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Size of the view, the one the playtests were recorded in. */
    private static final ViewSize SIZE = new ViewSize(320, 240);

    /** How a stage ends. */
    private enum End
    {
        /** By an exit. */
        EXIT,
        /** By the switch to its boss part. */
        SWITCH,
        /** By the victory over its boss, or the amulet. */
        VICTORY
    }

    /**
     * Get the playtests.
     * 
     * @return The stage, how it ends and the stage its exit leads to, empty for none.
     */
    static Stream<Arguments> playtests()
    {
        return Stream.of(Arguments.of("swamp", End.SWITCH, ""),
                         Arguments.of("swamp-boss", End.VICTORY, ""),
                         Arguments.of("spider-cave", End.EXIT, "worlds/world-1/levels/swamp/"),
                         Arguments.of("ancient-town", End.EXIT, "worlds/world-4/levels/lava/"),
                         Arguments.of("lava", End.VICTORY, ""),
                         Arguments.of("secret", End.VICTORY, ""),
                         Arguments.of("airship", End.SWITCH, ""),
                         Arguments.of("airship-boss", End.VICTORY, ""),
                         Arguments.of("dragonfly", End.SWITCH, ""),
                         Arguments.of("tower", End.EXIT, "worlds/world-7/levels/7-2/"),
                         Arguments.of("u-1-small", End.EXIT, "worlds/underworld/levels/u-2-small/"),
                         Arguments.of("u-2-small", End.EXIT, "worlds/underworld/levels/u-e-small/"),
                         Arguments.of("u-e-small", End.VICTORY, ""));
    }

    /**
     * Get the files of the playtests.
     * 
     * @return Their names, without folder.
     */
    static List<String> getFiles()
    {
        return playtests().map(arguments -> getFile((String) arguments.get()[0])).toList();
    }

    /**
     * Get the file of the playtest of a stage.
     * 
     * @param stage The stage.
     * @return Its name, without folder.
     */
    private static String getFile(String stage)
    {
        return "stage-" + stage + ".json";
    }

    /**
     * Test that a playtest ends its stage without a death.
     * 
     * @param stage The stage.
     * @param end How it ends.
     * @param next The folder of the stage its exit leads to, empty for none.
     */
    @ParameterizedTest
    @MethodSource("playtests")
    void testStage(String stage, End end, String next)
    {
        final ResourceKey key = new ResourceKey("playtests/" + getFile(stage));
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(key, MAX_SCRIPT), key.path()).asObject();
        final ResourceKey level = new ResourceKey(script.get("level").asString());
        assertTrue(level.path().endsWith("/" + stage + "/stage.json"), level::path);
        try (RouteSearch.Run run = new RouteSearch.Run(RouteSearch.create(level, SIZE)))
        {
            final StagePlay play = run.getPlay();
            int before = 0;
            for (final RouteSearch.Hold hold : RouteSearch.read(script))
            {
                for (int i = 0; i < hold.steps() && !isEnded(play, end); i++)
                {
                    before = RouteSearch.held(hold, i, before);
                    run.step(before);
                }
            }
            assertTrue(isEnded(play, end), () -> "Reached x " + Scale.toPixels(run.getX()) + ", feet " + run.getFeet());
            assertFalse(play.isGameOver());
            assertEquals(0, play.getRestarts(0));
            assertTrue(run.getStep() <= script.get("steps").asInt());
            assertEquals(end == End.VICTORY, play.getBossSwitch().isEnded());
            assertEquals(next, end == End.EXIT ? play.getExit().level().path().replace("level.json", "") : "");
            World1PlaytestTest.assertExpectations(script, run.getSeen());
        }
    }

    /**
     * Tell if a stage is at its end.
     * 
     * @param play The play.
     * @param end How the stage ends.
     * @return {@code true} at the end.
     */
    private static boolean isEnded(StagePlay play, End end)
    {
        return end == End.SWITCH ? play.getBossSwitch().isSwitched() : play.isEnded();
    }
}
