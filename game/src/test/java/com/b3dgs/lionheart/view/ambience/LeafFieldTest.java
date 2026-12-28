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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test the leaves of the trees of the swamp (docs/remake/themes.md, "Leaves").
 */
final class LeafFieldTest
{
    /** Width of the view. */
    private static final int WIDTH = 426;
    /** Height of the view. */
    private static final int HEIGHT = 240;
    /** Steps of a minute. */
    private static final int MINUTE = 3000;
    /** Minutes of an hour. */
    private static final int HOUR = 60;
    /** The top of the waves of the swamp, from the bottom of the level. */
    private static final double WATER = 48.0;
    /** Largest change of the opacity of a leaf in a step: it comes in 0.4 second. */
    private static final double FADE = 0.0501;
    /** Lines under the surface where a leaf is seen no more. */
    private static final double SUNK = 14.0;
    /** Rounding of the places. */
    private static final double SMALL = 1.0E-6;
    /** The mean strength of the wind of the swamp, meters per second. */
    private static final double WIND = 0.8;

    /** The resources. */
    private final Resources resources = Game.createResources();
    /** The renderer. */
    private final RecordingBackend textures = new RecordingBackend();
    /** The sheets of the levels. */
    private final SheetGroup group = new SheetGroup(new ImageCache(resources, textures));
    /** The gusts of the swamp. */
    private final Swell gusts = new Swell(new RandomSource(8L), 4.0, 11.0);
    /** The maps of the levels loaded. */
    private final List<LevelMaps> loaded = new ArrayList<>();

    /**
     * Load a stage of the swamp.
     * 
     * @param stage The stage.
     * @return What its ambience is drawn from.
     */
    private AmbienceSetup load(String stage)
    {
        return loadLevel("worlds/world-1/levels/" + stage + "/level.json");
    }

    /**
     * Load a level.
     * 
     * @param level The key of the level.
     * @return What its leaves are drawn from.
     */
    private AmbienceSetup loadLevel(String level)
    {
        final LevelMaps maps = LevelMaps.create(new LevelLoader(resources).load(new ResourceKey(level)),
                                                group,
                                                resources);
        loaded.add(maps);
        final TileMap map = maps.getLayers().getMaps().get(0);
        return new AmbienceSetup(textures, WIDTH, HEIGHT, map, Foliage.of(map), 2, 3, 3, 8);
    }

    /**
     * Follow a view for a step, in the wind and the gusts of the swamp: the half of the wind and of the leaves at
     * least.
     * 
     * @param air The air.
     * @param view The view.
     */
    private void follow(Air air, PlacedView view)
    {
        gusts.step();
        air.follow(view, WATER);
        air.blow(WIND * (0.5 + gusts.get()), 0.5 + 0.5 * gusts.get());
    }

    /**
     * Get the density of the leaves of the swamp.
     * 
     * @return The density of its theme.
     */
    private double getDensity()
    {
        return ThemeParts.load(resources, new ResourceKey("worlds/world-1/theme/1-1.json")).ambience().density();
    }

    /**
     * Release the tiles.
     */
    @AfterEach
    void release()
    {
        loaded.forEach(maps -> maps.getLayers().close());
        group.release();
    }

    /**
     * Tell if a pixel of a level is drawn by a tile.
     * 
     * @param map The tiles.
     * @param picture Their picture.
     * @param x The column.
     * @param height The height of its top, pixels from the bottom of the level.
     * @return {@code false} in the sky.
     */
    private static boolean isDrawn(TileMap map, PixelBuffer picture, int x, int height)
    {
        final int tx = x / Scale.TILE_PIXELS;
        final int ty = (height - 1) / Scale.TILE_PIXELS;
        if (map.isEmpty(tx, ty))
        {
            return false;
        }
        final SpriteSheet sheet = map.getTileset().getSheet();
        final int tile = map.get(tx, ty);
        final int line = Scale.TILE_PIXELS - 1 - (height - 1) % Scale.TILE_PIXELS;
        return picture.getPixel(sheet.getCellX(tile) + x % Scale.TILE_PIXELS, sheet.getCellY(tile) + line) >>> 24 != 0;
    }

