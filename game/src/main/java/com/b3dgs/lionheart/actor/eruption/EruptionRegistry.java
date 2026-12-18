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
package com.b3dgs.lionheart.actor.eruption;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: columns and arcs that erupt from the ground, and what they carry. Owner: batch G18.
 * Specs: docs/reference/specs/objects-swamp-tower.md, one section per type.
 */
public final class EruptionRegistry implements ActorRegistry
{
    /** Type 48: a column that rises and falls, with an optional stone on it (section "Type 48: fountain"). */
    public static final int FOUNTAIN = 48;
    /** Type 49: a piece of the column (section "Type 49: piece of a fountain"). */
    public static final int FOUNTAIN_PIECE = 49;
    /** Type 50: a stone carried by the column, can be walked on (section "Type 50: stone on a fountain"). */
    public static final int FOUNTAIN_STONE = 50;
    /** Type 56: throws balls in an arc (section "Type 56: fire arc"). */
    public static final int FIRE_ARC = 56;
    /** Type 57: a ball of the arc (section "Type 57: fire ball of the arc"). */
    public static final int ARC_BALL = 57;
    /** Class of the behaviour Fountain. */
    private static final String FOUNTAIN_CLASS = "Fountain";
    /** Class of the behaviour FountainPiece. */
    private static final String FOUNTAIN_PIECE_CLASS = "FountainPiece";
    /** Class of the behaviour FountainStone. */
    private static final String FOUNTAIN_STONE_CLASS = "FountainStone";
    /** Class of the behaviour FireArc. */
    private static final String FIRE_ARC_CLASS = "FireArc";
    /** Class of the behaviour ArcBall. */
    private static final String ARC_BALL_CLASS = "ArcBall";
    /** The class of each type. */
    private static final NavigableMap<Integer, String> CLASSES;

    static
    {
        final NavigableMap<Integer, String> classes = new TreeMap<>();
        classes.put(Integer.valueOf(FOUNTAIN), FOUNTAIN_CLASS);
        classes.put(Integer.valueOf(FOUNTAIN_PIECE), FOUNTAIN_PIECE_CLASS);
        classes.put(Integer.valueOf(FOUNTAIN_STONE), FOUNTAIN_STONE_CLASS);
        classes.put(Integer.valueOf(FIRE_ARC), FIRE_ARC_CLASS);
        classes.put(Integer.valueOf(ARC_BALL), ARC_BALL_CLASS);
        CLASSES = Collections.unmodifiableNavigableMap(classes);
    }

    /**
     * Create the registry.
     */
    public EruptionRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, String> getClasses()
    {
        return CLASSES;
    }
}
