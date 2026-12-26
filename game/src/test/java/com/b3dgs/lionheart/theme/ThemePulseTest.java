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
package com.b3dgs.lionheart.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.ThemePulse.Stop;

/**
 * Test the pulse of a theme, {@link ThemePulse}, with the red one of 7_2 as its file has it
 * (docs/reference/specs/camera-display.md, "Red pulse of 7_2").
 */
final class ThemePulseTest
{
    /** The name of the part in the refusals. */
    private static final String NAME = "pulse";
    /** The theme of 7-2. */
    private static final String HALL = "worlds/world-7/theme/7-2.json";
    /** The resources of the game. */
    private static final Path RESOURCES = Path.of("src/main/resources");
    /** The places of a pulse. */
    private static final int LENGTH = 128;
    /** The steps of a whole number of pulses, 5: 640 places at 1.25 by step. */
    private static final int WHOLE = 512;

    /**
     * Read a pulse.
     * 
     * @param members The members of the part.
     * @return The pulse.
     */
    private static ThemePulse read(String members)
    {
        return ThemePulse.read(new JsonReader().read("{" + members + "}", NAME));
    }

    /**
     * Get the pulse of 7-2.
     * 
     * @return The pulse.
     */
    private static ThemePulse hall()
    {
        final ThemePulse pulse = ThemeParts.load(Game.createResources(), new ResourceKey(HALL)).pulse();
        assertNotNull(pulse);
        return pulse;
    }

    /**
     * Get a pulse at the pace of a place by step, to read each of its places.
     * 
     * @param pulse The pulse.
     * @return The same colours at that pace.
     */
    private static ThemePulse byPlace(ThemePulse pulse)
    {
        return new ThemePulse(pulse.register(), 1.0, pulse.length(), pulse.stops());
    }

    /**
     * Test the red of each place of the pulse of 7-2, green and blue 0.
     * 
     * @param first The first place.
     * @param last The last place.
     * @param red The red, of 15.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "0, 71, 1", "72, 79, 2", "80, 87, 3", "88, 103, 4", "104, 111, 3", "112, 119, 2", "120, 127, 1"
    })
    void testTable(int first, int last, int red)
    {
        final ThemePulse pulse = byPlace(hall());
        assertEquals(11, pulse.register());
        assertEquals(LENGTH, pulse.length());
        for (int place = first; place <= last; place++)
        {
            assertEquals(place, pulse.getPlace(place));
            assertEquals(red * 0x110000, pulse.getColor(place), "place " + place);
            assertEquals(red * 0x110000, pulse.getColor(place + 3L * LENGTH), "place " + place + " later");
        }
    }

    /**
     * Test the counter of 7-2: 1.25 by step, its whole part modulo 128, the same after 512 steps, 5 pulses; also
     * after days of play.
     */
    @Test
    void testCounter()
    {
        final ThemePulse pulse = hall();
        assertEquals(1.25, pulse.pace());
        assertEquals(List.of(0, 1, 2, 3, 5, 6), Stream.of(0L, 1L, 2L, 3L, 4L, 5L).map(pulse::getPlace).toList());
        int whole = 0;
        for (int step = 0; step < WHOLE; step++)
        {
            assertEquals(step * 5 / 4 % LENGTH, pulse.getPlace(step));
            assertEquals(pulse.getPlace(step), pulse.getPlace(step + (long) WHOLE));
            assertEquals(pulse.getPlace(step), pulse.getPlace(step + 1_000_000L * WHOLE));
            whole += pulse.getPlace(step + 1L) < pulse.getPlace(step) ? 1 : 0;
        }
        assertEquals(5, whole, "pulses in " + WHOLE + " steps");
    }

    /**
     * Test the times of the pulse of 7-2 over five of them, as the owner's capture of the original shows them: the rest
     * 64 or 65 steps, each level of the way up and down 6 or 7, the highest 12 or 13.
     */
    @Test
    void testTimes()
    {
        final ThemePulse pulse = hall();
        final int[] order =
        {
            2, 3, 4, 3, 2, 1
        };
        final int[] least =
        {
            6, 6, 12, 6, 6, 64
        };
        final int start = 58;
        int step = start;
        assertEquals(0x110000, pulse.getColor(step - 1L));
        for (int run = 0; run < 5 * order.length; run++)
        {
            final int place = run % order.length;
            final int level = order[place];
            final int first = step;
            while (pulse.getColor(step) == level * 0x110000)
            {
                step++;
            }
            final int length = step - first;
            assertTrue(length == least[place] || length == least[place] + 1, "level " + level + " for " + length + " steps");
        }
        assertEquals(start + WHOLE, step);
    }