    /**
     * Test the foliage of each stage: each place is over a pixel drawn near the top of something, the sky over it, in
     * no ground, a ground far under it; some in most parts of the stage, but none in the middle of what is under them.
     * 
     * @param stage The stage.
     * @param parts The parts of the width of a view that have some.
     */
    @ParameterizedTest
    @CsvSource({"1-1, 12", "1-2, 15", "1-3, 18"})
    void testFoliage(String stage, int parts)
    {
        final AmbienceSetup setup = load(stage);
        final TileMap map = setup.map();
        final PixelBuffer picture = map.getTileset().getSheet().getImage().copyToBuffer();
        final Places places = setup.places();
        int seen = 0;
        int last = -1;
        for (int i = 0; i < places.getCount(); i++)
        {
            final int x = places.getColumn(i);
            final int height = places.getHeight(i);
            final int tx = x / Scale.TILE_PIXELS;
            final String at = x + ", " + height;
            assertTrue(places.isPlace(x, height), at);
            assertTrue(isDrawn(map, picture, x, height), "in the sky at " + at);
            final int top = height + Foliage.INSIDE;
            for (int over = 1; over <= Foliage.SKY; over++)
            {
                assertFalse(isDrawn(map, picture, x, top + over), "under something at " + at);
            }
            int ground = (height - 1) / Scale.TILE_PIXELS;
            while (ground >= 0 && !AirGround.isGround(map, tx, ground))
            {
                ground--;
            }
            assertTrue(ground >= 0, "over no ground at " + at);
            assertTrue(top - (ground + 1) * Scale.TILE_PIXELS >= Foliage.HIGH, "on the ground at " + at);
            seen += x / WIDTH > last ? 1 : 0;
            last = x / WIDTH;
        }
        assertTrue(seen >= parts, "parts with trees: " + seen);
    }

    /**
     * Test what is foliage in 1-1: the crowns of its two first palms, the bush over the first platform and the head of
     * a climbing plant; not the rope with its posts, the stumps, the trunk, the ground nor what hangs under it.
     * 
     * @param left The first column.
     * @param right The column after the last one.
     * @param top The first line, from the top of the level.
     * @param bottom The line after the last one.
     * @param found {@code true} if it is foliage.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "200, 310, 925, 960, true", "340, 440, 890, 925, true", "880, 1050, 670, 750, true",
        "1070, 1110, 875, 900, true", "0, 150, 760, 1152, false", "305, 338, 1005, 1055, false",
        "490, 760, 760, 1152, false", "935, 1010, 790, 1152, false", "1140, 1290, 330, 560, false"
    })
    void testKindsOfTiles(int left, int right, int top, int bottom, boolean found)
    {
        final AmbienceSetup setup = load("1-1");
        final int height = setup.map().getHeight() * Scale.TILE_PIXELS;
        assertEquals(found, setup.places().count(left, right, height - bottom, height - top) > 0);
    }

    /**
     * Test the stages without trees: the boss drawn by the tiles of 1-e is none; the training has two palms.
     */
    @Test
    void testOthers()
    {
        assertEquals(0, load("1-e").places().getCount());
        assertEquals(0, load("swamp-boss").places().getCount());
        final Places training = loadLevel("worlds/training/levels/training/level.json").places();
        assertTrue(training.getCount() > 100);
    }

    /**
     * Get five views with trees of each stage.
     * 
     * @return The views.
     */
    private static List<Place> getPlaces()
    {
        return List.of(new Place("1-1", 100, 860),
                       new Place("1-1", 760, 850),
                       new Place("1-1", 1706, 200),
                       new Place("1-1", 3502, 560),
                       new Place("1-1", 5028, 500),
                       new Place("1-2", 100, 420),
                       new Place("1-2", 2024, 380),
                       new Place("1-2", 2448, 60),
                       new Place("1-2", 5096, 360),
                       new Place("1-2", 6450, 700),
                       new Place("1-3", 350, 960),
                       new Place("1-3", 2940, 340),
                       new Place("1-3", 3290, 270),
                       new Place("1-3", 4535, 540),
                       new Place("1-3", 5640, 960));
    }

    /**
     * Create the leaves of the swamp, those behind the tiles and those before them.
     * 
     * @return The leaves.
     */
    private List<Watched> createLeaves()
    {
        final RandomSource random = new RandomSource(7L);
        final double density = getDensity() / 2.0;
        return List.of(new Watched(new LeafField(density, LeafField.FAR, random)),
                       new Watched(new LeafField(density, LeafField.NEAR, random)));
    }

