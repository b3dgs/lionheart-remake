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
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Provenance;
import com.b3dgs.lionheart.convert.picture.HeroFrames.Frame;

/**
 * The pictures of the hero: {@code original/hero} and its table {@code frames.tsv} to the folder {@code hero/}.
 * 
 * <ul>
 * <li>{@code hero.png} and {@code hero.json} ({@code lionengine.sheet}): the body of each picture, in the cell of its
 * number in the table of the pictures, the same cell size and pivot for all, so that the offsets
 * of the table are in the place of the pixels. The pivot is the line of {@code heroY} and 18 pixels right of
 * {@code heroX} (the axis of the mirror). The animations: one per pose, and one per stroke with the duration of each
 * picture;</li>
 * <li>{@code hero-trail.png} and {@code hero-trail.json}: the sword trail of each picture, in the same cells, in the
 * first three colours of the palette: drawn over the body of the same number where the stroke shows its trail. The
 * templates {@code sword-1} to {@code sword-4} give them the colours of each level of the sword;</li>
 * <li>{@code frames.json} ({@code lionheart.hero-frames}): the table of the pictures as it is in the original, and the
 * shift of the mirror to apply looking left;</li>
 * <li>{@code strokes.json} ({@code lionheart.hero-strokes}): the strokes with their steps and trail.</li>
 * </ul>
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
    /** Number of columns of the sheets. */
    static final int COLUMNS = 13;
    /** Separator of a path. */
    private static final String SLASH = "/";
    /** Extension of a picture. */
    private static final String PNG = ".png";
    /** Number of cells of the table of the pictures. */
    private static final int STAGES = 125;
    /** Name of the file of the sheet of the body. */
    private static final String BODY_PNG = FOLDER + PNG;
    /** Name of the file of the sheet of the trail. */
    private static final String TRAIL_PNG = "hero-trail" + PNG;
    /** Name of the file of the sheet of the body. */
    private static final String BODY_JSON = "hero.json";
    /** Name of the file of the sheet of the trail. */
    private static final String TRAIL_JSON = "hero-trail.json";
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
     * Get the size of the cell that holds every picture, the axis of the mirror in the middle.
     * 
     * @param parts The body and the trail of each picture.
     * @return The cell.
     */
    static Cell cell(Iterable<IndexedPicture[]> parts)
    {
        int minX = HeroFrames.CELL;
        int maxX = 0;
        int minY = HeroFrames.CELL;
        int maxY = 0;
        for (final IndexedPicture[] part : parts)
        {
            for (final IndexedPicture picture : part)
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
        }
        final int half = Math.max(HeroFrames.AXIS_X - minX, maxX + 1 - HeroFrames.AXIS_X);
        return new Cell(half * 2, maxY + 1 - minY, HeroFrames.AXIS_X - half, minY);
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
        final Map<Integer, IndexedPicture[]> parts = new LinkedHashMap<>();
        for (final Frame frame : frames.values())
        {
            if (!files.containsKey(frame.file()))
            {
                files.put(frame.file(), IndexedPicture.read(original.resolve(FOLDER + SLASH + frame.file() + PNG)));
            }
            parts.put(frame.stage(), HeroFrames.split(frame, files.get(frame.file())));
        }
        final Cell cell = cell(parts.values());
        final IndexedPicture first = files.values().iterator().next();
        for (final Map.Entry<String, IndexedPicture> file : files.entrySet())
        {
            requireSamePalette(first, file.getValue(), file.getKey());
        }
        final int rows = (STAGES + COLUMNS - 1) / COLUMNS;
        final IndexedPicture body = compose(parts, 0, cell, rows, first);
        write(output, BODY_PNG, body.toPng());
        write(output, TRAIL_PNG, compose(parts, 1, cell, rows, first).toPng());
        write(output,
              BODY_JSON,
              HeroData.sheet(SheetImages.key(FOLDER, BODY_PNG), cell, first.getPalette(), rows, frames));
        write(output,
              TRAIL_JSON,
              HeroData.sheet(SheetImages.key(FOLDER, TRAIL_PNG), cell, first.getPalette(), rows, null));
        write(output, FRAMES_JSON, HeroData.frames(frames, cell));
        write(output, STROKES_JSON, HeroData.strokes(frames));
        write(output, "provenance.json",
                     Provenance.bytes(List.of(BODY_PNG,
                                              TRAIL_PNG,
                                              BODY_JSON,
                                              TRAIL_JSON,
                                              FRAMES_JSON,
                                              STROKES_JSON), Provenance.Origin.ORIGINAL));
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
     * Put the body or the trail of each picture in its cell of a sheet.
     * 
     * @param parts The body and the trail of each picture, by number.
     * @param kind 0 for the bodies, 1 for the trails.
     * @param cell The cell.
     * @param rows The number of rows of the sheet.
     * @param palette The picture that gives the palette.
     * @return The sheet.
     */
    private static IndexedPicture compose(Map<Integer, IndexedPicture[]> parts,
                                          int kind,
                                          Cell cell,
                                          int rows,
                                          IndexedPicture palette)
    {
        final IndexedPicture sheet = new IndexedPicture(COLUMNS * cell.width(),
                                                        rows * cell.height(),
                                                        palette.getPalette(),
                                                        palette.getTransparent());
        for (final Map.Entry<Integer, IndexedPicture[]> part : parts.entrySet())
        {
            final int dx = part.getKey() % COLUMNS * cell.width();
            final int dy = part.getKey() / COLUMNS * cell.height();
            sheet.copy(part.getValue()[kind], cell.shiftX(), cell.shiftY(), cell.width(), cell.height(), dx, dy);
        }
        return sheet;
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
