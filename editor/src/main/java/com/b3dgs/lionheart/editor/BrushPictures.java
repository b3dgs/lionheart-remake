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
                      BrushMeasure.Filled filled,
                      int margin,
                      int zoom,
                      Colors colors,
                      File file)
            throws IOException
    {
        final JsonObject root = new JsonReader().read(resources.readBytes(tileset, MAX_TILESET), tileset.path())
                                                .asObject();
        final int cell = root.get("cellWidth").asInt();
        final int columns = root.get("columns").asInt();
        final PixelBuffer tiles;
        try (InputStream input = resources.open(new ResourceKey(root.get("image").asString())))
        {
            tiles = new PngDecoder().decode(input);
        }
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
        Files.createDirectories(file.getAbsoluteFile().getParentFile().toPath());
        try (OutputStream output = Files.newOutputStream(file.toPath()))
        {
            new PngEncoder().encode(picture, output);
        }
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
