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
package com.b3dgs.lionheart.actor.boss.deep;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: a boss that rises out of a pit and its bubbles. Owner: batch G25. The original has
 * none: its types end at 101 (docs/remake/underworld.md, "Boss").
 */
public final class DeepRegistry implements ActorRegistry
{
    /** Type 103: rises out of a pit, shoots bubbles, goes down and lets swimmers fall (section "Boss"). */
    public static final int PIT_BOSS = 103;
    /** Type 104: grows, turns around its start, then flies to the hero (section "Bubbles"). */
    public static final int AIMED_BUBBLE = 104;
    /** The factory of each type, of the package. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(PIT_BOSS), ActorFactory.of(PitBoss::new));
        factories.put(Integer.valueOf(AIMED_BUBBLE), ActorFactory.of(AimedBubble::new));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Create the registry.
     */
    public DeepRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
