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
package com.b3dgs.lionheart.actor.boss.weakpoint;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: a boss beaten by striking a weak point: a head on a neck, its beam, the weak point.
 * Owner: batch G19. Specs: docs/reference/specs/objects-castle-flight.md, one section per type.
 */
public final class WeakPointRegistry implements ActorRegistry
{
    /** Type 89: a head on a neck, struck only during its attack (section "89 DracheHead, the metal dragon"). */
    public static final int NECK_HEAD = 89;
    /** Type 98: the beam of the head (section "98 DracheBeam"). */
    public static final int HEAD_BEAM = 98;
    /** Type 101: carries the hit points of the boss and counts the hits (section "101 Laterne"). */
    public static final int WEAK_POINT = 101;
    /** Class of the behaviour NeckHead. */
    private static final String NECK_HEAD_CLASS = "NeckHead";
    /** Class of the behaviour HeadBeam. */
    private static final String HEAD_BEAM_CLASS = "HeadBeam";
    /** Class of the behaviour WeakPoint. */
    private static final String WEAK_POINT_CLASS = "WeakPoint";
    /** The class of each type. */
    private static final NavigableMap<Integer, String> CLASSES;

    static
    {
        final NavigableMap<Integer, String> classes = new TreeMap<>();
        classes.put(Integer.valueOf(NECK_HEAD), NECK_HEAD_CLASS);
        classes.put(Integer.valueOf(HEAD_BEAM), HEAD_BEAM_CLASS);
        classes.put(Integer.valueOf(WEAK_POINT), WEAK_POINT_CLASS);
        CLASSES = Collections.unmodifiableNavigableMap(classes);
    }

    /**
     * Create the registry.
     */
    public WeakPointRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, String> getClasses()
    {
        return CLASSES;
    }
}
