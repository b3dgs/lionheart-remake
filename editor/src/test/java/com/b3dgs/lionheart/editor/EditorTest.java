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
package com.b3dgs.lionheart.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.Schema;
import com.b3dgs.lionengine.editor.EditorLauncher;
import com.b3dgs.lionengine.editor.LevelData;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.editor.scenery.ThemeEditor;
import com.b3dgs.lionheart.editor.theme.ThemeChoices;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.ThemeFile;

/**
 * Test {@link Editor} on the data of the game.
 */
final class EditorTest
{
    /** The data folder of the game. */
    private static final Path DATA = Path.of("..", "game", "src", "main", "resources");
    /** The examples of the formats of the game. */
    private static final Path EXAMPLES = Path.of("..", "game", "src", "test", "resources", "data");
    /** The playtest script of the test level. */
    private static final Path SCRIPT = DATA.resolve(Game.RESOURCES).resolve("playtests").resolve("test-level.json");
    /** The playtest script of the stage 1-1. */
    private static final Path STAGE_1_1 = DATA.resolve(Game.RESOURCES).resolve("playtests").resolve("stage-1-1.json");
    /** The playtest script of the stage 1-1 that takes the pickups of the island and of the way. */
    private static final Path STAGE_1_1_PICKUPS = DATA.resolve(Game.RESOURCES)
                                                      .resolve("playtests")
                                                      .resolve("stage-1-1-pickups.json");
    /** The playtest script of the stage made with the brush. */
    private static final Path DUSK = DATA.resolve(Game.RESOURCES).resolve("playtests").resolve("stage-dusk.json");

    /**
     * Run a command of the editor of the game.
     * 
     * @param args The command and its arguments.
     * @return The exit code, then the standard output and error.
     */
    private static String[] launch(String... args)
    {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final int code;
        try (PrintStream stream = new PrintStream(out, true, StandardCharsets.UTF_8))
        {
            code = EditorLauncher.launch(args, stream, stream, new Editor());
        }
        return new String[]
        {
            String.valueOf(code), out.toString(StandardCharsets.UTF_8)
        };
    }

