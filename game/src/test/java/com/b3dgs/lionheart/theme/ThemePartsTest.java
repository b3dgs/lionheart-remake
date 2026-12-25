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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link ThemeParts} on {@link ThemeExample}: every part of requirement T1 read, and the refusals.
 */
final class ThemePartsTest
{
    /** Colour of the stop of the sky at line 120. */
    private static final int SKY_120 = 0x220000;

    /**
     * Test the sky: the stops, the colours of the alternation, the divisor and the interlace.
     */
    @Test
    void testSky()
    {
        final ThemeSky sky = ThemeExample.load().sky();

        assertEquals(2, sky.divisor());
        assertTrue(sky.interlace());
        assertEquals(0, sky.stop(-5));
        assertEquals(0, sky.stop(119));
        assertEquals(1, sky.stop(500));
        assertEquals(0x110000, sky.color(10, SkyColor.SECOND));
        assertEquals(SKY_120, sky.color(120, SkyColor.FIRST));
        assertEquals(0x330000, sky.color(120, SkyColor.SECOND));
        assertEquals(0x250000, sky.color(120, SkyColor.MEAN));
    }

    /**
     * Test the lists of the gradation: sorted by line, the cycle of a change, the colours before a line.
     */
    @Test
    void testLists()
    {
        final ThemeParts parts = ThemeExample.load();
        final ThemeList foreground = parts.foreground();

        assertEquals(3, foreground.size());
        assertEquals(420, foreground.getLine(1));
        assertEquals(2, foreground.getRegister(1));
        assertEquals(0x88AA44, foreground.getColor(2));
        assertEquals(1, foreground.getCycle(0));
        assertEquals(2, foreground.getCycle(2));
        assertEquals(2, foreground.first(421));
        assertEquals(3, foreground.first(435));

        final int[] registers = new int[ThemeColor.REGISTER_COUNT];
        foreground.applyBefore(434, registers);
        assertEquals(0xCCCCCC, registers[1]);
        assertEquals(0x667722, registers[2]);
        assertEquals(1, parts.background().getCycle(1));
        assertEquals(0, ThemeList.NONE.size());
    }

    /**
     * Test the palette of the tints: 32 colours and their half brightness.
     */
    @Test
    void testPalette()
    {
        final int[] palette = ThemeExample.load().palette();

        assertEquals(ThemeColor.REGISTER_COUNT, palette.length);
        assertEquals(0xFFFFFF, palette[1]);
        assertEquals(0x777777, palette[ThemeColor.COLORS + 1]);
        assertEquals(0, palette[16]);
    }

    /**
     * Test the shift of the tints: a colour named changes in every register, at half brightness by its own name, the
     * others are kept; the colours of the objects alone come after it; a key out of the palette is refused.
     */
    @Test
    void testShift()
    {
        final String palette = "\"tints\": {";
        final ThemeParts same = ThemeExample.load();
        final ThemeParts parts = ThemeExample.change(palette,
                                                     palette + "\"shift\": {\"fff\": \"d9e\"}, "
                                                              + "\"objects\": {\"777\": \"123\"}, ");
        final int half = ThemeColor.COLORS + 1;

        assertArrayEquals(same.palette(), same.objects());
        assertEquals(0xDD99EE, parts.palette()[1]);
        assertEquals(0x777777, parts.palette()[half]);
        assertEquals(0xDD99EE, parts.objects()[1]);
        assertEquals(0x112233, parts.objects()[half]);
        assertEquals("d9e", ThemeColor.name(0xDD99EE));
        assertThrows(DefinitionException.class,
                     () -> ThemeExample.change(palette, palette + "\"shift\": {\"abc\": \"000\"}, "));
    }

