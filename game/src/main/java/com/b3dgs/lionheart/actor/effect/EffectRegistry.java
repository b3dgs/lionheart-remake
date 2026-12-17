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
package com.b3dgs.lionheart.actor.effect;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: effects without contact: explosions, stars and debris. Owner: batch G08. Specs:
 * docs/reference/specs/objects-common.md, one section per type.
 */
public final class EffectRegistry implements ActorRegistry
{
    /** Type 10: plays its animation, then is removed (section "Type 10: big explosion"). */
    public static final int BIG_EXPLOSION = 10;
    /** Type 11: plays its animation, then is removed; also the stars (section "Type 11: small explosion"). */
    public static final int SMALL_EXPLOSION = 11;
    /** Type 16: thrown with a random life, then removed (section "Type 16: destroyed part"). */
    public static final int DEBRIS = 16;
    /** Class of the behaviour Explosion. */
    private static final String EXPLOSION_CLASS = "Explosion";
    /** Class of the behaviour Debris. */
    private static final String DEBRIS_CLASS = "Debris";
    /** The class of each type. */
    private static final NavigableMap<Integer, String> CLASSES;

    static
    {
        final NavigableMap<Integer, String> classes = new TreeMap<>();
        classes.put(Integer.valueOf(BIG_EXPLOSION), EXPLOSION_CLASS);
        classes.put(Integer.valueOf(SMALL_EXPLOSION), EXPLOSION_CLASS);
        classes.put(Integer.valueOf(DEBRIS), DEBRIS_CLASS);
        CLASSES = Collections.unmodifiableNavigableMap(classes);
    }

    /**
     * Create the registry.
     */
    public EffectRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, String> getClasses()
    {
        return CLASSES;
    }
}
