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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.editor.EditorLauncher;
import com.b3dgs.lionengine.editor.EngineExtension;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link Editor} on the data of the game.
 */
final class EditorTest
{
    /** The data folder of the game. */
    private static final Path DATA = Path.of("..", "game", "src", "main", "resources");
    /** The examples of the formats of the game. */
    private static final Path EXAMPLES = Path.of("..", "game", "src", "test", "resources", "data");
    /** The playtest script of the initial scene. */
    private static final Path SCRIPT = DATA.resolve(Game.RESOURCES).resolve("playtests").resolve("first-scene.json");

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
            code = EditorLauncher.launch(args, stream, stream, new EngineExtension(), new Editor());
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
                                         new EngineExtension(),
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
     * Test the playtest script of the initial scene through the hook of the game: one step of the game per step of the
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
     * Test that the hook refuses a level other than the initial scene.
     * 
     * @param folder The folder of the changed script.
     * @throws IOException If the script cannot be copied.
     */
    @Test
    void testPlaytestRefusesOtherLevel(@TempDir Path folder) throws IOException
    {
        final Path script = folder.resolve("other.json");
        Files.writeString(script,
                          Files.readString(SCRIPT).replace("\"" + FirstScenePlaytest.LEVEL + "\"", "\"other\""));

        final String[] result = launch("playtest", script.toString(), folder.toString());

        assertEquals("2", result[0], result[1]);
        assertTrue(result[1].contains(FirstScenePlaytest.LEVEL), result[1]);
    }
}
