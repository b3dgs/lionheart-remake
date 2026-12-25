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
package com.b3dgs.lionheart.debug;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionheart.theme.ThemeBand;
import com.b3dgs.lionheart.theme.ThemeLayer;
import com.b3dgs.lionheart.theme.ThemeParts;
import com.b3dgs.lionheart.view.Copper;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StagePicture;

/**
 * The layers of the picture of a view: in text, the drawing commands of each layer of the frame from the back to the
 * front, read in the frame drawn; over the picture, a line at the first line of each layer of the theme, of its 2.5D
 * ground and of its water, with the rank, the name, the playfield and the column of the layer.
 */
final class LayersDrawing
{
    /** Colour of the text and of the layers of the first playfield, the one of the tiles. */
    static final int COLOR = 0xFFFFB060;
    /** Colour of the layers of the second playfield, the background. */
    static final int COLOR_BACKGROUND = 0xFF80C0FF;
    /** Colour of the water. */
    static final int COLOR_WATER = 0xFF60FFC0;
    /** Names of the layers of the frame, from the back ({@link StagePicture}). */
    private static final List<String> NAMES = List.of("SKY",
                                                      "LIGHT",
                                                      "BACK",
                                                      "TILES",
                                                      "OBJECTS",
                                                      "HERO",
                                                      "WAVES",
                                                      "FRONT");
    /** Margin of the labels from the side. */
    private static final int MARGIN = 2;

    /** The texts. */
    private final DebugText text;
    /** The shapes. */
    private final Shapes shapes;
    /** A command of the frame, reused. */
    private final RenderCommand command = new RenderCommand();
    /** The commands of each layer of the frame. */
    private final int[] counts = new int[NAMES.size()];
    /** The first line free for a label. */
    private int free;

    /**
     * Create the drawing.
     * 
     * @param text The texts.
     * @param shapes The shapes.
     */
    LayersDrawing(DebugText text, Shapes shapes)
    {
        super();

        this.text = text;
        this.shapes = shapes;
    }

    /**
     * Draw the commands of each layer of a view in text.
     * 
     * @param frame The frame, the view drawn.
     * @param view The view.
     * @param x The left of the lines.
     * @param top The top of the first line.
     * @param width The width of the lines at most.
     * @return The top of the line after the last one.
     */
    int renderCounts(CommandBuffer frame, PlayerView view, int x, int top, int width)
    {
        count(frame, view.getDrawnViewport());
        final StringBuilder line = text.start().append("LAYERS");
        for (int i = 0; i < counts.length; i++)
        {
            line.append(' ').append(NAMES.get(i)).append(':').append(counts[i]);
        }
        return text.drawWrapped(frame, x, top, width, COLOR);
    }

    /**
     * Count the commands of each layer drawn in a viewport.
     * 
     * @param frame The frame.
     * @param viewport The viewport of the picture of the view.
     */
    private void count(CommandBuffer frame, Viewport viewport)
    {
        Arrays.fill(counts, 0);
        // The viewport of an entry starts right of the guard band of the frame.
        final int left = viewport.x() + frame.getGuard();
        final int size = frame.size();
        for (int i = 0; i < size; i++)
        {
            frame.readEntry(i, command);
            final int layer = command.getLayer();
            if (layer >= 0 && layer < counts.length && command.getViewportX() == left)
            {
                counts[layer]++;
            }
        }
    }

    /**
     * Draw the lines of the layers of the theme, the ground and the water.
     * 
     * @param frame The frame, with the viewport of the view.
     * @param view The view.
     * @param copper The lines of its picture, as drawn.
     * @param parts The theme.
     * @param right The column where the labels end, pixels from the left of the view.
     */
    void renderLines(CommandBuffer frame, PlayerView view, Copper copper, ThemeParts parts, int right)
    {
        free = 0;
        final int shift = copper.getShiftY();
        int index = 0;
        if (parts.layers() != null)
        {
            for (final ThemeLayer layer : parts.layers().list())
            {
                if (layer.playfield() != 0)
                {
                    describe(layer, index, copper.getLayersX());
                    renderLine(frame,
                               view,
                               getTop(layer, copper, index) + shift,
                               right,
                               layer.playfield() == ThemeLayer.BACKGROUND ? COLOR_BACKGROUND : COLOR);
                }
                index++;
            }
        }
        if (parts.ground() != null)
        {
            text.start().append("GROUND");
            renderLine(frame, view, copper.getFirst(index) + shift, right, COLOR_BACKGROUND);
        }
        if (parts.water() != null)
        {
            text.start().append("WATER");
            renderLine(frame, view, copper.getWaterLine(), right, COLOR_WATER);
        }
    }

    /**
     * Get the first line of a layer: its bands are stacked upwards from its end.
     * 
     * @param layer The layer.
     * @param copper The lines of the picture.
     * @param index The index of the layer.
     * @return The line of the original.
     */
    static int getTop(ThemeLayer layer, Copper copper, int index)
    {
        if (layer.bands().isEmpty())
        {
            return copper.getFirst(index);
        }
        int top = copper.getEnd(index);
        for (final ThemeBand band : layer.bands())
        {
            top -= band.lines();
        }
        return top;
    }

    /**
     * Write the rank, the name, the playfield and the column of a layer, or the number of its bands.
     * 
     * @param layer The layer.
     * @param index The index of the layer.
     * @param camera The camera of the layers.
     */
    private void describe(ThemeLayer layer, int index, int camera)
    {
        final StringBuilder label = text.start()
                                        .append(index)
                                        .append(' ')
                                        .append(layer.name().toUpperCase(Locale.ROOT))
                                        .append(" P")
                                        .append(layer.playfield());
        if (!layer.bands().isEmpty())
        {
            label.append(" BANDS ").append(layer.bands().size());
        }
        else if (layer.scroll() != null)
        {
            label.append(" X ").append(layer.scroll().position(camera) + layer.scroll().origin());
        }
    }

    /**
     * Draw a line across the view with the text written, at the right under it, or under the label before when they
     * would cover each other. Nothing for a line out of the view; its label only when there is room.
     * 
     * @param frame The frame, with the viewport of the view.
     * @param view The view.
     * @param line The line of the view.
     * @param right The column where the label ends.
     * @param color The colour.
     */
    private void renderLine(CommandBuffer frame, PlayerView view, int line, int right, int color)
    {
        if (line < 0 || line >= view.getHeight())
        {
            return;
        }
        shapes.color(color).fillRectangle(frame, 0.0F, (float) line, (float) view.getWidth(), 1.0F);
        final int y = Math.max(line + MARGIN, free);
        if (y + text.getLineHeight() <= view.getHeight())
        {
            text.cut(right - MARGIN * 2);
            text.draw(frame, (double) right - MARGIN - text.getWidth(), y, color);
            free = y + text.getLineHeight();
        }
    }
}
