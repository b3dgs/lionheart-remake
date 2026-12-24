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
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Stream;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.editor.DataFile;
import com.b3dgs.lionengine.editor.LevelBrush;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.FileProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TileAdjacency;
import com.b3dgs.lionheart.stage.StageDifficulty;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * The checks of a stage (requirement E4, "Checks"; batch G14).
 * <ul>
 * <li>Exit to nowhere: each level the stage plays is read with the links of its exits (a target level or entry that
 * does not exist refused by the reader of the engine). A stage file of the game that fails it is refused by
 * {@code validate} and in the problems of the editor ({@link #check(DataFile)}). A level file that does not exist is
 * a warning of {@link #main(String[])}: the examples of the formats name levels they do not hold.</li>
 * <li>Missing start: each level the stage plays has an entry, where the play starts ({@link #hasStart(Level)}): a
 * warning listed by {@link #main(String[])}, as the test stages of the hero have none.</li>
 * <li>Unknown pair of tiles: the cells of the level whose pair with the cell on their right or above was never seen in
 * the original maps of their tileset, or its catalogue for a tileset of the remake, the stage itself left out
 * ({@link #unknownPairs(Resources, File, ResourceKey)}): a warning, never a refusal, listed by
 * {@link #main(String[])}.</li>
 * <li>Edges of two stages that meet: {@link SeamChecks}.</li>
 * </ul>
 * Object without ground: TO BE DEFINED, the objects of a stage are in its placement file, not in its level yet
 * (docs/game.md, "Objects of a level").
 */
public final class StageChecks
{
    /** Start of the warning of a level that does not exist. */
    public static final String NO_LEVEL = "No level file ";
    /** Start of the warning of a level without entry. */
    public static final String NO_START = "No entry to start in the level ";
    /** Folder of the worlds. */
    private static final String WORLDS = "worlds";
    /** Name of a level file. */
    private static final String LEVEL = "level.json";
    /** Name of the catalogue of a tileset drawn for the remake: a level with every tile beside its neighbours. */
    private static final String CATALOGUE = "catalogue.json";

    /**
     * Print the unknown pairs of a stage.
     * 
     * @param args The data folder, then the stage file; a story file lists the stages that do not meet
     *            ({@link SeamChecks}).
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        if (args.length != 2)
        {
            throw new IllegalArgumentException("Usage: StageChecks <data folder> <stage or story file key>");
        }
        final File data = new File(args[0]);
        final Resources resources = new Resources(new FileProvider(data));
        final ResourceKey stage = new ResourceKey(args[1]);
        try (PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8))
        {
            if (SeamChecks.isStory(resources, stage))
            {
                SeamChecks.seams(resources, stage).forEach(out::println);
                return;
            }
            for (final ResourceKey level : levels(resources, stage))
            {
                print(out, resources, data, level);
            }
        }
        catch (final IOException exception)
        {
            Logger.getLogger(StageChecks.class.getName())
                  .log(java.util.logging.Level.SEVERE, "Check failed", exception);
            Runtime.getRuntime().exit(1);
        }
    }

    /**
     * Print the unknown pairs of a level.
     * 
     * @param out The output.
     * @param resources The resources.
     * @param data The data folder.
     * @param level The level file.
     * @throws IOException If the data folder cannot be listed.
     */
    private static void print(PrintStream out, Resources resources, File data, ResourceKey level) throws IOException
    {
        if (!resources.exists(level))
        {
            out.println(NO_LEVEL + level.path());
            return;
        }
        if (!hasStart(BrushMeasure.load(resources, level)))
        {
            out.println(NO_START + level.path());
        }
        final List<int[]> cells = unknownPairs(resources, data, level);
        out.println(level.path() + ": " + cells.size() + " cells with a pair of tiles never seen");
        for (final int[] cell : cells)
        {
            out.println("  " + cell[0] + " " + cell[1]);
        }
    }

    /**
     * Check a stage file as {@code validate} reads it: the file, then each level it plays.
     * 
     * @param file The stage file.
     * @throws DefinitionException If the file is refused, or a level it plays cannot be read.
     */
    public static void check(DataFile file)
    {
        final StageFile stage = StageFile.read(file.root());
        for (final StageDifficulty difficulty : stage.difficulties())
        {
            final ResourceKey key = stage.getLevel(difficulty);
            if (file.resources().exists(key))
            {
                BrushMeasure.load(file.resources(), key);
            }
        }
    }

    /**
     * Get the levels a stage plays.
     * 
     * @param resources The resources.
     * @param stage The stage file.
     * @return The level files, each once.
     */
    public static List<ResourceKey> levels(Resources resources, ResourceKey stage)
    {
        final StageFile file = StageFile.load(resources, stage);
        final List<ResourceKey> levels = new ArrayList<>();
        for (final StageDifficulty difficulty : file.difficulties())
        {
            final ResourceKey key = file.getLevel(difficulty);
            if (!levels.contains(key))
            {
                levels.add(key);
            }
        }
        return levels;
    }

    /**
     * Tell if a level has an entry, where the play starts.
     * 
     * @param level The level.
     * @return {@code true} if one of its object layers has an entry.
     */
    public static boolean hasStart(Level level)
    {
        return !level.getEntries().isEmpty();
    }

    /**
     * Find the cells of a level whose pair with the cell on their right or above was never seen in the original
     * maps of its tileset, the stage of the level left out.
     * 
     * @param resources The resources.
     * @param data The data folder.
     * @param key The level file.
     * @return The cells, {@code [column, row from the bottom]}, rows first.
     * @throws IOException If the folder cannot be listed.
     */
    public static List<int[]> unknownPairs(Resources resources, File data, ResourceKey key) throws IOException
    {
        final Level level = BrushMeasure.load(resources, key);
        final TileLayer layer = BrushMeasure.ground(level);
        final String stage = BrushMeasure.stageOf(key);
        final List<int[]> cells = new ArrayList<>();
        try (LevelBrush brush = new LevelBrush(resources))
        {
            learnOthers(resources, data, brush, layer, stage);
            final TileAdjacency adjacency = brush.getAdjacency(layer.tileset());
            if (adjacency != null)
            {
                cells.addAll(unknownCells(adjacency, layer));
            }
        }
        return cells;
    }

    /**
     * Find the cells of a layer whose pair was never seen.
     * 
     * @param adjacency The adjacency learnt.
     * @param layer The layer.
     * @return The cells, {@code [column, row from the bottom]}, rows first.
     */
    private static List<int[]> unknownCells(TileAdjacency adjacency, TileLayer layer)
    {
        final List<int[]> cells = new ArrayList<>();
        for (int ty = 0; ty < layer.height(); ty++)
        {
            for (int tx = 0; tx < layer.width(); tx++)
            {
                if (isUnknown(adjacency, layer, tx, ty))
                {
                    cells.add(new int[]
                    {
                        tx, ty
                    });
                }
            }
        }
        return cells;
    }

    /**
     * Learn the reference maps of the tileset of a layer ({@link #isReference(String)}), the stage given left out.
     * 
     * @param resources The resources.
     * @param data The data folder.
     * @param brush The brush.
     * @param layer The layer.
     * @param stage The stage to leave out.
     * @throws IOException If the folder cannot be listed.
     */
    private static void learnOthers(Resources resources, File data, LevelBrush brush, TileLayer layer, String stage)
            throws IOException
    {
        for (final ResourceKey other : originals(data))
        {
            if (!stage.equals(BrushMeasure.stageOf(other)))
            {
                final Level read = BrushMeasure.load(resources, other);
                if (BrushMeasure.ground(read).tileset().equals(layer.tileset()))
                {
                    brush.learn(read);
                }
            }
        }
    }

    /**
     * Tell if the pair of a cell with the cell on its right or above was never seen.
     * 
     * @param adjacency The adjacency learnt.
     * @param layer The layer.
     * @param tx The column.
     * @param ty The row from the bottom.
     * @return {@code true} if one of the pairs was never seen.
     */
    private static boolean isUnknown(TileAdjacency adjacency, TileLayer layer, int tx, int ty)
    {
        final int value = BrushMeasure.valueAt(layer, tx, ty);
        final boolean right = tx + 1 < layer.width()
                              && adjacency.getCount(TileAdjacency.HORIZONTAL,
                                                    value,
                                                    BrushMeasure.valueAt(layer, tx + 1, ty)) == 0;
        final boolean up = ty + 1 < layer.height()
                           && adjacency.getCount(TileAdjacency.VERTICAL,
                                                 value,
                                                 BrushMeasure.valueAt(layer, tx, ty + 1)) == 0;
        return right || up;
    }

    /**
     * List the level files of the original worlds.
     * 
     * @param data The data folder.
     * @return The keys, sorted.
     * @throws IOException If the folder cannot be listed.
     */
    private static List<ResourceKey> originals(File data) throws IOException
    {
        final Path root = data.toPath();
        try (Stream<Path> files = Files.walk(root.resolve(WORLDS)))
        {
            return files.map(file -> root.relativize(file).toString().replace(File.separatorChar, '/'))
                        .filter(StageChecks::isReference)
                        .sorted()
                        .map(ResourceKey::new)
                        .toList();
        }
    }

    /**
     * Tell if a file is a map whose pairs of tiles are a reference: a level of a world of the original, or the
     * catalogue of a tileset drawn for the remake ({@code brush/catalogue.json}), which has no map of the original.
     * 
     * @param path The path from the data folder, with slashes.
     * @return {@code true} for a reference map.
     */
    private static boolean isReference(String path)
    {
        final boolean original = path.startsWith(WORLDS + "/world-") && path.endsWith("/" + LEVEL);
        return original || path.endsWith("/brush/" + CATALOGUE);
    }

    /**
     * Create the checks.
     */
    private StageChecks()
    {
        throw new UnsupportedOperationException();
    }
}
