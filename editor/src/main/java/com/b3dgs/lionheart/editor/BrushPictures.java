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
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.graphics.PngEncoder;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.tilemap.TileClasses;

/**
 * The pictures of the measure of the brush ({@link BrushMeasure}): an area of a map with cells around it, before on
 * the left and after on the right, its frame drawn and the cells without a solution framed in red. Tiles without
 * orientation only, as the converted maps hold them.
 */
final class BrushPictures
{
    /** Opaque alpha. */
    private static final int OPAQUE = 0xFF000000;
    /** Most bytes of a tileset file. */
    private static final int MAX_TILESET = 1 << 20;
    /** Field of the width of a cell. */
    private static final String CELL_WIDTH = "cellWidth";
    /** Field of the columns of the picture. */
    private static final String COLUMNS = "columns";

    /**
     * Write two grids of values side by side, the cells reported framed in the reported colour, the cells joined framed
     * in the area colour under them (batch F6, the line tool; the cells joined by edges only, batch F9).
     * 
     * @param resources The resources.
     * @param tileset The tileset of the values.
     * @param width The width of the grids.
     * @param zoom The zoom.
     * @param halves The two grids, left then right, of the same size.
     * @param colors The colours.
     * @param file The picture written.
     * @throws IOException If the tileset cannot be read or the picture written.
     */
    static void writePair(Resources resources,
                          ResourceKey tileset,
                          int width,
                          int zoom,
                          List<Half> halves,
                          Colors colors,
                          File file)
            throws IOException
    {
        final Sheet sheet = sheet(resources, tileset);
        final int cell = sheet.cell();
        final int columns = sheet.columns();
        final PixelBuffer tiles = sheet.tiles();
        final int height = halves.get(0).values().length / width;
        final int half = width * cell * zoom;
        final PixelBuffer picture = new PixelBuffer(half * 2 + colors.gapWidth(), height * cell * zoom);
        for (int x = half; x < half + colors.gapWidth(); x++)
        {
            for (int y = 0; y < picture.getHeight(); y++)
            {
                picture.setPixel(x, y, colors.gap());
            }
        }
        final Frame frame = new Frame(0, height, cell, zoom);
        for (int side = 0; side < halves.size(); side++)
        {
            final Half grid = halves.get(side);
            final int offset = side * (half + colors.gapWidth());
            for (int index = 0; index < grid.values().length; index++)
            {
                drawTile(picture, tiles, columns, frame, index % width, index / width, offset, grid.values()[index]);
            }
            frameCells(picture, frame, grid.joined(), width, offset, colors.area());
            frameCells(picture, frame, grid.reported(), width, offset, colors.reported());
        }
        encode(picture, file);
    }

    /**
     * Frame the cells flagged of a grid.
     * 
     * @param picture The picture drawn.
     * @param frame The frame of the cells.
     * @param flags The flag of each cell.
     * @param width The width of the grid.
     * @param offset The horizontal offset of the grid, in pixels.
     * @param color The colour of the frames.
     */
    private static void frameCells(PixelBuffer picture, Frame frame, boolean[] flags, int width, int offset, int color)
    {
        for (int index = 0; index < flags.length; index++)
        {
            if (flags[index])
            {
                frame.box(picture, offset, index % width, index / width, 1, 1, color);
            }
        }
    }

    /**
     * Read the picture of a tileset and its grid (batch F9, the edges of the tiles).
     * 
     * @param resources The resources.
     * @param tileset The tileset.
     * @return The picture and its grid.
     * @throws IOException If the tileset or its picture cannot be read.
     */
    static Sheet sheet(Resources resources, ResourceKey tileset) throws IOException
    {
        final JsonObject root = new JsonReader().read(resources.readBytes(tileset, MAX_TILESET), tileset.path())
                                                .asObject();
        return new Sheet(decode(resources, root), root.get(CELL_WIDTH).asInt(), root.get(COLUMNS).asInt());
    }