    /**
     * Test the layers: the horizon, the plain colour, the bands, their colours and the lines they are written before.
     */
    @Test
    void testLayers()
    {
        final ThemeLayers layers = ThemeExample.load().layers();

        assertEquals(46, layers.horizon().line(640, 400));
        assertEquals(128, layers.horizon().line(1200, 0));
        assertEquals(0, layers.counter());
        assertEquals(2, layers.list().size());
        final ThemeLayer far = layers.list().get(0);
        assertNull(far.image());
        assertEquals(0x334455, far.color());
        assertEquals(ThemePlace.TOP, far.place().anchor());
        assertEquals(10, far.place().lines());
        assertEquals(7, far.getColorCount());
        assertEquals(-1, far.written());
        final ThemeLayer clouds = layers.list().get(1);
        assertEquals("clouds.png", clouds.image());
        assertTrue(clouds.place().up());
        assertEquals(2, clouds.bands().size());
        assertEquals(21_845, clouds.bands().get(0).speed());
        assertEquals(0, clouds.bands().get(1).origin());
        assertArrayEquals(new int[]
        {
            0xAA0000, 0x00AA00, 0x0000AA
        }, clouds.colors());
        assertEquals(0, clouds.written());
    }

    /**
     * Test the ground: its scroll and its periods, continued below the last one (requirement V1).
     */
    @Test
    void testGround()
    {
        final ThemeGround ground = ThemeExample.load().ground();

        assertEquals("ground.png", ground.image());
        assertEquals(256, ground.divisor());
        assertEquals(160, ground.period(-1));
        assertEquals(170, ground.period(1));
        assertEquals(200, ground.period(4));
        assertEquals(7, ground.scroll().origin());
        assertEquals(5, ground.scroll().position(10));
        assertEquals(127, ground.scroll().position(-2));
        assertEquals(6, ground.scroll().position(268));
    }

    /**
     * Test the water and the light.
     */
    @Test
    void testWaterAndLight()
    {
        final ThemeParts parts = ThemeExample.load();
        final ThemeWater water = parts.water();

        assertEquals(-48, water.line());
        assertEquals(3, water.shift());
        assertEquals(50, water.climb());
        assertEquals(0x001144, water.color());
        assertEquals(0x7501, water.fade());
        assertArrayEquals(new int[]
        {
            0x116644, 0x004433, 0x002211
        }, water.surface());
        assertEquals(8, water.steps());
        assertTrue(water.wobble());
        assertTrue(water.cover());
        assertEquals(20, water.margin());

        final ThemeLight light = parts.light();
        assertEquals("panel/moon.png", light.image());
        assertEquals(200, light.x());
        assertEquals(18, light.line());
        assertArrayEquals(new int[]
        {
            39, 32, 22
        }, light.offsets());
        assertTrue(parts.hasTwoPlayfields());
    }

    /**
     * Test the defaults of a theme with a sky only: one playfield, the divisor 4, no alternation, no other part.
     */
    @Test
    void testDefaults()
    {
        final ThemeParts parts = ThemeExample.change("\"divisor\": 2,\n    \"interlace\": true,", "");

        assertEquals(ThemeSky.DEFAULT_DIVISOR, parts.sky().divisor());
        assertFalse(parts.sky().interlace());
        final ThemeWater water = ThemeExample.change("\"steps\": 8, \"wobble\": true, \"cover\": true, \"margin\": 20",
                                                     "\"cover\": false")
                                             .water();
        assertEquals(ThemeWater.DEFAULT_STEPS, water.steps());
        assertEquals(ThemeWater.DEFAULT_MARGIN, water.margin());
        assertFalse(water.wobble());
    }

    /**
     * Test the refusals: each names the file and the line of the value refused.
     */
    @Test
    void testRefusals()
    {
        assertRefused("{\"line\": 120, \"first\"", "{\"line\": 0, \"first\"", "increase");
        assertRefused("\"divisor\": 2,\n", "\"divisor\": 0,\n", "positive");
        assertRefused("\"9\": [", "\"64\": [", "register");
        assertRefused("\"kind\": \"map\"", "\"kind\": \"tilted\"", "horizon");
        assertRefused("\"anchor\": \"top\"", "\"anchor\": \"middle\"", "anchor");
        assertRefused("\"stack\": \"up\"", "\"stack\": \"down\"", "stack");
        assertRefused("\"fade\": \"7501\"", "\"fade\": \"water\"", "hexadecimal");
        assertRefused("\"surface\": [\"164\", \"043\", \"021\"]", "\"surface\": [\"164\"]", "surface");
        assertRefused("\"periods\": [160, 170, 180]", "\"periods\": [160]", "periods");
        assertRefused("{\"num\": 1, \"den\": 2}", "{\"num\": 1, \"den\": 0}", "denominator");
        assertRefused("\"name\": \"far\", \"color\": \"345\",", "\"name\": \"far\",", "colour");
    }

