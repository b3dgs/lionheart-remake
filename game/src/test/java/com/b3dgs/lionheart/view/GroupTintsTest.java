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
package com.b3dgs.lionheart.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.ColorMapping;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.theme.ThemeTint;

/**
 * Test the drawing of the tints by group (docs/remake/themes.md, "Tints by group"): each group alone takes its tint.
 */
final class GroupTintsTest
{
    /** Mask of a colour. */
    private static final int RGB = 0xFFFFFF;
    /** A plain green, a colour of no pixel of 1-1. */
    private static final int GREEN = 0x00FF00;
    /** Width of the view. */
    private static final int WIDTH = PlayerView.ORIGINAL_WIDTH;

    /**
     * Get the theme of 1-1 with a group in plain green.
     * 
     * @param group The group.
     * @return The change of the theme.
     */
    private static UnaryOperator<ThemeParts> green(String group)
    {
        return ThemeVariant.of("\"tints\": {",
                               "\"groups\": {\"" + group + "\": {\"color\": \"0f0\", \"amount\": 1}},");
    }

    /**
     * Draw the start of 1-1.
     * 
     * @param change The change of its theme.
     * @return The pixels.
     */
    private static int[] draw(UnaryOperator<ThemeParts> change)
    {
        try (PictureRig rig = ThemeVariant.draw(change, PictureHook.NONE))
        {
            rig.getPicture().step();
            return rig.draw().clone();
        }
    }

    /**
     * Test the background and the foreground: a pixel that one of them leaves is green with the other, and none is
     * left by both; the pixels left are those of the stage without tint. The waves, mixed over the tiles, are left out.
     */
    @Test
    void testBackgroundAndForeground()
    {
        final int[] plain = draw(UnaryOperator.identity());
        final int[] background = draw(green("background"));
        final int[] foreground = draw(green("foreground"));
        int behind = 0;
        int tiles = 0;
        for (int i = 0; i < WIDTH * 150; i++)
        {
            if ((background[i] & RGB) == GREEN)
            {
                behind++;
                assertEquals(plain[i], foreground[i], "pixel " + i);
            }
            else
            {
                tiles++;
                assertEquals(plain[i], background[i], "pixel " + i);
                assertEquals(GREEN, foreground[i] & RGB, "pixel " + i);
            }
        }
        assertTrue(behind > WIDTH && tiles > WIDTH, behind + " and " + tiles);
    }

    /**
     * Test the actors: they take the line palette of the tiles, in their own table when they alone are tinted; the
     * picture of the stage without actor does not change.
     */
    @Test
    void testEnemies()
    {
        try (PictureRig rig = ThemeVariant.draw(green("enemies"), PictureHook.NONE);
             PictureRig plain = ThemeVariant.draw(UnaryOperator.identity(), PictureHook.NONE))
        {
            assertArrayEquals(plain.draw(), rig.draw());
            assertNotEquals(rig.getPicture().getForegroundPalette(), rig.getPicture().getObjectsPalette());
            assertEquals(plain.getPicture().getForegroundPalette(), plain.getPicture().getObjectsPalette());
        }
    }

    /**
     * Test the tint of the lines of the objects: that of the actors on the colours of the tiles before their own.
     */
    @Test
    void testLines()
    {
        final UnaryOperator<ThemeParts> both = ThemeVariant.of("\"tints\": {",
                                                               "\"groups\": {\"foreground\": {\"color\": \"000\","
                                                                             + " \"amount\": 1}, \"enemies\":"
                                                                             + " {\"color\": \"fff\"}},");
        try (PictureRig rig = ThemeVariant.draw(both, PictureHook.NONE))
        {
            final ThemeParts parts = both.apply(null);
            final StageTextures given = new StageTextures(parts,
                                                          "worlds/world-1/theme/",
                                                          rig.getMap()
                                                             .getTileset()
                                                             .getSheet()
                                                             .getImage()
                                                             .copyToBuffer(),
                                                          parts.palette(),
                                                          new ViewSize(WIDTH, 2),
                                                          4,
                                                          key -> rig.getCache().load(key).copyToBuffer());
            given.getForegroundTable()[Copper.FOREGROUND_COLORS] = 0x442200;
            new LineTints(parts.groups(), given).apply(1, 2, 2);

            assertEquals(0, given.getForegroundTable()[Copper.FOREGROUND_COLORS]);
            assertEquals(0xA29180, given.getObjectsTable()[Copper.FOREGROUND_COLORS]);
            assertEquals(0x808080, given.getObjectsTable()[3 * Copper.FOREGROUND_COLORS - 1]);
            assertEquals(0, given.getObjectsTable()[0], "a line of the frame out of the view");
        }
    }

    /**
     * Test the pictures baked in their own colours, those of a boss for example: each colour of the sheet, mapped then
     * tinted.
     */
    @Test
    void testSheet()
    {
        try (PictureRig rig = ThemeVariant.draw(UnaryOperator.identity(), PictureHook.NONE))
        {
            final SpriteSheet sheet = rig.getMap().getTileset().getSheet();
            final ThemeTint tint = new ThemeTint(0xFFFFFF, 0.5, 8);
            int seen = 0;
            for (final int argb : sheet.getImage().copyToBuffer().copyPixels())
            {
                seen = argb >>> StagePicture.ALPHA != 0 && (argb & RGB) != 0 ? argb : seen;
            }
            final ColorMapping mapping = ColorMapping.NONE.with(seen, 0xFF000000);

            assertEquals(mapping, SheetTint.compose(sheet, mapping, ThemeTint.NONE));
            assertEquals(0xFF808080, SheetTint.compose(sheet, mapping, tint).apply(seen));
            assertEquals(0xFF000000 | tint.apply(seen & RGB),
                         SheetTint.compose(sheet, ColorMapping.NONE, tint).apply(seen));
        }
    }
}
