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
package com.b3dgs.lionheart.convert.level;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/**
 * The maps of the original read, and the usual collision of each tileset learnt from them.
 * 
 * @param maps The maps by stage and version, the key is {@code stage + "/0"} or {@code stage + "/1"} for the hard
 *            map; a stage with one version for every difficulty has no hard map.
 * @param tilesets The usual collision of each tileset, by tileset name.
 */
public record Material(Map<String, OriginalMap> maps, Map<String, Tilesets> tilesets)
{
    /** Separator of a stage and its version. */
    private static final String SLASH = "/";
    /** Column of the width of the map in {@code stages.tsv}. */
    private static final int COLUMN_WIDTH = 5;
    /** Column of the height of the map in {@code stages.tsv}. */
    private static final int COLUMN_HEIGHT = 6;
    /** Size of a tile, in pixels. */
    private static final int TILE = 16;

    /**
     * Read the maps of every stage and learn the tilesets. A hard map the same as the normal one counts once.
     * 
     * @param original The folder of the original.
     * @return The material.
     * @throws IOException If a file cannot be read.
     */
    public static Material read(Path original) throws IOException
    {
        final Map<String, int[]> sizes = readSizes(original);
        final Map<String, OriginalMap> maps = new HashMap<>();
        final Map<String, List<OriginalMap>> sets = new TreeMap<>();
        for (final Stage stage : Stage.ALL)
        {
            final OriginalMap normal = readMap(original, stage, false, sizes);
            maps.put(stage.id() + SLASH + 0, normal);
            final List<OriginalMap> set = sets.computeIfAbsent(stage.tileset(), key -> new ArrayList<>());
            set.add(normal);
            if (stage.hard() != Stage.Hard.NONE)
            {
                final OriginalMap hard = readMap(original, stage, true, sizes);
                maps.put(stage.id() + SLASH + 1, hard);
                if (!hard.sameCells(normal))
                {
                    set.add(hard);
                }
            }
        }
        final Map<String, Tilesets> tilesets = new HashMap<>();
        for (final Map.Entry<String, List<OriginalMap>> set : sets.entrySet())
        {
            tilesets.put(set.getKey(), new Tilesets(set.getValue(), readCells(original, set.getKey())));
        }
        return new Material(maps, tilesets);
    }

    /**
     * Read the cells of the picture of a tileset, from the size in its header.
     * 
     * @param original The folder of the original.
     * @param tileset The name of the tileset.
     * @return The cells of the picture, {@value #TILE} pixels square.
     * @throws IOException If the picture cannot be read.
     */
    private static int readCells(Path original, String tileset) throws IOException
    {
        final Path file = original.resolve("tiles").resolve(tileset + ".png");
        try (ImageInputStream input = ImageIO.createImageInputStream(file.toFile()))
        {
            final Iterator<ImageReader> readers = input == null ? null : ImageIO.getImageReaders(input);
            if (readers == null || !readers.hasNext())
            {
                throw new IOException("Not a picture: " + file);
            }
            final ImageReader reader = readers.next();
            try
            {
                reader.setInput(input);
                return reader.getWidth(0) / TILE * (reader.getHeight(0) / TILE);
            }
            finally
            {
                reader.dispose();
            }
        }
    }

    /**
     * Read the sizes of the maps.
     * 
     * @param original The folder of the original.
     * @return The width and height by stage and hard flag, {@code stage/hard}.
     * @throws IOException If the file cannot be read.
     */
    private static Map<String, int[]> readSizes(Path original) throws IOException
    {
        final Map<String, int[]> sizes = new HashMap<>();
        final List<String> lines = Files.readAllLines(original.resolve("stages.tsv"));
        for (final String line : lines.subList(1, lines.size()))
        {
            final String[] cells = line.split("\t", -1);
            sizes.put(cells[0] + SLASH + cells[1],
                      new int[]{Integer.parseInt(cells[COLUMN_WIDTH]), Integer.parseInt(cells[COLUMN_HEIGHT])});
        }
        return sizes;
    }

    /**
     * Read the map of a stage.
     * 
     * @param original The folder of the original.
     * @param stage The stage.
     * @param hard {@code true} for the hard map.
     * @param sizes The sizes.
     * @return The map.
     * @throws IOException If the file cannot be read.
     */
    private static OriginalMap readMap(Path original, Stage stage, boolean hard, Map<String, int[]> sizes)
            throws IOException
    {
        final int[] size = sizes.get(stage.id() + SLASH + (hard ? 1 : 0));
        if (size == null)
        {
            throw new IOException("No size for " + stage.id() + " in stages.tsv");
        }
        final Path file = original.resolve("levels").resolve(stage.getMapFile(hard));
        return OriginalMap.read(file, size[0], size[1]);
    }
}
