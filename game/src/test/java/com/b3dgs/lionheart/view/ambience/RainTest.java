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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.tilemap.TileCollision;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * Test the rain of a theme (docs/remake/themes.md, "Rain") over the tiles of 3-1: its drops, its showers and the
 * lightnings of its storms.
 */
final class RainTest
{
    /** Width of the view. */
    private static final int WIDTH = 426;
    /** Height of the view. */
    private static final int HEIGHT = 240;
    /** Steps by second. */
    private static final int SECOND = 50;
    /** Steps of a test of the drops. */
    private static final int STEPS = 1000;
    /** Steps of a test of the weather: an hour. */
    private static final int HOUR = 3600 * SECOND;
    /** The drops by square meter. */
    private static final double DENSITY = 0.6;
    /** Layer behind the tiles. */
    private static final int BEHIND = 2;
    /** Layer between the tiles and the actors. */
    private static final int AMONG = 3;
    /** Layer over the scene. */
    private static final int FRONT = 8;
    /** Most lines of a drop in a step. */
    private static final double FASTEST = 11.0;

    /** The renderer. */
    private final RecordingBackend textures = new RecordingBackend();
    /** The sheets of the level. */
    private final SheetGroup group;
    /** The maps of the level. */
    private final LevelMaps maps;
    /** The view, under the tree of the start. */
    private final PlacedView view = new PlacedView(100, 340, WIDTH, HEIGHT);

    /**
     * Load the tiles.
     */
    RainTest()
    {
        super();

        final Resources resources = Game.createResources();
        group = new SheetGroup(new ImageCache(resources, textures));
        final ResourceKey level = new ResourceKey("worlds/world-3/levels/3-1/level.json");
        maps = LevelMaps.create(new LevelLoader(resources).load(level), group, resources);
    }

    /**
     * Release the tiles.
     */
    @AfterEach
    void release()
    {
        maps.getLayers().close();
        group.release();
    }

    /**
     * Get what an ambience is drawn from.
     * 
     * @return The setup.
     */
    private AmbienceSetup setup()
    {
        final TileMap map = maps.getLayers().getMaps().get(0);
        return new AmbienceSetup(textures, WIDTH, HEIGHT, map, Places.NONE, BEHIND, AMONG, FRONT);
    }

    /**
     * Tell if a tile has a flat ground.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return {@code true} if it has.
     */
    private boolean isGround(int tx, int ty)
    {
        final TileMap map = maps.getLayers().getMaps().get(0);
        if (tx < 0 || ty < 0 || tx >= map.getWidth() || ty >= map.getHeight() || map.isEmpty(tx, ty))
        {
            return false;
        }
        final int tile = map.get(tx, ty);
        return map.getTileset().getCollision(tile) == TileCollision.EMPTY
               && (map.getTileset().getSides(tile) & TileSides.TOP) != 0;
    }

    /**
     * Test the drops, wherever the view is in the level: none goes through a ground, each one that meets one ends in a
     * splash there, and it rains in the whole view, under the grounds too.
     * 
     * @param left The left of the view.
     * @param top The top of the view.
     */
    @ParameterizedTest
    @CsvSource({"100, 340", "800, 360", "300, 590", "740, 610", "600, 1640", "1100, 1840"})
    void testDrops(int left, int top)
    {
        view.cut(left, top);
        final Air air = new Air(setup());
        final RainField field = new RainField(setup(), DENSITY, new RandomSource(1L));
        final double[] lines = new double[field.getCount()];
        final int[] seen = new int[2];
        int splashes = 0;
        for (int step = 0; step < STEPS; step++)
        {
            air.follow(view, Double.NEGATIVE_INFINITY);
            air.blow(-2.0, 1.0);
            field.step(air, 1.0);
            for (int i = 0; i < field.getCount(); i++)
            {
                final double line = air.getLevelY(field.getY(i));
                final int tx = (int) Math.floor(air.getLevelX(field.getX(i)) / 16.0);
                final int before = (int) Math.floor(lines[i] / 16.0);
                final int now = (int) Math.floor(line / 16.0);
                final boolean fallen = lines[i] - line > 0.0 && lines[i] - line <= FASTEST;
                if (fallen && before == now + 1 && isGround(tx, now) && !isGround(tx, before))
                {
                    assertTrue(!field.isShown(i), "through the ground");
                    splashes += isSplash(field, air, field.getX(i), (now + 1) * 16.0) ? 1 : 0;
                }
                if (field.isShown(i) && Math.abs(line - top + HEIGHT / 2.0) < HEIGHT / 2.0)
                {
                    seen[line > top - HEIGHT / 2.0 ? 0 : 1]++;
                }
                lines[i] = field.isShown(i) ? line : Double.NaN;
            }
        }
        assertEquals(1.0, (double) seen[0] / seen[1], 0.6, "in the upper half as in the lower one");
        final double whole = DENSITY * WIDTH * HEIGHT / 256.0;
        assertTrue(seen[0] + seen[1] > whole * STEPS / 2.0, "it rains: " + (seen[0] + seen[1]) / STEPS);
        assertTrue(splashes > 0 || top > 1700, "splashes");
    }