    /**
     * Decode the picture of a tileset.
     * 
     * @param resources The resources.
     * @param root The tileset file.
     * @return The picture.
     * @throws IOException If it cannot be read.
     */
    private static PixelBuffer decode(Resources resources, JsonObject root) throws IOException
    {
        try (InputStream input = resources.open(new ResourceKey(root.get("image").asString())))
        {
            return new PngDecoder().decode(input);
        }
    }

    /**
     * Encode a picture to a file, its folder created.
     * 
     * @param picture The picture.
     * @param file The file.
     * @throws IOException If it cannot be written.
     */
    private static void encode(PixelBuffer picture, File file) throws IOException
    {
        Files.createDirectories(file.getAbsoluteFile().getParentFile().toPath());
        try (OutputStream output = Files.newOutputStream(file.toPath()))
        {
            new PngEncoder().encode(picture, output);
        }
    }

    /**
     * Write the picture of an area filled.
     * 
     * @param resources The resources.
     * @param tileset The tileset of the layer.
     * @param filled The area filled.
     * @param margin The cells drawn around the area.
     * @param zoom The zoom of the picture.
     * @param colors The colours of the frames.
     * @param file The picture.
     * @throws IOException If the tileset cannot be read or the picture written.
     */
    static void write(Resources resources,
                      ResourceKey tileset,
                      FilledArea filled,
                      int margin,
                      int zoom,
                      Colors colors,
                      File file)
            throws IOException
    {
        final JsonObject root = new JsonReader().read(resources.readBytes(tileset, MAX_TILESET), tileset.path())
                                                .asObject();
        final int cell = root.get(CELL_WIDTH).asInt();
        final int columns = root.get(COLUMNS).asInt();
        final PixelBuffer tiles = decode(resources, root);
        final BrushMeasure.Area area = filled.area();
        final int left = Math.max(0, area.tx() - margin);
        final int right = Math.min(filled.width(), area.tx() + BrushMeasure.AREA_WIDTH + margin);
        final int bottom = Math.max(0, area.ty() - margin);
        final int top = Math.min(filled.height(), area.ty() + BrushMeasure.AREA_HEIGHT + margin);
        final int half = (right - left) * cell * zoom;
        final int height = (top - bottom) * cell * zoom;
        final PixelBuffer picture = new PixelBuffer(half * 2 + colors.gapWidth(), height);
        for (int x = half; x < half + colors.gapWidth(); x++)
        {
            for (int y = 0; y < height; y++)
            {
                picture.setPixel(x, y, colors.gap());
            }
        }
        final Frame frame = new Frame(left, top, cell, zoom);
        for (int ty = bottom; ty < top; ty++)
        {
            for (int tx = left; tx < right; tx++)
            {
                final int index = ty * filled.width() + tx;
                drawTile(picture, tiles, columns, frame, tx, ty, 0, filled.before()[index]);
                drawTile(picture, tiles, columns, frame, tx, ty, half + colors.gapWidth(), filled.after()[index]);
                if (filled.reported()[index])
                {
                    frame.box(picture, half + colors.gapWidth(), tx, ty, 1, 1, colors.reported());
                }
            }
        }
        frame.box(picture,
                  0,
                  area.tx(),
                  area.ty() + BrushMeasure.AREA_HEIGHT - 1,
                  BrushMeasure.AREA_WIDTH,
                  BrushMeasure.AREA_HEIGHT,
                  colors.area());
        frame.box(picture,
                  half + colors.gapWidth(),
                  area.tx(),
                  area.ty() + BrushMeasure.AREA_HEIGHT - 1,
                  BrushMeasure.AREA_WIDTH,
                  BrushMeasure.AREA_HEIGHT,
                  colors.area());
        encode(picture, file);
    }

