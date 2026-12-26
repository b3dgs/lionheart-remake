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

/**
 * What the host shows of the map: each cell the play changed since the map was entered.
 */
public final class ShownMap
{
    /** Identifier of the objects. */
    public static final String OBJECT = "lionheart:cell";

    /** Farthest place of a thing from the corner of a map, in pixels. */
    static final int FARTHEST = 1 << 20;
    /** Versions of the map at most: each boss part with a map of its own is one more. */
    static final int VERSIONS = 15;
    /** Largest side of a map, in cells. */
    private static final int SIDE = 65_535;
    /** Tiles at most in a set. */
    private static final int TILES = 65_535;

    /** The cell. */
    public static final ShownKind CELL = new ShownKind(OBJECT);
    /** Version of the map it belongs to. */
    public static final ShownField CELL_VERSION = CELL.field(0, VERSIONS);
    /** Column, from the left. */
    public static final ShownField CELL_COLUMN = CELL.field(0, SIDE);
    /** Row, from the bottom. */
    public static final ShownField CELL_ROW = CELL.field(0, SIDE);
    /** The tile, -1 for none. */
    public static final ShownField CELL_TILE = CELL.field(-1, TILES);

    /**
     * Private constructor.
     */
    private ShownMap()
    {
        throw new UnsupportedOperationException();
    }
}
