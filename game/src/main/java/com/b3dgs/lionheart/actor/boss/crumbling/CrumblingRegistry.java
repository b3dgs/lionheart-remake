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
package com.b3dgs.lionheart.actor.boss.crumbling;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: a boss of bones that falls to pieces, and the bone it throws. Owner: batch G39.
 * Description: docs/remake/desert.md, "Boss".
 */
public final class CrumblingRegistry implements ActorRegistry
{
    /** Type 108: the head of the boss of bones, its hit points and its moves. */
    public static final int CRUMBLING_BOSS = 108;
    /** Type 109: a bone thrown up and forward that gravity brings down and that explodes on the ground line. */
    public static final int LOBBED_SHOT = 109;
    /** The factory of each type. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(CRUMBLING_BOSS),
                      ActorFactory.of(CrumblingBoss::new, (placed, set) -> CrumblingBoss.getReach()));
        factories.put(Integer.valueOf(LOBBED_SHOT), ActorFactory.of(LobbedShot::new));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Create the registry.
     */
    public CrumblingRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
