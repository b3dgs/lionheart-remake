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

import java.util.Locale;

import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.debug.drawing.LevelMarkersDrawing;
import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelEntry;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;

/**
 * The start, the checkpoints with their place of restart and the exits of the level played, drawn by
 * {@link LevelMarkersDrawing}. Their names are written here, kept inside the view: the engine writes the whole path of
 * the level of an exit, wider than the view of the original.
 */
final class MarkersDrawing
{
    /** Margin of a name from its marker. */
    private static final int MARGIN = 2;

    /** The texts. */
    private final DebugText text;
    /** The shapes. */
    private final Shapes shapes;
    /** The font. */
    private final BitmapFont font;
    /** The level drawn, {@code null} until drawn. */
    private Level level;
    /** The drawing of its markers. */
    private LevelMarkersDrawing markers;

    /**
     * Create the drawing.
     * 
     * @param text The texts.
     * @param shapes The shapes.
     * @param font The font.
     */
    MarkersDrawing(DebugText text, Shapes shapes, BitmapFont font)
    {
        super();

        this.text = text;
        this.shapes = shapes;
        this.font = font;
    }

    /**
     * Get the name of the level an exit leads to: the folder of its file.
     * 
     * @param path The path of the level file.
     * @return The name, in capitals.
     */
    static String getName(String path)
    {
        final int end = path.lastIndexOf('/');
        final String folder = end < 0 ? path : path.substring(path.lastIndexOf('/', end - 1) + 1, end);
        return folder.toUpperCase(Locale.ROOT);
    }

    /**
     * Draw the markers in a view.
     * 
     * @param frame The frame, with the viewport of the view.
     * @param played The level played.
     * @param view What the view shows.
     * @param width The width of the view, pixels.
     * @param height The height of the view, pixels.
     */
    void render(CommandBuffer frame, Level played, CameraView view, int width, int height)
    {
        if (!played.equals(level))
        {
            level = played;
            markers = new LevelMarkersDrawing(level, shapes, font);
            markers.setFamilies(LevelMarkersDrawing.ALL & ~LevelMarkersDrawing.NAMES);
        }
        markers.draw(frame, view, width, height, 1.0);
        for (final LevelEntry entry : level.getEntries())
        {
            text.start().append(entry.name().toUpperCase(Locale.ROOT));
            final double x = view.toScreenX(entry.x());
            final double y = view.toScreenY(entry.y());
            if (isSeen(x, y, 0.0, 0.0, width, height))
            {
                renderName(frame, x, y, width, height, LevelMarkersDrawing.DEFAULT_ENTRIES);
            }
        }
        for (final LevelCheckpoint checkpoint : level.getCheckpoints())
        {
            text.start().append(checkpoint.name().toUpperCase(Locale.ROOT)).append(" #").append(checkpoint.order());
            renderArea(frame, view, checkpoint.area(), width, height, LevelMarkersDrawing.DEFAULT_CHECKPOINTS);
        }
        for (final LevelExit exit : level.getExits())
        {
            text.start()
                .append(exit.name().toUpperCase(Locale.ROOT))
                .append(" > ")
                .append(getName(exit.level().path()));
            renderArea(frame, view, exit.area(), width, height, LevelMarkersDrawing.DEFAULT_EXITS);
        }
    }

    /**
     * Draw the name written at an area, if the view shows a part of it.
     * 
     * @param frame The frame.
     * @param view What the view shows.
     * @param area The area.
     * @param width The width of the view.
     * @param height The height of the view.
     * @param color The colour.
     */
    private void renderArea(CommandBuffer frame, CameraView view, LevelArea area, int width, int height, int color)
    {
        final double x = view.toScreenX(area.x());
        final double y = view.toScreenY(area.y() + area.height());
        if (isSeen(x, y, area.width() * view.getScale(), area.height() * view.getScale(), width, height))
        {
            renderName(frame, x, y, width, height, color);
        }
    }

    /**
     * Tell if the view shows a part of a rectangle.
     * 
     * @param x The left of the rectangle, pixels of the view.
     * @param y Its top.
     * @param rectangleWidth Its width.
     * @param rectangleHeight Its height.
     * @param width The width of the view.
     * @param height The height of the view.
     * @return {@code true} if it does.
     */
    private static boolean isSeen(double x,
                                  double y,
                                  double rectangleWidth,
                                  double rectangleHeight,
                                  int width,
                                  int height)
    {
        return x < width && x + rectangleWidth >= 0.0 && y < height && y + rectangleHeight >= 0.0;
    }

    /**
     * Draw the name written beside a place, moved inside the view.
     * 
     * @param frame The frame.
     * @param x The place, pixels of the view.
     * @param y The place, pixels of the view.
     * @param width The width of the view.
     * @param height The height of the view.
     * @param color The colour.
     */
    private void renderName(CommandBuffer frame, double x, double y, int width, int height, int color)
    {
        text.cut(width);
        final double right = (double) width - text.getWidth();
        final double bottom = (double) height - text.getLineHeight();
        text.draw(frame,
                  Math.rint(Math.clamp(x + MARGIN, 0.0, right)),
                  Math.rint(Math.clamp(y + MARGIN, 0.0, bottom)),
                  color);
    }
}
