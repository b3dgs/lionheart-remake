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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.EnumSource.Mode;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordedCommand;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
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
    /** Steps in which every ambience is seen at least once. */
    private static final int LONGEST = 10 * STEPS;
    /** Layer behind the tiles. */
    private static final int BEHIND = 2;
    /** Layer of the tiles, under the actors. */
    private static final int OVER = 3;
    /** Layer before the tiles. */
    private static final int BEFORE = 7;
    /** Layer over the scene. */
    private static final int FRONT = 8;

    /** Registers of the ambience, from the darkest tone. */
    private static final List<Integer> REGISTERS = List.of(7, 4, 2);
    /** The line palette of the tiles. */
    private static final int PALETTE = 77;
    /** Leaves by square meter: more than in a world, to see some at any time. */
    private static final double LEAVES = 0.05;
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
     * @param kind The kind.
     * @return The setup, with a row of foliage in the upper part of the view for the leaves: the town has no tree.
     */
    private AmbienceSetup setup(Kind kind)
    {
        final Places places;
        if (kind == Kind.LEAVES)
        {
            final int[] first = new int[LEFT + WIDTH + 1];
            Arrays.setAll(first, column -> Math.max(0, column - LEFT));
            final int[] heights = new int[WIDTH];
            Arrays.fill(heights, TOP - HEIGHT / 4);
            final int[] columns = new int[WIDTH];
            Arrays.setAll(columns, index -> LEFT + index);
            places = new Places(first, heights, columns);
        }
        else
        {
            places = Places.of(new ThemeAmbience(kind, LEAVES, REGISTERS, 0.0), map());
        }
        return new AmbienceSetup(textures, WIDTH, HEIGHT, map(), places, BEHIND, OVER, BEFORE, FRONT);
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
        return new AmbienceDrawing(new ThemeAmbience(kind, density, REGISTERS, wind, gusts), setup(kind));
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
     * Test the snow in a view that does not move: about its density at every time, 0.3 by square of 16 pixels.
     */
    @Test
    void testDensity()
    {
        try (AmbienceDrawing drawing = create(Kind.SNOW, 0.5, 0.0))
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
     * Test the water: no snow under its surface, no ember either.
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
            final List<int[]> embers = draw(fire, 1.0);
            assertFalse(embers.isEmpty());
            // The middle of the waves is 8 lines under their top
            embers.forEach(entry -> assertTrue(entry[3] < HEIGHT / 2 + 8, "over the water"));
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
            for (int i = 0; i < STEPS || draw(first, 0.5).isEmpty(); i++)
            {
                assertTrue(i < LONGEST, "something is seen");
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
     * Test what each kind gives to the renderer: nothing before the first step, one piece at most in a step, one
     * released at most by each release, none left.
     * 
     * @param kind The kind.
     */
    @ParameterizedTest
    @EnumSource(Kind.class)
    void testPieces(Kind kind)
    {
        final long before = countHandles();
        final AmbienceDrawing drawing = create(kind, -2.0, 0.5);
        long held = countHandles();
        assertEquals(before, held, "nothing before the first step");
        for (int i = 0; i < 2 * READY; i++)
        {
            drawing.step(view, Double.NEGATIVE_INFINITY);
            final long now = countHandles();
            assertTrue(now - held <= 1L, "one a step");
            held = now;
        }
        assertTrue(held > before);
        for (final Runnable release : drawing.getReleases())
        {
            release.run();
            final long now = countHandles();
            assertTrue(held - now <= 1L, "one by release");
            held = now;
        }
        assertEquals(before, held, "all released");
    }

    /**
     * Count what the renderer holds.
     * 
     * @return The number of handles.
     */
    private long countHandles()
    {
        return IntStream.range(0, STEPS).filter(textures::isAlive).count();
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
     * Test the layers: every kind but the snow is behind the tiles or in the layer before them, the snow over
     * all; the wind stays under the actors ({@link #testWindLayers()}).
     * 
     * @param kind The kind.
     */
    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"SNOW", "WIND"}, mode = Mode.EXCLUDE)
    void testLayers(Kind kind)
    {
        try (AmbienceDrawing drawing = create(kind, -2.0, 0.5))
        {
            for (int i = 0; i < STEPS / 2; i++)
            {
                drawing.step(view, Double.NEGATIVE_INFINITY);
                for (final int[] entry : draw(drawing, 1.0))
                {
                    assertTrue(entry[1] == BEHIND || entry[1] == BEFORE, "layer " + entry[1]);
                }
            }
        }
    }

    /**
     * Test a camera that jumps to another place, as at a boss part or a restart: the air goes on, nothing jumps.
     * 
     * @param kind The kind, without those that are over the ground of the level: the drops of a rain end on it, a fog
     *            comes on it ({@link FogFieldTest}), a dust follows it ({@link DustFieldTest}), nor the drops of its
     *            ceilings ({@link DropFieldTest}), nor the wisps of its open air ({@link WispFieldTest}), nor the
     *            leaves of its trees ({@link LeafFieldTest}), nor the fireflies over its grounds
     *            ({@link FireflyFieldTest}), nor the embers of its lava ({@link EmberFieldTest}).
     */
    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"SNOW", "WIND"})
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
                    second.enter(setup(kind));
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
     * Test the lines of the wind in a view closer than the largest one: as many by square meter, so a quarter of them in
     * a view of half the width and half the height, and as before when the view is the largest again.
     */
    @Test
    void testWindDensity()
    {
        final PlacedView zoomed = new PlacedView(LEFT, TOP, WIDTH, HEIGHT);
        try (AmbienceDrawing drawing = create(Kind.WIND, -2.0, 0.0))
        {
            final double wide = countPieces(drawing, zoomed);
            zoomed.grow(-WIDTH / 4, -HEIGHT / 4);
            final double close = countPieces(drawing, zoomed);
            assertTrue(close > 0.0, "some lines");
            assertEquals(0.25, close / wide, 0.1);
            zoomed.grow(WIDTH / 4, HEIGHT / 4);
            assertEquals(1.0, countPieces(drawing, zoomed) / wide, 0.1);
        }
    }

    /**
     * Test the layers of the lines of the wind: some behind the tiles, some before them, none over the actors.
     */
    @Test
    void testWindLayers()
    {
        final RecordingBackend backend = new RecordingBackend();
        int behind = 0;
        int over = 0;
        try (AmbienceDrawing drawing = create(Kind.WIND, -2.0, 0.0))
        {
            for (int i = 0; i < STEPS; i++)
            {
                drawing.step(view, Double.NEGATIVE_INFINITY);
                final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 8192);
                drawing.render(commands, view, 1.0, PALETTE);
                backend.present(commands);
                for (final RecordedCommand command : backend.getLastFrame())
                {
                    assertTrue(command.getLayer() == BEHIND || command.getLayer() == OVER, "under the actors");
                    behind += command.getLayer() == BEHIND ? 1 : 0;
                    over += command.getLayer() == OVER ? 1 : 0;
                }
            }
        }
        assertEquals(0.5, (double) behind / (behind + over), 0.2);
    }

    /**
     * Count the pieces drawn in a view, once what was in the air before is gone.
     * 
     * @param drawing The ambience.
     * @param seen The view.
     * @return The mean count of a step.
     */
    private static double countPieces(AmbienceDrawing drawing, PlacedView seen)
    {
        long count = 0L;
        for (int i = 0; i < 2 * STEPS; i++)
        {
            drawing.step(seen, Double.NEGATIVE_INFINITY);
            if (i >= STEPS)
            {
                final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 8192);
                drawing.render(commands, seen, 1.0, PALETTE);
                count += commands.size();
            }
        }
        return (double) count / STEPS;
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
            for (int i = 0; i < STEPS || draw(drawing, 1.0).isEmpty(); i++)
            {
                assertTrue(i < LONGEST, "something is seen");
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
     * Test the part of an ambience while another theme comes: fainter, then nothing.
     * 
     * @param kind The kind.
     */
    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"SNOW", "DUST", "SAND"}, mode = Mode.EXCLUDE)
    void testPart(Kind kind)
    {
        try (AmbienceDrawing drawing = create(kind, -2.0, 0.0))
        {
            for (int i = 0; i < STEPS || draw(drawing, 1.0).isEmpty(); i++)
            {
                assertTrue(i < LONGEST, "something is seen");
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
}