    /**
     * Check the splash of a drop that met a ground in the view.
     * 
     * @param field The drops.
     * @param air The air.
     * @param x The column of the drop in the air.
     * @param ground The line of the ground in the level.
     * @return {@code true} if it is in the view and has its splash.
     */
    private static boolean isSplash(RainField field, Air air, double x, double ground)
    {
        air.show(new PlacedView((int) air.getLevelX(air.getX()) - WIDTH / 2,
                                (int) air.getLevelY(air.getY()) + HEIGHT / 2,
                                WIDTH,
                                HEIGHT),
                 1.0,
                 0);
        final double column = air.getDrawnX(x, 1.0);
        final double line = air.getLevelY(air.getY()) + HEIGHT / 2.0 - ground;
        if (column < 0.0 || column >= WIDTH || line < 0.0 || line >= HEIGHT)
        {
            return false;
        }
        boolean found = false;
        for (int i = 0; i < RainField.SPLASH_COUNT && !found; i++)
        {
            found = field.getSplashPicture(i) == 0
                    && Math.abs(field.getSplashX(air, i) - column) < 0.01
                    && Math.abs(field.getSplashY(air, i) - line) < 0.01;
        }
        assertTrue(found, "no splash at " + column + " " + line);
        return true;
    }

    /**
     * Test the water: the drops end on its surface in splashes, none falls in it.
     */
    @Test
    void testWater()
    {
        final double middle = view.getPixelTop(1.0) - HEIGHT / 4.0;
        final Air air = new Air(setup());
        final RainField field = new RainField(setup(), DENSITY, new RandomSource(1L));
        int splashes = 0;
        for (int step = 0; step < STEPS; step++)
        {
            air.follow(view, middle);
            air.blow(0.0, 1.0);
            field.step(air, 1.0);
            for (int i = 0; i < field.getCount(); i++)
            {
                assertTrue(!field.isShown(i) || field.getY(i) < air.getSurface(), "a drop in the water");
            }
            for (int i = 0; i < RainField.SPLASH_COUNT; i++)
            {
                final double line = field.getSplashY(air, i);
                splashes += field.getSplashPicture(i) == 0 && line == air.getDrawnY(air.getSurface(), 1.0) ? 1 : 0;
            }
        }
        assertTrue(splashes > STEPS, "splashes on the water: " + splashes);
    }

    /**
     * Test the weather of an hour: dry times and showers of random lengths inside their bounds, no jump, a drizzle and
     * a downpour, showers with and without storm, the same from the same seed.
     */
    @Test
    void testShowers()
    {
        final Showers showers = new Showers(new RandomSource(5L));
        final Showers same = new Showers(new RandomSource(5L));
        final List<Double> dry = new ArrayList<>();
        final List<Double> wet = new ArrayList<>();
        final int[] states = new int[3];
        int storms = 0;
        int length = 0;
        double before = 0.0;
        for (int step = 0; step < HOUR; step++)
        {
            showers.step();
            same.step();
            final double now = showers.getStrength();
            assertEquals(now, same.getStrength());
            assertTrue(now >= 0.0 && now <= 1.0, "strength " + now);
            assertEquals(before, now, 0.02, "no jump");
            if (now > 0.0 != before > 0.0)
            {
                (now > 0.0 ? dry : wet).add(Double.valueOf((double) length / SECOND));
                storms += now > 0.0 && showers.isStorm() ? 1 : 0;
                length = 0;
            }
            states[0] += now == 0.0 ? 1 : 0;
            states[1] += now > 0.05 && now < 0.35 ? 1 : 0;
            states[2] += now > 0.7 ? 1 : 0;
            length++;
            before = now;
        }
        dry.remove(0);
        assertLengths(dry, Showers.SHORTEST_DRY, Showers.LONGEST_DRY);
        assertLengths(wet, Showers.SHORTEST_SHOWER, Showers.LONGEST_SHOWER);
        assertTrue(storms > 0 && storms < wet.size(), storms + " storms in " + wet.size());
        for (final int state : states)
        {
            assertTrue(state > HOUR / 20, "a dry time, a drizzle, a downpour: " + state);
        }
    }

