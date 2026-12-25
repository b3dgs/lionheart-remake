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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.theme.SkyColor;
import com.b3dgs.lionheart.theme.ThemeExample;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test {@link Copper} on {@link ThemeExample} by docs/reference/formats/copper.md. The view of the original
 * (280 x 208) has its top at the map line {@value #TOP} of a map of {@value #MAP_HEIGHT} lines: the camera of the
 * original is 400, the horizon {@code 240 / 4 - 14 = 46}.
 */
final class CopperTest
{
    /** Width of the map, in pixels. */
    private static final int MAP_WIDTH = 2000;
    /** Height of the map, in pixels. */
    private static final int MAP_HEIGHT = 640;
    /** Top of the view, in pixels of the map. */
    private static final int TOP = 416;
    /** Horizon of the example at that camera. */
    private static final int HORIZON = 46;

    /**
     * Compute the lines of the example.
     * 
     * @param parts The theme.
     * @param heroLine The first line of the hero.
     * @param shown The colour of the sky shown.
     * @param water The water, {@code null} for none.
     * @return The lines.
     */
    private static Copper compute(ThemeParts parts, int heroLine, SkyColor shown, WaterLevel water)
    {
        final Copper copper = new Copper(parts, MAP_WIDTH, MAP_HEIGHT, 280, 208, heroLine);
        copper.compute(100, TOP, 0, 0, shown, new LayerCounters(parts.layers()), water);
        return copper;
    }

    /**
     * Test the lines of the layers and of the ground, anchored on the horizon.
     */
    @Test
    void testSpans()
    {
        final Copper copper = compute(ThemeExample.load(), Copper.HERO_LINE, SkyColor.FIRST, null);

        assertEquals(HORIZON, copper.getHorizon());
        assertEquals(400, copper.getCameraY());
        assertEquals(100 - StageCamera.MARGIN_TWO, copper.getCameraX());
        assertEquals(20, copper.getFirst(0));
        assertEquals(30, copper.getEnd(0));
        assertEquals(HORIZON - 10, copper.getFirst(1));
        assertEquals(HORIZON, copper.getEnd(1));
        assertEquals(HORIZON + 6, copper.getFirst(2));
        assertEquals(HORIZON + 26, copper.getEnd(2));
    }

    /**
     * Test the lines that lose their colours: a layer 2 lines before its first line, each band and the ground 1 line
     * before, the hero moved to {@code k + 2} by the highest request {@code k} of his window, kept by a request on
     * his line + 5.
     */
    @Test
    void testLostLines()
    {
        final ThemeParts parts = ThemeExample.load();
        final Copper copper = compute(parts, Copper.HERO_LINE, SkyColor.FIRST, null);

        assertTrue(copper.isLost(18));
        assertTrue(copper.isLost(35));
        assertTrue(copper.isLost(40));
        assertTrue(copper.isLost(51));
        assertFalse(copper.isLost(19));
        assertFalse(copper.isLost(36));
        assertEquals(53, copper.getHeroLine());
        assertTrue(copper.isLost(53));

        assertEquals(30, compute(parts, 30, SkyColor.FIRST, null).getHeroLine());
        assertEquals(42, compute(parts, 41, SkyColor.FIRST, null).getHeroLine());
        assertEquals(100, compute(parts, 100, SkyColor.FIRST, null).getHeroLine());
    }

    /**
     * Test the colours of the tiles: the list by map line, a change on a lost line restored a cycle later (2 lines:
     * two registers changed up to that line).
     */
    @Test
    void testForeground()
    {
        final Copper copper = compute(ThemeExample.load(), Copper.HERO_LINE, SkyColor.FIRST, null);

        assertEquals(0xCCCCCC, copper.getForeground(0, 1));
        assertEquals(0x888888, copper.getForeground(0, 2));
        assertEquals(0x667722, copper.getForeground(4, 2));
        assertEquals(0xCCCCCC, copper.getForeground(18, 1));
        assertEquals(0xCCCCCC, copper.getForeground(19, 1));
        assertEquals(0x88AA44, copper.getForeground(20, 1));
        assertEquals(0x777777, copper.getForeground(0, 33));
    }

    /**
     * Test the colours of the second playfield: the list from the line {@code 176 - horizon}, a change on a lost line
     * restored one line later, the colours of the layers written at their first line.
     */
    @Test
    void testBackground()
    {
        final Copper copper = compute(ThemeExample.load(), Copper.HERO_LINE, SkyColor.FIRST, null);

        assertEquals(0x111111, copper.getBackground(0, 9));
        assertEquals(0x111111, copper.getBackground(18, 9));
        assertEquals(0x222222, copper.getBackground(19, 9));
        assertEquals(0x222222, copper.getBackground(35, 9));
        assertEquals(0xAA0000, copper.getBackground(36, 9));
        assertEquals(0x0000AA, copper.getBackground(36, 11));
        assertEquals(0x112233, copper.getBackground(52, 9));
        assertEquals(0x0000AA, copper.getBackground(52, 11));
        assertEquals(0x666666, copper.getBackground(0, 11));
    }

    /**
     * Test the colours an actor writes to the registers of the map (objects-castle-flight.md, "101 Laterne", 5): the
     * registers 1 to 15 of the tiles and 9 to 15 of the second playfield on every line, over the lists; the sky and the
     * registers from 16 stay; the colours of the stage come back once none is written.
     */
    @Test
    void testWritten()
    {
        final ThemeParts parts = ThemeExample.load();
        final Copper stage = compute(parts, Copper.HERO_LINE, SkyColor.FIRST, null);
        final Copper copper = compute(parts, Copper.HERO_LINE, SkyColor.FIRST, null);
        final int[] colours = new int[16];
        for (int register = 0; register < colours.length; register++)
        {
            colours[register] = 0xF00 + register;
        }
        copper.setWritten(colours);
        copper.compute(100, TOP, 0, 0, SkyColor.FIRST, new LayerCounters(parts.layers()), null);
        for (int line = 0; line < copper.getHeight(); line++)
        {
            assertEquals(stage.getSky(line), copper.getSky(line));
            for (int register = 1; register <= Copper.FOREGROUND_COLORS; register++)
            {
                final int expected = register < 16 ? 0xFF0000 + register * 0x11 : stage.getForeground(line, register);
                assertEquals(expected, copper.getForeground(line, register), "register " + register);
            }
            for (int register = Copper.BACKGROUND_FIRST; register < 16; register++)
            {
                assertEquals(0xFF0000 + register * 0x11, copper.getBackground(line, register));
            }
        }
        copper.setWritten(new int[0]);
        copper.compute(100, TOP, 0, 0, SkyColor.FIRST, new LayerCounters(parts.layers()), null);
        for (int line = 0; line < copper.getHeight(); line++)
        {
            for (int register = 1; register < 16; register++)
            {
                assertEquals(stage.getForeground(line, register), copper.getForeground(line, register));
            }
            assertEquals(stage.getBackground(line, 9), copper.getBackground(line, 9));
        }
    }

    /**
     * Test the sky: the entry {@code 160 - horizon + L'} with two playfields, the colour shown.
     */
    @Test
    void testSky()
    {
        final ThemeParts parts = ThemeExample.load();

        final Copper first = compute(parts, Copper.HERO_LINE, SkyColor.FIRST, null);
        assertEquals(0x110000, first.getSky(5));
        assertEquals(0x220000, first.getSky(6));
        assertEquals(0x330000, compute(parts, Copper.HERO_LINE, SkyColor.SECOND, null).getSky(6));
        assertEquals(0x250000, compute(parts, Copper.HERO_LINE, SkyColor.MEAN, null).getSky(6));
    }

    /**
     * Test the colours under the water, from 17 lines under the wave: the colour of the water for the sky and the
     * covered registers 9 to 11, the stage palette faded for the others.
     */
    @Test
    void testWater()
    {
        final ThemeParts parts = ThemeExample.load();
        final WaterLevel water = new WaterLevel(parts.water(), MAP_HEIGHT);
        assertEquals(208, compute(parts, Copper.HERO_LINE, SkyColor.FIRST, water).getWaterLine());

        water.step();
        final int line = water.getFirstDrawnLine() - TOP;
        final Copper copper = compute(parts, Copper.HERO_LINE, SkyColor.FIRST, water);
        assertEquals(line, copper.getWaterLine());
        assertEquals(0x220000, copper.getSky(line - 1));
        assertEquals(0x001144, copper.getSky(line));
        assertEquals(0x88AA44, copper.getForeground(line - 1, 1));
        assertEquals(0xAAFFEE, copper.getForeground(line, 1));
        assertEquals(0x001144, copper.getBackground(line, 9));
        assertEquals(0x001144, copper.getBackground(line, 11));
        assertEquals(0x005544, copper.getBackground(line, 12));
    }

    /**
     * Test the copy into the tables of the line palettes, at the line of the frame of the view.
     */
    @Test
    void testCopy()
    {
        final Copper copper = compute(ThemeExample.load(), Copper.HERO_LINE, SkyColor.FIRST, null);
        final int frameLine = 3;
        final int[] sky = new int[208 + frameLine];
        final int[] foreground = new int[sky.length * Copper.FOREGROUND_COLORS];
        final int[] background = new int[sky.length * Copper.BACKGROUND_COLORS];
        copper.copyTo(frameLine, sky, foreground, background);

        assertEquals(copper.getSky(6), sky[frameLine + 6]);
        assertEquals(copper.getForeground(20, 1), foreground[(frameLine + 20) * Copper.FOREGROUND_COLORS]);
        assertEquals(copper.getBackground(36, 9), background[(frameLine + 36) * Copper.BACKGROUND_COLORS]);
    }
}
