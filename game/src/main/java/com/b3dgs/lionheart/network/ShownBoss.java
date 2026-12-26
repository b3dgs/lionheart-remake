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
package com.b3dgs.lionheart.network;

import java.util.ArrayList;
import java.util.List;

/**
 * What the host shows of a boss beside its picture: the colours of its body, then those that a fight writes in the
 * colours of the stage.
 */
public final class ShownBoss
{
    /** Colours of a body. */
    public static final int BODY = 16;
    /** Colours written at most. */
    public static final int MOST_WRITTEN = 16;

    /** Highest value of a colour. */
    public static final int RGB = 0xFFFFFF;
    /** Pictures at most of a body drawn from the map. */
    private static final int PICTURES = 65_535;

    /** The body. */
    public static final ShownKind COLOURS = new ShownKind("lionheart:boss-colours");
    /** Column of the picture of the body in the map of the boss, -1 for none. */
    public static final ShownField PICTURE = COLOURS.field(-1, PICTURES);
    /** 1 when the colours are those of this step. */
    public static final ShownField COLOURED = COLOURS.field(0, 1);
    /** The colours of the body. */
    public static final List<ShownField> BODY_COLOURS = List.copyOf(create(COLOURS, BODY));

    /** The written colours. */
    public static final ShownKind WRITTEN = new ShownKind("lionheart:boss-written");
    /** Number of them in this step. */
    public static final ShownField WRITTEN_COUNT = WRITTEN.field(0, MOST_WRITTEN);
    /** The written colours, 0 after the last one. */
    public static final List<ShownField> WRITTEN_COLOURS = List.copyOf(create(WRITTEN, MOST_WRITTEN));

    /**
     * Declare colours.
     * 
     * @param kind The kind.
     * @param count The number of colours.
     * @return The fields.
     */
    private static List<ShownField> create(ShownKind kind, int count)
    {
        final List<ShownField> colours = new ArrayList<>(count);
        for (int i = 0; i < count; i++)
        {
            colours.add(kind.field(0, RGB));
        }
        return colours;
    }

    /**
     * Private constructor.
     */
    private ShownBoss()
    {
        throw new UnsupportedOperationException();
    }
}
