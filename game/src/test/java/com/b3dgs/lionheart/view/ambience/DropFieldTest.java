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
package com.b3dgs.lionheart.view.ambience;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.tilemap.TileCollision;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * Test the drops of the ceilings of Underworld and of the citadel (docs/remake/themes.md, "Drops").
 */
final class DropFieldTest
{
    /** Width of the view. */
    private static final int WIDTH = 426;
    /** Height of the view. */
    private static final int HEIGHT = 240;
    /** Steps of a minute. */
    private static final int MINUTE = 60 * Scale.RATE;
    /** The leaks by square meter. */
    private static final double DENSITY = 0.015;
    /** Fewest lines from a place to a ground. */
    private static final int SHORTEST = 48;
    /** The colour of a black pixel. */
    private static final int BLACK = 0xFF000000;
    /** Steps in which the drawing gives its two pictures and their colours to the renderer, before the first drop. */
    private static final int PIECES = 4;
    /** The stage of the citadel. */
    private static final String CITADEL = "7-1";
    /** Rounding of the places. */
    private static final double SMALL = 1.0E-6;

    /** The resources. */
    private final Resources resources = Game.createResources();
    /** The renderer. */
    private final RecordingBackend textures = new RecordingBackend();
    /** The sheets of the level. */
    private final SheetGroup group = new SheetGroup(new ImageCache(resources, textures));
    /** The maps of the level, {@code null} before it is loaded. */
    private LevelMaps maps;

    /**
     * Load a stage.
     * 
     * @param stage The name of the stage.
     * @return Its tiles.
     */
    private TileMap load(String stage)
    {
        final String world = CITADEL.equals(stage) ? "world-7" : "underworld";
        final ResourceKey level = new ResourceKey("worlds/" + world + "/levels/" + stage + "/level.json");
        maps = LevelMaps.create(new LevelLoader(resources).load(level), group, resources);
        return maps.getLayers().getMaps().get(0);
    }

    /**
     * Release the tiles.
     */
    @AfterEach
    void release()
    {
        if (maps != null)
        {
            maps.getLayers().close();
        }
        group.release();
    }

    /**
     * Get the solid sides of a tile.
     * 
     * @param map The tiles.
     * @param tx The column.
     * @param ty The row.
     * @return The sides, none for an empty tile.
     */
    private static int getSides(TileMap map, int tx, int ty)
    {
        return map.isEmpty(tx, ty) ? 0 : map.getTileset().getSides(map.get(tx, ty));
    }

    /**
     * Test the places where drops hang: each one just under a solid tile or under a pixel drawn, nothing solid between
     * it and the ground at 48 lines or more; some in every part of the stage.
     * 
     * @param stage The stage.
     */
    @ParameterizedTest
    @ValueSource(strings = {"u-1", "u-2", "u-e", "u-1-small", "u-2-small", "u-e-small", CITADEL})
    void testCeilings(String stage)
    {
        final TileMap map = load(stage);
        final PixelBuffer picture = map.getTileset().getSheet().getImage().copyToBuffer();
        final Places ceilings = Ceilings.of(map);
        final Set<Integer> parts = new HashSet<>();
        for (int i = 0; i < ceilings.getCount(); i++)
        {
            final int x = ceilings.getColumn(i);
            final int height = ceilings.getHeight(i);
            assertTrue(ceilings.isPlace(x, height));
            parts.add(Integer.valueOf(x / WIDTH));
            final int tx = x / Scale.TILE_PIXELS;
            final int over = height / Scale.TILE_PIXELS;
            final int tile = map.get(tx, over);
            final int line = Scale.TILE_PIXELS - 1 - height % Scale.TILE_PIXELS;
            final int pixel = picture.getPixel(map.getTileset().getSheet().getCellX(tile) + x % Scale.TILE_PIXELS,
                                               map.getTileset().getSheet().getCellY(tile) + line);
            final boolean edge = height % Scale.TILE_PIXELS == 0
                                 && (getSides(map, tx, over) & (TileSides.BOTTOM | TileSides.TOP)) != 0;
            assertTrue(edge || pixel != BLACK, () -> "under nothing at " + x + ", " + height);
            for (int y = height - 1; y >= Math.max(0, height - SHORTEST + Scale.TILE_PIXELS); y--)
            {
                final int ty = y / Scale.TILE_PIXELS;
                assertTrue(ty == over
                           || getSides(map, tx, ty) == 0
                              && map.getTileset().getCollision(map.get(tx, ty)) == TileCollision.EMPTY,
                           () -> "stone under " + x + ", " + height);
            }
        }
        assertEquals((map.getWidth() * Scale.TILE_PIXELS - 1) / WIDTH + 1, parts.size(), "everywhere in the stage");
        assertFalse(ceilings.isPlace(-1, 100));
        assertFalse(ceilings.isPlace(map.getWidth() * Scale.TILE_PIXELS, 100));
    }

