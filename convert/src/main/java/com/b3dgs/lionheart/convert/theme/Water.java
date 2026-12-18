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
 * The flags of the script of a stage that the theme holds ({@code docs/reference/specs/game-loop.md}, "Stage script"):
 * {@code INTERLACE} as {@code sky.interlace}, and {@code WATER} as the member {@code water}, with the values of
 * {@code docs/reference/formats/copper.md}, "Water", and {@code docs/reference/specs/camera-display.md}, "Water" and
 * "What the hero feels". A boss set (script 0) has no row of the script: it has neither (docs/game.md, "Open points").
 */
final class Water
{
    // CHECKSTYLE OFF: MagicNumber|MultipleStringLiterals
    /** The stages with the flag {@code INTERLACE}. */
    private static final List<String> INTERLACE = List.of("1_1", "3_1", "4_1", "5_1", "8_1");
    /** The stages with the flag {@code WATER}. */
    private static final List<String> WATER = List.of("1_1",
                                                      "1_2",
                                                      "1_3",
                                                      "3_1",
                                                      "3_2",
                                                      "3_3",
                                                      "4_1",
                                                      "7_1",
                                                      "7_2",
                                                      "8_1");
    /** World of the lava. */
    private static final int LAVA_WORLD = 4;
    /** World of the deep water. */
    private static final int DEEP_WORLD = 3;
    /** Stage of the rising water. */
    private static final String RISING = "7_1";
    /** Stage of the lava of the last world. */
    private static final String LAST = "7_2";
    /** World whose sky moves by half the camera with one playfield. */
    private static final int HALF_SKY_WORLD = 6;
    /** Part of the camera that moves the sky with one playfield by default. */
    private static final int SKY_DIVISOR = 4;
    /** Part of the camera that moves the sky with one playfield in world 6. */
    private static final int HALF_SKY_DIVISOR = 2;
    // CHECKSTYLE ON: MagicNumber|MultipleStringLiterals

    /**
     * Check if the sky of a stage alternates its two colours.
     *
     * @param stage The stage.
     * @return {@code true} if it has the flag {@code INTERLACE}.
     */
    static boolean interlace(Stage stage)
    {
        return INTERLACE.contains(stage.id());
    }

    /**
     * Get the part of the camera that moves the sky with one playfield (copper.md, "Colours").
     *
     * @param stage The stage.
     * @return The divisor: 2 in world 6, else 4.
     */
    static int skyDivisor(Stage stage)
    {
        return stage.world() == HALF_SKY_WORLD ? HALF_SKY_DIVISOR : SKY_DIVISOR;
    }

    /**
     * Check if the stage has water or lava.
     *
     * @param stage The stage.
     * @return {@code true} if it has the flag {@code WATER}.
     */
    static boolean has(Stage stage)
    {
        return WATER.contains(stage.id());
    }

    /**
     * Write the member {@code water} of a stage that has it.
     *
     * @param writer The writer, in the object of the theme.
     * @param stage The stage.
     */
    // CHECKSTYLE IGNORE LINE: CyclomaticComplexity|NPathComplexity
    static void write(JsonWriter writer, Stage stage)
    {
        // CHECKSTYLE OFF: MagicNumber
        final boolean lava = stage.world() == LAVA_WORLD;
        final boolean last = LAST.equals(stage.id());
        final int line;
        final int shift;
        if (lava)
        {
            line = -46;
            shift = 5;
        }
        else if (last)
        {
            line = 0;
            shift = 5;
        }
        else if (stage.world() == DEEP_WORLD)
        {
            line = -128;
            shift = 1;
        }
        else
        {
            line = -48;
            shift = 3;
        }
        writer.name("water").beginObject();
        writer.name("line").value(line);
        writer.name("shift").value(shift);
        writer.name("climb").value(RISING.equals(stage.id()) ? 50 : 0);
        writer.name("color").value(lava ? "d20" : last ? "920" : "014");
        writer.name("fade").value(lava ? "3a66" : last ? "3914" : "7501");
        writer.name("surface").beginArray();
        for (final String colour : lava || last ? new String[]
        {
            "fb0", "f80", "e40"
        } : new String[]
        {
            "164", "043", "021"
        })
        {
            writer.value(colour);
        }
        writer.endArray();
        writer.name("steps").value(lava ? 8 : 4);
        writer.name("wobble").value(!lava);
        writer.name("cover").value(lava);
        writer.name("margin").value(last ? 20 : 64);
        writer.endObject();
        // CHECKSTYLE ON: MagicNumber
    }

    /**
     * Create the helper, never used.
     */
    private Water()
    {
        throw new UnsupportedOperationException();
    }
}
