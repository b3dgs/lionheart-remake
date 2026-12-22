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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.graphics.ColorMapping;
import com.b3dgs.lionengine.graphics.SheetLoader;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.ActorTypeFile;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.gallery.Contents;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.theme.ThemeColor;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * Test the colours of the third spider cave (requirement W4, docs/remake/third-cave.md): the tiles and the objects of
 * 2-2 in the colours of the shift, measured in {@code cave3-colors.tsv} and {@code cave3-sprites.tsv}, without a
 * picture of its own.
 */
final class Cave3ColoursTest
{
    /** Folder of the tables. */
    private static final Path FORMATS = Path.of("..", "docs", "reference", "formats");
    /** Folder of the levels of world 2. */
    private static final String LEVELS = "worlds/world-2/levels/";
    /** The tileset of the cave. */
    private static final String TILESET = "worlds/world-2/tilesets/2-1";
    /** The stage. */
    private static final String CAVE = "2-3";
    /** The stage whose tiles and objects it has. */
    private static final String BASE = "2-2";
    /** The view. */
    private static final ViewSize VIEW = new ViewSize(320, 240);
    /** First line of the hero in world 2. */
    private static final int HERO_LINE = 17;
    /** Step of a digit of 4 bits. */
    private static final int NIBBLE = 17;
    /**
     * The rows of {@code cave3-sprites.tsv} that no register of 2-2 has: two colours of the pictures in the colours of
     * 2-1, whose registers 4 and 3 are 332 and 554 in 2-2, and the 5 pixels of E0C000 that differ from the 194 others.
     */
    private static final Set<String> OUT = Set.of("443322 3C2244", "775544 644577", "E0C000 5CA7D6");

    /** The resources of the game. */
    private final Resources resources = Game.createResources();

    /**
     * Read the rows of a table.
     * 
     * @param name The name of the table.
     * @return The rows, without the header.
     * @throws IOException If the table cannot be read.
     */
    private static List<String[]> rows(String name) throws IOException
    {
        final List<String[]> rows = new ArrayList<>();
        final List<String> lines = Files.readAllLines(FORMATS.resolve(name), StandardCharsets.UTF_8);
        for (final String line : lines.subList(1, lines.size()))
        {
            rows.add(line.split("\t"));
        }
        return rows;
    }

    /**
     * Load the theme of a stage.
     * 
     * @param stage The stage.
     * @return The theme.
     */
    private ThemeParts theme(String stage)
    {
        return ThemeParts.load(resources, stageFile(stage).theme());
    }

    /**
     * Load a stage file.
     * 
     * @param stage The stage.
     * @return The stage file.
     */
    private StageFile stageFile(String stage)
    {
        return StageFile.load(resources, new ResourceKey(LEVELS + stage + "/stage.json"));
    }

    /**
     * Get the type files of the objects of a stage.
     * 
     * @param file The stage file.
     * @return The keys.
     */
    private static Collection<ResourceKey> types(StageFile file)
    {
        final Set<ResourceKey> types = new HashSet<>(file.actors().values());
        types.addAll(file.objects().values());
        return types;
    }

    /**
     * Get the colours of a frame.
     * 
     * @param pixels The pixels.
     * @return The colours, {@code 0xRRGGBB}.
     */
    private static Set<Integer> colors(int[] pixels)
    {
        final Set<Integer> colors = new TreeSet<>();
        for (final int pixel : pixels)
        {
            colors.add(Integer.valueOf(pixel & StagePicture.RGB));
        }
        return colors;
    }

    /**
     * Get colours as a set.
     * 
     * @param registers The colours.
     * @return The set.
     */
    private static Set<Integer> set(int[] registers)
    {
        final Set<Integer> set = new TreeSet<>();
        for (final int register : registers)
        {
            set.add(Integer.valueOf(register));
        }
        return set;
    }

    /**
     * Draw the tiles of the cave around a place.
     * 
     * @param rig The rig.
     * @param x The place, pixels.
     * @param y The place, pixels from the top of the map.
     * @return The colours of the frame.
     */
    private static Set<Integer> draw(PictureRig rig, int x, int y)
    {
        rig.getCamera().startAtHero(x, y);
        rig.getCamera().snap(rig.getView(), StageCamera.MARGIN_ONE);
        return colors(rig.draw());
    }

