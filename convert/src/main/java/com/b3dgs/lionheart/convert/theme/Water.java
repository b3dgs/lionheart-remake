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
import java.util.Map;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.level.Stage;

/**
 * The flags of the script of a stage that the theme holds ({@code docs/reference/specs/game-loop.md}, "Stage script"):
 * {@code INTERLACE} as {@code sky.interlace}, and {@code WATER} as the member {@code water}, with the values of
 * {@code docs/reference/formats/copper.md}, "Water", and {@code docs/reference/specs/camera-display.md}, "Water" and
 * "What the hero feels". A boss set (script 0) has no row of the script: it is not a stage but a switch inside the
 * stage it comes from ({@code docs/reference/specs/bosses.md}, "Switch to a boss stage" and "Metal dragon and airship",
 * {@code game-loop.md}, "Order of the stages" and "Boss sets"), so it keeps the flags of that stage, its water
 * included by decision of the owner ({@link #BOSS_SETS}). The converter of the stages takes the line of the water of
 * its rules here ({@link #line(Stage)}), so both files give the same water.
 */
public final class Water
{
    // CHECKSTYLE OFF: MagicNumber|MultipleStringLiterals
    /** The stages with the flag {@code INTERLACE}. */
    private static final List<String> INTERLACE = List.of("1_1", "3_1", "4_1", "5_1", "8_1");
    /** The stages with the flag {@code WATER}. */
    private static final List<String> WATER_STAGES = List.of("1_1",
                                                             "1_2",
                                                             "1_3",
                                                             "3_1",
                                                             "3_2",
                                                             "3_3",
                                                             "4_1",
                                                             "7_1",
                                                             "7_2",
                                                             "8_1");
    /**
     * The boss sets, with the stage they come from (bosses.md, "Switch to a boss stage", steps 2 and 3, and "Metal
     * dragon and airship"; game-loop.md, "Order of the stages" and "Boss sets"): 1_e from 1_3, 5_e from 5_1 (the
     * airship, whose switch loads nothing), 6_e from 6_1. The switch to 1_e keeps the second background and the moon;
     * it turns the water effect off in the original (bosses.md, step 3), but the owner keeps the water of 1_3 there
     * (decision of 2026-12-18, docs/game.md, "Water and lava of the boss parts"): a performance constraint of the
     * Amiga, not a graphic choice. So each boss set has the water of the stage it comes from.
     */
    private static final Map<String, String> BOSS_SETS = Map.of("1_e", "1_3", "5_e", "5_1", "6_e", "6_1");
    /** Line of the lava. */
    private static final int LINE_LAVA = -46;
    /** Line of the deep water. */
    private static final int LINE_DEEP = -128;
    /** Line of the water. */
    private static final int LINE_WATER = -48;
    /** Shift of the lava and the last stage. */
    private static final int SHIFT_FIRE = 5;
    /** Shift of the water. */
    private static final int SHIFT_WATER = 3;
    /** Climb of the rising stage. */
    private static final int CLIMB_RISING = 50;
    /** Steps of the lava. */
    private static final int STEPS_LAVA = 8;
    /** Steps of the water. */
    private static final int STEPS_WATER = 4;
    /** Margin of the last stage. */
    private static final int MARGIN_LAST = 20;
    /** Margin of the others. */
    private static final int MARGIN = 64;
    /** Colours of the surface of the lava and the last stage. */
    private static final String[] SURFACE_FIRE =
    {
        "fb0", "f80", "e40"
    };
    /** Colours of the surface of the water. */
    private static final String[] SURFACE_WATER =
    {
        "164", "043", "021"
    };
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
     * @return {@code true} if it has the flag {@code INTERLACE}, or the stage it comes from for a boss set.
     */
    static boolean interlace(Stage stage)
    {
        return INTERLACE.contains(flags(stage));
    }

