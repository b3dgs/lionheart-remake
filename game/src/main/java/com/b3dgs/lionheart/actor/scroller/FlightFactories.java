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
package com.b3dgs.lionheart.actor.scroller;

import java.util.Map;

import com.b3dgs.lionheart.actor.ActorFactory;

/**
 * The factories of the flyers of 6_1, types 90 to 95, given to {@link ScrollerRegistry}: kept apart so that each class
 * knows a few behaviours.
 */
final class FlightFactories
{
    /**
     * Private constructor.
     */
    private FlightFactories()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Put the factories of the flyers of 6_1.
     *
     * @param factories The factories of the registry, completed.
     */
    static void put(Map<Integer, ActorFactory> factories)
    {
        factories.put(Integer.valueOf(ScrollerRegistry.WAVE_FLYER), ActorFactory.of(WaveFlyer.class, WaveFlyer::new));
        factories.put(Integer.valueOf(ScrollerRegistry.MAGIC_CASTER),
                      ActorFactory.of(MagicCaster.class, MagicCaster::new));
        factories.put(Integer.valueOf(ScrollerRegistry.FIRE_SPITTER),
                      ActorFactory.of(FireSpitter.class, FireSpitter::new));
        factories.put(Integer.valueOf(ScrollerRegistry.TURNING_FIRE_SPITTER),
                      ActorFactory.of(TurningFireSpitter.class, TurningFireSpitter::new));
        factories.put(Integer.valueOf(ScrollerRegistry.CROSSING_FLYER),
                      ActorFactory.of(CrossingFlyer.class, CrossingFlyer::new));
        factories.put(Integer.valueOf(ScrollerRegistry.DRIFTING_MINE),
                      ActorFactory.of(DriftingMine.class, DriftingMine::new));
    }
}
