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
package com.b3dgs.lionheart.actor.boss.phased;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.b3dgs.lionheart.actor.ActorFactory;
import com.b3dgs.lionheart.actor.ActorRegistry;

/**
 * The registry of the package: a boss of several phases and its objects. Owner: batch G20. Specs:
 * docs/reference/specs/bosses.md, one section per type.
 */
public final class PhasedRegistry implements ActorRegistry
{
    /** Type 77: the boss, from one phase to the next (section "Boss 7: before the demon"). */
    public static final int PHASED_BOSS = 77;
    /** Type 78: the flyer of the first phase (section "Boss 7: before the demon"). */
    public static final int BOSS_FLYER = 78;
    /** Type 79: lands from the wall (section "Boss 7: before the demon"). */
    public static final int WALL_LANDER = 79;
    /** Type 80: the straight shot of the lander (section "Boss 7: before the demon"). */
    public static final int LANDER_SHOT = 80;
    /** Type 81: one of the four posts (section "Boss 7: before the demon"). */
    public static final int POST = 81;
    /** Type 87: a platform the boss throws, can be stood on (enemy 13 of its set) (section "Boss 7: the demon"). */
    public static final int THROWN_PLATFORM = 87;
    /** Type 88: a ball of the boss (section "Boss 7: the demon"). */
    public static final int SCATTER_BALL = 88;
    /** The factory of each type. */
    private static final NavigableMap<Integer, ActorFactory> FACTORIES;

    static
    {
        final NavigableMap<Integer, ActorFactory> factories = new TreeMap<>();
        factories.put(Integer.valueOf(PHASED_BOSS), ActorFactory.of(PhasedBoss.class, PhasedBoss::new));
        factories.put(Integer.valueOf(BOSS_FLYER), ActorFactory.of(BossFlyer.class, BossFlyer::new));
        factories.put(Integer.valueOf(WALL_LANDER), ActorFactory.of(WallLander.class, WallLander::new));
        factories.put(Integer.valueOf(LANDER_SHOT), ActorFactory.of(LanderShot.class, LanderShot::new));
        factories.put(Integer.valueOf(POST), ActorFactory.of(Post.class, Post::new));
        factories.put(Integer.valueOf(THROWN_PLATFORM), ActorFactory.of(ThrownPlatform.class, ThrownPlatform::new));
        factories.put(Integer.valueOf(SCATTER_BALL), ActorFactory.of(ScatterBall.class, ScatterBall::new));
        FACTORIES = Collections.unmodifiableNavigableMap(factories);
    }

    /**
     * Create the registry.
     */
    public PhasedRegistry()
    {
        super();
    }

    @Override
    public NavigableMap<Integer, ActorFactory> getFactories()
    {
        return FACTORIES;
    }
}
