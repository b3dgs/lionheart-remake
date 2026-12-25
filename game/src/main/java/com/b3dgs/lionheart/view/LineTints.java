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

import com.b3dgs.lionheart.theme.ThemeGroups;

/**
 * The tints of a theme by group ({@link ThemeGroups}) on the colours of the lines of a picture, once {@link Copper} has
 * computed them: after the lists and the change of the colours under the water, so that a tint is the last word. The
 * sky above the water has its tint already, read with the theme.
 */
final class LineTints
{
    /** The tints. */
    private final ThemeGroups groups;
    /** The tables of the line palettes. */
    private final StageTextures given;

    /**
     * Create the tints of a picture.
     * 
     * @param groups The tints of the theme.
     * @param given What the renderer was given.
     */
    LineTints(ThemeGroups groups, StageTextures given)
    {
        super();

        this.groups = groups;
        this.given = given;
    }

    /**
     * Tint the lines of a view, and give the objects the colours of the tiles in their own tint.
     * 
     * @param frameLine The line of the frame of the first line of the view.
     * @param water The first line of the view under the water.
     * @param lines The lines of the view.
     */
    void apply(int frameLine, int water, int lines)
    {
        final int end = frameLine + lines;
        groups.background().apply(given.getSkyTable(), frameLine + water, end);
        groups.background()
              .apply(given.getBackgroundTable(),
                     frameLine * Copper.BACKGROUND_COLORS,
                     end * Copper.BACKGROUND_COLORS);
        final int[] tiles = given.getForegroundTable();
        final int[] objects = given.getObjectsTable();
        final int first = frameLine * Copper.FOREGROUND_COLORS;
        final int last = end * Copper.FOREGROUND_COLORS;
        if (objects != tiles)
        {
            System.arraycopy(tiles, first, objects, first, last - first);
            groups.enemies().apply(objects, first, last);
        }
        groups.foreground().apply(tiles, first, last);
    }
}
