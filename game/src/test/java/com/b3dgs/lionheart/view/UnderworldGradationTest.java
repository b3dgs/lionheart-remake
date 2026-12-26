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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.SkyColor;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeList;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test the gradation of the tiles of Underworld on the screen (docs/remake/underworld.md, "Gradation"): the colours are
 * those of the line of the map, whatever the camera, they stop at the water, and the registers of the flash, of the
 * drops and of the boss keep theirs. The lists are tested with the converter that makes them.
 */
final class UnderworldGradationTest
{
    /** The view of the original. */
    private static final ViewSize SIZE = new ViewSize(PlayerView.ORIGINAL_WIDTH, PlayerView.ORIGINAL_HEIGHT);
    /** Size of a tile. */
    private static final int TILE = 16;
    /** First register that only the boss has. */
    private static final int BOSS = 25;

    /**
     * Load a theme.
     * 
     * @param stage The stage.
     * @return The theme.
     */
    private static ThemeParts load(String stage)
    {
        return ThemeParts.load(Game.createResources(), new ResourceKey("worlds/underworld/theme/" + stage + ".json"));
    }

    /**
     * Get the registers of a list.
     * 
     * @param list The list.
     * @return The registers.
     */
    private static Set<Integer> getRegisters(ThemeList list)
    {
        final Set<Integer> registers = new TreeSet<>();
        for (int i = 0; i < list.size(); i++)
        {
            registers.add(Integer.valueOf(list.getRegister(i)));
        }
        return registers;
    }

    /**
     * Test the colours of each line at each place of the camera: those of the list at the line of the map, but on the
     * lines where a register waits for the change that the request of the hero took (docs/reference/formats/copper.md,
     * "Lines that lose their colours"); under the water, the colours of the palette faded, as in the other worlds.
     * 
     * @param stage The stage.
     * @param height The height of its map.
     * @param steps The steps of the tide.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "u-1, 640, 1", "u-1, 640, 785", "u-2, 256, 1", "u-2, 256, 242", "u-e, 208, 1", "u-e, 208, 1047",
        "u-1-small, 512, 785", "u-2-small, 256, 242", "u-e-small, 208, 1"
    })
    void testLines(String stage, int height, int steps)
    {
        final ThemeParts parts = load(stage);
        final ThemeList list = parts.foreground();
        final int cycle = getRegisters(list).size();
        final WaterLevel water = new WaterLevel(parts.water(), height);
        for (int i = 0; i < steps; i++)
        {
            water.step();
        }
        final Copper copper = new Copper(parts, 1000, height, SIZE.width(), SIZE.height(), Copper.HERO_LINE);
        int wet = 0;
        for (int top = Math.min(StageCamera.TOP, height - SIZE.height()); top <= height - SIZE.height(); top += 5)
        {
            copper.compute(100, top, 0, 0, SkyColor.FIRST, new LayerCounters(parts.layers()), water);
            for (int line = 0; line < SIZE.height(); line++)
            {
                final boolean under = top + line >= water.getFirstDrawnLine();
                if (under)
                {
                    wet++;
                }
                if (under || line < copper.getHeroLine() || line > copper.getHeroLine() + cycle)
                {
                    final int[] expected = parts.palette().clone();
                    if (!under)
                    {
                        list.applyBefore(top + line + 1, expected);
                    }
                    for (int register = 1; register < ThemeColor.COLORS; register++)
                    {
                        assertEquals(under ? ThemeColor.fade(expected[register], parts.water().fade())
                                           : expected[register],
                                     copper.getForeground(line, register),
                                     "line " + (top + line) + ", register " + register);
                    }
                }
            }
        }
        assertEquals(steps != 1 || !stage.startsWith("u-e"), wet > 0, "the arena is dry at first");
    }

    /**
     * Test the registers that keep their colours: the hit flash, the drops, and those that only the boss has.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "u-1", "u-2", "u-e", "u-1-small", "u-2-small", "u-e-small"
    })
    void testKept(String stage)
    {
        final ThemeParts parts = load(stage);
        final Set<Integer> graded = getRegisters(parts.foreground());
        assertFalse(graded.isEmpty());
        assertFalse(graded.contains(Integer.valueOf(parts.flash())));
        for (final int register : parts.ambience().registers())
        {
            assertFalse(graded.contains(Integer.valueOf(register)), "drops, register " + register);
        }
        assertTrue(graded.stream().allMatch(register -> register.intValue() < BOSS), graded.toString());
    }

    /**
     * Test that a tile keeps its colours while the camera moves: the lines of the corridor of {@code u-1} at three
     * heights of the camera.
     */
    @Test
    void testCamera()
    {
        try (PictureRig rig = new PictureRig("u-1", SIZE, ThemeVariant.PLAIN, Copper.HERO_LINE))
        {
            final int[][] seen = new int[256][];
            int compared = 0;
            for (int place = 0; place < 3; place++)
            {
                rig.lookAt(700, StageCamera.HERO_CENTER + place * 15);
                final int[] pixels = rig.draw();
                final Copper copper = rig.getPicture().getCopper();
                assertEquals(StageCamera.TOP + place * 15, copper.getTop());
                for (int line = 0; line < SIZE.height(); line++)
                {
                    if (line >= copper.getHeroLine() && line <= copper.getHeroLine() + 10)
                    {
                        continue;
                    }
                    final int y = copper.getTop() + line;
                    final int[] row = Arrays.copyOfRange(pixels, line * SIZE.width(), (line + 1) * SIZE.width());
                    if (seen[y] == null)
                    {
                        seen[y] = row;
                    }
                    else
                    {
                        assertArrayEquals(seen[y], row, "line " + y);
                        compared++;
                    }
                }
            }
            assertTrue(compared > SIZE.height(), "lines seen from several places: " + compared);
        }
    }

