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
 * What the host shows of a hero.
 */
public final class ShownHero
{
    /** Identifier of the objects. */
    public static final String OBJECT = "lionheart:hero";

    /** Flag: in the play. */
    public static final int IN = 1;
    /** Flag: looks to the right. */
    public static final int RIGHT = 1 << 1;
    /** Flag: not drawn in this step, he blinks. */
    public static final int HIDDEN = 1 << 2;
    /** Flag: hangs to something. */
    public static final int HANGING = 1 << 3;
    /** Flag: behind what swallows him. */
    public static final int SWALLOWED = 1 << 4;
    /** Flag: on his mount or his dragon. */
    public static final int CARRIED = 1 << 5;
    /** Flag of the panel: the amulet. */
    public static final int AMULET = 1;

    /** Parts of a pixel in the sink. */
    public static final int PART = 16;

    /** Players at most. */
    static final int PLAYERS = 4;
    /** Pictures at most in the sheet of the hero. */
    private static final int PICTURES = 4095;
    /** Largest offset on the mount and depth in the water, in pixels. */
    private static final int OFFSET = 512;
    /** Highest number of a panel. */
    private static final int NUMBER = 9999;

    /** The look. */
    public static final ShownKind LOOK = new ShownKind("lionheart:hero-look");
    /** The player, from 0. */
    public static final ShownField PLAYER = LOOK.field(0, PLAYERS - 1);
    /** The flags. */
    public static final ShownField FLAGS = LOOK.field(0, IN | RIGHT | HIDDEN | HANGING | SWALLOWED | CARRIED);
    /** Picture of the sheet, -1 for none. */
    public static final ShownField PICTURE = LOOK.field(-1, PICTURES);
    /** Picture of the trail of the sword, -1 for none. */
    public static final ShownField TRAIL = LOOK.field(-1, PICTURES);
    /** Level of the sword. */
    public static final ShownField SWORD = LOOK.field(1, PLAYERS);
    /** Depth in the ground or the water, in parts of a pixel. */
    public static final ShownField SINK = LOOK.field(-OFFSET * PART, OFFSET * PART);
    /** Step of the mount. */
    public static final ShownField MOUNT = LOOK.field(-1, NUMBER);
    /** Offset of the hero on the mount, in pixels. */
    public static final ShownField MOUNT_OFFSET = LOOK.field(-OFFSET, OFFSET);
    /** The player he waits for at an exit or at the point of a boss, -1 for nobody. */
    public static final ShownField AWAITED = LOOK.field(-1, PLAYERS - 1);

    /** The place. */
    public static final ShownKind PLACE = new ShownKind("lionheart:hero-place");
    /** Column of the middle, in pixels. */
    public static final ShownField COLUMN = PLACE.place(ShownMap.FARTHEST);
    /** Line of the feet, in pixels from the bottom of the map. */
    public static final ShownField LINE = PLACE.place(ShownMap.FARTHEST);

    /** The panel. */
    public static final ShownKind PANEL = new ShownKind("lionheart:hero-panel");
    /** Hearts. */
    public static final ShownField HEARTS = PANEL.field(0, NUMBER);
    /** Full hearts. */
    public static final ShownField HIT_POINTS = PANEL.field(-1, NUMBER);
    /** Lives, -1 without a try left. */
    public static final ShownField LIVES = PANEL.field(-1, NUMBER);
    /** Crystals. */
    public static final ShownField CRYSTALS = PANEL.field(0, NUMBER);
    /** Level of the sword in the panel. */
    public static final ShownField SWORD_SHOWN = PANEL.field(0, NUMBER);
    /** The flags of the panel. */
    public static final ShownField PANEL_FLAGS = PANEL.field(0, AMULET);

    /**
     * Private constructor.
     */
    private ShownHero()
    {
        throw new UnsupportedOperationException();
    }
}