    /**
     * Test the places in the citadel: under its floors, its beams and its steps, as many as they are wide. The bricks of
     * the wall behind are light stones too: hardly any drop hangs from their joints, and none from the top of the
     * tower, that no ceiling closes.
     */
    @Test
    void testWalls()
    {
        final TileMap map = load(CITADEL);
        final Places ceilings = Ceilings.of(map);
        int stones = 0;
        int high = 0;
        for (int i = 0; i < ceilings.getCount(); i++)
        {
            stones += ceilings.getHeight(i) % Scale.TILE_PIXELS == 0 ? 0 : 1;
            // The floor of the highest room
            high += ceilings.getHeight(i) > 135 * Scale.TILE_PIXELS ? 1 : 0;
        }
        assertTrue(ceilings.getCount() > 3000, "places: " + ceilings.getCount());
        assertTrue(stones <= ceilings.getCount() / 1000, "in the wall: " + stones);
        assertEquals(0, high);
    }

    /**
     * Test the water of the citadel, that rises to its top: it takes each place, none drips under it.
     */
    @Test
    void testFlood()
    {
        final TileMap map = load(CITADEL);
        final AmbienceSetup setup = new AmbienceSetup(textures, WIDTH, HEIGHT, map, Ceilings.of(map), 2, 3, 3, 8);
        final Air air = new Air(setup);
        final DropField field = new DropField(setup, DENSITY, new RandomSource(5L));
        final PlacedView view = new PlacedView(130, 700, WIDTH, HEIGHT);
        int rings = 0;
        for (int step = 0; step < 20 * MINUTE; step++)
        {
            // 28 x 536 / 65536 of a pixel by step, as after the marker of the stage
            final double water = 460.0 + step % MINUTE * 0.229 + 4.0 * Math.sin(step * 0.05);
            if (step % MINUTE == 0)
            {
                view.cut(130, 700);
            }
            air.follow(view, water + 8.0);
            field.step(air);
            for (int i = 0; i < field.getCount(); i++)
            {
                assertTrue(!field.isShown(i) || field.getLine(air, i) <= air.getSurface(), "over the water");
                if (field.getSplash(i) < DropPictures.SPLASHES)
                {
                    assertTrue(field.getSplashLine(air, i) <= air.getSurface(), "a ring goes up with it");
                    rings += field.getSplashLine(air, i) == air.getSurface() ? 1 : 0;
                }
            }
        }
        assertTrue(rings > 100, "rings: " + rings);
    }