    /**
     * Run the agent server of the editor of the game on its data, as the root {@code .mcp.json} starts it.
     * 
     * @param requests The JSON-RPC messages, one per line.
     * @return The exit code, then the standard output (the answers), then the standard error (the log).
     */
    private static String[] serve(String requests)
    {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final ByteArrayOutputStream err = new ByteArrayOutputStream();
        final int code;
        try (PrintStream outStream = new PrintStream(out, true, StandardCharsets.UTF_8);
             PrintStream errStream = new PrintStream(err, true, StandardCharsets.UTF_8))
        {
            code = EditorLauncher.launch(new String[]
            {
                "serve", DATA.toString()
            },
                                         new ByteArrayInputStream(requests.getBytes(StandardCharsets.UTF_8)),
                                         outStream,
                                         errStream,
                                         new Editor());
        }
        return new String[]
        {
            String.valueOf(code), out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8)
        };
    }

    /**
     * Test that the agent server answers on the data of the game: its initialization, its tools with the playtest
     * ones of the hook, and the check of every data file.
     */
    @Test
    void testServe()
    {
        final String[] result = serve("""
            {"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18"}}
            {"jsonrpc":"2.0","method":"notifications/initialized"}
            {"jsonrpc":"2.0","id":2,"method":"tools/list"}
            {"jsonrpc":"2.0","id":3,"method":"tools/call","params":{"name":"validate","arguments":{}}}
            """);

        assertEquals("0", result[0], result[2]);
        final String[] answers = result[1].strip().split("\n");
        assertEquals(3, answers.length, result[1]);
        assertTrue(answers[0].contains("lionengine-editor"), answers[0]);
        assertTrue(answers[1].contains("playtest_probes"), answers[1]);
        assertTrue(answers[2].contains("\"id\":3"), answers[2]);
        assertFalse(answers[2].contains("\"isError\":true"), answers[2]);
    }

    /**
     * Test that every data file of the game is valid.
     */
    @Test
    void testValidate()
    {
        final String[] result = launch("validate", DATA.toString());

        assertEquals("0", result[0], result[1]);
        assertTrue(result[1].contains(" 0 with errors"), result[1]);
    }

    /**
     * Test that the examples of the formats of the game are checked by their readers, none skipped, and that a file
     * refused by its reader is an invalid file.
     * 
     * @param folder The folder of the changed example.
     * @throws IOException If an example cannot be copied.
     */
    @Test
    void testValidateExamples(@TempDir Path folder) throws IOException
    {
        final String[] result = launch("validate", EXAMPLES.toString());

        assertEquals("0", result[0], result[1]);
        assertTrue(result[1].contains(" 0 with errors, 0 skipped"), result[1]);

        Files.writeString(folder.resolve("story.json"),
                          Files.readString(EXAMPLES.resolve("story.json")).replace("\"to\": \"second\"",
                                                                                 "\"to\": \"none\""));
        final String[] refused = launch("validate", folder.toString());

        assertEquals("1", refused[0], refused[1]);
        assertTrue(refused[1].contains("No stage of id none"), refused[1]);
    }

    /**
     * Test that the editor knows the member of the pulse of a theme as the others: the theme of 7-2 is valid, and one
     * whose pulse has a register that does not exist is an invalid file.
     * 
     * @param folder The folder of the theme.
     * @throws IOException If the theme cannot be copied.
     */
    @Test
    void testValidatePulse(@TempDir Path folder) throws IOException
    {
        final Schema schema = ThemeFile.getSchema();
        assertTrue(IntStream.range(0, schema.getCount()).anyMatch(i -> "pulse".equals(schema.get(i).getName())));
        final String theme = Files.readString(DATA.resolve("worlds/world-7/theme/7-2.json"));
        Files.writeString(folder.resolve("7-2.json"), theme);
        final String[] valid = launch("validate", folder.toString());

        assertEquals("0", valid[0], valid[1]);
        assertTrue(valid[1].contains(" 0 with errors, 0 skipped"), valid[1]);

        Files.writeString(folder.resolve("7-2.json"), theme.replace("\"register\": 11", "\"register\": 64"));
        final String[] refused = launch("validate", folder.toString());

        assertEquals("1", refused[0], refused[1]);
        assertTrue(refused[1].contains("$.pulse.register"), refused[1]);
    }

    /**
     * Test the playtest script of the test level through the hook of the game: one step of the game per step of the
     * script, at the rate of the game.
     * 
     * @param folder The folder of the report.
     * @throws IOException If the report cannot be read.
     */
    @Test
    void testPlaytest(@TempDir Path folder) throws IOException
    {
        final Path report = folder.resolve("report.json");

        final String[] result = launch("playtest", SCRIPT.toString(), "--report", report.toString(), DATA.toString());

        assertEquals("0", result[0], result[1]);
        assertTrue(Files.readString(report).contains("\"result\": \"passed\""), Files.readString(report));
    }

    /**
     * Test the playtest script of the stage made with the brush (batch G14): the stage loads in the play scene of the
     * game and the script ends it by its exit, without a restart.
     * 
     * @param folder The folder of the report.
     * @throws IOException If the report cannot be read.
     */
    @Test
    void testPlaytestDusk(@TempDir Path folder) throws IOException
    {
        final Path report = folder.resolve("report.json");

        final String[] result = launch("playtest", DUSK.toString(), "--report", report.toString(), DATA.toString());

        assertEquals("0", result[0], result[1]);
        final String text = Files.readString(report);
        assertTrue(text.contains("\"stop\": \"ended\""), text);
        assertTrue(text.contains("\"result\": \"passed\""), text);
    }

    /**
     * Test the playtest script of a stage through the hook of the game: the stage ends within the script. That of 1-1 names
     * its stage file, those of the hard levels their level (2-1, a level of its own) or their differences (7-1).
     * 
     * @param name The name of the script.
     * @param folder The folder of the report.
     * @throws IOException If the report cannot be read.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "stage-1-1.json", "stage-2-1-hard.json", "stage-7-1-hard.json"
    })
    void testPlaytestStage(String name, @TempDir Path folder) throws IOException
    {
        final Path report = folder.resolve("report.json");
        final Path script = STAGE_1_1.resolveSibling(name);

        final String[] result = launch("playtest", script.toString(), "--report", report.toString(), DATA.toString());

        assertEquals("0", result[0], result[1]);
        assertTrue(Files.readString(report).contains("\"result\": \"passed\""), Files.readString(report));
    }

    /**
     * Test the second playtest script of the stage 1-1 through the hook of the game (batch H7): it climbs to the
     * island of the crystals, takes them with the potions, hears the effect of a crystal and ends the stage without a
     * restart.
     * 
     * @param folder The folder of the report.
     * @throws IOException If the report cannot be read.
     */
    @Test
    void testPlaytestStage11Pickups(@TempDir Path folder) throws IOException
    {
        final Path report = folder.resolve("report.json");

        final String[] result = launch("playtest",
                                       STAGE_1_1_PICKUPS.toString(),
                                       "--report",
                                       report.toString(),
                                       DATA.toString());

        assertEquals("0", result[0], result[1]);
        final String text = Files.readString(report);
        assertTrue(text.contains("\"stop\": \"ended\""), text);
        assertTrue(text.contains("\"result\": \"passed\""), text);
        assertTrue(text.contains("\"probe\": \"sfx0\""), text);
        assertTrue(text.contains("\"probe\": \"pickups\""), text);
    }

    /**
     * Test that an expectation on an effect the route never meets reports failed: the stage 1-1 takes no pickup, so
     * the script expecting the effect of a pickup and a pickup count fails.
     * 
     * @param folder The folder of the report.
     * @throws IOException If the changed script cannot be written or deleted, or the report read.
     */
    @Test
    void testPlaytestFailsWhenEffectNotPlayed(@TempDir Path folder) throws IOException
    {
        final Path script = STAGE_1_1.resolveSibling("test-missing-effect.json");
        final String text = Files.readString(STAGE_1_1);
        Files.writeString(script,
                          text.replace("\"expect\": [",
                                       "\"expect\": [{\"probe\": \"sfx0\", \"equals\": true, \"by\": 2800},"
                                                       + "{\"probe\": \"pickups\", \"atLeast\": 1, \"by\": 2800},"));
        final Path report = folder.resolve("report.json");

        try
        {
            final String[] result = launch("playtest", script.toString(), "--report", report.toString(), DATA.toString());

            assertEquals("1", result[0], result[1]);
            final String content = Files.readString(report);
            assertTrue(content.contains("\"result\": \"failed\""), content);
            assertTrue(content.contains("\"probe\": \"sfx0\""), content);
        }
        finally
        {
            Files.deleteIfExists(script);
        }
    }

    /**
     * Test what the extension gives the editor: the names of the marks of the cells, by bit of
     * {@link com.b3dgs.lionheart.core.Marks}, and the levels where a play starts.
     */
    @Test
    void testRegister()
    {
        final LevelData levels = EditorLauncher.createRegistry(new Editor()).getLevels();

        assertEquals(List.of("rope",
                             "climbing",
                             "damaging",
                             "deadly",
                             "destructible",
                             "floor",
                             "floor-slope-low",
                             "floor-slope-high",
                             "floor-to-left",
                             "floor-half",
                             "wall-left",
                             "wall-right"),
                     levels.getMarkNames());
        assertEquals(Marks.FLOOR, 1 << levels.getMarkNames().indexOf("floor"));
        assertEquals(Marks.FLOOR_HALF, 1 << levels.getMarkNames().indexOf("floor-half"));
        assertEquals(Marks.WALL_RIGHT, 1 << levels.getMarkNames().indexOf("wall-right"));
        assertEquals(Marks.DAMAGING, 1 << levels.getMarkNames().indexOf("damaging"));
        assertEquals(Marks.DESTRUCTIBLE, 1 << levels.getMarkNames().indexOf("destructible"));
        assertEquals(List.of(new ResourceKey("worlds/world-1/levels/1-1/level.json"), DuskStage.LEVEL),
                     levels.getStartLevels());
    }

    /**
     * Test that the window is given the component of the inspector registered for the source of the choices of a theme.
     */
    @Test
    void testInspectors()
    {
        final String name = EditorLauncher.createRegistry(new Editor()).getInspector(ThemeChoices.getSourceSchema());

        assertEquals(Set.of(name, ThemeEditor.NAME), Editor.getInspectors().keySet());
    }

    /**
     * Test that the hook refuses a level that is not a stage file of the game.
     * 
     * @param folder The folder of the changed script.
     * @throws IOException If the script cannot be copied.
     */
    @Test
    void testPlaytestRefusesOtherLevel(@TempDir Path folder) throws IOException
    {
        final Path script = folder.resolve("other.json");
        Files.writeString(script,
                          Files.readString(SCRIPT).replace("\"" + PlayScenePlaytest.LEVEL + "\"", "\"other\""));

        final String[] result = launch("playtest", script.toString(), folder.toString());

        assertEquals("2", result[0], result[1]);
        assertTrue(result[1].contains(PlayScenePlaytest.NOT_A_STAGE), result[1]);
    }
}
