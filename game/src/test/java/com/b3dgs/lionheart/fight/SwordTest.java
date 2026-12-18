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
package com.b3dgs.lionheart.fight;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.DataExamples;
import com.b3dgs.lionheart.core.DataFiles;

/**
 * The sword levels and the sword trail against docs/reference/specs/hero-fight.md, "Sword levels" and "Sword trail".
 */
final class SwordTest
{
    /** Colours of the hero replaced by the sword, as the converter writes them (colours 1 to 3 of the palette). */
    private static final String[] KEYS =
    {
        "#88BB88", "#779977", "#667766"
    };
    /** Colours of each sword level 1 to 4: colours 1 to 3 (colour 0 is 000, transparent), hero-fight.md, "Sword levels". */
    private static final String[][] COLOURS =
    {
        {
            "#99AA99", "#778877", "#666666"
        },
        {
            "#44BB66", "#229900", "#006600"
        },
        {
            "#DDCC00", "#998800", "#776600"
        },
        {
            "#FFDD00", "#FF6600", "#FF3300"
        }
    };
    /**
     * Pictures with a trail: picture, then x left, x right, y, height of the picture, then x left, x right, y, height of
     * the trail 1 and of the trail 2 when there is one. The pictures from 115 (mount, dragon) only look right: their
     * left values are 0.
     */
    private static final int[][] TRAILS =
    {
        {56, -3, -13, 0, 57, 26, 6, -4, 14},
        {57, -5, -11, 0, 56, 36, -3, 5, 27},
        {58, -3, 3, 0, 56, 32, -16, 26, 10, 16, 0, 27, 10},
        {59, -18, 2, 0, 55, 17, 15, 23, 12, 1, 31, 24, 12},
        {61, -2, 2, 0, 71, 8, 8, 1, 16, 24, -8, 2, 26},
        {62, -16, 0, 0, 59, 3, 28, -10, 19},
        {66, -2, 2, -16, 44, -5, 21, 1, 11},
        {67, 1, -1, -17, 45, -6, 20, 2, 13},
        {68, 1, -2, -17, 43, -4, 20, 0, 9},
        {69, 4, -6, -15, 44, 15, 1, 1, 7},
        {70, 0, -17, -10, 48, 28, 4, 0, 10, 12, 20, 1, 10},
        {71, 3, -21, -1, 55, 31, 0, -2, 16, 15, 16, -1, 5},
        {72, -4, -14, 0, 65, 39, -6, 10, 19},
        {77, -1, -14, -1, 54, 26, 6, 12, 13},
        {78, 3, -2, 0, 63, 22, -6, 0, 27},
        {79, 7, 9, 1, 74, 16, -16, 1, 20, 0, 0, 1, 20},
        {80, -18, 3, 1, 57, 20, 12, -16, 10, 4, 28, -14, 27},
        {81, -8, 9, 1, 56, -7, 23, -6, 47},
        {89, 4, -4, 58, 59, 21, -5, 1, 27},
        {90, 3, -3, 60, 69, 23, -6, 1, 20, 7, 10, 1, 20},
        {91, -15, -1, 61, 62, 20, 12, -10, 10, 4, 28, -8, 27},
        {92, -7, 7, 62, 63, -6, 22, 1, 47},
        {95, -12, -4, 63, 64, 7, 25, 5, 15},
        {96, -13, -3, 61, 62, -2, 35, 7, 24},
        {97, -12, -4, 60, 61, -6, 38, 13, 37},
        {99, 7, -10, 6, 71, 14, 3, 0, 14},
        {100, -4, -15, 6, 79, 26, 6, 1, 15, 10, 22, 1, 15},
        {101, -9, -10, 5, 62, -2, 34, -11, 30},
        {102, -9, -10, 4, 61, -6, 39, 4, 40},
        {115, 0, -4, -10, 52, 0, -7, 0, 17, 0, 9, 0, 17},
        {116, 0, 3, -10, 52, 0, -1, 1, 13, 0, 15, 1, 13},
        {123, 0, -6, 0, 62, 0, -7, 0, 17, 0, 9, 0, 17},
        {124, 0, 0, 0, 62, 0, -1, 1, 13, 0, 15, 1, 13}
    };