    /**
     * Test each drop, the water going up and down and the camera jumping now and then: it hangs under a ceiling, swells
     * inside its time, falls faster and faster, and ends in a splash of its size on the ground or on the water, never
     * under it.
     * 
     * @param stage The stage.
     * @param left The left of the view.
     * @param top Its top, from the bottom of the level.
     * @param water The middle of the water.
     * @param tide How much the water goes up and down.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "u-1, 0, 600, 224, 160", "u-1, 1650, 420, 224, 160", "u-1, 1700, 250, 224, 160", "u-2, 400, 240, 80, 48",
        "u-e, 70, 210, 56, 24", "7-1, 130, 700, 560, 90", "7-1, 130, 2300, 2120, 60"
    })
    void testDrops(String stage, int left, int top, int water, int tide)
    {
        final TileMap map = load(stage);
        final Places ceilings = Ceilings.of(map);
        final AmbienceSetup setup = new AmbienceSetup(textures, WIDTH, HEIGHT, map, ceilings, 2, 3, 3, 8);
        final PlacedView view = new PlacedView(left, top, WIDTH, HEIGHT);
        final Air air = new Air(setup);
        final DropField field = new DropField(setup, DENSITY, new RandomSource(5L));
        final int count = field.getCount();
        assertEquals(6, count);
        final int[] hanging = new int[count];
        final double[] heads = new double[count];
        final double[] speeds = new double[count];
        final int[] sizes = new int[DropPictures.SIZES];
        int onWater = 0;
        int onGround = 0;
        for (int step = 0; step < 20 * MINUTE; step++)
        {
            if (step % MINUTE == 0)
            {
                view.cut(step / MINUTE % 2 == 0 ? left : left + 60, top);
            }
            air.follow(view, water + tide * Math.cos(step * 0.004) + 8.0);
            final double[] places = new double[count];
            for (int i = 0; i < count; i++)
            {
                places[i] = field.isFalling(i) ? 1.0 : 0.0;
            }
            field.step(air);
            for (int i = 0; i < count; i++)
            {
                final int at = step;
                final double line = field.getLine(air, i);
                final int shortest = DropField.SHORTEST_SWELL + DropField.SWELL_BY_SIZE * field.getSize(i);
                if (field.isFalling(i))
                {
                    final double way = places[i] > 0.0 ? line - heads[i] : 0.0;
                    if (places[i] > 0.0)
                    {
                        assertTrue(way >= speeds[i] - SMALL, () -> "faster and faster at " + at);
                    }
                    else
                    {
                        assertTrue(hanging[i] >= shortest - 1, "time to swell: " + hanging[i]);
                    }
                    assertTrue(line <= air.getSurface(), () -> "over the water at " + at);
                    heads[i] = line;
                    speeds[i] = way;
                }
                else if (field.isShown(i))
                {
                    assertTrue(ceilings.isPlace((int) Math.round(air.getLevelX(field.getColumn(i))),
                                                (int) Math.round(air.getLevelY(line))),
                               () -> "under a ceiling at " + at);
                    assertTrue(line < air.getSurface(), () -> "over the water at " + at);
                    assertTrue(hanging[i] <= shortest * DropField.LONGEST_SWELL, "time to swell: " + hanging[i]);
                }
                hanging[i] = field.isShown(i) && !field.isFalling(i) ? hanging[i] + 1 : 0;
                if (places[i] > 0.0 && !field.isFalling(i) && field.getSplash(i) < DropPictures.SPLASHES)
                {
                    final double end = field.getSplashLine(air, i);
                    final boolean wet = end == air.getSurface();
                    assertEquals(field.getSize(i), field.getSplashSize(i));
                    assertTrue(end >= heads[i] - 1.0 && end <= heads[i] + 8.0, () -> "where it fell at " + at);
                    assertTrue(wet
                               || Math.abs(AirGround.getGround(air, field.getSplashColumn(i), end + 0.01) - end)
                                  < SMALL,
                               () -> "on a ground at " + at);
                    onWater += wet ? 1 : 0;
                    onGround += wet ? 0 : 1;
                    sizes[field.getSplashSize(i)]++;
                }
            }
        }
        assertTrue(onWater + onGround > 60, onWater + " and " + onGround);
        assertTrue(!"u-2".equals(stage) || onWater > onGround, "no ground there but ledges");
        for (final int size : sizes)
        {
            assertTrue(size > 5, "every size");
        }
    }

    /**
     * Test the drops of a view that does not move: few at once and at times none, at many places, some places that drip
     * some times one after the other.
     */
    @Test
    void testRandom()
    {
        final TileMap map = load("u-1");
        final AmbienceSetup setup = new AmbienceSetup(textures, WIDTH, HEIGHT, map, Ceilings.of(map), 2, 3, 3, 8);
        final Air air = new Air(setup);
        final DropField field = new DropField(setup, DENSITY, new RandomSource(7L));
        final PlacedView view = new PlacedView(0, 600, WIDTH, HEIGHT);
        final double[] columns = new double[field.getCount()];
        final int[] times = new int[field.getCount()];
        final boolean[] falls = new boolean[field.getCount()];
        final Set<Double> places = new HashSet<>();
        int over = 0;
        int again = 0;
        int without = 0;
        long shown = 0L;
        for (int step = 0; step < 20 * MINUTE; step++)
        {
            air.follow(view, Double.NEGATIVE_INFINITY);
            field.step(air);
            int now = 0;
            for (int i = 0; i < field.getCount(); i++)
            {
                now += field.isShown(i) ? 1 : 0;
                if (field.isFalling(i) && !falls[i])
                {
                    times[i] = field.getColumn(i) == columns[i] ? times[i] + 1 : 1;
                    columns[i] = field.getColumn(i);
                    places.add(Double.valueOf(columns[i]));
                    again += times[i] == 3 ? 1 : 0;
                    over += times[i] == DropField.MOST_DROPS + 1 ? 1 : 0;
                }
                falls[i] = field.isFalling(i);
            }
            shown += now;
            without += now == 0 ? 1 : 0;
        }
        final double mean = (double) shown / (20 * MINUTE);
        assertTrue(mean > 1.0 && mean < 4.0, "drops at once: " + mean);
        assertTrue(without > 0, "at times none");
        assertTrue(places.size() > 40, "places: " + places.size());
        assertTrue(again > 20, "places again: " + again);
        // Now and then a leak that looks for another place finds the same one
        assertTrue(over <= again / 50, "too many drops: " + over + " of " + again);
    }

