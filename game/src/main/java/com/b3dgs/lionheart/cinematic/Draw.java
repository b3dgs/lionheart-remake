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
package com.b3dgs.lionheart.cinematic;

/**
 * A picture drawn by a scene: a rectangle of a frame of a picture, placed on the screen of the part, in pixels from
 * its top left, y downwards.
 * 
 * @param picture The name of the picture.
 * @param frame The frame of the picture, from 0.
 * @param sx The left of the rectangle in the frame.
 * @param sy The top of the rectangle in the frame.
 * @param sw The width of the rectangle.
 * @param sh The height of the rectangle.
 * @param x The left on the screen.
 * @param y The top on the screen.
 * @param width The width drawn: the rectangle is scaled to it.
 * @param height The height drawn.
 * @param mirror {@code true} to mirror the rectangle from left to right.
 * @param plane The colour added to each index: 16 for a picture whose fifth bit plane is set.
 * @param zero {@code true} to leave out the pixels of colour 0, as the transparent ones.
 * @param flat The plain colour of the shape of the picture, {@link #PICTURE} for its own colours.
 * @param alpha The opacity, from 0 to 1.
 */
public record Draw(String picture,
                   int frame,
                   int sx,
                   int sy,
                   int sw,
                   int sh,
                   int x,
                   int y,
                   int width,
                   int height,
                   boolean mirror,
                   int plane,
                   boolean zero,
                   int flat,
                   float alpha) implements Item
{
    /** The colours of the picture. */
    public static final int PICTURE = -1;
    /** The colour added to the indexes of a picture drawn with its fifth bit plane set. */
    public static final int PLANE_5 = 16;

    /**
     * Draw a whole frame at its size.
     * 
     * @param picture The picture.
     * @param frame The frame, from 0.
     * @param x The left on the screen.
     * @param y The top on the screen.
     * @return The drawing.
     */
    public static Draw of(PictureTable.Picture picture, int frame, int x, int y)
    {
        return new Draw(picture.name(),
                        frame,
                        0,
                        0,
                        picture.width(),
                        picture.height(),
                        x,
                        y,
                        picture.width(),
                        picture.height(),
                        false,
                        0,
                        false,
                        PICTURE,
                        1.0f);
    }

    /**
     * Draw a rectangle of the frame instead, at its size.
     * 
     * @param left The left of the rectangle in the frame.
     * @param top The top of the rectangle in the frame.
     * @param w The width of the rectangle.
     * @param h The height of the rectangle.
     * @return The drawing.
     */
    public Draw source(int left, int top, int w, int h)
    {
        return new Draw(picture, frame, left, top, w, h, x, y, w, h, mirror, plane, zero, flat, alpha);
    }

    /**
     * Draw at another place.
     * 
     * @param left The left on the screen.
     * @param top The top on the screen.
     * @return The drawing.
     */
    public Draw at(int left, int top)
    {
        return new Draw(picture, frame, sx, sy, sw, sh, left, top, width, height, mirror, plane, zero, flat, alpha);
    }

    /**
     * Draw the rectangle at another size.
     * 
     * @param w The width drawn.
     * @param h The height drawn.
     * @return The drawing.
     */
    public Draw size(int w, int h)
    {
        return new Draw(picture, frame, sx, sy, sw, sh, x, y, w, h, mirror, plane, zero, flat, alpha);
    }

    /**
     * Mirror the rectangle from left to right.
     * 
     * @return The drawing.
     */
    public Draw mirrored()
    {
        return new Draw(picture, frame, sx, sy, sw, sh, x, y, width, height, true, plane, zero, flat, alpha);
    }

    /**
     * Set the first colour the picture takes: the colours of a second playfield (8) or of a sprite (16).
     * 
     * @param first The first colour of the screen.
     * @return The drawing.
     */
    public Draw colors(int first)
    {
        return new Draw(picture, frame, sx, sy, sw, sh, x, y, width, height, mirror, first, zero, flat, alpha);
    }

    /**
     * Set the fifth bit plane: the picture takes the colours 16 to 31.
     * 
     * @return The drawing.
     */
    public Draw plane5()
    {
        return new Draw(picture, frame, sx, sy, sw, sh, x, y, width, height, mirror, PLANE_5, zero, flat, alpha);
    }

    /**
     * Leave out the pixels of colour 0.
     * 
     * @return The drawing.
     */
    public Draw zeroTransparent()
    {
        return new Draw(picture, frame, sx, sy, sw, sh, x, y, width, height, mirror, plane, true, flat, alpha);
    }

    /**
     * Draw the shape of the picture in a plain colour.
     * 
     * @param color The colour, 0xRRGGBB.
     * @param opacity The opacity, from 0 to 1.
     * @return The drawing.
     */
    public Draw shape(int color, float opacity)
    {
        return new Draw(picture, frame, sx, sy, sw, sh, x, y, width, height, mirror, plane, zero, color, opacity);
    }
}