    /**
     * Test the leaves of an hour in five views of each stage: each one comes on a pixel of foliage, unseen at first,
     * then little by little; at most four of a depth from a crown in ten seconds; 17 to 24 by minute on average.
     * 
     * @param place The view.
     */
    @ParameterizedTest
    @MethodSource("getPlaces")
    void testBirth(Place place)
    {
        final AmbienceSetup setup = load(place.stage);
        final TileMap map = setup.map();
        final PixelBuffer picture = map.getTileset().getSheet().getImage().copyToBuffer();
        final PlacedView view = place.createView(map);
        final Air air = new Air(setup);
        final List<Watched> leaves = createLeaves();
        for (int step = 0; step < HOUR * MINUTE; step++)
        {
            follow(air, view);
            for (final Watched watched : leaves)
            {
                for (final int index : watched.step(air, view))
                {
                    final int column = (int) Math.round(watched.field.getDrawnX(air, index)) + place.left;
                    final int height = view.getPixelTop(1.0) - (int) Math.round(watched.field.getDrawnY(air, index));
                    assertTrue(setup.places().isPlace(column, height), () -> "no foliage at " + column + " " + height);
                    assertTrue(isDrawn(map, picture, column, height), "born in the sky");
                    assertTrue(watched.count(step, column, height) <= 4, "a row from a crown");
                }
            }
        }
        final double mean = (double) (leaves.get(0).seen + leaves.get(1).seen) / HOUR;
        assertTrue(mean > 15.0 && mean < 28.0, "leaves by minute: " + mean);
        assertTrue(leaves.get(0).without > HOUR * MINUTE / 5, "times without any behind the tiles");
    }

    /**
     * Test the mean number of leaves at once, the same views together for an hour each: 2.4, 5 % more than the 2.3 of
     * the leaves that came from the sky with the density 0.006; none for about a sixth of the time, as then.
     */
    @Test
    void testAtOnce()
    {
        final List<Place> places = getPlaces();
        long sum = 0L;
        int without = 0;
        for (final Place place : places)
        {
            final AmbienceSetup setup = load(place.stage);
            final PlacedView view = place.createView(setup.map());
            final Air air = new Air(setup);
            final List<Watched> leaves = createLeaves();
            for (int step = 0; step < HOUR * MINUTE; step++)
            {
                follow(air, view);
                int now = 0;
                for (final Watched watched : leaves)
                {
                    watched.step(air, view);
                    now += watched.now;
                }
                sum += now;
                without += now == 0 ? 1 : 0;
            }
        }
        final double steps = (double) places.size() * HOUR * MINUTE;
        assertEquals(2.4, sum / steps, 0.15);
        assertEquals(0.15, without / steps, 0.03);
    }

    /**
     * Test a view without any tree: no leaf comes, in the sky of 1-1 nor in 1-e, whose tiles draw the boss.
     * 
     * @param stage The stage.
     * @param left The left of the view.
     * @param top Its top, from the top of the level.
     */
    @ParameterizedTest
    @CsvSource({"1-1, 500, 300", "1-e, 600, 250"})
    void testSky(String stage, int left, int top)
    {
        final AmbienceSetup setup = load(stage);
        final int height = setup.map().getHeight() * Scale.TILE_PIXELS;
        final PlacedView view = new PlacedView(left, height - top, WIDTH, HEIGHT);
        final Air air = new Air(setup);
        final LeafField field = new LeafField(1.0, LeafField.NEAR, new RandomSource(7L));
        for (int step = 0; step < 10 * MINUTE; step++)
        {
            air.follow(view, WATER);
            air.blow(WIND, 1.0);
            field.step(air);
            assertEquals(LeafField.COUNT, getFree(field));
        }
    }

    /**
     * Count the leaves that are not there.
     * 
     * @param field The leaves.
     * @return The number.
     */
    private static int getFree(LeafField field)
    {
        int free = 0;
        for (int i = 0; i < LeafField.COUNT; i++)
        {
            free += field.isHere(i) ? 0 : 1;
        }
        return free;
    }