    /**
     * Test what is told of the drops as they are drawn: each one that ends in the view, in the step of its splash, with
     * its size and its place; none that ends out of it.
     */
    @Test
    void testTold()
    {
        final TileMap map = load("u-2");
        final AmbienceSetup setup = new AmbienceSetup(textures, WIDTH, HEIGHT, map, Ceilings.of(map), 2, 3, 3, 8);
        final ThemeAmbience theme = new ThemeAmbience(ThemeAmbience.Kind.DROPS, DENSITY, List.of(5, 28, 30, 22), 0.0);
        final DropField field = new DropField(setup, DENSITY, new RandomSource(AmbienceDrawing.SEED));
        final Air air = new Air(setup);
        final PlacedView view = new PlacedView(400, 240, WIDTH, HEIGHT);
        final HeardEar ear = new HeardEar();
        int told = 0;
        int out = 0;
        try (AmbienceDrawing drawing = new AmbienceDrawing(theme, setup))
        {
            for (int step = 0; step < 10 * MINUTE; step++)
            {
                drawing.step(view, 88.0);
                drawing.tell(ear);
                air.follow(view, 88.0);
                final List<HeardEar.Heard> expected = new ArrayList<>();
                if (step >= PIECES)
                {
                    field.step(air);
                    out += addEnds(field, air, expected);
                }
                assertEquals(expected, ear.take(), "step " + step);
                told += expected.size();
            }
        }
        assertTrue(told > 100 && out > 0, told + " and " + out);
    }

    /**
     * Add the drops that ended in the last step in the view.
     * 
     * @param field The drops.
     * @param air The air.
     * @param ends The drops, completed.
     * @return The number of those that ended out of it.
     */
    private static int addEnds(DropField field, Air air, List<HeardEar.Heard> ends)
    {
        int out = 0;
        for (int i = 0; i < field.getCount(); i++)
        {
            if (field.isSplashed(i))
            {
                final double x = (air.getDrawnX(field.getSplashColumn(i), 1.0) - WIDTH / 2.0) / (WIDTH / 2.0);
                final double y = (HEIGHT / 2.0 - air.getDrawnY(field.getSplashLine(air, i), 1.0)) / (HEIGHT / 2.0);
                if (Math.abs(x) <= 1.0 && Math.abs(y) <= 1.0)
                {
                    ends.add(new HeardEar.Heard(false, field.getSplashSize(i), x, y));
                }
                else
                {
                    out++;
                }
            }
        }
        return out;
    }