    /**
     * Draw a tile of the layer.
     * 
     * @param picture The picture.
     * @param tiles The image of the tileset.
     * @param columns The columns of the tileset.
     * @param frame The frame of the picture.
     * @param tx The column of the cell.
     * @param ty The row of the cell from the bottom.
     * @param offset The left of the half of the picture.
     * @param value The value of the cell.
     */
    private static void drawTile(PixelBuffer picture,
                                 PixelBuffer tiles,
                                 int columns,
                                 Frame frame,
                                 int tx,
                                 int ty,
                                 int offset,
                                 int value)
    {
        if (value == TileClasses.EMPTY_VALUE)
        {
            return;
        }
        final int tile = TileClasses.tileOf(value);
        final int sourceX = tile % columns * frame.cell();
        final int sourceY = tile / columns * frame.cell();
        final int x = offset + (tx - frame.left()) * frame.cell() * frame.zoom();
        final int y = (frame.top() - 1 - ty) * frame.cell() * frame.zoom();
        for (int py = 0; py < frame.cell() * frame.zoom(); py++)
        {
            for (int px = 0; px < frame.cell() * frame.zoom(); px++)
            {
                final int argb = tiles.getPixel(sourceX + px / frame.zoom(), sourceY + py / frame.zoom());
                picture.setPixel(x + px, y + py, argb | OPAQUE);
            }
        }
    }

    /**
     * Create the pictures.
     */
    private BrushPictures()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * The colours of a picture.
     * 
     * @param area The frame of the area.
     * @param reported The frame of a cell without a solution.
     * @param gap The colour between the two halves.
     * @param gapWidth The pixels between the two halves.
     */
    record Colors(int area, int reported, int gap, int gapWidth)
    {
        // Value.
    }

    /**
     * A tileset picture and its grid.
     * 
     * @param tiles The picture.
     * @param cell The size of a cell in pixels.
     * @param columns The cells in a row of the picture.
     */
    record Sheet(PixelBuffer tiles, int cell, int columns)
    {
        // Value.
    }

    /**
     * A grid of values drawn, rows from the bottom.
     * 
     * @param values The values.
     * @param reported The cells framed as reported.
     * @param joined The cells framed as joined (by edges only, batch F9), under the reported ones.
     */
    record Half(int[] values, boolean[] reported, boolean[] joined)
    {
        @Override
        public boolean equals(Object object)
        {
            return object instanceof Half(int[] otherValues, boolean[] otherReported, boolean[] otherJoined)
                   && Arrays.equals(values, otherValues)
                   && Arrays.equals(reported, otherReported)
                   && Arrays.equals(joined, otherJoined);
        }

        @Override
        public int hashCode()
        {
            return (31 * Arrays.hashCode(values) + Arrays.hashCode(reported)) * 31 + Arrays.hashCode(joined);
        }

        @Override
        public String toString()
        {
            return "Half[values="
                   + Arrays.toString(values)
                   + ", reported="
                   + Arrays.toString(reported)
                   + ", joined="
                   + Arrays.toString(joined)
                   + "]";
        }
    }

    /**
     * The frame of a picture: the cells drawn and their size.
     * 
     * @param left The left column.
     * @param top The row above the top one, from the bottom.
     * @param cell The size of a cell in pixels of the tileset.
     * @param zoom The zoom.
     */
    private record Frame(int left, int top, int cell, int zoom)
    {
        /**
         * Draw the frame of cells.
         * 
         * @param picture The picture.
         * @param offset The left of the half of the picture.
         * @param tx The left column.
         * @param ty The top row, from the bottom.
         * @param width The columns.
         * @param height The rows.
         * @param argb The colour.
         */
        void box(PixelBuffer picture, int offset, int tx, int ty, int width, int height, int argb)
        {
            final int size = cell * zoom;
            final int x0 = offset + (tx - left) * size;
            final int y0 = (top - 1 - ty) * size;
            final int x1 = x0 + width * size - 1;
            final int y1 = y0 + height * size - 1;
            for (int x = x0; x <= x1; x++)
            {
                set(picture, x, y0, argb);
                set(picture, x, y1, argb);
            }
            for (int y = y0; y <= y1; y++)
            {
                set(picture, x0, y, argb);
                set(picture, x1, y, argb);
            }
        }

        /**
         * Set a pixel inside the picture.
         * 
         * @param picture The picture.
         * @param x The column.
         * @param y The row.
         * @param argb The colour.
         */
        private static void set(PixelBuffer picture, int x, int y, int argb)
        {
            if (x >= 0 && y >= 0 && x < picture.getWidth() && y < picture.getHeight())
            {
                picture.setPixel(x, y, argb);
            }
        }
    }
}