    /**
     * Test that the tones change with the height: the tiles that {@code u-1} shows under its ceiling and again in its
     * cave, at low tide, have other colours there, where two cells of a row have the same ones.
     */
    @Test
    void testHeights()
    {
        try (PictureRig rig = new PictureRig("u-1", SIZE, ThemeVariant.PLAIN, Copper.HERO_LINE))
        {
            for (int step = 0; step < 785; step++)
            {
                rig.getPicture().step();
            }
            final Map<Integer, int[]> high = getTiles(rig, 1920, StageCamera.HERO_CENTER);
            final Map<Integer, int[]> low = getTiles(rig, 1888, 568);
            low.keySet().retainAll(high.keySet());
            assertTrue(low.size() > 10, low.size() + " tiles at both heights");
            low.forEach((tile, pixels) -> assertFalse(Arrays.equals(high.get(tile), pixels), "tile " + tile));
        }
    }

    /**
     * Get the tiles above the water of a frame, and check that those that a row shows several times are the same.
     * 
     * @param rig The rig.
     * @param x The place of the hero, pixels.
     * @param y The place of the hero, pixels from the top of the map.
     * @return The pixels of each tile where the frame shows it first, by index, without those of black alone.
     */
    private static Map<Integer, int[]> getTiles(PictureRig rig, int x, int y)
    {
        rig.lookAt(x, y);
        final int[] pixels = rig.draw();
        final Copper copper = rig.getPicture().getCopper();
        final int left = Math.ceilDiv(copper.getLeft(), TILE);
        final int right = Math.floorDiv(copper.getLeft() + SIZE.width(), TILE);
        final int water = rig.getPicture().getWater().getFirstDrawnLine() - TILE;
        final int bottom = Math.floorDiv(Math.min(water, copper.getTop() + SIZE.height()), TILE);
        final Map<Integer, int[]> tiles = new TreeMap<>();
        for (int row = Math.ceilDiv(copper.getTop(), TILE); row < bottom; row++)
        {
            final Map<Integer, int[]> same = new TreeMap<>();
            for (int column = left; column < right; column++)
            {
                final int[] tile = getTile(pixels, copper, column, row);
                if (Arrays.stream(tile).distinct().count() > 1)
                {
                    final int index = rig.getMap().get(column, rig.getMap().getHeight() - 1 - row);
                    final int[] other = same.putIfAbsent(Integer.valueOf(index), tile);
                    if (other != null)
                    {
                        assertArrayEquals(other, tile, "tile " + index + " of the row " + row);
                    }
                    tiles.putIfAbsent(Integer.valueOf(index), tile);
                }
            }
        }
        return tiles;
    }

    /**
     * Get the pixels of a cell of the map.
     * 
     * @param pixels The pixels of the frame.
     * @param copper The lines of the frame.
     * @param column The column of the cell.
     * @param row The row of the cell, from the top of the map.
     * @return The pixels.
     */
    private static int[] getTile(int[] pixels, Copper copper, int column, int row)
    {
        final int[] tile = new int[TILE * TILE];
        final int offset = (row * TILE - copper.getTop()) * SIZE.width() + column * TILE - copper.getLeft();
        for (int y = 0; y < TILE; y++)
        {
            System.arraycopy(pixels, offset + y * SIZE.width(), tile, y * TILE, TILE);
        }
        return tile;
    }
}