    /**
     * Test the level that changes under the view, as at the seam of two stages without the same ceilings: no drop hangs
     * from nothing, and none comes in a level without a ceiling.
     */
    @Test
    void testEnter()
    {
        final TileMap map = load("u-2");
        final Air air = new Air(new AmbienceSetup(textures, WIDTH, HEIGHT, map, Ceilings.of(map), 2, 3, 3, 8));
        final AmbienceSetup bare = new AmbienceSetup(textures, WIDTH, HEIGHT, map, Places.NONE, 2, 3, 3, 8);
        final DropField field = new DropField(bare, DENSITY, new RandomSource(7L));
        final PlacedView view = new PlacedView(400, 240, WIDTH, HEIGHT);
        for (int step = 0; step < MINUTE; step++)
        {
            air.follow(view, 80.0);
            field.step(air);
        }
        air.enter(bare);
        for (int step = 0; step < MINUTE; step++)
        {
            air.follow(view, 80.0);
            field.step(air);
            for (int i = 0; i < field.getCount(); i++)
            {
                assertTrue(!field.isShown(i) || field.isFalling(i) && step < MINUTE / 10);
            }
        }
    }

    /**
     * Count the pixels of a part of a picture.
     * 
     * @param picture The picture.
     * @param x The left.
     * @param y The top.
     * @param width The width.
     * @param height The height.
     * @return The number of pixels that are not transparent.
     */
    private static int count(TilePicture picture, int x, int y, int width, int height)
    {
        int count = 0;
        for (int i = 0; i < width * height; i++)
        {
            count += picture.getRegisters()[(y + i / width) * picture.getWidth() + x + i % width] == 0 ? 0 : 1;
        }
        return count;
    }

    /**
     * Test the pictures: a drop larger at each step of its swelling and at each size, its splash too, all of them with a
     * gleam.
     */
    @Test
    void testPictures()
    {
        final ThemeAmbience theme = new ThemeAmbience(ThemeAmbience.Kind.DROPS, DENSITY, List.of(1, 2, 3, 4), 0.0);
        final TilePicture drops = DropPictures.createDrops(theme);
        final TilePicture splashes = DropPictures.createSplashes(theme);
        int before = 0;
        for (int i = 0; i < DropPictures.SWELLING; i++)
        {
            final int now = count(drops, i * DropPictures.WIDTH, 0, DropPictures.WIDTH, DropPictures.HEIGHT);
            assertTrue(now > before, "swells: " + i);
            before = now;
        }
        for (int size = 0; size < DropPictures.SIZES; size++)
        {
            assertEquals(0, DropPictures.getSwelling(size, 0.0));
            assertEquals(DropPictures.getLength(size),
                         getHeight(drops, DropPictures.getSwelling(size, 0.999)),
                         "the last picture of " + size);
        }
        int slow = 0;
        int fast = 0;
        int splash = 0;
        for (int size = 0; size < DropPictures.SIZES; size++)
        {
            final int first = count(drops,
                                    DropPictures.getFalling(size, false) * DropPictures.WIDTH,
                                    0,
                                    DropPictures.WIDTH,
                                    DropPictures.HEIGHT);
            final int second = count(drops,
                                     DropPictures.getFalling(size, true) * DropPictures.WIDTH,
                                     0,
                                     DropPictures.WIDTH,
                                     DropPictures.HEIGHT);
            final int third = count(splashes,
                                    0,
                                    size * DropPictures.SPLASH_HEIGHT,
                                    splashes.getWidth(),
                                    DropPictures.SPLASH_HEIGHT);
            assertTrue(first > slow && second > fast && second >= first && third > splash, "size " + size);
            slow = first;
            fast = second;
            splash = third;
        }
    }

    /**
     * Get the height of a drop that hangs.
     * 
     * @param drops The pictures of the drops.
     * @param cell The index of its cell.
     * @return The number of lines with a pixel.
     */
    private static int getHeight(TilePicture drops, int cell)
    {
        int height = 0;
        for (int line = 0; line < DropPictures.HEIGHT; line++)
        {
            height += count(drops, cell * DropPictures.WIDTH, line, DropPictures.WIDTH, 1) > 0 ? 1 : 0;
        }
        return height;
    }
}
