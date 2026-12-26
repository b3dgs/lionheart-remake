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

import java.util.Arrays;

import com.b3dgs.lionengine.graphics.Image;
import com.b3dgs.lionengine.graphics.Sprite;
import com.b3dgs.lionengine.graphics.SpriteSheet;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.boss.weakpoint.BeamBody;
import com.b3dgs.lionheart.actor.boss.weakpoint.HeadBeam;

/**
 * The beam of the metal dragon (type 98, {@code DracheBeam}) in a view wider than the original: the original's beam of
 * 288 columns crosses its whole screen of 280 (from {@code screenX + 16}, or from left of it when the head is near), so
 * a wider view repeats the middle of the picture left of it to the left edge of the view, and right of it to the right
 * edge or to the head (docs/remake/views.md, "Beam of the metal dragon"). The pattern of each picture of the beam
 * repeats every {@value #PERIOD} columns, so slices of {@value #SLICE} columns taken from column {@value #FROM} and
 * placed a whole number of periods away continue it without a seam. In the view of the original nothing is added: the
 * picture already covers it. Only the drawing changes: the box of the beam stays the one of its picture.
 */
final class WideBeam
{
    /** Columns of the pattern of the beam. */
    static final int PERIOD = 16;
    /** First column of the middle repeated. */
    static final int FROM = PERIOD;
    /** Columns of a slice of the middle: 16 periods, the picture without a period at each end. */
    static final int SLICE = 256;
    /** Columns of the picture. */
    static final int WIDTH = HeadBeam.WIDTH;

    /**
     * Get the slices drawn around the picture of the beam to cover a view: each slice is a place and a width, the
     * columns {@value #FROM} onwards of the picture.
     *
     * @param left The left of the picture, pixels from the left of the drawing.
     * @param reach The columns from its left to its end at the head, {@value #WIDTH} at least.
     * @param viewLeft The left of the view, pixels from the left of the drawing.
     * @param viewRight The right of the view, exclusive, pixels from the left of the drawing.
     * @return The places and widths, two values per slice, none when the picture covers the view.
     */
    static long[] getSlices(long left, int reach, long viewLeft, long viewRight)
    {
        long[] slices = new long[0];
        int count = 0;
        for (long end = left; end > viewLeft; end -= SLICE)
        {
            slices = Arrays.copyOf(slices, count + 2);
            slices[count] = end - SLICE;
            slices[count + 1] = SLICE;
            count += 2;
        }
        final long head = left + Math.max(reach, WIDTH);
        final long limit = Math.min(head, viewRight);
        for (long start = left + WIDTH; start < limit; start += SLICE)
        {
            slices = Arrays.copyOf(slices, count + 2);
            slices[count] = start;
            slices[count + 1] = Math.min(SLICE, head - start);
            count += 2;
        }
        return slices;
    }

    /**
     * Draw the slices of the beam around its picture to cover the view, if the actor is the beam: nothing for another
     * actor.
     *
     * @param commands The buffer of the view.
     * @param behaviour The behaviour of the actor drawn.
     * @param view The view of the player.
     * @param shown The sprite of the sheet of the actor, its picture or its silhouette, in the layer of the commands.
     * @param sheet The sheet of the actor.
     * @param cell The cell shown.
     * @param left The left of its picture, pixels from the left of the drawing.
     * @param top The top of its picture, pixels from the top of the drawing.
     * @param map The index map of the picture, {@link CommandBuffer#NO_RASTER} to draw it as it is.
     * @param palette The line palette of the tiles of the view, used with the map.
     */
    static void render(CommandBuffer commands,
                       ActorBehaviour behaviour,
                       PlayerView view,
                       Sprite shown,
                       SpriteSheet sheet,
                       int cell,
                       long left,
                       long top,
                       int map,
                       int palette)
    {
        if (!(behaviour instanceof final BeamBody beam) || sheet.getCellWidth(cell) != WIDTH)
        {
            return;
        }
        final long viewLeft = view.getGuardLeft();
        final long[] slices = getSlices(left, beam.getReach(), viewLeft, viewLeft + view.getWidth());
        final Image origin = sheet.getImage();
        final int x = sheet.getCellX(cell) - origin.getTextureX() + FROM;
        final int y = sheet.getCellY(cell) - origin.getTextureY();
        final int height = sheet.getCellHeight(cell);
        final Image image = shown.getImage();
        for (int i = 0; i < slices.length; i += 2)
        {
            image.draw(commands, x, y, (int) slices[i + 1], height)
                 .position((float) slices[i], (float) top)
                 .layer(shown.getLayer());
            if (map != CommandBuffer.NO_RASTER)
            {
                commands.raster(map, palette);
            }
        }
    }

    /**
     * Private constructor: static methods only.
     */
    private WideBeam()
    {
        throw new UnsupportedOperationException();
    }
}
