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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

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
import com.b3dgs.lionheart.theme.ThemeAmbience.Kind;
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * Test the ambience of a theme (docs/remake/themes.md, "Ambience") over the tiles of 3-1.
 */
final class AmbienceDrawingTest
{
    /** Width of the view. */
    private static final int WIDTH = 320;
    /** Height of the view. */
    private static final int HEIGHT = 240;
    /** Left of the view. */
    private static final int LEFT = 1000;
    /** Top of the view, from the bottom of the level. */
    private static final int TOP = 700;
    /** Steps after which a flake has moved by some pixels. */
    private static final int STILL_STEPS = 10;
    /** Steps in which everything is given to the renderer, one piece a step. */
    private static final int READY = 10;
    /** Steps of the longest test. */
    private static final int STEPS = 1000;
    /** Layer behind the tiles. */
    private static final int BEHIND = 2;
    /** Layer between the tiles and the actors. */
    private static final int AMONG = 3;
    /** Layer over the scene. */
    private static final int FRONT = 8;
    /** Columns from the edges of the view where something may come or leave. */
    private static final int EDGE = 16;

    /** Registers of the ambience, from the darkest tone. */
    private static final List<Integer> REGISTERS = List.of(7, 4, 2);
    /** The line palette of the tiles. */
    private static final int PALETTE = 77;
    /** Leaves by square meter: more than in a world, to see some at any time. */
    private static final double LEAVES = 0.05;
    /** Opacity, hundredths, under which a leaf goes away in the view: on the ground or in the water. */
    private static final int FAINT = 10;
    /** The renderer. */
    private final RecordingBackend textures = new RecordingBackend();
    /** The sheets of the level. */
    private final SheetGroup group;
    /** The maps of the level. */
    private final LevelMaps maps;
    /** The view. */
    private final PlacedView view = new PlacedView(LEFT, TOP, WIDTH, HEIGHT);

    /**
     * Load the tiles.
     */
    AmbienceDrawingTest()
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
     * Get the tiles.
     * 
     * @return The tiles of 3-1.
     */
    private TileMap map()
    {
        return maps.getLayers().getMaps().get(0);
    }

    /**
     * Get what an ambience is drawn from.
     * 
     * @return The setup.
     */
    private AmbienceSetup setup()
    {
        return new AmbienceSetup(textures, WIDTH, HEIGHT, map(), BEHIND, AMONG, FRONT);
    }

    /**
     * Create an ambience.
     * 
     * @param kind The kind.
     * @param wind The wind.
     * @param gusts The gusts.
     * @return The ambience.
     */
    private AmbienceDrawing create(Kind kind, double wind, double gusts)
    {
        final double density = kind == Kind.LEAVES ? LEAVES : 0.3;
        return new AmbienceDrawing(new ThemeAmbience(kind, density, REGISTERS, wind, gusts), setup());
    }

