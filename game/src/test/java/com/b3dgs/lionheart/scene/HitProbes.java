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
package com.b3dgs.lionheart.scene;

import java.util.function.Consumer;

import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.EventKind;

/**
 * The probes of the hits of a play, by type of actor: {@value #HIT}{@code <type>} when the hero strikes an actor of the
 * type, {@value #HURT}{@code <type>} when an actor of the type hurts him.
 */
final class HitProbes
{
    /** Prefix of a hit given. */
    static final String HIT = "hit";
    /** Prefix of a hit taken. */
    static final String HURT = "hurtBy";

    /**
     * Listen to the hits of the first hero of a play.
     * 
     * @param play The play.
     * @param seen What receives the name of each probe met, at each hit.
     */
    static void listen(StagePlay play, Consumer<String> seen)
    {
        final Actors actors = play.getActors();
        play.getSimulation().getEvents().addListener(event ->
        {
            if (event.getKind() == EventKind.HIT)
            {
                final long hero = play.getHero(0);
                if (event.getTarget() == hero && actors.exists(event.getSource()))
                {
                    seen.accept(HURT + actors.get(event.getSource()).getType());
                }
                else if (event.getSource() == hero && actors.exists(event.getTarget()))
                {
                    seen.accept(HIT + actors.get(event.getTarget()).getType());
                }
            }
        });
    }

    /**
     * No instance.
     */
    private HitProbes()
    {
        throw new UnsupportedOperationException();
    }
}
