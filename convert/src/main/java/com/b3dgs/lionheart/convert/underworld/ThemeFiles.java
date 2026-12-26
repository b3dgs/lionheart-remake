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
package com.b3dgs.lionheart.convert.underworld;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.picture.IndexedPicture;
import com.b3dgs.lionheart.convert.theme.Ambience;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * The theme of a stage: a black sky, the gradation of its tiles ({@link TileGradation}), the registers of the tiles and
 * of the actors, its water with its tide (docs/remake/underworld.md, "Tide" and "Colours") and the drops of its
 * ceilings (docs/remake/themes.md, "Drops").
 */
final class ThemeFiles
{
    /** Rise of the raise, pixels per step. */
    static final double RAISE_SPEED = 0.48;
    /** Member of a line. */
    private static final String LINE = "line";
    /** Lines of the sky. */
    private static final int LINES = 208;
    /** Divisor of the sky. */
    private static final int SKY_DIVISOR = 4;
    /** Colour of the hit flash, the one of the pictures of the flash of the old remake. */
    private static final int FLASH = 0xCCCCCC;
    /** Colours above the water of the three colours of the waves, from the crest. */
    private static final int[] WAVES =
    {
        0xA07090, 0x705070, 0x504050
    };

    /**
     * Write a theme.
     * 
     * @param tide The tide of the stage.
     * @param palette The colours of the registers.
     * @param water The pairs of colours above and under the water.
     * @param gradation The gradation of the tiles.
     * @param mapHeight The height of the map, pixels.
     * @return The bytes.
     */
    static byte[] write(OldStage.Tide tide,
                        int[] palette,
                        IndexedPicture water,
                        TileGradation gradation,
                        int mapHeight)
    {
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name("format").value("lionheart.theme");
        writer.name("version").value(1);
        writeSky(writer);
        gradation.write(writer, palette, mapHeight);
        writer.name("tints").beginObject();
        writer.name("palette").beginArray();
        for (final int color : palette)
        {
            writer.value(ThemeColor.name(color));
        }
        writer.endArray();
        writer.endObject();
        writer.name("flash").value(find(palette, FLASH));
        writeWater(writer, tide, water);
        Ambience.writeUnderworld(writer);
        writer.endObject();
        return writer.toBytes();
    }

    /**
     * Find a register.
     * 
     * @param palette The colours of the registers.
     * @param color The colour.
     * @return The register.
     * @throws IllegalArgumentException If no register has the colour.
     */
    static int find(int[] palette, int color)
    {
        for (int i = 0; i < palette.length; i++)
        {
            if (palette[i] == color)
            {
                return i;
            }
        }
        throw new IllegalArgumentException("No register of " + ThemeColor.name(color));
    }

    /**
     * Write the sky: black.
     * 
     * @param writer The writer, in the root object.
     */
    private static void writeSky(JsonWriter writer)
    {
        final String black = ThemeColor.name(0);
        writer.name("sky").beginObject();
        writer.name("lines").value(LINES);
        writer.name("extend").value("repeat-last");
        writer.name("divisor").value(SKY_DIVISOR);
        writer.name("interlace").value(false);
        writer.name("stops").beginArray();
        writer.beginObject();
        writer.name(LINE).value(0);
        writer.name("first").value(black);
        writer.name("second").value(black);
        writer.name("mean").value(black + black);
        writer.endObject();
        writer.endArray();
        writer.endObject();
    }

    /**
     * Write the water: its rest line is the middle of the tide.
     * 
     * @param writer The writer, in the root object.
     * @param tide The tide.
     * @param water The pairs of colours.
     */
    private static void writeWater(JsonWriter writer, OldStage.Tide tide, IndexedPicture water)
    {
        writer.name("water").beginObject();
        writer.name(LINE).value(-(tide.depth() + tide.offset()));
        writer.name("tide").beginObject();
        writer.name("depth").value(tide.depth());
        writer.name("speed").value(tide.speed());
        if (tide.raise() != 0)
        {
            writer.name("raise").value(tide.raise());
            writer.name("raiseSpeed").value(RAISE_SPEED);
        }
        writer.endObject();
        writer.name("color").value(ThemeColor.name(0));
        writer.name("fade").value(Integer.toHexString(OldColours.getFade(water)));
        writer.name("surface").beginArray();
        for (final int color : WAVES)
        {
            writer.value(ThemeColor.name(OldColours.getWet(water, color)));
        }
        writer.endArray();
        writer.name("wobble").value(true);
        writer.name("cover").value(false);
        writer.endObject();
    }

    /**
     * Create the helper, never used.
     */
    private ThemeFiles()
    {
        throw new UnsupportedOperationException();
    }
}
