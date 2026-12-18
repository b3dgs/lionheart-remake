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
package com.b3dgs.lionheart.convert.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/**
 * Test the English strings of the game against the texts of the original: the wording is the one of the program.
 */
final class TextConverterTest
{
    /** The texts of the original. */
    private static final Path TEXTS = Path.of("..", "original", "programs", "texts.tsv");
    /** The English strings of the game. */
    private static final Path ENGLISH = Path.of("..", "game", "src", "main", "resources", "strings", "en.json");
    /** A line of the strings file: key and value. */
    private static final Pattern ENTRY = Pattern.compile("^\\s*\"([^\"]+)\": \"(.*)\",?$");
    /** The key of each text of the original, by its first words. */
    private static final Map<String, String> KEYS = Map.ofEntries(Map.entry("Valdyn crossed", "story.intro.1"),
                                                                  Map.entry("Frantically", "story.intro.2"),
                                                                  Map.entry("They were caught", "story.intro.3"),
                                                                  Map.entry("Due to his", "story.intro.4"),
                                                                  Map.entry("In the temple", "story.ending.1"),
                                                                  Map.entry("'Our eternal", "story.ending.2"),
                                                                  Map.entry("Leaving the", "story.ending.3"),
                                                                  Map.entry("The kingdom was", "story.ending.4"),
                                                                  Map.entry("Wait!", "story.ending.5"),
                                                                  Map.entry("Valdyn stared", "story.ending.6"),
                                                                  Map.entry("With trembling", "story.ending.7"),
                                                                  Map.entry("GAME OVER !", "menu.game-over"),
                                                                  Map.entry("Start game", "menu.start"),
                                                                  Map.entry("Options", "menu.options"),
                                                                  Map.entry("Introduction", "menu.introduction"),
                                                                  Map.entry("Quit", "menu.quit"),
                                                                  Map.entry("Info", "menu.info"),
                                                                  Map.entry("Difficulty", "menu.difficulty"),
                                                                  Map.entry("Joystick", "menu.joystick"),
                                                                  Map.entry("Soundtest", "menu.soundtest"),
                                                                  Map.entry("Done", "menu.done"),
                                                                  Map.entry("OPTIONS", "menu.options-title"),
                                                                  Map.entry("YES", "menu.yes"),
                                                                  Map.entry("NO", "menu.no"),
                                                                  Map.entry("CONTINUE ?", "menu.continue-question"));

    /**
     * Read the English strings.
     * 
     * @return The text by key, escapes of line break and quote resolved.
     * @throws IOException If the file cannot be read.
     */
    private static Map<String, String> english() throws IOException
    {
        final Map<String, String> strings = new HashMap<>();
        for (final String line : Files.readAllLines(ENGLISH, StandardCharsets.UTF_8))
        {
            final Matcher matcher = ENTRY.matcher(line);
            if (matcher.matches())
            {
                strings.put(matcher.group(1), matcher.group(2).replace("\\n", "\n").replace("\\\"", "\""));
            }
        }
        return strings;
    }

    /**
     * Test that every text of the original with a key is the English string of that key, line by line.
     * 
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testEnglishIsTheOriginalWording() throws IOException
    {
        final Map<String, String> strings = english();
        final List<String> keys = new ArrayList<>();
        for (final String row : Files.readAllLines(TEXTS, StandardCharsets.UTF_8))
        {
            final String[] columns = row.split("\t", -1);
            if (columns.length < 5)
            {
                continue;
            }
            final String text = String.join("\n", columns[4].replace('`', '\'').split(" / ", -1));
            final String normalized = text.lines().map(String::strip).collect(Collectors.joining("\n"));
            for (final Map.Entry<String, String> entry : KEYS.entrySet())
            {
                if (normalized.startsWith(entry.getKey()) && !keys.contains(entry.getValue()))
                {
                    keys.add(entry.getValue());
                    assertEquals(normalized, strings.get(entry.getValue()), entry.getValue());
                }
            }
        }
        assertTrue(keys.contains("story.intro.1"));
        assertTrue(keys.contains("story.ending.7"));
        assertTrue(keys.contains("menu.game-over"));
    }
}
