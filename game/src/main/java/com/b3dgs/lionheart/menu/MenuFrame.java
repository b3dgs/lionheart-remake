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
package com.b3dgs.lionheart.menu;

import com.b3dgs.lionheart.view.ViewSize;

/**
 * The frame a menu screen draws in, and the bitmap of 640 x 344 of the original centred in it: at its own pixels
 * when the frame is twice the frame of the play (the menu in high resolution), else at half its size (the fallback,
 * when the platform refuses the larger frame). The positions of the specification are in bitmap pixels
 * ({@link MenuLayout}); this frame converts them to its own pixels and back.
 * 
 * @param width The width of the frame, pixels.
 * @param height The height of the frame, pixels.
 * @param full {@code true} when the bitmap is drawn at its own pixels, {@code false} at half its size.
 */
public record MenuFrame(int width, int height, boolean full)
{
    /** Factor between the frame of the menu in high resolution and the frame of the play. */
    public static final int FACTOR = 2;

    /**
     * Get the frame of the menu in high resolution for a frame of the play: twice its width and its height.
     * 
     * @param play The frame of the play.
     * @return The frame asked for the menu.
     */
    public static ViewSize doubled(ViewSize play)
    {
        return new ViewSize(play.width() * FACTOR, play.height() * FACTOR);
    }

    /**
     * Ask for the frame of the menu in high resolution ({@link #doubled(ViewSize)}), else, refused, for the frame of
     * the scenes itself when the current one is smaller: the frame of the play of 280 x 208 left by the play in the
     * view of the original, whose scenes have 320 x 240 (docs/remake/views.md, "Decisions").
     * 
     * @param resize The switch of the logical frame.
     * @param scenes The frame of the scenes.
     * @return The size applied.
     */
    public static ViewSize ask(FrameResize resize, ViewSize scenes)
    {
        final ViewSize applied = resize.apply(doubled(scenes));
        if (applied.width() < scenes.width() || applied.height() < scenes.height())
        {
            return resize.apply(scenes);
        }
        return applied;
    }

    /**
     * Get the frame of the menu from the size the platform applied.
     * 
     * @param applied The size applied.
     * @param play The frame of the play.
     * @return The frame, at the bitmap's own pixels when the size applied is at least twice the frame of the play.
     */
    public static MenuFrame of(ViewSize applied, ViewSize play)
    {
        final boolean full = applied.width() >= play.width() * FACTOR && applied.height() >= play.height() * FACTOR;
        return new MenuFrame(applied.width(), applied.height(), full);
    }

    /**
     * Get the left of the bitmap in the frame.
     * 
     * @return The place, pixels of the frame; negative when the bitmap is wider than the frame.
     */
    public int getLeft()
    {
        return (width - toFrame(MenuLayout.BITMAP_WIDTH)) / FACTOR;
    }

    /**
     * Get the top of the bitmap in the frame.
     * 
     * @return The place, pixels of the frame.
     */
    public int getTop()
    {
        return (height - toFrame(MenuLayout.BITMAP_HEIGHT)) / FACTOR;
    }

    /**
     * Get the horizontal place of a picture in the frame.
     * 
     * @param x The place, bitmap pixels.
     * @return The place, pixels of the frame.
     */
    public float getPictureX(int x)
    {
        final double place = (double) getLeft() + toFrame(x);
        return (float) place;
    }

    /**
     * Get the vertical place of a picture in the frame.
     * 
     * @param y The place, bitmap pixels.
     * @return The place, pixels of the frame.
     */
    public float getPictureY(int y)
    {
        final double place = (double) getTop() + toFrame(y);
        return (float) place;
    }

    /**
     * Get the horizontal place of a text in the frame.
     * 
     * @param x The place, bitmap pixels.
     * @return The place, pixels of the frame.
     */
    public double getTextX(int x)
    {
        return getLeft() + toFrame((double) x);
    }

    /**
     * Get the vertical place of a text in the frame.
     * 
     * @param y The place, bitmap pixels.
     * @return The place, pixels of the frame.
     */
    public double getTextY(int y)
    {
        return getTop() + toFrame((double) y);
    }

    /**
     * Get the scale of a picture of the low resolution (the frame, the crown, the hero): its pixels are two pixels of
     * the bitmap across and two lines.
     * 
     * @return The scale, 2 at the bitmap's own pixels, 1 at half its size.
     */
    public float getLowScale()
    {
        return full ? FACTOR : 1.0F;
    }

    /**
     * Get the scale of a picture of the high resolution (the logo): its pixels are those of the bitmap.
     * 
     * @return The scale, 1 at the bitmap's own pixels, 0.5 at half its size.
     */
    public float getHighScale()
    {
        return full ? 1.0F : (float) (1.0 / FACTOR);
    }

    /**
     * Convert a horizontal place of the frame to the bitmap.
     * 
     * @param x The place, pixels of the frame.
     * @return The place, bitmap pixels.
     */
    public double toBitmapX(double x)
    {
        return toBitmap(x - getLeft());
    }

    /**
     * Convert a vertical place of the frame to the bitmap.
     * 
     * @param y The place, pixels of the frame.
     * @return The place, bitmap pixels.
     */
    public double toBitmapY(double y)
    {
        return toBitmap(y - getTop());
    }

    /**
     * Convert a length of the bitmap to the frame, rounded down at half size as the pictures are placed.
     * 
     * @param length The length, bitmap pixels.
     * @return The length, pixels of the frame.
     */
    private int toFrame(int length)
    {
        return full ? length : length / FACTOR;
    }

    /**
     * Convert a length of the bitmap to the frame.
     * 
     * @param length The length, bitmap pixels.
     * @return The length, pixels of the frame.
     */
    private double toFrame(double length)
    {
        return full ? length : length / FACTOR;
    }

    /**
     * Convert a length of the frame to the bitmap.
     * 
     * @param length The length, pixels of the frame.
     * @return The length, bitmap pixels.
     */
    private double toBitmap(double length)
    {
        return full ? length : length * FACTOR;
    }
}