    /**
     * Check times.
     * 
     * @param times The times, seconds.
     * @param shortest The shortest one that can be.
     * @param longest The longest one that can be.
     */
    private static void assertLengths(List<Double> times, double shortest, double longest)
    {
        final double least = times.stream().mapToDouble(Double::doubleValue).min().orElseThrow();
        final double most = times.stream().mapToDouble(Double::doubleValue).max().orElseThrow();
        assertTrue(least >= shortest - 0.1 && most <= longest + 0.1, least + " " + most);
        assertTrue(most > 1.5 * least, "random: " + least + " " + most);
    }

    /**
     * Test the lightnings of a storm: each one is a line of pieces from over the view to a ground in it, and lightens
     * the scene once, by less than half, for less than half a second.
     */
    @Test
    void testLightning()
    {
        final Air air = new Air(setup());
        air.follow(view, Double.NEGATIVE_INFINITY);
        air.show(view, 1.0, 0);
        final Lightning lightning = new Lightning(HEIGHT, new RandomSource(3L));
        final List<Integer> times = new ArrayList<>();
        for (int step = 0; step < HOUR / 10; step++)
        {
            if (lightning.step(air, 1.0))
            {
                times.add(Integer.valueOf(step));
                final int tx = (int) Math.floor(air.getLevelX(lightning.getEndX()) / 16.0);
                final int ty = (int) Math.round(air.getLevelY(lightning.getEndY()) / 16.0);
                assertEquals(ty * 16.0, air.getLevelY(lightning.getEndY()), 1.0E-6, "on the top of a tile");
                assertTrue(isGround(tx, ty - 1) && !isGround(tx, ty), "on a ground");
                assertBolt(lightning, air);
            }
            if (!times.isEmpty())
            {
                final int age = step - times.get(times.size() - 1).intValue();
                assertTrue(lightning.getFlash(1.0) <= Lightning.BRIGHTEST);
                assertTrue(age != 0 || lightning.getFlash(0.0) == 0.0 && lightning.getFlash(1.0) > 0.3, "at once");
                assertEquals(age < Lightning.FLASH, lightning.getFlash(1.0) > 0.0, "short");
                assertEquals(age < Lightning.LIFE, lightning.getCount() > 0);
            }
        }
        assertTrue(times.size() > 10, "lightnings: " + times.size());
        for (int i = 1; i < times.size(); i++)
        {
            assertTrue(times.get(i) - times.get(i - 1) >= Lightning.SHORTEST * SECOND, "rare");
        }
    }

    /**
     * Check the pieces of a lightning.
     * 
     * @param lightning The lightning.
     * @param air The air.
     */
    private static void assertBolt(Lightning lightning, Air air)
    {
        int branches = 0;
        assertTrue(lightning.getDrawnY(air, 0) < 0.0, "from over the view");
        for (int i = 0; i < lightning.getCount() - 1; i++)
        {
            final double column = lightning.getDrawnX(air, i) + lightning.getLean(i);
            final double line = lightning.getDrawnY(air, i) + BoltPictures.HEIGHT;
            final boolean joined = column == lightning.getDrawnX(air, i + 1) && line == lightning.getDrawnY(air, i + 1);
            branches += joined ? 0 : 1;
            assertTrue(joined || lightning.isBranch(i + 1), "one line");
        }
        assertTrue(branches <= Lightning.BRANCHES, "branches: " + branches);
    }

