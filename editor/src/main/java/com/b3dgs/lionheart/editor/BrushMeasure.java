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
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.logging.Logger;
import java.util.stream.Stream;

import com.b3dgs.lionengine.edit.live.LevelEdits;
import com.b3dgs.lionengine.editor.LevelBrush;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;
import com.b3dgs.lionengine.tilemap.TileClasses;
import com.b3dgs.lionengine.tilemap.TileFillResult;
import com.b3dgs.lionengine.tilemap.TileMap;

/**
 * The measure of the brush of the editor (requirement E2, batch G14): areas of the original maps erased and filled
 * again by the {@link LevelBrush} of the engine with the classes of their tiles, as a person draws the shape of the
 * ground. Each set of tiles is measured apart, its pairs learnt twice: from all its maps (the area seen, as in the
 * tiling measure of docs/reference/formats/map.md, "How regular the tiles are"), then from the maps of the other
 * stages only (the stage and its hard version left out together, as a new stage is made). The areas and the fills
 * are drawn by seeded random sources: the same data give the same numbers and pictures.
 * 
 * <p>
 * Run {@code java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.BrushMeasure
 * game/src/main/resources [<pictures folder>]} from the root: it prints the table of docs/editor.md and writes the
 * pictures of the first areas of the swamp, before and after.
 * </p>
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
public final class BrushMeasure
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** Areas erased per set of tiles (batch G14). */
    public static final int AREAS = 20;
    /** Width of an area in cells (batch G14). */
    public static final int AREA_WIDTH = 24;
    /** Height of an area in cells (batch G14). */
    public static final int AREA_HEIGHT = 16;
    /** Seed of the areas and of the fills, the year of the original. */
    public static final long SEED = 1993L;
    /** Pictures written, before and after (batch G14). */
    public static final int PICTURES = 6;
    /** The tileset of the swamp, the maps of the pictures. */
    public static final ResourceKey SWAMP = new ResourceKey("worlds/world-1/tilesets/1-1.json");

    /** Least share of the cells of an area that are not the most frequent tile, in percent. */
    private static final int MIN_DRAWN_PERCENT = 25;
    /** Most places tried for an area. */
    private static final int TRIES = 1000;
    /** Cells drawn around an area in a picture. */
    private static final int MARGIN = 4;
    /** Zoom of the pictures. */
    private static final int ZOOM = 2;
    /** Colour of the frame of an area. */
    private static final int AREA_COLOR = 0xFFFFFF00;
    /** Colour of a cell without a solution. */
    private static final int REPORTED_COLOR = 0xFFFF0000;
    /** Colour between the two halves of a picture. */
    private static final int GAP_COLOR = 0xFF000000;
    /** Pixels between the two halves of a picture. */
    private static final int GAP = 8;
    /** Folder of the worlds. */
    private static final String WORLDS = "worlds";
    /** Prefix of the folders of the original worlds. */
    private static final String WORLD_PREFIX = "world-";
    /** Name of a level file. */
    private static final String LEVEL = "level.json";
    /** Folder of the hard level of a stage. */
    private static final String HARD = "hard";
    /** Separator of the keys. */
    private static final char SLASH = '/';
    /** Separator of the cells of a table. */
    private static final String CELL = " | ";
    /** Percent. */
    private static final double PERCENT = 100.0;

    /**
     * Measure the brush on the data folder given, print the table and write the pictures of the swamp.
     * 
     * @param args The data folder of the game, then the folder of the pictures (optional).
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        if (args.length < 1)
        {
            throw new IllegalArgumentException("Usage: BrushMeasure <data folder> [<pictures folder>]");
        }
        final File data = new File(args[0]);
        final File pictures = args.length > 1 ? new File(args[1]) : null;
        try (PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8))
        {
            out.print(table(measure(data, pictures)));
        }
        catch (final IOException exception)
        {
            Logger.getLogger(BrushMeasure.class.getName())
                  .log(java.util.logging.Level.SEVERE, "Brush measure failed", exception);
            Runtime.getRuntime().exit(1);
        }
    }

    /**
     * Measure the brush on every set of tiles of the original maps.
     * 
     * @param data The data folder of the game.
     * @param pictures The folder of the pictures of the swamp, {@code null} for none.
     * @return The measures, one per set of tiles, in the order of their first map.
     * @throws IOException If a file cannot be read or a picture written.
     */
    public static List<Measure> measure(File data, File pictures) throws IOException
    {
        final Resources resources = new Resources(new FileProvider(data));
        final Map<ResourceKey, List<Map.Entry<ResourceKey, Level>>> groups = readGroups(data, resources);
        final List<Measure> measures = new ArrayList<>();
        for (final Map.Entry<ResourceKey, List<Map.Entry<ResourceKey, Level>>> group : groups.entrySet())
        {
            final File folder = SWAMP.equals(group.getKey()) ? pictures : null;
            measures.add(measure(resources, group.getKey(), group.getValue(), folder));
        }
        return measures;
    }

    /**
     * Get the table of the measures, as docs/editor.md gives it.
     * 
     * @param measures The measures.
     * @return The lines of the table, Markdown.
     */
    public static String table(Iterable<Measure> measures)
    {
        final StringBuilder table = new StringBuilder();
        table.append("| Tiles | Maps | Cells | No solution, all maps | Same tile, all maps |")
             .append(" No solution, other stages | Same tile, other stages |\n")
             .append("|---|---|---|---|---|---|---|\n");
        for (final Measure measure : measures)
        {
            final String tileset = measure.tileset().path();
            table.append("| ")
                 .append(tileset.substring(tileset.lastIndexOf(SLASH) + 1).replace(".json", ""))
                 .append(CELL)
                 .append(String.join(" ", measure.levels()))
                 .append(CELL)
                 .append(measure.all().painted())
                 .append(CELL)
                 .append(share(measure.all().reported(), measure.all().painted()))
                 .append(CELL)
                 .append(share(measure.all().same(), measure.all().painted()))
                 .append(CELL);
            if (measure.others() == null)
            {
                table.append("- | - |\n");
            }
            else
            {
                table.append(share(measure.others().reported(), measure.others().painted()))
                     .append(CELL)
                     .append(share(measure.others().same(), measure.others().painted()))
                     .append(" |\n");
            }
        }
        return table.toString();
    }

    /**
     * Get a share in percent with one decimal, and its count.
     * 
     * @param count The count.
     * @param total The total.
     * @return The share.
     */
    private static String share(int count, int total)
    {
        return String.format(Locale.ROOT,
                             "%.1f %% (%d)",
                             Double.valueOf(count * PERCENT / total),
                             Integer.valueOf(count));
    }

    /**
     * Read the levels of the original worlds, grouped by the tileset of their tile layer.
     * 
     * @param data The data folder.
     * @param resources The resources of the data folder.
     * @return The levels by tileset, in the order of their keys.
     * @throws IOException If the folder cannot be listed.
     */
    private static Map<ResourceKey, List<Map.Entry<ResourceKey, Level>>> readGroups(File data, Resources resources)
            throws IOException
    {
        final Path root = data.toPath();
        final List<String> keys;
        try (Stream<Path> files = Files.walk(root.resolve(WORLDS)))
        {
            keys = files.filter(file -> LEVEL.equals(file.getFileName().toString()))
                        .map(file -> root.relativize(file).toString().replace(File.separatorChar, SLASH))
                        .filter(key -> key.startsWith(WORLDS + SLASH + WORLD_PREFIX))
                        .sorted()
                        .toList();
        }
        final Map<ResourceKey, List<Map.Entry<ResourceKey, Level>>> groups = new LinkedHashMap<>();
        for (final String key : keys)
        {
            final ResourceKey level = new ResourceKey(key);
            final Level read = LevelReader.load(resources, level, null, null);
            groups.computeIfAbsent(ground(read).tileset(), tileset -> new ArrayList<>()).add(Map.entry(level, read));
        }
        return groups;
    }

    /**
     * Get the index of the tile layer of a level, the ground.
     * 
     * @param level The level.
     * @return The index of its first tile layer.
     */
    static int groundIndex(Level level)
    {
        final List<LevelLayer> layers = level.layers();
        for (int i = 0; i < layers.size(); i++)
        {
            if (layers.get(i) instanceof TileLayer)
            {
                return i;
            }
        }
        throw new IllegalArgumentException("No tile layer");
    }

    /**
     * Get the tile layer of a level, the ground.
     * 
     * @param level The level.
     * @return Its first tile layer.
     */
    static TileLayer ground(Level level)
    {
        return (TileLayer) level.layers().get(groundIndex(level));
    }

    /**
     * Get the stage of a level file: its folder, or the folder above for a level of a difficulty.
     * 
     * @param level The key of the level file.
     * @return The path of the folder of the stage.
     */
    static String stageOf(ResourceKey level)
    {
        String folder = level.path().substring(0, level.path().lastIndexOf(SLASH));
        if (folder.endsWith(SLASH + HARD))
        {
            folder = folder.substring(0, folder.lastIndexOf(SLASH));
        }
        return folder;
    }

    /**
     * Get the value of a cell for the classes of its tileset.
     * 
     * @param layer The layer.
     * @param tx The column.
     * @param ty The row from the bottom.
     * @return The value, {@link TileClasses#EMPTY_VALUE} for an empty cell.
     */
    static int valueAt(TileLayer layer, int tx, int ty)
    {
        final int tile = layer.getTile(tx, ty);
        if (tile == TileMap.EMPTY)
        {
            return TileClasses.EMPTY_VALUE;
        }
        return TileClasses.valueOf(tile, layer.getOrientation(tx, ty));
    }

    /**
     * Fill the areas with the pairs of the other stages only.
     * 
     * @param resources The resources.
     * @param tileset The tileset.
     * @param levels The levels of the tileset.
     * @param byKey The levels by key.
     * @param areas The areas.
     * @param pictures The folder of the pictures, {@code null} for none.
     * @param brush The brush.
     * @param left The tally to fill.
     * @throws IOException If a picture cannot be written.
     */
    private static void measureOthers(Resources resources,
                                      ResourceKey tileset,
                                      List<Map.Entry<ResourceKey, Level>> levels,
                                      Map<ResourceKey, Level> byKey,
                                      List<Area> areas,
                                      File pictures,
                                      LevelBrush brush,
                                      Tally left)
            throws IOException
    {
        String learnt = null;
        for (int i = 0; i < areas.size(); i++)
        {
            final Area area = areas.get(i);
            final String stage = stageOf(area.level());
            if (!stage.equals(learnt))
            {
                brush.clear();
                levels.stream()
                      .filter(entry -> !stage.equals(stageOf(entry.getKey())))
                      .forEach(entry -> brush.learn(entry.getValue()));
                learnt = stage;
            }
            final Filled filled = fill(brush, byKey.get(area.level()), area, SEED + i);
            left.add(filled);
            if (pictures != null && i < PICTURES)
            {
                BrushPictures.write(resources,
                                    tileset,
                                    filled,
                                    MARGIN,
                                    ZOOM,
                                    new BrushPictures.Colors(AREA_COLOR, REPORTED_COLOR, GAP_COLOR, GAP),
                                    new File(pictures, "swamp-area-" + (i + 1) + ".png"));
            }
        }
    }

    /**
     * Measure the brush on one set of tiles.
     * 
     * @param resources The resources.
     * @param tileset The tileset.
     * @param levels The levels of the tileset.
     * @param pictures The folder of the pictures, {@code null} for none.
     * @return The measure.
     * @throws IOException If a picture cannot be written.
     */
    private static Measure measure(Resources resources,
                                   ResourceKey tileset,
                                   List<Map.Entry<ResourceKey, Level>> levels,
                                   File pictures)
            throws IOException
    {
        final List<Area> areas = chooseAreas(levels);
        final Map<ResourceKey, Level> byKey = new LinkedHashMap<>();
        levels.forEach(entry -> byKey.put(entry.getKey(), entry.getValue()));
        final boolean others = levels.stream().map(entry -> stageOf(entry.getKey())).distinct().count() > 1;
        final Tally all = new Tally();
        final Tally left = new Tally();
        try (LevelBrush brush = new LevelBrush(resources))
        {
            levels.forEach(entry -> brush.learn(entry.getValue()));
            for (int i = 0; i < areas.size(); i++)
            {
                all.add(fill(brush, byKey.get(areas.get(i).level()), areas.get(i), SEED + i));
            }
            if (others)
            {
                measureOthers(resources, tileset, levels, byKey, areas, pictures, brush, left);
            }
        }
        return new Measure(tileset,
                           levels.stream().map(entry -> stageName(entry.getKey())).toList(),
                           all.outcome(),
                           others ? left.outcome() : null);
    }

    /**
     * Get the short name of a level: its stage, {@code h} added for a level of a difficulty.
     * 
     * @param level The level file.
     * @return The name.
     */
    private static String stageName(ResourceKey level)
    {
        final String stage = stageOf(level);
        final String name = stage.substring(stage.lastIndexOf(SLASH) + 1);
        return level.path().contains(SLASH + HARD + SLASH) ? name + "h" : name;
    }

    /**
     * Choose the areas of a set of tiles: a map, then a place, drawn by a seeded source, until enough of the area is
     * not the most frequent tile of the set.
     * 
     * @param levels The levels of the set.
     * @return The areas.
     */
    static List<Area> chooseAreas(List<Map.Entry<ResourceKey, Level>> levels)
    {
        final int empty = mostFrequent(levels);
        final List<Map.Entry<ResourceKey, Level>> fit = levels.stream()
                                                              .filter(entry -> fits(entry.getValue()))
                                                              .toList();
        final Random random = new Random(SEED);
        final List<Area> areas = new ArrayList<>();
        while (areas.size() < AREAS)
        {
            final Map.Entry<ResourceKey, Level> level = fit.get(random.nextInt(fit.size()));
            final TileLayer layer = ground(level.getValue());
            Area area = null;
            for (int i = 0; i < TRIES && area == null; i++)
            {
                final int tx = random.nextInt(layer.width() - AREA_WIDTH + 1);
                final int ty = random.nextInt(layer.height() - AREA_HEIGHT + 1);
                if (drawn(layer, tx, ty, empty) * PERCENT >= MIN_DRAWN_PERCENT * (double) (AREA_WIDTH * AREA_HEIGHT)
                    || i == TRIES - 1)
                {
                    area = new Area(level.getKey(), tx, ty);
                }
            }
            areas.add(area);
        }
        return areas;
    }

    /**
     * Tell if an area fits in a level.
     * 
     * @param level The level.
     * @return {@code true} if its ground is at least as large as an area.
     */
    private static boolean fits(Level level)
    {
        final TileLayer layer = ground(level);
        return layer.width() >= AREA_WIDTH && layer.height() >= AREA_HEIGHT;
    }

    /**
     * Get the most frequent value of a set of levels.
     * 
     * @param levels The levels.
     * @return The value.
     */
    static int mostFrequent(List<Map.Entry<ResourceKey, Level>> levels)
    {
        final Map<Integer, Integer> counts = new LinkedHashMap<>();
        for (final Map.Entry<ResourceKey, Level> entry : levels)
        {
            count(ground(entry.getValue()), counts);
        }
        return counts.entrySet()
                     .stream()
                     .max(Map.Entry.comparingByValue())
                     .map(Map.Entry::getKey)
                     .orElse(Integer.valueOf(TileClasses.EMPTY_VALUE))
                     .intValue();
    }

    /**
     * Count the values of a layer.
     * 
     * @param layer The layer.
     * @param counts The counts by value, increased.
     */
    private static void count(TileLayer layer, Map<Integer, Integer> counts)
    {
        for (int ty = 0; ty < layer.height(); ty++)
        {
            for (int tx = 0; tx < layer.width(); tx++)
            {
                counts.merge(Integer.valueOf(valueAt(layer, tx, ty)), Integer.valueOf(1), Integer::sum);
            }
        }
    }

    /**
     * Count the cells of an area that are not the most frequent value.
     * 
     * @param layer The layer.
     * @param tx The left column.
     * @param ty The bottom row.
     * @param empty The most frequent value.
     * @return The count.
     */
    private static int drawn(TileLayer layer, int tx, int ty, int empty)
    {
        int count = 0;
        for (int y = ty; y < ty + AREA_HEIGHT; y++)
        {
            for (int x = tx; x < tx + AREA_WIDTH; x++)
            {
                if (valueAt(layer, x, y) != empty)
                {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Erase an area and fill it with the classes of its tiles.
     * 
     * @param brush The brush, its pairs learnt.
     * @param level The level.
     * @param area The area.
     * @param seed The seed of the fill.
     * @return The area filled.
     */
    static Filled fill(LevelBrush brush, Level level, Area area, long seed)
    {
        final int index = groundIndex(level);
        final TileLayer layer = (TileLayer) level.layers().get(index);
        final TileClasses classes = brush.getAdjacency(layer.tileset()).getClasses();
        final int width = layer.width();
        final int[] painted = new int[width * layer.height()];
        Arrays.fill(painted, LevelBrush.KEEP);
        final int[] before = new int[painted.length];
        for (int ty = 0; ty < layer.height(); ty++)
        {
            for (int tx = 0; tx < width; tx++)
            {
                before[ty * width + tx] = valueAt(layer, tx, ty);
            }
        }
        for (int ty = area.ty(); ty < area.ty() + AREA_HEIGHT; ty++)
        {
            for (int tx = area.tx(); tx < area.tx() + AREA_WIDTH; tx++)
            {
                painted[ty * width + tx] = classes.classOf(before[ty * width + tx]);
            }
        }
        final LevelBrush.Painted result = brush.paint(level, index, painted, seed);
        final int[] after = before.clone();
        for (final LevelEdits.Cell cell : result.cells())
        {
            final int value;
            if (cell.tile() == TileMap.EMPTY)
            {
                value = TileClasses.EMPTY_VALUE;
            }
            else
            {
                value = TileClasses.valueOf(cell.tile(), cell.orientation());
            }
            after[cell.ty() * width + cell.tx()] = value;
        }
        final TileFillResult fill = result.result();
        final boolean[] reported = new boolean[painted.length];
        int unfilled = 0;
        for (int i = 0; i < fill.getReported(); i++)
        {
            reported[fill.getReportedY(i) * width + fill.getReportedX(i)] = true;
            if (fill.isUnfilled(i))
            {
                unfilled++;
            }
        }
        return new Filled(area, width, layer.height(), before, after, reported, fill.getReported(), unfilled);
    }

    /**
     * Create the measure.
     */
    private BrushMeasure()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * An area of a map.
     * 
     * @param level The level file.
     * @param tx The left column.
     * @param ty The bottom row.
     */
    public record Area(ResourceKey level, int tx, int ty)
    {
        // Value.
    }

    /**
     * An area filled: the values of the whole layer before and after, {@code tile * 8 + orientation}, rows from the
     * bottom.
     * 
     * @param area The area.
     * @param width The width of the layer.
     * @param height The height of the layer.
     * @param before The values before.
     * @param after The values after.
     * @param reported The cells reported, where nothing fits.
     * @param reportedCount The count of the cells reported.
     * @param unfilled The cells reported whose class has no value at all.
     */
    public record Filled(Area area,
                         int width,
                         int height,
                         int[] before,
                         int[] after,
                         boolean[] reported,
                         int reportedCount,
                         int unfilled)
    {
        @Override
        public boolean equals(Object object)
        {
            return object instanceof Filled(Area otherArea,
                                            int otherWidth,
                                            int otherHeight,
                                            int[] otherBefore,
                                            int[] otherAfter,
                                            boolean[] otherReported,
                                            int otherCount,
                                            int otherUnfilled)
                   && area.equals(otherArea)
                   && width == otherWidth
                   && height == otherHeight
                   && reportedCount == otherCount
                   && unfilled == otherUnfilled
                   && Arrays.equals(before, otherBefore)
                   && Arrays.equals(after, otherAfter)
                   && Arrays.equals(reported, otherReported);
        }

        @Override
        public int hashCode()
        {
            return Objects.hash(area, width, height, reportedCount, unfilled)
                   + 31 * (Arrays.hashCode(before) + 31 * (Arrays.hashCode(after) + 31 * Arrays.hashCode(reported)));
        }

        @Override
        public String toString()
        {
            return "Filled[area=" + area
                   + ", width=" + width
                   + ", height=" + height
                   + ", before=" + Arrays.toString(before)
                   + ", after=" + Arrays.toString(after)
                   + ", reported=" + Arrays.toString(reported)
                   + ", reportedCount=" + reportedCount
                   + ", unfilled=" + unfilled + "]";
        }

        /**
         * Count the cells of the area whose value is the one before.
         * 
         * @return The count.
         */
        int same()
        {
            int same = 0;
            for (int ty = area.ty(); ty < area.ty() + AREA_HEIGHT; ty++)
            {
                for (int tx = area.tx(); tx < area.tx() + AREA_WIDTH; tx++)
                {
                    if (before[ty * width + tx] == after[ty * width + tx])
                    {
                        same++;
                    }
                }
            }
            return same;
        }
    }

    /**
     * The outcome of the areas of a set of tiles.
     * 
     * @param painted The cells painted.
     * @param reported The cells reported, where nothing fits.
     * @param unfilled The cells reported whose class has no value.
     * @param same The cells that got their tile again.
     */
    public record Outcome(int painted, int reported, int unfilled, int same)
    {
        // Value.
    }

    /**
     * The measure of a set of tiles.
     * 
     * @param tileset The tileset.
     * @param levels The short names of its maps.
     * @param all The outcome with the pairs of all its maps.
     * @param others The outcome with the pairs of the other stages only, {@code null} for a set of one stage.
     */
    public record Measure(ResourceKey tileset, List<String> levels, Outcome all, Outcome others)
    {
        // Value.
    }

    /**
     * The sum of the areas filled.
     */
    private static final class Tally
    {
        /** Cells painted. */
        private int painted;
        /** Cells reported. */
        private int reported;
        /** Cells without value. */
        private int unfilled;
        /** Cells the same. */
        private int same;

        /**
         * Create the sum.
         */
        Tally()
        {
            super();
        }

        /**
         * Add an area.
         * 
         * @param filled The area filled.
         */
        void add(Filled filled)
        {
            painted += AREA_WIDTH * AREA_HEIGHT;
            reported += filled.reportedCount();
            unfilled += filled.unfilled();
            same += filled.same();
        }

        /**
         * Get the outcome.
         * 
         * @return The outcome.
         */
        Outcome outcome()
        {
            return new Outcome(painted, reported, unfilled, same);
        }
    }
}
