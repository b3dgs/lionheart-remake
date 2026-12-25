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
package com.b3dgs.lionheart.convert.picture;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionheart.convert.Output;

/**
 * Test the sprites of the actors: the pictures drawn again equal the originals, each actor with an animation has a
 * sheet, the animations follow their markers, the same bytes for two runs.
 */
final class ActorPicturesTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** Number of worlds. */
    private static final int WORLDS = 8;
    /** Number of actors of the original without animation, so without picture. */
    private static final int WITHOUT_PICTURE = 5;

    /**
     * Create the animations of a chunk, with the pictures of the object 1 in the cells of their frame.
     * 
     * @param frames The entries of the chunk.
     * @return The animations by name.
     * @throws IOException If the chunk is not valid.
     */
    private static Map<String, ActorAnimations.Animation> animations(String frames) throws IOException
    {
        final ActorAnimations animations = new ActorAnimations();
        animations.add("MOVE",
                       new int[2],
                       frames,
                       "",
                       Map.of(ActorAnimations.key(1, 0), 0,
                              ActorAnimations.key(1, 1), 1,
                              ActorAnimations.key(1, 2), 2,
                              ActorAnimations.key(1, 3), 3));
        return animations.getAnimations();
    }

    /**
     * Test a change of offset starts a frame, with the steps kept.
     * 
     * @throws IOException If a chunk is not valid.
     */
    @Test
    void testOffsetSplitsFrames() throws IOException
    {
        final ActorAnimations animations = new ActorAnimations();
        animations.add("WARN",
                       new int[2],
                       "1,0 1,0 1,0 1,0 1,0 1,0 1,1 1,1 0,0",
                       "0,-1 0,-1 0,1 0,1 0,-2 0,-2 0,0 0,0 0,0",
                       Map.of(ActorAnimations.key(1, 0), 0, ActorAnimations.key(1, 1), 1));
        final ActorAnimations.Animation animation = animations.getAnimations().values().iterator().next();
        assertEquals(List.of(0, 0, 0, 1), animation.cells());
        assertEquals(List.of(2, 2, 2, 2), animation.steps());
        assertEquals(-1, animation.offsets().get(0)[1]);
        assertEquals(1, animation.offsets().get(1)[1]);
        assertEquals(-2, animation.offsets().get(2)[1]);
        assertEquals(0, animation.offsets().get(3)[1]);
    }

    /**
     * Test the way each marker ends a part.
     * 
     * @throws IOException If a chunk is not valid.
     */
    @Test
    void testMarkers() throws IOException
    {
        final ActorAnimations.Animation loop = animations("1,0 1,0 1,1 0,-3").get("move");
        assertEquals(List.of(0, 1), loop.cells(), "back to the start loops, a run is one frame");
        assertEquals(List.of(2, 1), loop.steps());
        assertEquals(ActorAnimations.LOOP, loop.loop());

        assertEquals(ActorAnimations.ONCE, animations("1,0 1,1 0,-1").get("move").loop(), "hold the last picture");
        assertEquals(ActorAnimations.ONCE, animations("1,0 1,1 0,0").get("move").loop());
        assertEquals(ActorAnimations.PING_PONG, animations("1,0 1,1 0,2").get("move").loop());

        final Map<String, ActorAnimations.Animation> intro = animations("1,0 1,1 1,2 1,3 0,-2");
        assertEquals(List.of(0, 1), intro.get("move").cells());
        assertEquals(ActorAnimations.ONCE, intro.get("move").loop());
        assertEquals(List.of(2, 3), intro.get("move-loop").cells());
        assertEquals(ActorAnimations.LOOP, intro.get("move-loop").loop());

        final Map<String, ActorAnimations.Animation> parts = animations("1,0 0,0 1,1 1,1 0,-3");
        assertEquals(List.of(0), parts.get("move").cells());
        assertEquals(List.of(1), parts.get("move-2").cells(), "a loop back before the part starts there");
        final Map<String, ActorAnimations.Animation> back = animations("1,0 0,0 1,1 0,-3");
        assertEquals(List.of(1), back.get("move-2").cells(), "back before the part to a stop: once");
        assertEquals(ActorAnimations.ONCE, back.get("move-2").loop());
        assertEquals(List.of(0), back.get("move-2-loop").cells(), "then the pictures up to the stop, kept");
        assertEquals(ActorAnimations.ONCE, back.get("move-2-loop").loop());
        // The turn of the fish of 7_x (enemy 10): back 7 entries to its swim picture, which a marker 0,0 keeps
        final Map<String, ActorAnimations.Animation> turn = animations("1,0 0,0 1,1 1,1 0,0 1,2 1,3 0,-7");
        assertEquals(List.of(2, 3), turn.get("move-3").cells());
        assertEquals(ActorAnimations.ONCE, turn.get("move-3").loop());
        assertEquals(List.of(0), turn.get("move-3-loop").cells());
        // Back before the part to a run that loops: the loop is from there, the markers left out
        final ActorAnimations.Animation loops = animations("1,0 1,1 0,-2 1,2 0,-4").get("move-2");
        assertEquals(List.of(0, 1, 2), loops.cells());
        assertEquals(ActorAnimations.LOOP, loops.loop());
    }

    /**
     * Test every sprite of an actor drawn again from its sheet: the pixels and the transparent ones of each cell are
     * those of the picture of the original, the colours are those of the stage whose colours the original picture has
     * ({@code object-colors.tsv}), with at least a sheet in each world.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testDrawnAgain(@TempDir Path folder) throws IOException
    {
        new PictureConverter().convert(ORIGINAL, new Output(folder));

        final ActorTables tables = new ActorTables(ORIGINAL);
        final Set<String> worlds = new TreeSet<>();
        for (final ActorSheet sheet : ActorPictures.sheets(ORIGINAL))
        {
            final String world = sheet.folder().substring("worlds/".length(), "worlds/world-N".length());
            worlds.add(world);
            final IndexedPicture picture = IndexedPicture.read(folder.resolve(sheet.folder())
                                                                     .resolve(sheet.name() + ".png"));
            final String set = sheet.served().get(0).substring(0, 3);
            final int first = ActorAnimations.object(sheet.cells().get(0).intValue());
            final int[] palette = tables.palette(tables.coloursOf(set, first));
            assertArrayEquals(palette, Arrays.copyOf(picture.getPalette(), palette.length), sheet.name());
            assertEquals(palette.length - 1, picture.getTransparent());
            for (int cell = 0; cell < sheet.cells().size(); cell++)
            {
                final int key = sheet.cells().get(cell).intValue();
                final int object = ActorAnimations.object(key);
                final String[] row = tables.object(set, object);
                final int width = Integer.parseInt(row[3]);
                final int height = Integer.parseInt(row[4]);
                final IndexedPicture source = tables.picture(set, object);
                final int perRow = source.getWidth() / (width + 1);
                final int sx = ActorAnimations.frame(key) % perRow * (width + 1);
                final int sy = ActorAnimations.frame(key) / perRow * (height + 1);
                final int dx = cell % sheet.columns() * sheet.cellWidth();
                final int dy = cell / sheet.columns() * sheet.cellHeight();
                for (int y = 0; y < sheet.cellHeight(); y++)
                {
                    for (int x = 0; x < sheet.cellWidth(); x++)
                    {
                        final boolean inside = x < width && y < height;
                        final int expected = inside && !source.isTransparent(sx + x, sy + y) ? source.get(sx + x, sy + y)
                                                                                              : picture.getTransparent();
                        assertEquals(expected, picture.get(dx + x, dy + y), sheet.name() + " cell " + cell);
                    }
                }
            }
        }
        assertEquals(WORLDS, worlds.size());
    }

    /**
     * Test every type of {@code enemies.tsv} that has a picture, an animation, has a sheet in its world, and that a
     * sheet is not shared by two classes.
     * 
     * @throws IOException If a table cannot be read.
     */
    @Test
    void testEveryActorHasASheet() throws IOException
    {
        final Set<String> served = new HashSet<>();
        for (final ActorSheet sheet : ActorPictures.sheets(ORIGINAL))
        {
            for (final String actor : sheet.served())
            {
                assertTrue(served.add(actor), actor);
                assertTrue(sheet.folder().endsWith(actor.substring(0, 1) + "/sprites"), actor);
            }
        }
        final ActorTables tables = new ActorTables(ORIGINAL);
        int without = 0;
        for (final String[] enemy : tables.getEnemies())
        {
            final String actor = enemy[0] + "/" + enemy[1] + " (type " + enemy[2] + ")";
            if (!served.contains(actor))
            {
                without++;
                assertTrue(tables.getAnimations()
                                 .stream()
                                 .filter(a -> a[0].equals(enemy[0]) && a[1].equals(enemy[1]))
                                 .noneMatch(a -> Arrays.stream(a[5].split(" ")).anyMatch(e -> !e.startsWith("0,"))),
                           actor);
            }
        }
        assertEquals(WITHOUT_PICTURE, without);
    }

    /**
     * Test the converter run twice gives the same bytes.
     * 
     * @param first The first output folder.
     * @param second The second output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testSameBytes(@TempDir Path first, @TempDir Path second) throws IOException
    {
        ActorPictures.convert(ORIGINAL, new Output(first));
        ActorPictures.convert(ORIGINAL, new Output(second));

        try (Stream<Path> files = Files.walk(first))
        {
            final List<Path> all = files.filter(Files::isRegularFile).toList();
            assertTrue(all.size() > 2 * WORLDS);
            for (final Path file : all)
            {
                assertArrayEquals(Files.readAllBytes(file), Files.readAllBytes(second.resolve(first.relativize(file))));
            }
        }
    }

    /**
     * Test the offsets of the chunk and of the frames are those of the table: the chunk JUMP of 1_x enemy 8.
     * 
     * @throws IOException If a chunk is not valid.
     */
    @Test
    void testOffsets() throws IOException
    {
        final ActorAnimations animations = new ActorAnimations();
        animations.add("JUMP",
                       new int[]
                       {
                           2, -8
                       },
                       "1,0 0,0 1,1 0,0 1,2",
                       "0,0 0,0 1,-14 0,0 -2,0",
                       Map.of(ActorAnimations.key(1, 0), 0, ActorAnimations.key(1, 1), 1, ActorAnimations.key(1, 2), 2));
        final Map<String, ActorAnimations.Animation> all = animations.getAnimations();
        assertArrayEquals(new int[]
        {
            2, -8
        }, all.get("jump-2").chunk());
        assertArrayEquals(new int[]
        {
            1, -14
        }, all.get("jump-2").offsets().get(0));
        assertArrayEquals(new int[]
        {
            -2, 0
        }, all.get("jump-3").offsets().get(0));
        assertNull(animations("1,0 1,1 0,-3").get("move").chunk(), "no offset, none written");
    }

    /**
     * Test each world has sheets written with the offsets of the table.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testWorldsHaveOffsets(@TempDir Path folder) throws IOException
    {
        ActorPictures.convert(ORIGINAL, new Output(folder));
        for (int world = 1; world <= WORLDS; world++)
        {
            boolean found = false;
            try (Stream<Path> files = Files.list(folder.resolve("worlds").resolve("world-" + world).resolve("sprites")))
            {
                for (final Path file : files.filter(f -> f.toString().endsWith("-offsets.json")).toList())
                {
                    found |= Files.readString(file).contains("lionheart.offsets");
                }
            }
            assertTrue(found, "offsets in world " + world);
        }
    }
}