    /**
     * Test the thunders of an hour: one for each lightning, told in the step where its flash starts and in no other, at
     * the place of the bolt in the view, never twice the same variant in a row; none while the ambience is not shown.
     */
    @Test
    void testThunder()
    {
        final ThemeAmbience theme = new ThemeAmbience(ThemeAmbience.Kind.RAIN, DENSITY, List.of(2, 1), -4.0, 0.6);
        final HeardEar ear = new HeardEar();
        final boolean[] variants = new boolean[AmbienceEar.THUNDERS];
        double before = 0.0;
        int last = -1;
        int thunders = 0;
        try (AmbienceDrawing drawing = new AmbienceDrawing(theme, setup()))
        {
            drawing.tell(ear);
            for (int step = 0; step < HOUR; step++)
            {
                drawing.step(view, Double.NEGATIVE_INFINITY);
                drawing.tell(ear);
                final double now = drawing.getFlash(1.0);
                final List<HeardEar.Heard> heard = ear.take();
                assertEquals(now > before ? 1 : 0, heard.size(), "with the flash at " + step);
                for (final HeardEar.Heard thunder : heard)
                {
                    assertTrue(thunder.thunder() && Math.abs(thunder.x()) <= 1.0 && Math.abs(thunder.y()) <= 1.0);
                    assertNotEquals(last, thunder.variant(), "another variant");
                    last = thunder.variant();
                    variants[last] = true;
                    thunders++;
                    drawing.setPart(0.0);
                    drawing.tell(ear);
                    assertTrue(ear.take().isEmpty(), "not shown");
                    drawing.setPart(1.0);
                }
                before = now;
            }
        }
        assertTrue(thunders > 10, "thunders: " + thunders);
        for (final boolean variant : variants)
        {
            assertTrue(variant, "each variant");
        }
    }

    /**
     * Test the splashes told as they are drawn: one at most in a step, one that starts in it, in the view and where it
     * is drawn, on both sides; every size; a rest in the bounds of the strength of the rain; none without rain.
     */
    @Test
    void testSplashes()
    {
        final Air air = new Air(setup());
        final RainField field = new RainField(setup(), DENSITY, new RandomSource(1L));
        final HeardEar ear = new HeardEar();
        for (final double strength : new double[]
        {
            Showers.DRIZZLE, 1.0
        })
        {
            final int[] sizes = new int[AmbienceEar.SPLASHES];
            int left = 0;
            int right = 0;
            for (int step = 0; step < STEPS; step++)
            {
                air.follow(view, Double.NEGATIVE_INFINITY);
                air.blow(0.0, 1.0);
                field.step(air, strength);
                field.tell(air, ear);
                final List<HeardEar.Splash> told = ear.takeSplashes();
                assertTrue(told.size() <= 1, "one in a step");
                for (final HeardEar.Splash splash : told)
                {
                    assertTrue(isDrawn(field, air, splash), "drawn at " + splash);
                    final double most = SECOND / splash.rest();
                    assertTrue(strength < 1.0 ? most <= 1.0 && splash.rest() < SECOND : most <= 6.0 && most >= 4.0,
                               () -> strength + ": " + splash);
                    sizes[splash.size()]++;
                    left += splash.x() < -0.5 ? 1 : 0;
                    right += splash.x() > 0.5 ? 1 : 0;
                }
            }
            for (final int size : sizes)
            {
                assertTrue(size > 10, "every size");
            }
            assertTrue(left > 10 && right > 10, left + " and " + right);
        }
        for (int step = 0; step < STEPS; step++)
        {
            field.step(air, 0.0);
            field.tell(air, ear);
            assertTrue(step < SECOND * 2 || ear.takeSplashes().isEmpty(), "the last drops, then silence");
            ear.takeSplashes();
        }
    }

    /**
     * Tell if a splash told is one that starts, where it is drawn.
     * 
     * @param field The drops.
     * @param air The air.
     * @param told The splash told.
     * @return {@code true} if it is.
     */
    private static boolean isDrawn(RainField field, Air air, HeardEar.Splash told)
    {
        for (int i = 0; i < RainField.SPLASH_COUNT; i++)
        {
            final double x = (told.x() + 1.0) * WIDTH / 2.0;
            final double y = (1.0 - told.y()) * HEIGHT / 2.0;
            if (field.getSplashPicture(i) == 0
                && Math.abs(field.getSplashX(air, i) - x) < 1.0E-6
                && Math.abs(field.getSplashY(air, i) - y) < 1.0E-6)
            {
                return x >= 0.0 && x <= WIDTH && y >= 0.0 && y <= HEIGHT;
            }
        }
        return false;
    }

