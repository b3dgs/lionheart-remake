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
package com.b3dgs.lionheart.convert.theme;

import java.util.List;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.level.Stage;

/**
 * The flag {@code MOON} of the script of a stage as the member {@code light} of its theme
 * ({@code docs/reference/formats/copper.md}, "Moon" and its "Position"): two sprites of 16 x 32 side by side, the
 * picture {@code panel/moon.png} of 32 x 32, its left side at the column 169 (columns 169 to 200) and its top on the
 * line 18 of the picture of the original (lines 18 to 49), fixed on the screen, behind both playfields. Its three
 * colours 29, 30 and 31 (the indexes 1, 2 and 3 of the picture, grey {@code 888}, {@code bbb} and {@code eee}) are
 * the sky entries {@code s + 39 + k}, {@code s + 32 + k} and {@code s + 22 + k} on the line {@code 18 + k},
 * {@code s = 160 - bergePos}.
 * A boss set keeps the moon of the stage it comes from: the switch to 1_e changes neither {@code moon} nor the two
 * sprites ({@code docs/reference/specs/bosses.md}, "Switch to a boss stage", step 3). The boss part of 4_1, which
 * clears it, is a rule of the stage, not of the theme.
 */
final class Light
{
    // CHECKSTYLE OFF: MagicNumber
    /** Key of the picture of the moon, written by the converter {@code picture}. */
    static final String IMAGE = "panel/moon.png";
    /**
     * Column of the left side of the moon in the picture of the original: hardware x 320, plus 1 since a hardware
     * sprite is shown 1 pixel right of its coordinate, minus 152 (copper.md, "Position").
     */
    static final int X = 169;
    /** Line of the top of the moon in the picture of the original: hardware line 66 minus 48. */
    static final int LINE = 18;
    /** The stages with the flag {@code MOON} (copper.md, "Position"). */
    private static final List<String> MOON = List.of("1_1", "1_2", "1_3", "4_1");
    /** Colours of the picture, grey, replaced by the sky: indexes 1, 2 and 3, colours 29, 30 and 31. */
    private static final String[] SOURCES =
    {
        "888", "bbb", "eee"
    };
    /** Entry of the sky of each colour from {@code 160 - bergePos} at the top of the moon (copper.md, "Moon"). */
    private static final int[] OFFSETS =
    {
        39, 32, 22
    };
    // CHECKSTYLE ON: MagicNumber

    /**
     * Check if the stage has the moon.
     *
     * @param stage The stage.
     * @return {@code true} if it has the flag {@code MOON}, or the stage it comes from for a boss set.
     */
    static boolean has(Stage stage)
    {
        return MOON.contains(Water.flags(stage));
    }

    /**
     * Write the member {@code light} of a stage that has the moon.
     *
     * @param writer The writer, in the object of the theme.
     */
    static void write(JsonWriter writer)
    {
        writer.name("light").beginObject();
        writer.name("image").value(IMAGE);
        writer.name("x").value(X);
        writer.name("line").value(LINE);
        writer.name("colors").beginArray();
        for (int i = 0; i < SOURCES.length; i++)
        {
            writer.beginObject();
            writer.name("source").value(SOURCES[i]);
            writer.name("offset").value(OFFSETS[i]);
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
    }

    /**
     * Create the helper, never used.
     */
    private Light()
    {
        throw new UnsupportedOperationException();
    }
}
