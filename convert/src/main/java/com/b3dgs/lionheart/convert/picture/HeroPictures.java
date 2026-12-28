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

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Provenance;
import com.b3dgs.lionheart.convert.picture.HeroFrames.Frame;

/**
 * The pictures of the hero: {@code original/hero} and its table {@code frames.tsv} to the folder {@code hero/}.
 * 
 * <ul>
 * <li>{@code hero.png} and {@code hero.json} ({@code lionengine.sheet}): the body of each picture of the hero on the
 * ground, in the air or on a mount; {@code hero-hang.png} and {@code hero-hang.json}: the body of each picture where he
 * hangs or climbs ({@link #HANGING}), much lower than the others under the line of {@code heroY}. A sheet of both would
 * be over {@value SheetGrid#MAX_SIZE} pixels high. The animations of each: one per pose, and one per stroke with the
 * duration of each picture;</li>
 * <li>{@code hero-trail.png} and {@code hero-trail.json}: the sword trail of each picture that has one, in the
 * first three colours of the palette: drawn over the body of the same picture where the stroke shows its trail. The
 * templates {@code sword-1} to {@code sword-4} give them the colours of each level of the sword;</li>
 * <li>{@code frames.json} ({@code lionheart.hero-frames}): the table of the pictures as it is in the original, the
 * shift of the mirror to apply looking left, and the sheet and the cell of each body and of each trail;</li>
 * <li>{@code strokes.json} ({@code lionheart.hero-strokes}): the strokes with their steps and trail.</li>
 * </ul>
 * 
 * <p>
 * The cell of a sheet is as small as its pictures allow, and holds the same place of the original for all of them, its
 * pivot being the line of {@code heroY} and 18 pixels right of {@code heroX} (the axis of the mirror): the offsets of
 * the table are in the place of the pixels. The cells are in the order of the table, without any for its numbers that
 * have no picture, arranged by {@link SheetGrid}.
 * </p>
 * 
 * <p>
 * The picture files of the original hold the body and its trail drawn together: the pixels of the first three colours
 * inside a box of the trail table are the trail, every other pixel is the body. The body hidden under a trail is not in
 * the original files, its pixels stay transparent.
 * </p>
 */
public final class HeroPictures
{
    /** Folder of the files. */
    public static final String FOLDER = "hero";
    /** Separator of a path. */
    private static final String SLASH = "/";
    /** Extension of a picture. */
    private static final String PNG = ".png";
    /** Extension of a sheet. */
    private static final String JSON = ".json";
    /** Name of the sheet of the bodies. */
    private static final String BODY = FOLDER;
    /** Name of the sheet of the bodies that hang. */
    private static final String HANG = "hero-hang";
    /** Name of the sheet of the trails. */
    private static final String TRAIL = "hero-trail";
    /** Files of the original whose pictures hang under the line of {@code heroY}. */
    private static final Set<String> HANGING = Set.of("handling",
                                                       "swinging",
                                                       "klettern",
                                                       "attack_hangen",
                                                       "attack_edge");
    /** Name of the file of the table of the pictures. */
    private static final String FRAMES_JSON = "frames.json";
    /** Name of the file of the strokes. */
    private static final String STROKES_JSON = "strokes.json";

    /**
     * Create the helper, never used.
     */
    private HeroPictures()
    {
        super();
    }

    /**
     * Get the smallest cell that holds some pictures.
     * 
     * @param pictures The pictures, each in a cell of the original.
     * @return The cell.
     */
    static Cell cell(Iterable<IndexedPicture> pictures)
    {
        int minX = HeroFrames.CELL;
        int maxX = 0;
        int minY = HeroFrames.CELL;
        int maxY = 0;
        for (final IndexedPicture picture : pictures)
        {
            final IndexedPicture.Bounds bounds = picture.bounds();
            if (bounds != null)
            {
                minX = Math.min(minX, bounds.minX());
                maxX = Math.max(maxX, bounds.maxX());
                minY = Math.min(minY, bounds.minY());
                maxY = Math.max(maxY, bounds.maxY());
            }
        }
        return new Cell(maxX + 1 - minX, maxY + 1 - minY, minX, minY);
    }

    /**
     * Convert the hero.
     * 
     * @param original The folder {@code original}.
     * @param output The output.
     * @throws IOException If a file cannot be read or written.
     */
    public static void convert(Path original, Output output) throws IOException
    {
        final Map<Integer, Frame> frames = HeroFrames.read(original);
        final Map<String, IndexedPicture> files = new LinkedHashMap<>();
        final Map<Integer, IndexedPicture> grounds = new LinkedHashMap<>();
        final Map<Integer, IndexedPicture> hangs = new LinkedHashMap<>();
        final Map<Integer, IndexedPicture> trails = new LinkedHashMap<>();
        for (final Frame frame : frames.values())
        {
            if (!files.containsKey(frame.file()))
            {
                files.put(frame.file(), IndexedPicture.read(original.resolve(FOLDER + SLASH + frame.file() + PNG)));
            }
            final IndexedPicture[] parts = HeroFrames.split(frame, files.get(frame.file()));
            (HANGING.contains(frame.file()) ? hangs : grounds).put(frame.stage(), parts[0]);
            if (parts[1].bounds() != null)
            {
                trails.put(frame.stage(), parts[1]);
            }
        }
        final IndexedPicture first = files.values().iterator().next();
        for (final Map.Entry<String, IndexedPicture> file : files.entrySet())
        {
            requireSamePalette(first, file.getValue(), file.getKey());
        }
        final List<Sheet> bodies = List.of(Sheet.of(BODY, grounds), Sheet.of(HANG, hangs));
        final Sheet trail = Sheet.of(TRAIL, trails);
        final List<String> names = new ArrayList<>();
        for (final Sheet sheet : bodies)
        {
            write(output, sheet, frames, names);
        }
        write(output, trail, null, names);
        write(output, FRAMES_JSON, HeroData.frames(frames, bodies, trail));
        write(output, STROKES_JSON, HeroData.strokes(frames));
        names.add(FRAMES_JSON);
        names.add(STROKES_JSON);
        write(output, "provenance.json", Provenance.bytes(names, Provenance.Origin.ORIGINAL));
    }

