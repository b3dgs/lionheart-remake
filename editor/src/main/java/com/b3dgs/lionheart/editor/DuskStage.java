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
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.edit.live.LevelEdits;
import com.b3dgs.lionengine.editor.LevelBrush;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelEntry;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.LevelReferences;
import com.b3dgs.lionengine.level.LevelWriter;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.level.Transition;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;
import com.b3dgs.lionengine.tilemap.TileClasses;
import com.b3dgs.lionengine.tilemap.TileCollision;

/**
 * The short stage made with the brush of the editor (batch G14): its shape drawn as classes of tiles (the floor, the
 * slopes up and down, a hole, the ground under the floor), the tiles found by the {@link LevelBrush} learnt from the
 * maps of the swamp, the sky left as the most frequent tile of the swamp; its theme made by {@link DuskTheme} from the
 * one of 1-1. The same data give the same bytes ({@link #SEED}). The cells left without a solution keep the tile of
 * their class with the fewest pairs never seen: the collision is the one drawn, only the picture may show a seam.
 * 
 * <p>
 * Run {@code java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.DuskStage
 * game/src/main/resources} from the root to write the level and the theme again.
 * </p>
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
public final class DuskStage
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** The level file of the stage. */
    public static final ResourceKey LEVEL = new ResourceKey("worlds/custom/levels/dusk/level.json");
    /** The stage file. */
    public static final ResourceKey STAGE = new ResourceKey("worlds/custom/levels/dusk/stage.json");
    /** The theme file of the stage. */
    public static final ResourceKey THEME = new ResourceKey("worlds/custom/theme/dusk.json");
    /** The base theme. */
    public static final ResourceKey BASE_THEME = new ResourceKey("worlds/world-1/theme/1-1.json");
    /** The prefix of the pictures of the theme. */
    public static final String PICTURES = "dusk-";
    /** The tileset, the one of the swamp. */
    public static final ResourceKey TILESET = BrushMeasure.SWAMP;
    /** The maps learnt, the swamp. */
    public static final List<ResourceKey> LEARNT = List.of(new ResourceKey("worlds/world-1/levels/1-1/level.json"),
                                                           new ResourceKey("worlds/world-1/levels/1-1/hard/level.json"),
                                                           new ResourceKey("worlds/world-1/levels/1-2/level.json"),
                                                           new ResourceKey("worlds/world-1/levels/1-3/level.json"));
    /** Width in cells. */
    public static final int WIDTH = 80;
    /** Height in cells. */
    public static final int HEIGHT = 24;
    /** The name of the start entry. */
    public static final String START = "start";
    /**
     * Seed of the fill: of the seeds 1 to 60, the first that leaves the fewest cells without a solution (59 cells; the
     * brush finds a solution for none of the 60 seeds, see docs/editor.md).
     */
    public static final long SEED = 40L;

    /** Row of the low floor, from the bottom. */
    private static final int LOW = 5;
    /** Column of the slope up. */
    private static final int RISE = 22;
    /** First column of the hole. */
    private static final int HOLE = 40;
    /** Width of the hole. */
    private static final int HOLE_WIDTH = 3;
    /** Column of the slope down. */
    private static final int FALL = 56;
    /** Column of the exit. */
    private static final int EXIT = 76;
    /** Column of the checkpoint, after the hole. */
    private static final int CHECKPOINT = 46;
    /** Column of the start. */
    private static final double START_X = 3.5;
    /** Height of the start above its floor, in meters (the start of 1-1 is 7/8 above its floor). */
    private static final double START_ABOVE = 0.875;
    /** Half of a cell. */
    private static final double HALF = 0.5;
    /** Name of the tile layer. */
    private static final String GROUND = "ground";
    /** Name of the object layer. */
    private static final String OBJECTS = "objects";
    /** Slope of the low half of a cell. */
    private static final double LOW_HALF = 0.5;

    /**
     * Write the level and the theme of the stage into the data folder.
     * 
     * @param args The data folder of the game.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        if (args.length != 1)
        {
            throw new IllegalArgumentException("Usage: DuskStage <data folder>");
        }
        final File data = new File(args[0]);
        final Resources resources = new Resources(new FileProvider(data));
        final byte[] level = makeLevel(resources).bytes();
        final byte[] theme = DuskTheme.generate(resources, BASE_THEME, PICTURES);
        try
        {
            write(new File(data, LEVEL.path()), level);
            write(new File(data, THEME.path()), theme);
        }
        catch (final IOException exception)
        {
            Logger.getLogger(DuskStage.class.getName())
                  .log(java.util.logging.Level.SEVERE, "Write failed", exception);
            Runtime.getRuntime().exit(1);
        }
    }

    /**
     * Write a file and its folder.
     * 
     * @param file The file.
     * @param bytes The bytes.
     * @throws IOException If it cannot be written.
     */
    private static void write(File file, byte[] bytes) throws IOException
    {
        Files.createDirectories(Objects.requireNonNull(file.getParentFile()).toPath());
        Files.write(file.toPath(), bytes);
    }

    /**
     * Make the level with the brush.
     * 
     * @param resources The resources of the game.
     * @return The level made.
     */
    public static Made makeLevel(Resources resources)
    {
        final List<Level> learnt = new ArrayList<>();
        for (final ResourceKey key : LEARNT)
        {
            learnt.add(LevelReader.load(resources, key, null, null));
        }
        final int sky = mostFrequent(learnt);
        final int[] tiles = new int[WIDTH * HEIGHT];
        Arrays.fill(tiles, TileClasses.tileOf(sky));
        final Level blank = levelOf(tiles);
        try (LevelBrush brush = new LevelBrush(resources))
        {
            learnt.forEach(brush::learn);
            final int[] classes = shape(brush.getAdjacency(TILESET).getClasses());
            final LevelBrush.Painted painted = brush.paint(blank, 0, classes, SEED);
            final int[] done = tiles.clone();
            for (final LevelEdits.Cell cell : painted.cells())
            {
                done[cell.ty() * WIDTH + cell.tx()] = cell.tile();
            }
            return new Made(LevelWriter.write(levelOf(done)), painted.result().getReported());
        }
    }

    /**
     * Get the most frequent value of the ground of levels.
     * 
     * @param levels The levels.
     * @return The value.
     */
    private static int mostFrequent(List<Level> levels)
    {
        final List<Map.Entry<ResourceKey, Level>> entries = new ArrayList<>();
        for (final Level level : levels)
        {
            entries.add(Map.entry(LEVEL, level));
        }
        return BrushMeasure.mostFrequent(entries);
    }

    /**
     * Draw the shape of the stage as classes of tiles: the sky kept, the floor, the slopes and the ground under them
     * painted, the hole kept as sky.
     * 
     * @param classes The classes of the tileset.
     * @return The class of each cell, rows from the bottom, {@link LevelBrush#KEEP} for the sky.
     */
    static int[] shape(TileClasses classes)
    {
        final int empty = classes.classOf(TileClasses.EMPTY_VALUE);
        final int floor = find(classes, TileCollision.EMPTY, 0.0, 0.0, TileSides.TOP);
        final int riseLow = find(classes, TileCollision.SLOPE, 0.0, LOW_HALF, TileSides.NONE);
        final int riseHigh = find(classes, TileCollision.SLOPE, LOW_HALF, 1.0, TileSides.NONE);
        final int fallHigh = find(classes, TileCollision.SLOPE, 1.0, LOW_HALF, TileSides.NONE);
        final int fallLow = find(classes, TileCollision.SLOPE, LOW_HALF, 0.0, TileSides.NONE);
        final int[] shape = new int[WIDTH * HEIGHT];
        Arrays.fill(shape, LevelBrush.KEEP);
        for (int tx = 0; tx < WIDTH; tx++)
        {
            if (tx >= HOLE && tx < HOLE + HOLE_WIDTH)
            {
                continue;
            }
            final int top = floorRow(tx);
            for (int ty = 0; ty < top; ty++)
            {
                shape[ty * WIDTH + tx] = empty;
            }
            final int surface = switch (tx)
            {
                case RISE -> riseLow;
                case RISE + 1 -> riseHigh;
                case FALL -> fallHigh;
                case FALL + 1 -> fallLow;
                default -> floor;
            };
            shape[top * WIDTH + tx] = surface;
        }
        return shape;
    }

    /**
     * Get the row of the floor or of the slope of a column.
     * 
     * @param tx The column.
     * @return The row from the bottom.
     */
    static int floorRow(int tx)
    {
        if (tx >= RISE && tx < FALL + 2)
        {
            return LOW + 1;
        }
        return LOW;
    }

    /**
     * Find a class of tiles.
     * 
     * @param classes The classes.
     * @param collision The collision.
     * @param left The height of the slope on the left.
     * @param right The height of the slope on the right.
     * @param sides The sides.
     * @return The class.
     * @throws IllegalArgumentException If the tileset has no such class.
     */
    private static int find(TileClasses classes, TileCollision collision, double left, double right, int sides)
    {
        for (int i = 0; i < classes.getCount(); i++)
        {
            final boolean kind = classes.getCollision(i) == collision && classes.getMarks(i) == 0;
            final boolean slope = Double.compare(classes.getSlopeLeft(i), left) == 0
                                  && Double.compare(classes.getSlopeRight(i), right) == 0;
            if (kind && slope && classes.getSides(i) == sides)
            {
                return i;
            }
        }
        throw new IllegalArgumentException(String.format(Locale.ROOT,
                                                         "No class %s from %s to %s, sides %d",
                                                         collision,
                                                         Double.valueOf(left),
                                                         Double.valueOf(right),
                                                         Integer.valueOf(sides)));
    }

    /**
     * Build the level of the tiles given: the ground, then the objects with the start, a checkpoint after the hole
     * and the exit, which leads to the start of the stage again.
     * 
     * @param tiles The tiles, rows from the bottom.
     * @return The level.
     */
    private static Level levelOf(int[] tiles)
    {
        final TileLayer ground = new TileLayer(GROUND, TILESET, WIDTH, HEIGHT, tiles, null);
        final double startY = LOW + 1 + START_ABOVE;
        final double after = floorRow(CHECKPOINT) + 1.0;
        final ObjectLayer objects = new ObjectLayer(OBJECTS,
                                                    List.of(),
                                                    List.of(),
                                                    List.of(new LevelEntry(START, START_X, startY)),
                                                    List.of(new LevelCheckpoint("checkpoint-hole",
                                                                                new LevelArea(CHECKPOINT,
                                                                                              after,
                                                                                              1.0,
                                                                                              1.0),
                                                                                CHECKPOINT + HALF,
                                                                                after + START_ABOVE,
                                                                                0)),
                                                    List.of(new LevelExit("exit",
                                                                          new LevelArea(EXIT, LOW + 1.0, 1.0, 1.0),
                                                                          LEVEL,
                                                                          START,
                                                                          Transition.FADE)));
        final List<LevelLayer> layers = List.of(ground, objects);
        return new Level(WIDTH,
                         HEIGHT,
                         1.0,
                         layers,
                         new JsonReader().read("{}", LEVEL.path()).asObject(),
                         LevelReferences.NONE);
    }

    /**
     * Create the stage.
     */
    private DuskStage()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * A level made.
     * 
     * @param bytes The bytes of the level file.
     * @param reported The cells without a solution.
     */
    public record Made(byte[] bytes, int reported)
    {
        @Override
        public boolean equals(Object object)
        {
            return object instanceof Made(byte[] otherBytes, int otherReported)
                   && reported == otherReported
                   && Arrays.equals(bytes, otherBytes);
        }

        @Override
        public int hashCode()
        {
            return 31 * Arrays.hashCode(bytes) + reported;
        }

        @Override
        public String toString()
        {
            return "Made[bytes=" + Arrays.toString(bytes) + ", reported=" + reported + "]";
        }
    }
}
