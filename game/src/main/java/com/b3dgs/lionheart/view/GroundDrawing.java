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
package com.b3dgs.lionheart.view;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.theme.ThemeGround;
import com.b3dgs.lionheart.theme.ThemeParts;

/**
 * The drawing of the 2.5D ground of the second playfield in the view of a player (docs/reference/specs/copper.md,
 * "Marsh and lava").
 */
final class GroundDrawing
{
    /** The ground of the theme. */
    private final ThemeGround theme;
    /** Picture of the ground. */
    private final IndexedPicture ground;
    /** Index of the ground in the lines of the picture: after the layers. */
    private final int index;
    /** The view. */
    private final PlayerView view;
    /** The lines of the picture. */
    private final Copper copper;
    /** Line palette of the second playfield. */
    private final int palette;
    /** Tell if the ground goes on after its last line of the original. */
    private final boolean continued;
    /** The opacity of the ground drawn. */
    private float opacity = 1.0F;

    /**
     * Create the drawing of the ground.
     * 
     * @param parts The parts of the theme, with a ground.
     * @param ground The picture of the ground.
     * @param view The view of the player.
     * @param copper The lines of the picture.
     * @param palette The line palette of the second playfield.
     * @param continued {@code true} to go on after the last line of the original.
     */
    GroundDrawing(ThemeParts parts,
                  IndexedPicture ground,
                  PlayerView view,
                  Copper copper,
                  int palette,
                  boolean continued)
    {
        super();

        theme = parts.ground();
        index = parts.layers() == null ? 0 : parts.layers().list().size();
        this.ground = ground;
        this.view = view;
        this.copper = copper;
        this.palette = palette;
        this.continued = continued;
    }

    /**
     * Draw the 2.5D ground: each line moved by its own period (copper.md, "Marsh and lava").
     * 
     * @param commands The buffer.
     * @param end The line of the view where the second playfield stops.
     * @param shown The opacity, 1 for the ground of the only theme shown.
     */
    void render(CommandBuffer commands, int end, float shown)
    {
        opacity = shown;
        final int first = copper.getFirst(index) + copper.getShiftY();
        final int last = continued ? end : Math.min(end, copper.getEnd(index) + copper.getShiftY());
        final int d = theme.scroll().position(copper.getLayersX());
        final int width = ground.width();
        for (int line = Math.max(0, first); line < last; line++)
        {
            final int n = line - first;
            final int x = theme.period(n) * d / theme.divisor() + theme.scroll().origin();
            final int repeat = getGroundRepeat(theme.period(n), width);
            renderGroundLine(commands, x, repeat, Math.min(n, ground.height() - 1), line);
        }
    }

    /**
     * Get the columns after which a line of the 2.5D ground repeats: {@code period[n] / 2} (copper.md, "Marsh and
     * lava": "The picture repeats every period[n] / 2 pixels on the line n"), at least 1 and at most the width of the
     * picture.
     * 
     * @param period The period of the line, {@code period[n]}.
     * @param width The width of the picture.
     * @return The columns of the repetition.
     */
    static int getGroundRepeat(int period, int width)
    {
        return Math.clamp(period / 2, 1, Math.max(1, width));
    }

    /**
     * Get the column of a line of the 2.5D ground shown at the column 0 of the view. The original shows the column
     * {@code x} at its column 0 and never reads left of the picture; a wider view starts {@code shiftX} columns left of
     * it, which is the same picture one or more repetitions of the line further right.
     * 
     * @param x The column of the picture at the column 0 of the picture of the original.
     * @param shiftX The columns of the view left of the picture of the original.
     * @param repeat The columns after which the line repeats ({@link #getGroundRepeat(int, int)}).
     * @return The column of the picture, {@code x - shiftX} when it is not negative.
     */
    static int getGroundStart(int x, int shiftX, int repeat)
    {
        final int start = x - shiftX;
        return start >= 0 ? start : Math.floorMod(start, repeat);
    }

    /**
     * Draw one line of the 2.5D ground across the view. The columns of the picture of the original are drawn from
     * {@code x}, as the original does; the columns of a wider view left of them come from one or more repetitions of
     * the line further right ({@link #getGroundStart(int, int, int)}); after the last column of the picture, the line
     * goes on from the column one or more repetitions back.
     * 
     * @param commands The buffer.
     * @param x The column of the picture at the column 0 of the picture of the original.
     * @param repeat The columns after which the line repeats ({@link #getGroundRepeat(int, int)}).
     * @param row The row of the picture.
     * @param line The line of the view.
     */
    private void renderGroundLine(CommandBuffer commands, int x, int repeat, int row, int line)
    {
        final int width = view.getDrawnWidth();
        final int pictureWidth = ground.width();
        final int shiftX = copper.getShiftX() + view.getGuardLeft();
        final int start = x - shiftX;
        int column = 0;
        int source = start;
        if (start < 0)
        {
            column = Math.min(-start, width);
            renderGroundSpan(commands, getGroundStart(x, shiftX, repeat), row, 0, line, column);
            source = 0;
        }
        while (column < width)
        {
            final int length = Math.min(pictureWidth - source, width - column);
            if (length > 0)
            {
                renderGroundSpan(commands, source, row, column, line, length);
                column += length;
            }
            source = pictureWidth % repeat;
        }
    }

    /**
     * Draw columns of a row of the 2.5D ground at a place of the view.
     * 
     * @param commands The buffer.
     * @param source The first column of the picture.
     * @param row The row of the picture.
     * @param column The column of the view.
     * @param line The line of the view.
     * @param length The number of columns.
     */
    private void renderGroundSpan(CommandBuffer commands, int source, int row, int column, int line, int length)
    {
        commands.add(ground.texture(), source, row, length, 1)
                .position((float) column, (float) line)
                .alpha(opacity)
                .layer(StagePicture.LAYER_BACKGROUND);
        if (ground.indexMap() != 0)
        {
            commands.raster(ground.indexMap(), palette);
        }
    }
}
