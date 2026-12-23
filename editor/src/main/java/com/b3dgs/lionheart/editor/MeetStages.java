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
package com.b3dgs.lionheart.editor;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.edit.level.LevelEdits;
import com.b3dgs.lionengine.editor.LevelBrush;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelEntry;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelReferences;
import com.b3dgs.lionengine.level.LevelWriter;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.level.Transition;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.resources.FileProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TileClasses;
import com.b3dgs.lionengine.tilemap.TileCollision;

/**
 * The two short stages that meet (batch C6, docs/remake/passage.md, "The two stages"): one ground of {@link #WIDTH}
 * columns drawn as classes of tiles and painted by the brush of the editor, as {@link DuskStage}, then cut in two
 * levels that share {@link #OVERLAP} columns, so that both have the same cells there. The first one is in the theme of
 * 1-1, the second one in the dusk theme. The same data give the same bytes ({@link #SEED}).
 * 
 * <p>
 * Run {@code java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.MeetStages
 * game/src/main/resources} from the root to write the levels, the placements and the stage files again.
 * </p>
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
public final class MeetStages
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** The folder of the first stage. */
    public static final String FIRST = "worlds/custom/levels/meet-1/";
    /** The folder of the second stage. */
    public static final String SECOND = "worlds/custom/levels/meet-2/";
    /** The level file of a stage. */
    public static final String LEVEL = "level.json";
    /** The stage file of a stage. */
    public static final String STAGE = "stage.json";
    /** The placement file of a stage. */
    public static final String PLACEMENT = "placement.json";
    /** Width of the ground of both stages, cells. */
    public static final int WIDTH = 180;
    /** Height, cells. */
    public static final int HEIGHT = 24;
    /**
     * First column of the second stage. 80 cells are whole widths of the mountains (640 pixels of the camera) and of
     * the marsh (256): the background of the swamp does not move at the seam.
     */
    public static final int OFFSET = 80;
    /**
     * Columns of both stages: the widest view, 426 pixels, is whole in them on both sides of the seam, wherever the
     * camera holds the hero ({@link SeamChecks#SEAM_LEFT}, {@link SeamChecks#SEAM_RIGHT}).
     */
    public static final int OVERLAP = 36;
    /** Column of the seam in the first stage. */
    public static final int SEAM = OFFSET + 17;
    /**
     * Seed of the fill: of the seeds 1 to 60, the first that leaves the fewest cells without a solution (168 of 4,320).
     */
    public static final long SEED = 47L;

    /** Row of the low floor, from the bottom. */
    private static final int LOW = 5;
    /** Columns of the slopes up. */
    private static final int[] RISES =
    {
        20, 126
    };
    /** Columns of the slopes down. */
    private static final int[] FALLS =
    {
        52, 158
    };
    /** First columns of the holes. */
    private static final int[] HOLES =
    {
        34, 140
    };
    /** Width of a hole. */
    private static final int HOLE_WIDTH = 3;
    /** Column of the checkpoint of the first stage, after its hole. */
    private static final int CHECKPOINT = 41;
    /** Column of the checkpoint of the second stage, after its hole, from the first column of the first stage. */
    private static final int CHECKPOINT_SECOND = 147;
    /** Column of the exit of the second stage, from the first column of the first stage. */
    private static final int EXIT = 174;
    /** Column of the start. */
    private static final double START_X = 3.5;
    /** Height of the start above its floor, in meters (the start of 1-1 is 7/8 above its floor). */
    private static final double START_ABOVE = 0.875;
    /** Half of a cell. */
    private static final double HALF = 0.5;

    /** The stage files, by {@link String#format}: the theme, the folder, the type files. */
    private static final String STAGE_FILE = """
        {
          "format": "lionheart.stage",
          "version": 1,
          "theme": "%s",
          "level": "%slevel.json",
          "difficulties": [
            {
              "levels": "normal"
            }
          ],
          "actors": {
            "0": "worlds/world-1/sprites/pickup-3-type.json",
            "1": "worlds/world-1/sprites/%s-type.json"
          },
          "objects": {
            "explosion-big": "worlds/world-1/sprites/explosion-2-type.json",
            "explosion-small": "worlds/world-1/sprites/explosion-3-type.json",
            "crystal-stars": "worlds/world-1/sprites/explosion-4-type.json"
          },
          "rules": {
            "music": "1-x",
            "song": 0
          }
        }
        """;
    /** The start of a placement file, by {@link String#format}: the size of the level. */
    private static final String PLACEMENT_FILE = """
        {
          "format": "lionheart.placement",
          "version": 1,
          "camera": {
            "x": 0.0,
            "y": 0.0,
            "width": %d.0,
            "height": %d.0
          },
          "objects": [
        """;
    /** An object, by {@link String#format}: number, enemy, type, place and size. */
    private static final String OBJECT = """
            {
              "record": %d,
              "enemy": %d,
              "type": %d,
              "area": [
                %d.0,
                %d.0,
                1.0,
                1.0
              ],
              "attached": 0,
              "delay": 0.0,
              "flags": 0,
              "params": [
                0
              ]
            }
        """;
    /** Type of a crystal. */
    private static final int CRYSTAL = 5;
    /** Type of the small potion. */
    private static final int POTION = 38;
    /** Type of the extra life. */
    private static final int LIFE = 40;
    /** The objects of the first stage: enemy, type, column and row. */
    private static final int[][] FIRST_OBJECTS =
    {
        {
            0, CRYSTAL, 13, 8
        },
        {
            0, CRYSTAL, 15, 8
        },
        {
            0, CRYSTAL, 35, 11
        },
        {
            1, POTION, 60, 7
        }
    };
    /** The objects of the second stage: enemy, type, column and row. */
    private static final int[][] SECOND_OBJECTS =
    {
        {
            0, CRYSTAL, 43, 8
        },
        {
            0, CRYSTAL, 50, 9
        },
        {
            0, CRYSTAL, 61, 11
        },
        {
            1, LIFE, 85, 8
        }
    };
    /** Name of the object layer. */
    private static final String OBJECTS = "objects";

    /**
     * Write the stages into the data folder.
     * 
     * @param args The data folder of the game.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        if (args.length != 1)
        {
            throw new IllegalArgumentException("Usage: MeetStages <data folder>");
        }
        final File data = new File(args[0]);
        try
        {
            for (final Made made : make(new Resources(new FileProvider(data)), SEED).files())
            {
                DuskStage.write(new File(data, made.path()), made.bytes());
            }
        }
        catch (final IOException exception)
        {
            Logger.getLogger(MeetStages.class.getName())
                  .log(java.util.logging.Level.SEVERE, "Write failed", exception);
            Runtime.getRuntime().exit(1);
        }
    }

    /**
     * Make the files of both stages.
     * 
     * @param resources The resources of the game.
     * @param seed The seed of the fill.
     * @return The files and the cells of the ground without a solution.
     */
    public static Result make(Resources resources, long seed)
    {
        final Ground ground = paint(resources, seed);
        final int first = OFFSET + OVERLAP;
        final int second = WIDTH - OFFSET;
        final List<Made> files = new ArrayList<>();
        final LevelWriter writer = new LevelWriter();
        files.add(new Made(FIRST + LEVEL, writer.write(first(cut(ground.tiles(), 0, first)))));
        files.add(text(FIRST + STAGE, STAGE_FILE.formatted(DuskStage.BASE_THEME.path(), FIRST, "pickup-2")));
        files.add(text(FIRST + PLACEMENT, place(first, FIRST_OBJECTS)));
        files.add(new Made(SECOND + LEVEL, writer.write(second(cut(ground.tiles(), OFFSET, second)))));
        files.add(text(SECOND + STAGE, STAGE_FILE.formatted(DuskStage.THEME.path(), SECOND, "pickup")));
        files.add(text(SECOND + PLACEMENT, place(second, SECOND_OBJECTS)));
        return new Result(files, ground.reported());
    }

    /**
     * Make a text file.
     * 
     * @param path The path of the file.
     * @param text Its text.
     * @return The file.
     */
    private static Made text(String path, String text)
    {
        return new Made(path, text.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Make a placement file.
     * 
     * @param width The width of the level.
     * @param objects The enemy index, the type and the cell of each object.
     * @return The text of the file.
     */
    private static String place(int width, int[]... objects)
    {
        final StringBuilder text = new StringBuilder(PLACEMENT_FILE.formatted(Integer.valueOf(width),
                                                                              Integer.valueOf(HEIGHT)));
        for (int i = 0; i < objects.length; i++)
        {
            final Object[] values = new Object[objects[i].length + 1];
            values[0] = Integer.valueOf(i + 1);
            for (int j = 1; j < values.length; j++)
            {
                values[j] = Integer.valueOf(objects[i][j - 1]);
            }
            text.append(OBJECT.formatted(values).stripTrailing())
                .append(i + 1 < objects.length ? ",\n" : "\n");
        }
        return text.append("  ]\n}\n").toString();
    }

    /**
     * Paint the ground of both stages.
     * 
     * @param resources The resources of the game.
     * @param seed The seed of the fill.
     * @return The tiles.
     */
    private static Ground paint(Resources resources, long seed)
    {
        final List<Level> learnt = new ArrayList<>();
        for (final ResourceKey key : DuskStage.LEARNT)
        {
            learnt.add(new LevelLoader(resources).load(key));
        }
        final int[] tiles = new int[WIDTH * HEIGHT];
        Arrays.fill(tiles, TileClasses.tileOf(DuskStage.mostFrequent(learnt)));
        final Level blank = levelOf(FIRST, tiles, new ObjectLayer(OBJECTS, List.of(), List.of()));
        try (LevelBrush brush = new LevelBrush(resources))
        {
            learnt.forEach(brush::learn);
            final int[] classes = shape(brush.getAdjacency(DuskStage.TILESET).getClasses());
            final LevelBrush.Painted painted = brush.paint(blank, 0, classes, seed);
            for (final LevelEdits.Cell cell : painted.cells())
            {
                tiles[cell.ty() * WIDTH + cell.tx()] = cell.tile();
            }
            return new Ground(tiles, painted.result().getReported());
        }
    }

    /**
     * Draw the shape of the ground as classes of tiles: the sky kept, the floor, the slopes and the ground under them
     * painted, the holes kept as sky.
     * 
     * @param classes The classes of the tileset.
     * @return The class of each cell, rows from the bottom, {@link LevelBrush#KEEP} for the sky.
     */
    static int[] shape(TileClasses classes)
    {
        final int empty = classes.classOf(TileClasses.EMPTY_VALUE);
        final int floor = DuskStage.find(classes, TileCollision.EMPTY, 0.0, 0.0, TileSides.TOP);
        final int[] shape = new int[WIDTH * HEIGHT];
        Arrays.fill(shape, LevelBrush.KEEP);
        for (int tx = 0; tx < WIDTH; tx++)
        {
            if (!isIn(HOLES, HOLE_WIDTH, tx))
            {
                final int top = floorRow(tx);
                for (int ty = 0; ty < top; ty++)
                {
                    shape[ty * WIDTH + tx] = empty;
                }
                shape[top * WIDTH + tx] = floor;
            }
        }
        for (int i = 0; i < RISES.length; i++)
        {
            slope(shape, classes, RISES[i], 0.0, 1.0);
            slope(shape, classes, FALLS[i], 1.0, 0.0);
        }
        return shape;
    }

    /**
     * Draw a slope of two cells.
     * 
     * @param shape The class of each cell, changed.
     * @param classes The classes of the tileset.
     * @param tx The first column.
     * @param left The height at its left.
     * @param right The height at its right.
     */
    private static void slope(int[] shape, TileClasses classes, int tx, double left, double right)
    {
        final int first = DuskStage.find(classes, TileCollision.SLOPE, left, HALF, TileSides.NONE);
        final int second = DuskStage.find(classes, TileCollision.SLOPE, HALF, right, TileSides.NONE);
        shape[floorRow(tx) * WIDTH + tx] = first;
        shape[floorRow(tx + 1) * WIDTH + tx + 1] = second;
    }

    /**
     * Tell if a column is in a part of the ground.
     * 
     * @param columns The first column of each part.
     * @param width The width of the parts.
     * @param tx The column.
     * @return {@code true} if it is.
     */
    private static boolean isIn(int[] columns, int width, int tx)
    {
        for (final int column : columns)
        {
            if (tx >= column && tx < column + width)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Get the row of the floor or of the slope of a column.
     * 
     * @param tx The column.
     * @return The row from the bottom.
     */
    static int floorRow(int tx)
    {
        for (int i = 0; i < RISES.length; i++)
        {
            if (tx >= RISES[i] && tx < FALLS[i] + 2)
            {
                return LOW + 1;
            }
        }
        return LOW;
    }

    /**
     * Cut the columns of a level out of the ground.
     * 
     * @param tiles The tiles of the ground.
     * @param from The first column.
     * @param width The number of columns.
     * @return The tiles of the level.
     */
    private static int[] cut(int[] tiles, int from, int width)
    {
        final int[] part = new int[width * HEIGHT];
        for (int ty = 0; ty < HEIGHT; ty++)
        {
            System.arraycopy(tiles, ty * WIDTH + from, part, ty * width, width);
        }
        return part;
    }

    /**
     * Build the first level: its exit is the seam, over the whole height a hero can jump, its bottom at the height of
     * the start of the second level, so that both grounds meet.
     * 
     * @param tiles Its tiles.
     * @return The level.
     */
    private static Level first(int[] tiles)
    {
        final double bottom = LOW + 1.0 + START_ABOVE;
        return levelOf(FIRST, tiles, new ObjectLayer(OBJECTS,
                                                     List.of(),
                                                     List.of(),
                                                     List.of(new LevelEntry(DuskStage.START, START_X, bottom)),
                                                     List.of(checkpoint(CHECKPOINT, 0)),
                                                     List.of(new LevelExit("seam",
                                                                           new LevelArea(SEAM,
                                                                                         bottom,
                                                                                         1.0,
                                                                                         HEIGHT - bottom),
                                                                           new ResourceKey(SECOND + LEVEL),
                                                                           DuskStage.START,
                                                                           Transition.FADE))));
    }

    /**
     * Build the second level: its start is the seam, its exit leads to its start again, as the one of the dusk stage.
     * 
     * @param tiles Its tiles.
     * @return The level.
     */
    private static Level second(int[] tiles)
    {
        final double start = (double) SEAM - OFFSET;
        return levelOf(SECOND, tiles, new ObjectLayer(OBJECTS,
                                                      List.of(),
                                                      List.of(),
                                                      List.of(new LevelEntry(DuskStage.START,
                                                                             start,
                                                                             LOW + 1.0 + START_ABOVE)),
                                                      List.of(checkpoint(CHECKPOINT_SECOND, OFFSET)),
                                                      List.of(new LevelExit("exit",
                                                                            new LevelArea((double) EXIT - OFFSET,
                                                                                          LOW + 1.0,
                                                                                          1.0,
                                                                                          1.0),
                                                                            new ResourceKey(SECOND + LEVEL),
                                                                            DuskStage.START,
                                                                            Transition.FADE))));
    }

    /**
     * Build a checkpoint on the ground, up to the top of the level: no jump passes over it.
     * 
     * @param column Its column in the ground of both stages.
     * @param offset The first column of its level.
     * @return The checkpoint.
     */
    private static LevelCheckpoint checkpoint(int column, int offset)
    {
        final double floor = floorRow(column) + 1.0;
        final double x = (double) column - offset;
        return new LevelCheckpoint("checkpoint-hole",
                                   new LevelArea(x, floor, 1.0, HEIGHT - floor),
                                   x + HALF,
                                   floor + START_ABOVE,
                                   0);
    }

    /**
     * Build a level.
     * 
     * @param folder The folder of its stage.
     * @param tiles Its tiles, rows from the bottom.
     * @param objects Its places.
     * @return The level.
     */
    private static Level levelOf(String folder, int[] tiles, ObjectLayer objects)
    {
        final int width = tiles.length / HEIGHT;
        final TileLayer ground = new TileLayer("ground", DuskStage.TILESET, width, HEIGHT, tiles, null);
        return new Level(width,
                         HEIGHT,
                         1.0,
                         List.of(ground, objects),
                         new JsonReader().read("{}", folder + LEVEL).asObject(),
                         LevelReferences.NONE);
    }

    /**
     * Create the stages.
     */
    private MeetStages()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * The ground painted.
     * 
     * @param tiles The tiles, rows from the bottom.
     * @param reported The cells without a solution.
     */
    private record Ground(int[] tiles, int reported)
    {
        @Override
        public boolean equals(Object object)
        {
            return object instanceof Ground(int[] otherTiles, int otherReported)
                   && reported == otherReported
                   && Arrays.equals(tiles, otherTiles);
        }

        @Override
        public int hashCode()
        {
            return 31 * Arrays.hashCode(tiles) + reported;
        }

        @Override
        public String toString()
        {
            return "Ground of " + tiles.length + " cells, reported " + reported;
        }
    }

    /**
     * A file made.
     * 
     * @param path The path of the file in the data folder.
     * @param bytes Its bytes.
     */
    public record Made(String path, byte[] bytes)
    {
        @Override
        public boolean equals(Object object)
        {
            return object instanceof Made(String otherPath, byte[] otherBytes)
                   && path.equals(otherPath)
                   && Arrays.equals(bytes, otherBytes);
        }

        @Override
        public int hashCode()
        {
            return 31 * path.hashCode() + Arrays.hashCode(bytes);
        }

        @Override
        public String toString()
        {
            return path + ", " + bytes.length + " bytes";
        }
    }

    /**
     * What the tool makes.
     * 
     * @param files The files.
     * @param reported The cells of the ground without a solution.
     */
    public record Result(List<Made> files, int reported)
    {
        // Values only
    }
}
