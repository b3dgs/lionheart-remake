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

/**
 * The places of the menu screens. The original draws a bitmap of 640 x 344 pixels, half of them high resolution
 * (menu.md, "Hardware, and the portable equivalent"); the game draws it centred in the frame ({@link MenuFrame}), at
 * its own pixels in the frame of the menu in high resolution, at half its size in the fallback. The positions of the
 * specification are in bitmap pixels, written here as they are.
 */
public final class MenuLayout
{
    /** Width of the bitmap of the original, pixels. */
    public static final int BITMAP_WIDTH = 640;
    /** Height of the bitmap of the original, pixels. */
    public static final int BITMAP_HEIGHT = 344;
    /** Horizontal place of the frame picture, bitmap pixels. */
    public static final int BACKGROUND_X = 80;
    /** Vertical place of the frame picture, bitmap pixels. */
    public static final int BACKGROUND_Y = 62;
    /** Horizontal place of the crown, bitmap pixels. */
    public static final int EMBLEM_X = 224;
    /** Vertical place of the crown, bitmap pixels. */
    public static final int EMBLEM_Y = 10;
    /** Horizontal place of the logo, bitmap pixels. */
    public static final int TITLE_X = 224;
    /** Vertical place of the logo, bitmap pixels. */
    public static final int TITLE_Y = 44;
    /** Horizontal place of the hero, bitmap pixels (272, measured, not the 270 of the registers). */
    public static final int HERO_X = 272;
    /** Vertical place of the hero, bitmap pixels. */
    public static final int HERO_Y = 124;
    /** Horizontal centre of the texts, bitmap pixels. */
    public static final int CENTER_X = BITMAP_WIDTH / 2;
    /** Horizontal place of the text of a row that has a value, bitmap pixels. */
    public static final int LABEL_X = 208;
    /** Horizontal place of the value of a row, bitmap pixels. */
    public static final int VALUE_X = 333;
    /** Right end of the frame, bitmap pixels: the widest a value goes. */
    public static final int RIGHT = 560;
    /** Vertical place of the heading of a page, bitmap pixels. */
    public static final int HEADING_Y = 108;
    /** Lines of the box of a text, bitmap pixels. */
    public static final int ROW_HEIGHT = 22;
    /** Margin above the box of a row that the pointer still hits, bitmap pixels. */
    public static final int ROW_MARGIN = 2;
    /** Width of the place where a click chooses a row that has a place of its own, bitmap pixels. */
    public static final int HIT_WIDTH = 160;

    /**
     * Create the helper, never used.
     */
    private MenuLayout()
    {
        throw new UnsupportedOperationException();
    }
}