    /**
     * Test that the cave has no picture: its converter writes none, its tileset, its sheets and its roles are those of
     * 2-2, and its theme has no layer.
     */
    @Test
    void testNoPicture()
    {
        for (final ResourceKey file : Contents.load(resources, "cave").files())
        {
            assertTrue(file.path().endsWith(".json"), file.path());
        }
        final StageFile cave = stageFile(CAVE);
        final StageFile base = stageFile(BASE);
        assertFalse(cave.actors().isEmpty());
        assertEquals(base.actors(), cave.actors());
        assertEquals(base.objects(), cave.objects());
        assertFalse(theme(CAVE).hasTwoPlayfields());
        try (PictureRig first = new PictureRig(BASE, VIEW, PictureOptions.DEFAULT, HERO_LINE);
             PictureRig second = new PictureRig(CAVE, VIEW, PictureOptions.DEFAULT, HERO_LINE))
        {
            assertEquals(first.getMap().getTileset().getId(), second.getMap().getTileset().getId());
        }
    }

    /**
     * Test the registers: each colour of 2-2 of the table takes its new colour, the others keep theirs.
     * 
     * @throws IOException If the table cannot be read.
     */
    @Test
    void testRegisters() throws IOException
    {
        final int[] expected = theme(BASE).palette().clone();
        final int[] base = expected.clone();
        int named = 0;
        for (final String[] row : rows("cave3-colors.tsv"))
        {
            for (int i = 0; i < base.length; i++)
            {
                if (base[i] == ThemeColor.parse(row[0]))
                {
                    expected[i] = ThemeColor.parse(row[1]);
                    named++;
                }
            }
        }

        assertArrayEquals(expected, theme(CAVE).palette());
        assertEquals(49, named, "registers of the 43 colours");
    }

    /**
     * Test the frames of the tiles at the start, in the great hall and before the exit: only colours of the shifted
     * palette.
     * 
     * @param x The place, tiles.
     * @param y The place, tiles from the bottom.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "56, 31", "128, 30", "246, 8"
    })
    void testFrame(int x, int y)
    {
        try (PictureRig rig = new PictureRig(CAVE, VIEW, PictureOptions.DEFAULT, HERO_LINE))
        {
            final Set<Integer> palette = set(theme(CAVE).palette());
            final Set<Integer> drawn = draw(rig,
                                            x * Scale.TILE_PIXELS,
                                            (rig.getMap().getHeight() - y - 3) * Scale.TILE_PIXELS);

            assertTrue(palette.containsAll(drawn), drawn.toString());
            assertTrue(drawn.size() > palette.size() / 4, drawn.toString());
        }
    }

    /**
     * Test that each colour of the shift is found in the frames drawn along the cave.
     * 
     * @throws IOException If the table cannot be read.
     */
    @Test
    void testEveryColourDrawn() throws IOException
    {
        final Set<Integer> drawn = new HashSet<>();
        try (PictureRig rig = new PictureRig(CAVE, VIEW, PictureOptions.DEFAULT, HERO_LINE))
        {
            final int width = rig.getMap().getWidth() * Scale.TILE_PIXELS;
            final int height = rig.getMap().getHeight() * Scale.TILE_PIXELS;
            for (int y = 0; y < height; y += rig.getView().getHeight() / 2)
            {
                for (int x = 0; x < width; x += rig.getView().getWidth() / 2)
                {
                    drawn.addAll(draw(rig, x, y));
                }
            }
        }
        final Set<String> missing = new TreeSet<>();
        for (final String[] row : rows("cave3-colors.tsv"))
        {
            if (!drawn.contains(Integer.valueOf(ThemeColor.parse(row[1]))))
            {
                missing.add(row[1]);
            }
        }

        assertEquals(Set.of(), missing);
    }