    /**
     * Test when the leaves come, the camera at rest, in a run to and fro and with the wheel: at random times, few at
     * once and at times none; none comes nor goes at once in the view.
     * 
     * @param speed The pixels by step that the camera runs.
     */
    @ParameterizedTest
    @ValueSource(ints = {0, 3, -3})
    void testTimes(int speed)
    {
        final int steps = 30 * MINUTE;
        final AmbienceSetup setup = load("1-1");
        final PlacedView view = new PlacedView(1000, 440, WIDTH, HEIGHT);
        final Air air = new Air(setup);
        final Watched watched = new Watched(new LeafField(getDensity() / 2.0, LeafField.NEAR, new RandomSource(9L)));
        final List<Integer> times = new ArrayList<>();
        for (int step = 0; step < steps; step++)
        {
            if (step % 50 == 0)
            {
                view.grow(step % 400 < 200 ? 4 : -4, step % 400 < 200 ? 3 : -3);
            }
            view.move(step / 300 % 2 == 0 ? speed : -speed, 0);
            follow(air, view);
            for (int i = watched.step(air, view).size(); i > 0; i--)
            {
                times.add(Integer.valueOf(step));
            }
        }
        assertTrue(watched.most > 1 && watched.most <= 12, "most at once: " + watched.most);
        assertTrue(watched.without > steps / 5, "times without any: " + watched.without);
        int longest = 0;
        int shortest = steps;
        for (int i = 1; i < times.size(); i++)
        {
            longest = Math.max(longest, times.get(i) - times.get(i - 1));
            shortest = Math.min(shortest, times.get(i) - times.get(i - 1));
        }
        assertTrue(longest > 20 * Math.max(1, shortest), shortest + " " + longest);
    }

    /**
     * Test a jump of the camera to a place without any tree: the leaves in the air go on where they are in the view,
     * then no other one comes.
     */
    @Test
    void testCut()
    {
        final AmbienceSetup setup = load("1-1");
        final PlacedView view = new PlacedView(100, 292, WIDTH, HEIGHT);
        final Air air = new Air(setup);
        final LeafField field = new LeafField(0.05, LeafField.FAR, new RandomSource(9L));
        for (int step = 0; step < MINUTE; step++)
        {
            air.follow(view, WATER);
            air.blow(WIND, 1.0);
            field.step(air);
        }
        assertNotEquals(LeafField.COUNT, getFree(field), "some in the air");
        final double[] columns = new double[LeafField.COUNT];
        final double[] lines = new double[LeafField.COUNT];
        for (int i = 0; i < LeafField.COUNT; i++)
        {
            columns[i] = field.isHere(i) ? field.getDrawnX(air, i) : Double.NaN;
            lines[i] = field.getDrawnY(air, i);
        }
        view.cut(500, 852);
        for (int step = 0; step < MINUTE; step++)
        {
            air.follow(view, WATER);
            air.blow(WIND, 1.0);
            field.step(air);
            for (int i = 0; i < LeafField.COUNT && step == 0; i++)
            {
                assertFalse(field.isHere(i) && Double.isNaN(columns[i]), "a new one");
                assertTrue(!field.isHere(i) || Math.abs(field.getDrawnX(air, i) - columns[i]) < 2.0, "aside");
                assertTrue(!field.isHere(i) || Math.abs(field.getDrawnY(air, i) - lines[i]) < 2.0, "down");
            }
        }
        assertEquals(LeafField.COUNT, getFree(field), "none any more");
    }

    /**
     * Test the end of the leaves under the palms of 1-1: some stay on a ground, still and flat, then fade away (a leaf
     * on the ground was drawn whole, then not at all for its last 0.6 s: the division of its steps was an integer
     * one); none is left under a water that rises over it.
     */
    @Test
    void testEnd()
    {
        final AmbienceSetup setup = load("1-1");
        final PlacedView view = new PlacedView(100, 292, WIDTH, HEIGHT);
        final Air air = new Air(setup);
        final LeafField field = new LeafField(0.05, LeafField.NEAR, new RandomSource(9L));
        final double[] lines = new double[LeafField.COUNT];
        int still = 0;
        int fading = 0;
        for (int step = 0; step < 6 * MINUTE; step++)
        {
            final boolean wet = step > 3 * MINUTE;
            final double surface = air.getDrawnY(air.getSurface(), 1.0);
            air.follow(view, wet ? view.getPixelTop(1.0) - HEIGHT / 2.0 : WATER);
            air.blow(0.0, 1.0);
            field.step(air);
            for (int i = 0; i < LeafField.COUNT; i++)
            {
                final double line = field.getDrawnY(air, i);
                if (!wet && field.isHere(i) && Math.abs(line - lines[i]) < SMALL)
                {
                    assertEquals(LeafPictures.FLAT, field.getPicture(i));
                    still++;
                    assertTrue(field.getOpacity(air, i) > 0.0, "drawn until it is gone");
                    fading += field.getOpacity(air, i) < 1.0 ? 1 : 0;
                }
                assertTrue(step < 4 * MINUTE || !field.isHere(i) || line < surface + SUNK + 1.0, "sunk");
                lines[i] = field.isHere(i) ? line : Double.NaN;
            }
        }
        assertTrue(still > 0, "leaves on the ground");
        assertTrue(fading > 0, "leaves that fade on the ground");
    }

