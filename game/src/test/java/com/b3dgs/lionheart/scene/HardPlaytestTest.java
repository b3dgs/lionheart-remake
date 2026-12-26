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

import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Play the playtests of the hard levels at 50 steps per second, with the hearts of the hard difficulty and no restart,
 * to the end of each stage (docs/levels.md, "The hard routes"): its exit, the switch to its boss part, the victory over
 * its boss or the amulet. The other stages have no hard level: a hard game plays their normal routes, but in 7-2, whose
 * normal route is hurt too often for three hearts, so it has one of its own in the same level.
 */
final class HardPlaytestTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The hard difficulty. */
    private static final DifficultyFile HARD = DifficultyFile.load(RESOURCES, new ResourceKey("difficulties/hard.json"));
    /** Name of a stage file, the level of a stage without a hard one. */
    private static final String STAGE_FILE = "stage.json";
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
     * Get the playtests: the five levels of their own, the six made of differences, then 7-2 in its only level.
     * 
     * @return The stage, its level, how it ends and the stage its exit leads to, empty for none.
     */
    static Stream<Arguments> playtests()
    {
        return Stream.of(Arguments.of("1-1", "1-1/hard/level.json", End.EXIT, "2-1"),
                         Arguments.of("2-1", "2-1/hard/level.json", End.EXIT, "1-2"),
                         Arguments.of("2-2", "2-2/hard/level.json", End.EXIT, "1-3"),
                         Arguments.of("3-1", "3-1/hard/level.json", End.EXIT, "3-2"),
                         Arguments.of("3-2", "3-2/hard/level.json", End.EXIT, "3-3"),
                         Arguments.of("1-2", "1-2/hard.json", End.EXIT, "2-2"),
                         Arguments.of("1-3", "1-3/hard.json", End.SWITCH, ""),
                         Arguments.of("3-3", "3-3/hard.json", End.EXIT, "4-1"),
                         Arguments.of("4-1", "4-1/hard.json", End.VICTORY, ""),
                         Arguments.of("7-1", "7-1/hard.json", End.EXIT, "7-2"),
                         Arguments.of("8-1", "8-1/hard.json", End.VICTORY, ""),
                         Arguments.of("7-2", "7-2/stage.json", End.VICTORY, ""));
    }

    /**
     * Test that a playtest ends its stage without a death.
     * 
     * @param stage The stage.
     * @param hard The file of the level played, in the folder of the levels of its world.
     * @param end How it ends.
     * @param next The stage its exit leads to, empty for none.
     */
    @ParameterizedTest
    @MethodSource("playtests")
    void testStage(String stage, String hard, End end, String next)
    {
        final ResourceKey key = new ResourceKey("playtests/stage-" + stage + "-hard.json");
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(key, MAX_SCRIPT), key.path()).asObject();
        final ResourceKey level = new ResourceKey(script.get("level").asString());
        assertEquals("worlds/world-" + stage.charAt(0) + "/levels/" + hard, level.path());
        try (RouteSearch.Run run = new RouteSearch.Run(RouteSearch.create(level, SIZE)))
        {
            final StagePlay play = run.getPlay();
            assertEquals(hard.endsWith(STAGE_FILE) ? StageStart.NORMAL : HARD.levels(),
                         play.getStage().getDifficulty().levels());
            play.getStock(0).setHearts(HARD.hearts());
            play.getStock(0).setHitPoints(HARD.hearts());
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
            if (end == End.EXIT)
            {
                assertTrue(play.getExit().level().path().endsWith("/" + next + "/level.json"));
            }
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