    /**
     * Test the objects against the pictures of the old remake: each colour is the one of the table within one step of
     * the 4 bits of a register. The registers of the tiles give all but five of them, that the theme names.
     * 
     * @throws IOException If the table cannot be read.
     */
    @Test
    void testObjectColours() throws IOException
    {
        final int[] base = theme(BASE).palette();
        final ThemeParts cave = theme(CAVE);
        int close = 0;
        for (final String[] row : rows("cave3-sprites.tsv"))
        {
            if (!OUT.contains(row[0] + " " + row[1]))
            {
                final int source = ThemeColor.parse("" + row[0].charAt(0) + row[0].charAt(2) + row[0].charAt(4));
                final int register = PictureSlots.lowest(base, source);
                assertEquals(source, base[register], row[0]);
                assertTrue(getSteps(cave.objects()[register], ThemeColor.parse(row[1])) <= 1, row[0] + " " + row[1]);
                close += getSteps(cave.palette()[register], ThemeColor.parse(row[1])) <= 1 ? 1 : 0;
            }
        }
        assertEquals(53, close, "given by the registers of the tiles");

        final Set<String> own = new TreeSet<>();
        for (int i = 0; i < base.length; i++)
        {
            if (cave.objects()[i] != cave.palette()[i])
            {
                own.add(ThemeColor.name(base[i]) + " " + ThemeColor.name(cave.objects()[i]));
            }
        }
        assertEquals(Set.of("131 123", "373 357", "400 304", "444 444", "a66 86a"), own);
    }

    /**
     * Get the largest difference of two colours, in steps of 4 bits.
     * 
     * @param register The colour of a register.
     * @param measured The colour measured, 8 bits by component.
     * @return The steps.
     */
    private static int getSteps(int register, int measured)
    {
        int steps = 0;
        for (int shift = 0; shift <= 16; shift += 8)
        {
            final int first = (register >> shift & 0xFF) / NIBBLE;
            final int second = (int) Math.round((measured >> shift & 0xFF) / (double) NIBBLE);
            steps = Math.max(steps, Math.abs(first - second));
        }
        return steps;
    }

    /**
     * Test the sheets of the objects as they are drawn: every pixel has a register of the tileset, and takes the colour
     * of this register for the objects, by the line palette or in the picture itself.
     */
    @Test
    void testSheets()
    {
        try (PictureRig rig = new PictureRig(CAVE, VIEW, PictureOptions.DEFAULT, HERO_LINE))
        {
            final int[] registers = PictureSetup.getTileRegisters(resources, new ResourceKey(TILESET + ".json"));
            final ThemeParts cave = theme(CAVE);
            final ColorMapping objects = ActorSprites.getObjectMapping(registers, cave.palette(), cave.objects());
            final SheetLoader loader = new SheetLoader(resources);
            int own = 0;
            for (final ResourceKey type : types(stageFile(CAVE)))
            {
                final SpriteSheet sheet = loader.load(rig.getGroup(), ActorTypeFile.load(resources, type).sheet());
                final ColorMapping stage = ActorSprites.getStageMapping(sheet, "2-1");
                final int[] pixels = sheet.getImage().copyToBuffer().copyPixels();
                for (int i = 0; i < pixels.length; i++)
                {
                    pixels[i] = stage.apply(pixels[i]);
                }
                final byte[] slots = ActorSprites.getSlots(pixels, registers, cave.palette(), cave.objects());
                for (int i = 0; i < pixels.length; i++)
                {
                    if (pixels[i] >>> StagePicture.ALPHA != 0)
                    {
                        final int register = PictureSlots.lowest(registers, pixels[i] & StagePicture.RGB);
                        assertEquals(registers[register], pixels[i] & StagePicture.RGB, type.path());
                        final int baked = objects.apply(pixels[i]) & StagePicture.RGB;
                        final int drawn = slots[i] == 0 ? baked : cave.palette()[slots[i]];
                        assertEquals(cave.objects()[register], drawn, type.path());
                        own += slots[i] == 0 && register != 0 ? 1 : 0;
                    }
                }
            }
            assertNotEquals(0, own, "pixels in a colour of the objects alone");
        }
    }

    /**
     * Test that the objects of the stages of the original keep the colours of the tiles.
     */
    @Test
    void testNoObjectColour()
    {
        final int[] registers = PictureSetup.getTileRegisters(resources, new ResourceKey(TILESET + ".json"));
        final ThemeParts base = theme(BASE);

        assertArrayEquals(base.palette(), base.objects());
        assertTrue(ActorSprites.getObjectMapping(registers, base.palette(), base.objects()).isIdentity());
    }
}
