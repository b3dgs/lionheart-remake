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
package com.b3dgs.lionheart.actor.shooter;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: shooters and their shots. Owner: batch G12. Specs:
 * docs/reference/specs/objects-swamp-tower.md, one section per type.
 */
public final class ShooterRegistry implements ActorRegistry
{
    /** Type 18: shoots at a rhythm, from a ceiling or under the ship (section "Type 18: shooting pod and cannon"). */
    public static final int TIMED_SHOOTER = 18;
    /** Type 19: a shot, made by the shooters of every world (section "Type 19: shot"). */
    public static final int SHOT = 19;
    /** Type 20: releases flying shots (section "Type 20: wasp nest"). */
    public static final int NEST = 20;
    /**
     * Type 21: walks towards the hero, stops at a distance, shoots three times, jumps over obstacles (section "Type 21:
     * jumping shooter").
     */
    public static final int JUMPING_SHOOTER = 21;
    /** Name of the class of the behaviour TimedShooter. */
    private static final String TIMED_SHOOTER_CLASS = "TimedShooter";
    /** Name of the class of the behaviour Shot. */
    private static final String SHOT_CLASS = "Shot";
    /** Name of the class of the behaviour Nest. */
    private static final String NEST_CLASS = "Nest";
    /** Name of the class of the behaviour JumpingShooter. */
    private static final String JUMPING_SHOOTER_CLASS = "JumpingShooter";
    /** The factory of each type, planned until the batch of the package writes its behaviours. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(TIMED_SHOOTER), ActorFactory.planned(TIMED_SHOOTER_CLASS));
        factories.put(Integer.valueOf(SHOT), ActorFactory.planned(SHOT_CLASS));
        factories.put(Integer.valueOf(NEST), ActorFactory.planned(NEST_CLASS));
        factories.put(Integer.valueOf(JUMPING_SHOOTER), ActorFactory.planned(JUMPING_SHOOTER_CLASS));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Create the registry.
     */
    public ShooterRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
