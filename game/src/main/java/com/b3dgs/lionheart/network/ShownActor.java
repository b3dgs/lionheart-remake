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
 * What the host shows of an actor.
 */
public final class ShownActor
{
    /** Identifier of the objects. */
    public static final String OBJECT = "lionheart:actor";

    /** Flag: flashing after a hit. */
    public static final int FLASH = 1;
    /** Flag: cut under a line, {@link #CLIP}. */
    public static final int CLIPPED = 1 << 1;
    /** Flag: drawn in front of the others. */
    public static final int FRONT = 1 << 2;
    /** Flag: the boss of the part, whose colours are in {@link ShownBoss}. */
    public static final int BOSS = 1 << 3;

    /** Parts of a pixel in the offsets and the line of the cut. */
    public static final int PART = 16;

    /** Kinds of actor at most in a stage. */
    private static final int KINDS = 1023;
    /** Pictures at most in a sheet. */
    private static final int FRAMES = 8191;
    /** Largest offset, in parts of a pixel. */
    private static final int OFFSET = 4096 * PART;
    /** Longest beam, in pixels. */
    private static final int BEAM = 65_536;

    /** The look. */
    public static final ShownKind LOOK = new ShownKind("lionheart:actor-look");
    /** Number of the kind in the table of the stage. */
    public static final ShownField KIND = LOOK.field(0, KINDS);
    /** Order of creation, which gives the order of drawing. */
    public static final ShownField ORDER = LOOK.field(0, Integer.MAX_VALUE);
    /** The flags. */
    public static final ShownField FLAGS = LOOK.field(0, FLASH | CLIPPED | FRONT | BOSS);
    /** Picture of the sheet. */
    public static final ShownField FRAME = LOOK.field(0, FRAMES);
    /** Offset of the picture to the right, in parts of a pixel. */
    public static final ShownField OFFSET_X = LOOK.field(-OFFSET, OFFSET);
    /** Offset of the picture upwards, in parts of a pixel. */
    public static final ShownField OFFSET_Y = LOOK.field(-OFFSET, OFFSET);
    /** Line under which nothing is drawn, in parts of a pixel from the bottom of the map. */
    public static final ShownField CLIP = LOOK.field(-ShownMap.FARTHEST * PART, ShownMap.FARTHEST * PART);
    /** Reach of a beam, in pixels, 0 for the others. */
    public static final ShownField REACH = LOOK.field(0, BEAM);

    /** The place. */
    public static final ShownKind PLACE = new ShownKind("lionheart:actor-place");
    /** Column of the left, in pixels. */
    public static final ShownField COLUMN = PLACE.place(ShownMap.FARTHEST);
    /** Line of the top, in pixels from the bottom of the map. */
    public static final ShownField LINE = PLACE.place(ShownMap.FARTHEST);

    /**
     * Private constructor.
     */
    private ShownActor()
    {
        throw new UnsupportedOperationException();
    }
}