    /**
     * Get the stage whose flags of the script a stage has: itself, or the stage a boss set comes from.
     * 
     * @param stage The stage.
     * @return The identifier of the stage of the flags.
     */
    public static String flags(Stage stage)
    {
        return BOSS_SETS.getOrDefault(stage.id(), stage.id());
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
     * @return {@code true} if it has the flag {@code WATER}, or the stage it comes from for a boss set.
     */
    public static boolean has(Stage stage)
    {
        return WATER_STAGES.contains(flags(stage));
    }

    /**
     * Get the line of the water or the lava of a stage, as the stage rules hold it (game-loop.md, "Load of a
     * stage"; camera-display.md, "What the hero feels"): 48, 128 in world 3, 46 for the lava of world 4, 0 for the
     * lava of 7_2.
     *
     * @param stage The stage, with water ({@link #has(Stage)}).
     * @return The line, pixels above the bottom of the map.
     */
    public static int line(Stage stage)
    {
        final boolean lava = stage.world() == LAVA_WORLD;
        final boolean last = LAST.equals(stage.id());
        return -geometry(stage, lava, last)[0];
    }

    /**
     * Write the member {@code water} of a stage that has it.
     *
     * @param writer The writer, in the object of the theme.
     * @param stage The stage.
     */
    static void write(JsonWriter writer, Stage stage)
    {
        final boolean lava = stage.world() == LAVA_WORLD;
        final boolean last = LAST.equals(stage.id());
        final boolean fire = lava || last;
        final int[] geometry = geometry(stage, lava, last);
        writer.name("water").beginObject();
        writer.name("line").value(geometry[0]);
        writer.name("shift").value(geometry[1]);
        writer.name("climb").value(RISING.equals(stage.id()) ? CLIMB_RISING : 0);
        writer.name("color").value(color(lava, last));
        writer.name("fade").value(fade(lava, last));
        writer.name("surface").beginArray();
        for (final String colour : fire ? SURFACE_FIRE : SURFACE_WATER)
        {
            writer.value(colour);
        }
        writer.endArray();
        writer.name("steps").value(lava ? STEPS_LAVA : STEPS_WATER);
        writer.name("wobble").value(!lava);
        writer.name("cover").value(lava);
        writer.name("margin").value(last ? MARGIN_LAST : MARGIN);
        writer.endObject();
    }

    /**
     * Get the line and the shift of the water of a stage.
     *
     * @param stage The stage.
     * @param lava {@code true} for the lava.
     * @param last {@code true} for the last stage.
     * @return The line then the shift.
     */
    private static int[] geometry(Stage stage, boolean lava, boolean last)
    {
        final int[] geometry;
        if (lava)
        {
            geometry = new int[]
            {
                LINE_LAVA, SHIFT_FIRE
            };
        }
        else if (last)
        {
            geometry = new int[]
            {
                0, SHIFT_FIRE
            };
        }
        else if (stage.world() == DEEP_WORLD)
        {
            geometry = new int[]
            {
                LINE_DEEP, 1
            };
        }
        else
        {
            geometry = new int[]
            {
                LINE_WATER, SHIFT_WATER
            };
        }
        return geometry;
    }

    /**
     * Get the colour of the water.
     *
     * @param lava {@code true} for the lava.
     * @param last {@code true} for the last stage.
     * @return The colour.
     */
    private static String color(boolean lava, boolean last)
    {
        final String color;
        if (lava)
        {
            color = "d20";
        }
        else if (last)
        {
            color = "920";
        }
        else
        {
            color = "014";
        }
        return color;
    }

    /**
     * Get the fade of the water.
     *
     * @param lava {@code true} for the lava.
     * @param last {@code true} for the last stage.
     * @return The fade.
     */
    private static String fade(boolean lava, boolean last)
    {
        final String fade;
        if (lava)
        {
            fade = "3a66";
        }
        else if (last)
        {
            fade = "3914";
        }
        else
        {
            fade = "7501";
        }
        return fade;
    }

    /**
     * Create the helper, never used.
     */
    private Water()
    {
        throw new UnsupportedOperationException();
    }
}