    /**
     * Draw an ambience alone.
     * 
     * @param drawing The ambience.
     * @param alpha The part of the step.
     * @return What is seen: texture, layer, column, line, opacity in hundredths.
     */
    private List<int[]> draw(AmbienceDrawing drawing, double alpha)
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 8192);
        drawing.render(commands, view, alpha, PALETTE);
        final RenderCommand command = new RenderCommand();
        final List<int[]> seen = new ArrayList<>();
        for (int i = 0; i < commands.size(); i++)
        {
            commands.readEntry(i, command);
            if (command.getX() > -command.getSourceWidth()
                && command.getX() < view.getWidth()
                && command.getY() > -command.getSourceHeight()
                && command.getY() < view.getHeight())
            {
                seen.add(new int[]
                {
                    command.getTexture(),
                    command.getLayer(),
                    Math.round(command.getX()),
                    Math.round(command.getY()),
                    Math.round(command.getAlpha() * 100)
                });
            }
        }
        return seen;
    }

    /**
     * Do the first steps, until it is seen.
     * 
     * @param drawing The ambience.
     */
    private void start(AmbienceDrawing drawing)
    {
        for (int i = 0; i < READY; i++)
        {
            drawing.step(view, Double.NEGATIVE_INFINITY);
        }
    }

    /**
     * Get the mean line of what is seen.
     * 
     * @param seen What is seen.
     * @return The mean line.
     */
    private static double getLine(List<int[]> seen)
    {
        return seen.stream().mapToInt(entry -> entry[3]).average().orElse(0.0);
    }

    /**
     * Test the particles in a view that does not move: about their density at every time, 0.3 by square of 16 pixels.
     * 
     * @param kind The kind.
     */
    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"SNOW", "EMBERS"})
    void testDensity(Kind kind)
    {
        try (AmbienceDrawing drawing = create(kind, 0.5, 0.0))
        {
            final double expected = 0.3 * WIDTH * HEIGHT / 256.0;
            for (int i = 0; i < STEPS; i++)
            {
                drawing.step(view, Double.NEGATIVE_INFINITY);
                if (i % 100 == READY)
                {
                    assertEquals(expected, draw(drawing, 1.0).size(), expected / 2.0, "step " + i);
                }
            }
        }
    }

    /**
     * Test the water: no snow under its surface, embers there.
     */
    @Test
    void testWater()
    {
        final double middle = TOP - HEIGHT / 2.0;
        try (AmbienceDrawing snow = create(Kind.SNOW, 0.0, 0.0); AmbienceDrawing fire = create(Kind.EMBERS, 0.0, 0.0))
        {
            for (int i = 0; i < STEPS; i++)
            {
                snow.step(view, middle);
                fire.step(view, middle);
            }
            assertTrue(getLine(draw(snow, 1.0)) < HEIGHT / 3.0, "in the half above the water");
            assertEquals(HEIGHT / 2.0, getLine(draw(fire, 1.0)), HEIGHT / 8.0, "in the whole view");
        }
    }

    /**
     * Test each kind: nothing before the first step, then something, moved by the steps, the same from the same seed,
     * the same when drawn twice, everything released at the end.
     * 
     * @param kind The kind.
     */
    @ParameterizedTest
    @EnumSource(Kind.class)
    void testKinds(Kind kind)
    {
        final List<int[]> seen;
        try (AmbienceDrawing first = create(kind, -2.0, 0.5); AmbienceDrawing second = create(kind, -2.0, 0.5))
        {
            assertTrue(draw(first, 1.0).isEmpty(), "nothing before the first step");
            for (int i = 0; i < STEPS; i++)
            {
                first.step(view, Double.NEGATIVE_INFINITY);
                second.step(view, Double.NEGATIVE_INFINITY);
            }
            seen = draw(first, 0.5);
            assertFalse(seen.isEmpty());
            assertPlaces(seen, draw(first, 0.5));
            assertPlaces(seen, draw(second, 0.5));
            for (int i = 0; i < STILL_STEPS; i++)
            {
                first.step(view, Double.NEGATIVE_INFINITY);
            }
            assertNotEquals(getPlaces(seen), getPlaces(draw(first, 0.5)), "it moves");
        }
        seen.forEach(entry -> assertFalse(textures.isAlive(entry[0]), "released"));
    }

    /**
     * Check that two pictures have the same places and opacities.
     * 
     * @param expected The first one.
     * @param actual The second one.
     */
    private static void assertPlaces(List<int[]> expected, List<int[]> actual)
    {
        assertEquals(getPlaces(expected), getPlaces(actual));
    }

    /**
     * Get the places and the opacities of a picture, without the textures.
     * 
     * @param seen What is seen.
     * @return The texts of the places.
     */
    private static List<String> getPlaces(List<int[]> seen)
    {
        return seen.stream().map(entry -> entry[1] + " " + entry[2] + " " + entry[3] + " " + entry[4]).toList();
    }

    /**
     * Test the layers: the kinds of the worlds are never over the actors.
     * 
     * @param kind The kind.
     */
    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"LEAVES", "FOG", "RAIN", "WIND", "DUST"})
    void testLayers(Kind kind)
    {
        try (AmbienceDrawing drawing = create(kind, -2.0, 0.5))
        {
            for (int i = 0; i < STEPS / 2; i++)
            {
                drawing.step(view, Double.NEGATIVE_INFINITY);
                for (final int[] entry : draw(drawing, 1.0))
                {
                    assertTrue(entry[1] == BEHIND || entry[1] == AMONG, "layer " + entry[1]);
                }
            }
        }
    }

    /**
     * Test that the leaves come and leave by the edges of the view only, while the camera follows the play, goes back
     * and zooms.
     */
    @Test
    void testNoPop()
    {
        try (AmbienceDrawing drawing = create(Kind.LEAVES, 1.0, 0.8))
        {
            view.grow(-40, -30);
            start(drawing);
            List<int[]> before = draw(drawing, 1.0);
            for (int i = 0; i < STEPS; i++)
            {
                if (i % 50 == 0 && i < 400)
                {
                    view.grow(i < 200 ? 5 : -5, i < 200 ? 4 : -4);
                }
                view.move(i / 200 % 2 == 0 ? 4 : -4, i / 100 % 2 == 0 ? 3 : -3);
                drawing.step(view, Double.NEGATIVE_INFINITY);
                final List<int[]> now = draw(drawing, 1.0);
                assertNear(now, before, "came at " + i);
                assertNear(before, now, "left at " + i);
                before = now;
            }
        }
    }

    /**
     * Check that each thing inside the view was near its place in another step.
     * 
     * @param things The things.
     * @param others Those of the other step.
     * @param message The message of a failure.
     */
    private void assertNear(List<int[]> things, List<int[]> others, String message)
    {
        for (final int[] entry : things)
        {
            final boolean inside = entry[2] > EDGE
                                   && entry[2] < view.getWidth() - 2 * EDGE
                                   && entry[3] > EDGE
                                   && entry[3] < view.getHeight() - 2 * EDGE;
            assertTrue(!inside || entry[4] < FAINT
                       || others.stream()
                                .anyMatch(other -> other[0] == entry[0]
                                                   && Math.abs(other[2] - entry[2]) <= EDGE
                                                   && Math.abs(other[3] - entry[3]) <= EDGE),
                       message + ": " + entry[2] + " " + entry[3]);
        }
    }

    /**
     * Test a camera that jumps to another place, as at a boss part or a restart: the air goes on, nothing jumps.
     * 
     * @param kind The kind, without those whose drops end on the ground of the level.
     */
    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"RAIN"}, mode = EnumSource.Mode.EXCLUDE)
    void testCut(Kind kind)
    {
        final PlacedView still = new PlacedView(LEFT, TOP, WIDTH, HEIGHT);
        try (AmbienceDrawing first = create(kind, -2.0, 0.5); AmbienceDrawing second = create(kind, -2.0, 0.5))
        {
            for (int i = 0; i < STEPS / 4; i++)
            {
                if (i == STEPS / 8)
                {
                    view.cut(LEFT + 4000, TOP - 300);
                    second.enter(setup());
                }
                first.step(still, Double.NEGATIVE_INFINITY);
                second.step(view, Double.NEGATIVE_INFINITY);
            }
            final List<int[]> moved = draw(second, 1.0);
            view.cut(LEFT, TOP);
            assertPlaces(draw(first, 1.0), moved);
        }
    }

    /**
     * Test the colours of every kind: drawn with the line palette of the tiles of the view, without a tint, each pixel
     * in a register of the theme or transparent.
     * 
     * @param kind The kind.
     */
    @ParameterizedTest
    @EnumSource(Kind.class)
    void testColours(Kind kind)
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 8192);
        final RenderCommand command = new RenderCommand();
        try (AmbienceDrawing drawing = create(kind, -2.0, 0.0))
        {
            for (int i = 0; i < STEPS; i++)
            {
                drawing.step(view, Double.NEGATIVE_INFINITY);
            }
            drawing.render(commands, view, 1.0, PALETTE);
            assertTrue(commands.size() > 0);
            for (int i = 0; i < commands.size(); i++)
            {
                commands.readEntry(i, command);
                assertEquals(PALETTE, command.getLinePalette());
                assertEquals(CommandBuffer.NO_TINT, command.getTint());
                assertEquals(ThemeColor.REGISTER_COUNT - 1, textures.getIndexMap(command.getIndexMap()).colors());
            }
            for (final byte register : textures.getSlots(command.getIndexMap()))
            {
                assertTrue(register == 0 || REGISTERS.contains(Integer.valueOf(register)), "register " + register);
            }
        }
    }

    /**
     * Test when and where the leaves of a stage come: out of the view, at random times, few at once and at times none,
     * as many in a run as at rest.
     * 
     * @param speed The pixels by step that the camera runs.
     */
    @ParameterizedTest
    @ValueSource(ints = {0, 3, -3})
    void testLeaves(int speed)
    {
        final int steps = 60 * STEPS;
        final Air air = new Air(setup());
        final LeafField field = new LeafField(0.003, LeafField.FAR, new RandomSource(9L));
        final boolean[] before = new boolean[LeafField.COUNT];
        final List<Integer> times = new ArrayList<>();
        long seen = 0L;
        int most = 0;
        int without = 0;
        for (int step = 0; step < steps; step++)
        {
            view.move(speed, 0);
            air.follow(view, Double.NEGATIVE_INFINITY);
            air.blow(0.8, 0.8);
            field.step(air);
            air.show(view, 1.0, PALETTE);
            int now = 0;
            for (int i = 0; i < LeafField.COUNT; i++)
            {
                if (field.isHere(i))
                {
                    final double x = field.getDrawnX(air, i);
                    final double y = field.getDrawnY(air, i);
                    final boolean inside = x > 0.0 && x < WIDTH && y > 0.0 && y < HEIGHT;
                    assertFalse(inside && !before[i], "came in the view");
                    now += inside ? 1 : 0;
                    if (!before[i])
                    {
                        times.add(Integer.valueOf(step));
                    }
                }
                before[i] = field.isHere(i);
            }
            seen += now;
            most = Math.max(most, now);
            without += now == 0 ? 1 : 0;
        }
        final double expected = 0.003 * 0.8 * WIDTH * HEIGHT / 256.0;
        assertEquals(expected, (double) seen / steps, expected / 3.0, "about the density, by the strength of the wind");
        assertTrue(most > 1 && most <= 6, "most at once: " + most);
        assertTrue(without > steps / 4, "times without any: " + without);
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
     * Test the end of the leaves: some stay on a ground, still and flat, then go away; none is left under the water.
     */
    @Test
    void testLeavesEnd()
    {
        view.cut(800, 360);
        final Air air = new Air(setup());
        final LeafField field = new LeafField(0.05, LeafField.NEAR, new RandomSource(9L));
        final double[] lines = new double[LeafField.COUNT];
        int still = 0;
        for (int step = 0; step < 20 * STEPS; step++)
        {
            final boolean wet = step > 10 * STEPS;
            air.follow(view, wet ? view.getPixelTop(1.0) - HEIGHT / 2.0 : Double.NEGATIVE_INFINITY);
            air.blow(0.0, 1.0);
            field.step(air);
            for (int i = 0; i < LeafField.COUNT; i++)
            {
                final double line = field.getDrawnY(air, i);
                if (field.isHere(i) && line > 0.0 && line == lines[i])
                {
                    assertEquals(LeafPictures.FLAT, field.getPicture(i));
                    still++;
                }
                assertTrue(!wet || !field.isHere(i) || step < 11 * STEPS || line < HEIGHT / 2.0 + 24.0, "sunk");
                lines[i] = field.isHere(i) ? line : Double.NaN;
            }
        }
        assertTrue(still > 0, "leaves on the ground");
    }

    /**
     * Test the leaves of a gust: at the top of a strong one, some come together.
     */
    @Test
    void testGust()
    {
        final Air air = new Air(setup());
        final LeafField field = new LeafField(0.003, LeafField.FAR, new RandomSource(9L));
        int most = 0;
        int before = 0;
        for (int step = 0; step < 10 * STEPS; step++)
        {
            air.follow(view, Double.NEGATIVE_INFINITY);
            air.blow(1.2, 1.0);
            field.step(air);
            int now = 0;
            for (int i = 0; i < LeafField.COUNT; i++)
            {
                now += field.isHere(i) ? 1 : 0;
            }
            most = Math.max(most, now - before);
            before = now;
        }
        assertEquals(3, most);
    }

    /**
     * Test the pictures of the leaves: each shape by its tilt, the ones of the other side its mirrors, the light out of their edge.
     */
    @Test
    void testLeafPictures()
    {
        final TilePicture picture = LeafPictures.create(new ThemeAmbience(Kind.LEAVES,
                                                                          LEAVES,
                                                                          List.of(6, 5, 4, 3, 2, 1),
                                                                          0.0));
        final int size = LeafPictures.SIZE;
        final int width = size * LeafPictures.COUNT;
        assertEquals(width, picture.getWidth());
        assertEquals(size * LeafPictures.SHAPE_COUNT, picture.getHeight());
        final byte[] registers = picture.getRegisters();
        for (int i = 0; i < registers.length; i++)
        {
            final int column = i % width;
            assertEquals(registers[i - column + width - 1 - column] == 0 || column / size == LeafPictures.FLAT,
                         registers[i] == 0 || column / size == LeafPictures.FLAT,
                         "a mirror at " + i);
            final boolean top = i < width || registers[i - width] == 0;
            assertFalse(column % size == 0 && registers[i] == 1, "no gleam on the side at " + i);
            assertFalse(top && registers[i] == 1, "no gleam on the edge at " + i);
        }
    }

    /**
     * Test the rain between the tiles and the actors: no drop is in the ground nor under a roof near it, and some of
     * them end in a splash on a ground.
     * 
     * @param left The left of the view.
     * @param top The top of the view.
     */
    @ParameterizedTest
    @CsvSource({"800, 360", "740, 610", "1280, 1640"})
    void testRoof(int left, int top)
    {
        view.cut(left, top);
        final Air air = new Air(setup());
        final RainField field = new RainField(setup(), 1.0, RainField.NEAR, new RandomSource(1L));
        int splashes = 0;
        for (int step = 0; step < STEPS; step++)
        {
            air.follow(view, Double.NEGATIVE_INFINITY);
            air.blow(0.0, 1.0);
            field.step(air);
            field.stepSplashes();
            for (int i = 0; i < field.getCount(); i++)
            {
                if (field.isShown(i))
                {
                    final int tx = (int) Math.floor(air.getLevelX(field.getX(i)) / 16.0);
                    final int ty = (int) Math.floor(air.getLevelY(field.getY(i)) / 16.0);
                    assertFalse(isGround(tx, ty + 1) || isGround(tx, ty + 2), "a drop under a roof");
                }
            }
            for (int i = 0; i < RainField.SPLASH_COUNT; i++)
            {
                splashes += field.getSplashPicture(i) < RainField.SPLASHES ? 1 : 0;
            }
        }
        assertTrue(splashes > 0, "drops on the ground");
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
        final TileMap map = map();
        if (tx < 0 || ty < 0 || tx >= map.getWidth() || ty >= map.getHeight() || map.isEmpty(tx, ty))
        {
            return false;
        }
        final int tile = map.get(tx, ty);
        return map.getTileset().getCollision(tile) == TileCollision.EMPTY
               && (map.getTileset().getSides(tile) & TileSides.TOP) != 0;
    }

    /**
     * Test the part of an ambience while another theme comes: fainter, then nothing.
     * 
     * @param kind The kind.
     */
    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"LEAVES", "FOG", "RAIN", "WIND"})
    void testPart(Kind kind)
    {
        try (AmbienceDrawing drawing = create(kind, -2.0, 0.0))
        {
            for (int i = 0; i < STEPS; i++)
            {
                drawing.step(view, Double.NEGATIVE_INFINITY);
            }
            final int whole = draw(drawing, 1.0).stream().mapToInt(entry -> entry[4]).sum();
            drawing.setPart(0.5);
            final int half = draw(drawing, 1.0).stream().mapToInt(entry -> entry[4]).sum();
            assertEquals(whole / 2.0, half, whole / 10.0);
            drawing.setPart(0.0);
            assertEquals(0, draw(drawing, 1.0).stream().mapToInt(entry -> entry[4]).sum());
        }
    }

    /**
     * Test the strength that comes and goes: between 0 and 1, near both at times, never by a jump.
     */
    @Test
    void testSwell()
    {
        final Swell swell = new Swell(new RandomSource(3L), 1.0, 3.0);
        double least = 1.0;
        double most = 0.0;
        for (int i = 0; i < 20 * STEPS; i++)
        {
            final double before = swell.get();
            swell.step();
            assertEquals(before, swell.get(), 0.04);
            least = Math.min(least, swell.get());
            most = Math.max(most, swell.get());
        }
        assertTrue(least >= 0.0 && least < 0.1 && most > 0.9 && most <= 1.0, least + " " + most);
    }

    /**
     * Test the banks of a fog: from clear to thick, going on from an edge to the opposite one.
     */
    @Test
    void testBanks()
    {
        final int width = 128;
        final int height = 64;
        final byte[] pixels = FogBanks.create(width, height, 4, 4, new RandomSource(5L));
        int least = 0xFF;
        int most = 0;
        for (int i = 0; i < pixels.length; i++)
        {
            final int next = i % width == width - 1 ? i - width + 1 : i + 1;
            assertEquals(pixels[i] & 0xFF, pixels[next] & 0xFF, 48.0, "at " + i);
            least = Math.min(least, pixels[i] & 0xFF);
            most = Math.max(most, pixels[i] & 0xFF);
        }
        assertTrue(least < 0x20 && most > 0xA0, least + " " + most);
        assertArrayEquals(pixels, FogBanks.create(width, height, 4, 4, new RandomSource(5L)));
    }
}