    /**
     * Write a sheet: its picture and its data file.
     * 
     * @param output The output.
     * @param sheet The sheet.
     * @param frames The table of the pictures, {@code null} for a sheet without animations.
     * @param names The names of the files, filled.
     * @throws IOException If a file cannot be written.
     */
    private static void write(Output output, Sheet sheet, Map<Integer, Frame> frames, List<String> names)
            throws IOException
    {
        final IndexedPicture picture = sheet.draw();
        final String image = sheet.name() + PNG;
        write(output, image, picture.toPng());
        names.add(image);
        write(output,
              sheet.name() + JSON,
              HeroData.sheet(SheetImages.key(FOLDER, image), sheet, picture.getPalette(), frames));
        names.add(sheet.name() + JSON);
    }

    /**
     * Check that a file has the palette of the first one: the indexes of the pixels of all files are copied into the
     * same sheets, under one palette.
     * 
     * @param first The first file.
     * @param picture The file.
     * @param name The name of the file.
     * @throws IllegalArgumentException If its palette or its transparent index differs.
     */
    static void requireSamePalette(IndexedPicture first, IndexedPicture picture, String name)
    {
        if (!Arrays.equals(first.getPalette(), picture.getPalette())
            || first.getTransparent() != picture.getTransparent())
        {
            throw new IllegalArgumentException("Palette of " + name + " differs from the one of the first file");
        }
    }

    /**
     * Write a file of the folder.
     * 
     * @param output The output.
     * @param name The name of the file.
     * @param bytes The content.
     * @throws IOException If the file cannot be written.
     */
    private static void write(Output output, String name, byte[] bytes) throws IOException
    {
        output.write(FOLDER + SLASH + name, bytes);
    }

    /**
     * A sheet of the hero.
     * 
     * @param name The name of its files, without extension.
     * @param pictures The picture of each cell, in a cell of the original, by number in the table, in cell order.
     * @param cell The cell.
     * @param grid The grid of the cells.
     */
    record Sheet(String name, Map<Integer, IndexedPicture> pictures, Cell cell, SheetGrid grid)
    {
        /**
         * Create a sheet with the smallest cell and grid.
         * 
         * @param name The name of its files, without extension.
         * @param pictures The pictures, by number in the table, in cell order.
         * @return The sheet.
         */
        static Sheet of(String name, Map<Integer, IndexedPicture> pictures)
        {
            final Cell cell = HeroPictures.cell(pictures.values());
            return new Sheet(name, pictures, cell, SheetGrid.of(pictures.size(), cell.width(), cell.height()));
        }

        /**
         * Get the cell of a picture.
         * 
         * @param picture The number of the picture in the table.
         * @return The number of the cell, -1 if the sheet does not have the picture.
         */
        int getCell(int picture)
        {
            return List.copyOf(pictures.keySet()).indexOf(Integer.valueOf(picture));
        }

        /**
         * Put each picture in its cell.
         * 
         * @return The picture of the sheet.
         */
        private IndexedPicture draw()
        {
            final IndexedPicture first = pictures.values().iterator().next();
            final IndexedPicture sheet = new IndexedPicture(grid.columns() * cell.width(),
                                                            grid.rows() * cell.height(),
                                                            first.getPalette(),
                                                            first.getTransparent());
            int i = 0;
            for (final IndexedPicture picture : pictures.values())
            {
                sheet.copy(picture,
                           cell.shiftX(),
                           cell.shiftY(),
                           cell.width(),
                           cell.height(),
                           i % grid.columns() * cell.width(),
                           i / grid.columns() * cell.height());
                i++;
            }
            return sheet;
        }
    }

    /**
     * The size and place of a cell of the sheets.
     * 
     * @param width The width.
     * @param height The height.
     * @param shiftX The column of the original cell that is the first column of the cell.
     * @param shiftY The row of the original cell that is the first row of the cell.
     */
    record Cell(int width, int height, int shiftX, int shiftY)
    {
        /**
         * Get the pivot column.
         * 
         * @return The column of the axis of the mirror in the cell.
         */
        int pivotX()
        {
            return HeroFrames.AXIS_X - shiftX;
        }

        /**
         * Get the pivot row.
         * 
         * @return The row of the line of {@code heroY} in the cell.
         */
        int pivotY()
        {
            return HeroFrames.BASE_Y - shiftY;
        }
    }
}