    /**
     * Test the leaves of a gust: at the top of a strong one, up to three come together, near each other.
     */
    @Test
    void testGust()
    {
        final AmbienceSetup setup = load("1-1");
        final PlacedView view = new PlacedView(100, 292, WIDTH, HEIGHT);
        final Air air = new Air(setup);
        final Watched watched = new Watched(new LeafField(0.003, LeafField.FAR, new RandomSource(9L)));
        int most = 0;
        for (int step = 0; step < 10 * MINUTE; step++)
        {
            air.follow(view, WATER);
            air.blow(1.2, 1.0);
            final List<Integer> born = watched.step(air, view);
            most = Math.max(most, born.size());
            for (final Integer index : born)
            {
                final double way = watched.field.getDrawnX(air, index) - watched.field.getDrawnX(air, born.get(0));
                assertTrue(Math.abs(way) <= 60.0, "from the same tree: " + way);
            }
        }
        assertEquals(3, most);
    }

    /**
     * A view of a stage.
     * 
     * @param stage The stage.
     * @param left The left of the view.
     * @param top Its top, from the top of the level.
     */
    private record Place(String stage, int left, int top)
    {
        /**
         * Create the view.
         * 
         * @param map The tiles of the stage.
         * @return The view.
         */
        private PlacedView createView(TileMap map)
        {
            return new PlacedView(left, map.getHeight() * Scale.TILE_PIXELS - top, WIDTH, HEIGHT);
        }
    }

    /**
     * Leaves looked at from step to step.
     */
    private static final class Watched
    {
        /** The leaves. */
        private final LeafField field;
        /** The opacities at the last step. */
        private final double[] opacities = new double[LeafField.COUNT];
        /** {@code true} for those that were in the view at the last step. */
        private final boolean[] viewed = new boolean[LeafField.COUNT];
        /** {@code true} for those that were in the view since they came. */
        private final boolean[] counted = new boolean[LeafField.COUNT];
        /** The steps and the places in the level of the leaves that came in the last ten seconds. */
        private final Deque<int[]> last = new ArrayDeque<>();
        /** The number of leaves that were in the view. */
        private int seen;
        /** The number in the view at the end of the last step. */
        private int now;
        /** The most in the view at once. */
        private int most;
        /** The steps without any in the view. */
        private int without;

        /**
         * Look at leaves.
         * 
         * @param field The leaves.
         */
        Watched(LeafField field)
        {
            super();

            this.field = field;
        }

        /**
         * Count the leaves that a crown gave in ten seconds.
         * 
         * @param step The step.
         * @param column The column of the place of the last one in the level.
         * @param height Its height.
         * @return The number, with this one.
         */
        int count(int step, int column, int height)
        {
            last.add(new int[]
            {
                step, column, height
            });
            last.removeIf(other -> step - other[0] >= MINUTE / 6);
            return (int) last.stream()
                             .filter(other -> Math.abs(other[1] - column) <= 96 && Math.abs(other[2] - height) <= 48)
                             .count();
        }

        /**
         * Move them by one step: none may come nor go at once in the view.
         * 
         * @param air The air.
         * @param view The view.
         * @return The indices of those that came.
         */
        List<Integer> step(Air air, PlacedView view)
        {
            field.step(air);
            air.show(view, 1.0, 0);
            final List<Integer> born = new ArrayList<>();
            now = 0;
            for (int i = 0; i < LeafField.COUNT; i++)
            {
                final boolean here = field.isHere(i);
                final double x = field.getDrawnX(air, i);
                final double y = field.getDrawnY(air, i);
                final boolean inside = here && x >= 0.0 && x < view.getWidth() && y >= 0.0 && y < view.getHeight();
                final double opacity = field.getOpacity(air, i);
                final boolean came = here && opacity == 0.0;
                assertTrue(!inside || came || Math.abs(opacity - opacities[i]) <= FADE, "came at once at " + x);
                assertTrue(!viewed[i] || here && !came || opacities[i] <= FADE, "went at once at " + x);
                if (came)
                {
                    born.add(Integer.valueOf(i));
                    counted[i] = false;
                }
                now += inside ? 1 : 0;
                seen += inside && !counted[i] ? 1 : 0;
                counted[i] = counted[i] || inside;
                viewed[i] = inside;
                opacities[i] = opacity;
            }
            most = Math.max(most, now);
            without += now == 0 ? 1 : 0;
            return born;
        }
    }
}