    /**
     * Read a file of the game.
     * 
     * @param name The file in the folder hero.
     * @return The root object.
     */
    private static JsonObject read(String name)
    {
        return DataFiles.read(DataExamples.resources(), new ResourceKey("hero/" + name)).asObject();
    }

    /**
     * Check the templates of the colours of the sword of a file.
     * 
     * @param name The file in the folder hero.
     */
    private static void check(String name)
    {
        final JsonObject templates = read(name).get("templates").asObject();
        for (int sword = 1; sword <= COLOURS.length; sword++)
        {
            final JsonObject template = templates.get("sword-" + sword).asObject();
            assertEquals(KEYS.length, template.size(), name + " sword " + sword);
            for (int colour = 0; colour < KEYS.length; colour++)
            {
                assertEquals(COLOURS[sword - 1][colour], template.get(KEYS[colour]).asString(), name + " " + sword);
            }
        }
    }

    /**
     * The four levels replace the first colours of the hero in the sheets of the hero and of the trail, the template
     * of the fighter follows the sword of the stock, kept within 1 and 4.
     */
    @Test
    void testSwordColours()
    {
        check("hero.json");
        check("hero-trail.json");
        final FightStage stage = new FightStage(FightStage.FLAT_X, FightStage.FLOOR);
        stage.step(1);
        for (int sword = 1; sword <= COLOURS.length; sword++)
        {
            stage.fighter().stock.setSword(sword);
            assertEquals("sword-" + sword, stage.fighter().getTrailTemplate());
        }
        stage.fighter().stock.setSword(9);
        assertEquals("sword-4", stage.fighter().getTrailTemplate());
        stage.close();
    }

    /**
     * Get an integer of an object.
     * 
     * @param object The object.
     * @param key The key.
     * @return The value.
     */
    private static int number(JsonValue object, String key)
    {
        return object.asObject().get(key).asInt();
    }

    /**
     * The position, the height and the trails of each picture of the table of the spec.
     */
    @Test
    void testTrailTable()
    {
        final JsonArray frames = read("frames.json").get("frames").asArray();
        int found = 0;
        for (int i = 0; i < frames.size(); i++)
        {
            final JsonValue frame = frames.get(i);
            final int picture = number(frame, "picture");
            final JsonArray trails = frame.asObject().get("trails").asArray();
            int[] row = null;
            for (final int[] candidate : TRAILS)
            {
                if (candidate[0] == picture)
                {
                    row = candidate;
                }
            }
            if (row == null)
            {
                assertEquals(0, trails.size(), "No trail for the picture " + picture);
                continue;
            }
            found++;
            final boolean mount = picture >= 115;
            final JsonValue x = frame.asObject().get("x");
            final String name = "Picture " + picture;
            if (!mount)
            {
                assertEquals(row[1], number(x, "left"), name);
            }
            assertEquals(row[2], number(x, "right"), name);
            assertEquals(row[3], number(frame, "y"), name);
            assertEquals(row[4], number(frame, "height"), name);
            assertEquals((row.length - 5) / 4, trails.size(), name);
            for (int t = 0; t < trails.size(); t++)
            {
                final int at = 5 + t * 4;
                final JsonValue trail = trails.get(t);
                if (!mount)
                {
                    assertEquals(row[at], number(trail.asObject().get("x"), "left"), name + " trail " + t);
                }
                assertEquals(row[at + 1], number(trail.asObject().get("x"), "right"), name + " trail " + t);
                assertEquals(row[at + 2], number(trail, "y"), name + " trail " + t);
                assertEquals(row[at + 3], number(trail, "height"), name + " trail " + t);
            }
        }
        assertEquals(TRAILS.length, found);
    }
}