    /**
     * Test the place of a thunder in the view: the end of the bolt as it is drawn.
     */
    @Test
    void testThunderPlace()
    {
        final Air air = new Air(setup());
        air.follow(view, Double.NEGATIVE_INFINITY);
        air.show(view, 1.0, 0);
        final Lightning lightning = new Lightning(HEIGHT, new RandomSource(3L));
        int thunders = 0;
        for (int step = 0; step < HOUR / 10; step++)
        {
            assertEquals(lightning.step(air, 1.0), lightning.isFallen());
            if (lightning.isFallen())
            {
                final double x = air.getSideX(lightning.getEndX());
                assertEquals(air.getDrawnX(lightning.getEndX(), 1.0), (x + 1.0) * WIDTH / 2.0, 1.0E-6);
                final double y = air.getSideY(lightning.getEndY());
                assertEquals(air.getDrawnY(lightning.getEndY(), 1.0), (1.0 - y) * HEIGHT / 2.0, 1.0E-6);
                assertTrue(Math.abs(x) < 1.0 && Math.abs(y) < 1.0, x + ", " + y);
                thunders++;
            }
        }
        assertTrue(thunders > 10, "thunders: " + thunders);
    }

    /**
     * Test the pieces of a lightning: each line has light pixels side by side, that go on in the next line.
     */
    @Test
    void testBoltPictures()
    {
        final TilePicture picture = BoltPictures.create(1, 2);
        final byte[] registers = picture.getRegisters();
        for (int i = 0; i < picture.getHeight() * (2 * BoltPictures.LEAN + 1); i++)
        {
            final int line = i / (2 * BoltPictures.LEAN + 1);
            final int cell = i % (2 * BoltPictures.LEAN + 1);
            final int shape = line / BoltPictures.HEIGHT % BoltPictures.SHAPES;
            final int column = BoltPictures.getColumn(cell - BoltPictures.LEAN, shape, line % BoltPictures.HEIGHT);
            final int start = line * BoltPictures.WIDTH + cell * BoltPictures.CELL + BoltPictures.CELL / 2;
            assertEquals(1, registers[start + column], "light");
            assertEquals(0, registers[start - BoltPictures.CELL / 2], "inside its cell");
            assertEquals(0, registers[start + BoltPictures.CELL / 2 - 1], "inside its cell");
        }
        assertEquals(BoltPictures.LEAN, BoltPictures.getColumn(BoltPictures.LEAN, 0, BoltPictures.HEIGHT));
    }

    /**
     * Test an hour of rain as it is drawn: everything before the tiles, dry times without anything, and for the eyes of
     * the player never more than one flash in a second, few in all, none stronger than its limit.
     */
    @Test
    void testDrawing()
    {
        final ThemeAmbience theme = new ThemeAmbience(ThemeAmbience.Kind.RAIN, DENSITY, List.of(2, 1), -4.0, 0.6);
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 8192);
        final RenderCommand command = new RenderCommand();
        int flashes = 0;
        int last = -HOUR;
        int without = 0;
        double before = 0.0;
        try (AmbienceDrawing drawing = new AmbienceDrawing(theme, setup()))
        {
            for (int step = 0; step < HOUR; step++)
            {
                drawing.step(view, Double.NEGATIVE_INFINITY);
                final double now = drawing.getFlash(1.0);
                assertTrue(now <= Lightning.BRIGHTEST && Lightning.BRIGHTEST < 0.5, "never white");
                if (now > before)
                {
                    assertTrue(step - last > SECOND, "two flashes in a second");
                    last = step;
                    flashes++;
                }
                before = now;
                if (step % SECOND == 0)
                {
                    commands.clear();
                    drawing.render(commands, view, 1.0, 1);
                    without += commands.size() == 0 ? 1 : 0;
                    for (int i = 0; i < commands.size(); i++)
                    {
                        commands.readEntry(i, command);
                        assertEquals(AMONG, command.getLayer(), "before the tiles");
                    }
                }
            }
            drawing.setPart(0.0);
            assertEquals(0.0, drawing.getFlash(1.0));
        }
        assertTrue(flashes > 10 && flashes < 3 * 60, "few in an hour: " + flashes);
        assertTrue(without > 10 * 60, "dry seconds: " + without);
    }
}