    /**
     * Check that a change of the example is refused.
     * 
     * @param from The text replaced.
     * @param to The new text.
     * @param message A part of the message expected.
     */
    private static void assertRefused(String from, String to, String message)
    {
        final DefinitionException exception = assertThrows(DefinitionException.class,
                                                           () -> ThemeExample.change(from, to));
        assertTrue(exception.getMessage().contains(message), exception.getMessage());
        assertTrue(exception.getMessage().contains(ThemeExample.PATH), exception.getMessage());
    }

    /**
     * Test the speed of a layer on y: none by default, the lines it moves for a climb of the camera, the refusals.
     */
    @Test
    void testRise()
    {
        final String far = "\"name\": \"far\", ";
        final ThemeRise rise = ThemeExample.change(far, far + "\"rise\": {\"num\": 1, \"den\": 8}, ")
                                           .layers()
                                           .list()
                                           .get(0)
                                           .rise();

        assertEquals(new ThemeRise(1, 8), rise);
        assertEquals(12, rise.lines(100));
        assertEquals(0, rise.lines(0));
        assertEquals(-1, rise.lines(-4));
        assertEquals(ThemeRise.NONE, ThemeExample.load().layers().list().get(0).rise());
        assertEquals(0, ThemeRise.NONE.lines(1000));
        assertRefused(far, far + "\"rise\": {\"num\": 9, \"den\": 8}, ", "from -8 to 8");
        assertRefused(far, far + "\"rise\": {\"num\": 0, \"den\": 0}, ", "from 1 to 1024");
        assertRefused(far, far + "\"rise\": {\"num\": 1, \"den\": 8, \"y\": 1}, ", "Unknown member y");
    }

    /**
     * Test the ground given by three numbers: with those of its documentation, the list of 1-1 line for line; the
     * middle line far from the even way with a stretch; the refusals.
     */
    @Test
    void testSpeeds()
    {
        final String periods = "\"periods\": [160, 170, 180]";
        final int[] flat = new ThemeSpeeds(0.3145, 1.0566, 1.0).periods(96, 512.0);
        final int[] original = ThemeParts.load(Game.createResources(), new ResourceKey("worlds/world-1/theme/1-1.json"))
                                         .ground()
                                         .periods();
        assertArrayEquals(original, flat);

        final ThemeGround ground = ThemeExample.change(periods,
                                                       "\"speeds\": {\"far\": 0.5, \"near\": 1.5, \"stretch\": 2}")
                                               .ground();
        assertEquals(20, ground.periods().length);
        assertEquals(256, ground.period(0));
        assertEquals(768, ground.period(19));
        assertEquals(Math.round(256 + 512 * 81.0 / 361.0), ground.period(9));
        assertRefused(periods, periods + ", \"speeds\": {\"far\": 0.5, \"near\": 1.5}", "not both");
        assertRefused(periods, "\"speeds\": {\"far\": 0, \"near\": 1.5}", "from 0.01 to 8.0");
        assertRefused(periods, "\"speeds\": {\"far\": 0.5}", "near");
        assertRefused(periods, "\"speeds\": {\"far\": 0.5, \"near\": 1, \"stretch\": 11}", "from 0.1 to 10.0");
    }

    /**
     * Test the keys of the ground: the colours by which its picture is read, its own colours when it has none; refused
     * without colours.
     */
    @Test
    void testGroundKeys()
    {
        final String colors = "\"colors\": [\"123\", \"456\"],";
        final ThemeGround ground = ThemeExample.change(colors, colors + " \"keys\": [\"fff\", \"eee\"],").ground();

        assertArrayEquals(new int[]
        {
            0xFFFFFF, 0xEEEEEE
        }, ground.keys());
        assertArrayEquals(new int[]
        {
            0x112233, 0x445566
        }, ground.colors());
        assertArrayEquals(ground.colors(), ThemeExample.load().ground().keys());
        assertRefused(colors, "\"keys\": [\"fff\", \"eee\"],", "need the colours");
    }
}
