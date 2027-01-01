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
package com.b3dgs.lionheart.editor.scenery;

/**
 * The members of a theme file the pages change, several times each.
 */
final class ThemePath
{
    /** The layers and their horizon. */
    static final String LAYERS = "layers";
    /** The name of a layer. */
    static final String NAME = "name";
    /** The order of a layer. */
    static final String ORDER = "order";
    /** The place of a layer. */
    static final String PLACE = "place";
    /** The line a place hangs from. */
    static final String ANCHOR = "anchor";
    /** The height of a place. */
    static final String LINES = "lines";
    /** The pixels of a place under its anchor. */
    static final String OFFSET = "offset";
    /** What a layer follows of the camera. */
    static final String SCROLL = "scroll";
    /** The parts of the camera of a scroll. */
    static final String TERMS = "terms";
    /** The columns after which a picture comes again. */
    static final String WRAP = "wrap";
    /** The bands of the clouds. */
    static final String BANDS = "bands";
    /** The speed of a band. */
    static final String SPEED = "speed";
    /** The colours of a picture. */
    static final String COLORS = "colors";
    /** The speeds of the ground in perspective. */
    static final String SPEEDS = "speeds";
    /** The speed of each line of a ground of the original. */
    static final String PERIODS = "periods";
    /** The divisor of a scroll. */
    static final String DIVISOR = "divisor";
    /** The speed of the farthest line of a ground. */
    static final String FAR = "far";
    /** The speed of the nearest line of a ground. */
    static final String NEAR = "near";
    /** The bend of a ground. */
    static final String STRETCH = "stretch";
    /** The height of the waves. */
    static final String SHIFT = "shift";
    /** The kind of an ambience. */
    static final String KIND = "kind";
    /** The part of a tint. */
    static final String AMOUNT = "amount";

    /**
     * No instance.
     */
    private ThemePath()
    {
        super();
    }

    /**
     * Join members.
     * 
     * @param members The members.
     * @return The path.
     */
    static String of(Object... members)
    {
        final StringBuilder path = new StringBuilder();
        for (final Object member : members)
        {
            path.append(path.isEmpty() ? "" : "/").append(member);
        }
        return path.toString();
    }
}