    /**
     * Test that a level holds between two stops, and a pulse of one colour.
     */
    @Test
    void testStops()
    {
        final ThemePulse pulse = read("\"register\": 3, \"pace\": 0.5, \"length\": 4,"
                                      + " \"stops\": [{\"from\": 0, \"color\": \"fff\"},"
                                      + " {\"from\": 3, \"color\": \"123456\"}]");
        assertEquals(new ThemePulse(3, 0.5, 4, List.of(new Stop(0, 0xFFFFFF), new Stop(3, 0x123456))), pulse);
        assertEquals(List.of(0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0x123456, 0x123456, 0xFFFFFF),
                     Stream.iterate(0L, step -> step + 1L).limit(9).map(pulse::getColor).toList());
        assertEquals(0x110000,
                     read("\"register\": 1, \"pace\": 1, \"length\": 1, \"stops\": [{\"from\": 0, \"color\": \"100\"}]")
                             .getColor(7L));
    }

    /**
     * Test the pulse as a part of a theme, none by default, and that no other theme of the game has one.
     * 
     * @throws IOException If the themes cannot be listed.
     */
    @Test
    void testPart() throws IOException
    {
        assertNull(ThemeExample.load().pulse());
        final List<String> pulsing = new ArrayList<>();
        try (Stream<Path> files = Files.walk(RESOURCES.resolve("worlds")))
        {
            final List<Path> themes = files.filter(file -> file.getParent().endsWith("theme"))
                                           .filter(file -> file.toString().endsWith(".json"))
                                           .filter(file -> !file.getFileName().toString().startsWith("provenance"))
                                           .toList();
            assertTrue(themes.size() > 20, () -> themes.size() + " themes");
            for (final Path file : themes)
            {
                final String key = RESOURCES.relativize(file).toString().replace('\\', '/');
                if (ThemeFile.read(new JsonReader().read(Files.readString(file), key)).pulse() != null)
                {
                    pulsing.add(key);
                }
            }
        }
        assertEquals(List.of(HALL), pulsing);
    }

    /**
     * Test the refusals: a member missing, unknown or out of its bounds, stops that do not start at 0, that do not go
     * up or that the pulse never reaches.
     * 
     * @param members The members.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "\"pace\": 1, \"length\": 8, \"stops\": [{\"from\": 0, \"color\": \"100\"}]",
        "\"register\": 0, \"pace\": 1, \"length\": 8, \"stops\": [{\"from\": 0, \"color\": \"100\"}]",
        "\"register\": 64, \"pace\": 1, \"length\": 8, \"stops\": [{\"from\": 0, \"color\": \"100\"}]",
        "\"register\": 11, \"length\": 8, \"stops\": [{\"from\": 0, \"color\": \"100\"}]",
        "\"register\": 11, \"pace\": 0, \"length\": 8, \"stops\": [{\"from\": 0, \"color\": \"100\"}]",
        "\"register\": 11, \"pace\": 1, \"length\": 0, \"stops\": [{\"from\": 0, \"color\": \"100\"}]",
        "\"register\": 11, \"pace\": 1, \"length\": 8", "\"register\": 11, \"pace\": 1, \"length\": 8, \"stops\": []",
        "\"register\": 11, \"pace\": 1, \"length\": 8, \"stops\": [{\"from\": 1, \"color\": \"100\"}]",
        "\"register\": 11, \"pace\": 1, \"length\": 8, \"stops\": [{\"from\": 0, \"color\": \"red\"}]",
        "\"register\": 11, \"pace\": 1, \"length\": 8, \"stops\": [{\"from\": 0, \"color\": \"100\", \"to\": 2}]",
        "\"register\": 11, \"pace\": 1, \"length\": 8, \"stops\": [{\"from\": 0, \"color\": \"100\"},"
                                                                + " {\"from\": 0, \"color\": \"200\"}]",
        "\"register\": 11, \"pace\": 1, \"length\": 8, \"stops\": [{\"from\": 0, \"color\": \"100\"},"
                                                                + " {\"from\": 8, \"color\": \"200\"}]",
        "\"register\": 11, \"pace\": 1, \"length\": 8, \"stops\": [{\"from\": 0, \"color\": \"100\"}], \"speed\": 1"
    })
    void testRefusals(String members)
    {
        final String message = assertThrows(DefinitionException.class, () -> read(members)).getMessage();
        assertTrue(message.contains(NAME), message);
    }
}
