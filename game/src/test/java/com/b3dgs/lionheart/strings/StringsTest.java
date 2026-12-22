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
package com.b3dgs.lionheart.strings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.StringTableBuilder;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.StringTableLoader;
import com.b3dgs.lionheart.menu.LauncherLayout;
import com.b3dgs.lionheart.panel.HintView;
import com.b3dgs.lionheart.panel.PanelLayout;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link Strings} and the strings files of every language.
 */
final class StringsTest
{
    /** A placeholder: an argument <code>{0}</code> to <code>{9}</code> or the count <code>{n}</code>. */
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{|\\}\\}|\\{([0-9n])\\}");
    /** Prefix of the keys of the texts of the launcher menu. */
    private static final String LAUNCHER = "launcher.";
    /** The keys of the headings of the panels of the launcher menu. */
    private static final Set<String> LAUNCHER_HEADINGS = Set.of("launcher.display",
                                                                "launcher.sound",
                                                                "launcher.controls",
                                                                "launcher.keys");
    /** The keys of the values on and off of the launcher menu. */
    private static final Set<String> LAUNCHER_SWITCH = Set.of("launcher.on", "launcher.off");
    /** Counts that reach every plural form of the languages of the game. */
    private static final long[] COUNTS =
    {
        0L, 1L, 2L, 5L, 21L, 100L, 1_000_000L
    };

    /**
     * Load the file of a language alone, without fallback.
     * 
     * @param language The language.
     * @return The texts of the file.
     */
    private static StringTable loadFile(String language)
    {
        return new StringTableLoader(Game.createResources()).load(Strings.key(language));
    }

    /**
     * Get every form of a text: the text, or each plural form.
     * 
     * @param table The texts.
     * @param key The key.
     * @return The forms.
     */
    private static List<String> forms(StringTable table, String key)
    {
        final List<String> forms = new ArrayList<>();
        if (table.isPlural(key))
        {
            for (final long count : COUNTS)
            {
                forms.add(table.getPlural(key, count));
            }
        }
        else
        {
            forms.add(table.get(key));
        }
        return forms;
    }

    /**
     * Get the placeholders of every form of a text.
     * 
     * @param table The texts.
     * @param key The key.
     * @return The placeholders, without the escaped braces.
     */
    private static Set<String> placeholders(StringTable table, String key)
    {
        final Set<String> found = new TreeSet<>();
        for (final String form : forms(table, key))
        {
            final Matcher matcher = PLACEHOLDER.matcher(form);
            while (matcher.find())
            {
                if (matcher.group(1) != null)
                {
                    found.add(matcher.group());
                }
            }
        }
        return found;
    }

    /**
     * Get the problems of a translation against the reference: keys and placeholders.
     * 
     * @param reference The reference texts.
     * @param table The translated texts.
     * @return The problems, empty when the translation matches.
     */
    private static List<String> compare(StringTable reference, StringTable table)
    {
        final List<String> problems = new ArrayList<>();
        if (!new TreeSet<>(reference.getKeys()).equals(new TreeSet<>(table.getKeys())))
        {
            problems.add(table.getLanguage() + " keys " + table.getKeys() + " instead of " + reference.getKeys());
        }
        for (final String key : reference.getKeys())
        {
            if (table.has(key) && !placeholders(reference, key).equals(placeholders(table, key)))
            {
                problems.add(table.getLanguage() + " placeholders of " + key + " " + placeholders(table, key));
            }
        }
        return problems;
    }

    /**
     * Get the characters of a table the font lacks.
     * 
     * @param table The texts.
     * @return The missing characters, with their key.
     */
    private static List<String> missingCharacters(StringTable table)
    {
        final List<String> missing = new ArrayList<>();
        for (final String key : table.getKeys())
        {
            for (final String form : forms(table, key))
            {
                form.codePoints()
                    .filter(c -> c != '\n' && Strings.FONT_CHARACTERS.indexOf(c) < 0)
                    .forEach(c -> missing.add(table.getLanguage() + " " + key + " U+" + Integer.toHexString(c)));
            }
        }
        return missing;
    }

    /**
     * Read the advance of each glyph of a font of the game.
     * 
     * @param name The name of the font.
     * @return The advance in pixels by character.
     * @throws IOException If the font cannot be read.
     */
    private static Map<Integer, Integer> advances(String name) throws IOException
    {
        final Map<Integer, Integer> advances = new HashMap<>();
        try (InputStream input = StringsTest.class.getResourceAsStream("/panel/fonts/font-" + name + ".fnt"))
        {
            final Matcher matcher = Pattern.compile("char id=(\\d+) .*xadvance=(\\d+)")
                                           .matcher(new String(input.readAllBytes(), StandardCharsets.UTF_8));
            while (matcher.find())
            {
                advances.put(Integer.valueOf(matcher.group(1)), Integer.valueOf(matcher.group(2)));
            }
        }
        return advances;
    }

    /**
     * Get the problems of a text against its font: a character without glyph, a width above the place of its key.
     * 
     * @param table The texts.
     * @param key The key.
     * @param font The advances of the font of the key.
     * @param upper <code>true</code> if the font draws capitals only.
     * @param width The place of the key in pixels.
     * @param lines The place of the key in lines.
     * @return The problems.
     */
    private static List<String> fit(StringTable table,
                                    String key,
                                    Map<Integer, Integer> font,
                                    boolean upper,
                                    int width,
                                    int lines)
    {
        final List<String> problems = new ArrayList<>();
        for (final String form : forms(table, key))
        {
            final String[] rows = (upper ? form.toUpperCase(Locale.ROOT) : form).replaceAll("\\{\\d\\}", "000").split("\n");
            if (rows.length > lines)
            {
                problems.add(table.getLanguage() + " " + key + " lines " + rows.length);
            }
            for (final String row : rows)
            {
                int sum = 0;
                for (final int c : row.codePoints().toArray())
                {
                    if (font.containsKey(c))
                    {
                        sum += font.get(c).intValue();
                    }
                    else
                    {
                        problems.add(table.getLanguage() + " " + key + " glyph U+" + Integer.toHexString(c));
                    }
                }
                if (sum > width)
                {
                    problems.add(table.getLanguage() + " " + key + " width " + sum);
                }
            }
        }
        return problems;
    }

    /**
     * Get the place of a text of the launcher menu, by its key: what a panel says of a row, a heading, the text of a
     * row, or a value. A value is the name of a choice, {@code launcher.<option>.<choice>}, or on and off; the names
     * of the actions of the panel of the keys are texts of rows.
     * 
     * @param key The key of the text, starting with {@code launcher.}.
     * @return The width of its place in pixels.
     */
    private static int launcherWidth(String key)
    {
        final boolean choice = key.indexOf('.', LAUNCHER.length()) > 0 && !key.startsWith(LAUNCHER + "key.");
        final int width;
        if (key.startsWith(LAUNCHER + "hint."))
        {
            width = LauncherLayout.HINT_WIDTH;
        }
        else if (LAUNCHER_HEADINGS.contains(key))
        {
            width = LauncherLayout.HEADING_WIDTH;
        }
        else if (choice || LAUNCHER_SWITCH.contains(key))
        {
            width = LauncherLayout.VALUE_WIDTH;
        }
        else
        {
            width = LauncherLayout.LABEL_WIDTH;
        }
        return width;
    }

    /**
     * Get the place of a text of the launcher menu in the large font, in which the rows of a panel are drawn when the
     * box holds them: a value in the room of a value; the text of a row and a heading only need the glyphs, a panel
     * whose texts are too wide is drawn in the small font. What a panel says of a row is never drawn in it.
     * 
     * @param key The key of a text of a row or of a heading, starting with {@code launcher.}.
     * @return The width of its place in pixels.
     */
    private static int launcherLargeWidth(String key)
    {
        return launcherWidth(key) == LauncherLayout.VALUE_WIDTH ? LauncherLayout.LARGE_VALUE_WIDTH
                                                                : LauncherLayout.BOX_WIDTH;
    }

    /**
     * Test the constructor.
     * 
     * @throws ReflectiveOperationException If the constructor is not found.
     */
    @Test
    void testConstructorPrivate() throws ReflectiveOperationException
    {
        final Constructor<Strings> constructor = Strings.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        final InvocationTargetException exception = assertThrows(InvocationTargetException.class,
                                                                 constructor::newInstance);
        assertInstanceOf(UnsupportedOperationException.class, exception.getCause());
    }

    /**
     * Test that every language file has the keys and the placeholders of the reference, and its own language.
     */
    @Test
    void testSameKeysAndPlaceholders()
    {
        final StringTable reference = loadFile(Strings.REFERENCE);
        assertTrue(reference.has(Strings.TITLE));
        for (final String language : Strings.LANGUAGES)
        {
            final StringTable table = loadFile(language);

            assertEquals(language, table.getLanguage());
            assertEquals(List.of(), compare(reference, table));
        }
    }

    /**
     * Test that the comparison sees a missing key and a different placeholder.
     */
    @Test
    void testCompareDetectsDifferences()
    {
        final StringTable reference = new StringTableBuilder("en").put("a", "Score {0}").put("b", "B").build();
        final StringTable placeholder = new StringTableBuilder("fr").put("a", "Score {1} {{0}}").put("b", "B").build();
        final StringTable key = new StringTableBuilder("de").put("a", "Punkte {0}").build();

        assertEquals(1, compare(reference, placeholder).size());
        assertEquals(1, compare(reference, key).size());
    }

    /**
     * Test that the font has every character of every text, each character once.
     */
    @Test
    void testFontHasEveryCharacter()
    {
        for (final String language : Strings.LANGUAGES)
        {
            assertEquals(List.of(), missingCharacters(loadFile(language)));
        }
        assertEquals(Strings.FONT_CHARACTERS.length(), Strings.FONT_CHARACTERS.chars().distinct().count());
        final StringTable table = new StringTableBuilder("en").put("a", "\u4e2d").build();
        assertEquals(List.of("en a U+4e2d"), missingCharacters(table));
    }

    /**
     * Test that each text has the glyphs of the font of its key and fits its place: the capitals of the panel in 72
     * pixels, the story texts in the 320 pixels of the loading picture, the menu texts in 250 pixels, the texts of the
     * launcher menu in the place of their kind in its small font ({@link #launcherWidth(String)}) and, for those of
     * its rows, in its large font ({@link #launcherLargeWidth(String)}).
     * 
     * @throws IOException If a font cannot be read.
     */
    @Test
    void testTextsFitTheirPlace() throws IOException
    {
        final Map<Integer, Integer> panel = advances("panel");
        final Map<Integer, Integer> loading = advances("loading");
        final Map<Integer, Integer> large = advances("large");
        final List<String> problems = new ArrayList<>();
        for (final String language : Strings.LANGUAGES)
        {
            final StringTable table = loadFile(language);
            for (final String key : table.getKeys())
            {
                if (key.startsWith("hud."))
                {
                    problems.addAll(fit(table, key, panel, true, 72, 1));
                }
                else if (key.startsWith("story."))
                {
                    problems.addAll(fit(table, key, loading, false, 320, 8));
                }
                else if (key.startsWith("loading."))
                {
                    problems.addAll(fit(table, key, loading, false, 320, 1));
                }
                else if (key.startsWith(LAUNCHER))
                {
                    problems.addAll(fit(table, key, loading, false, launcherWidth(key), 1));
                    if (!key.startsWith(LAUNCHER + "hint."))
                    {
                        problems.addAll(fit(table, key, large, false, launcherLargeWidth(key), 1));
                    }
                }
                else if (key.startsWith("training."))
                {
                    problems.addAll(fit(table, key, loading, false, HintView.getLineWidth(320), 2));
                }
                else if (key.startsWith("speedrun."))
                {
                    problems.addAll(fit(table, key, loading, false, HintView.getLineWidth(PanelLayout.BASE_WIDTH), 1));
                }
                else if (!Strings.TITLE.equals(key))
                {
                    problems.addAll(fit(table, key, large, false, 250, 1));
                }
            }
        }
        assertEquals(List.of(), problems);
        final StringTable table = new StringTableBuilder("en").put("a", "AAAAAAAAAAAAA").put("b", "\u4e2d").build();
        assertEquals(1, fit(table, "a", panel, true, 72, 1).size());
        assertEquals(1, fit(table, "b", panel, true, 72, 1).size());
    }

    /**
     * Test that the texts of the menu screens that the launcher menu shows too fit its places in its small font: the
     * rows that open a panel or act, the difficulty, the joystick and its values, the title of the game as the
     * heading of its first panel when the logo is not drawn.
     * 
     * @throws IOException If a font cannot be read.
     */
    @Test
    void testMenuTextsFitTheLauncher() throws IOException
    {
        final Map<Integer, Integer> loading = advances("loading");
        final List<String> problems = new ArrayList<>();
        for (final String language : Strings.LANGUAGES)
        {
            final StringTable table = loadFile(language);
            for (final String key : List.of("menu.start", "menu.quit", "menu.done", "menu.difficulty", "menu.joystick"))
            {
                problems.addAll(fit(table, key, loading, false, LauncherLayout.LABEL_WIDTH, 1));
            }
            for (final String key : List.of("menu.joystick-1", "menu.joystick-2", "difficulty.1", "difficulty.2",
                                            "difficulty.3", "difficulty.4"))
            {
                problems.addAll(fit(table, key, loading, false, LauncherLayout.VALUE_WIDTH, 1));
                problems.addAll(fit(table, key, advances("large"), false, LauncherLayout.LARGE_VALUE_WIDTH, 1));
            }
            for (final String key : List.of("menu.options", Strings.TITLE))
            {
                problems.addAll(fit(table, key, loading, false, LauncherLayout.HEADING_WIDTH, 1));
            }
        }
        assertEquals(List.of(), problems);
    }

    /**
     * Test the places of the texts of the launcher menu by their keys.
     */
    @Test
    void testLauncherWidths()
    {
        assertEquals(LauncherLayout.HINT_WIDTH, launcherWidth("launcher.hint.view"));
        assertEquals(LauncherLayout.HEADING_WIDTH, launcherWidth("launcher.display"));
        assertEquals(LauncherLayout.HEADING_WIDTH, launcherWidth("launcher.keys"));
        assertEquals(LauncherLayout.LABEL_WIDTH, launcherWidth("launcher.mode"));
        assertEquals(LauncherLayout.LABEL_WIDTH, launcherWidth("launcher.key.attack"));
        assertEquals(LauncherLayout.LABEL_WIDTH, launcherWidth("launcher.keys-reset"));
        assertEquals(LauncherLayout.VALUE_WIDTH, launcherWidth("launcher.mode.story"));
        assertEquals(LauncherLayout.VALUE_WIDTH, launcherWidth("launcher.language.fr"));
        assertEquals(LauncherLayout.VALUE_WIDTH, launcherWidth("launcher.on"));
        assertTrue(LauncherLayout.VALUE_WIDTH < LauncherLayout.LABEL_WIDTH);
        assertTrue(LauncherLayout.HEADING_WIDTH < LauncherLayout.HINT_WIDTH);
    }

    /**
     * Test the language choice and the fallback on the reference.
     */
    @Test
    void testLoad()
    {
        final Resources resources = Game.createResources();
        final String title = Strings.load(resources, Strings.REFERENCE).get(Strings.TITLE);

        assertEquals(title, Strings.load(resources, "fr").get(Strings.TITLE));
        assertEquals(Strings.REFERENCE, Strings.load(resources, "xx").getLanguage());
        assertNotEquals("", title);
    }
}
