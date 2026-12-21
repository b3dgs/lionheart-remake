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

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.Actors;

/**
 * Animations started together on the demon of the last boss and its parts.
 */
final class PhasedAnimations
{
    /**
     * Start a chunk on the demon and its parts.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param parts The identifiers of the parts.
     * @param chunk The chunk.
     */
    static void startAll(Actors actors, Actor actor, long[] parts, String chunk)
    {
        actor.getAnimation().start(chunk);
        for (final long part : parts)
        {
            if (actors.exists(part))
            {
                actors.get(part).getAnimation().start(chunk);
            }
        }
    }

    /**
     * Start a chunk played backwards on the demon and its parts ({@link ActorAnimation#startBackward(String)}).
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param parts The identifiers of the parts.
     * @param chunk The chunk.
     */
    static void startAllBackward(Actors actors, Actor actor, long[] parts, String chunk)
    {
        actor.getAnimation().startBackward(chunk);
        for (final long part : parts)
        {
            if (actors.exists(part))
            {
                actors.get(part).getAnimation().startBackward(chunk);
            }
        }
    }

    /**
     * Private constructor.
     */
    private PhasedAnimations()
    {
        throw new UnsupportedOperationException();
    }
}
