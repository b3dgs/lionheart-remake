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

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;

/**
 * Hit rule C of the flyers of world 6, types 90 to 95 (docs/reference/specs/objects-castle-flight.md, "Hit rules"), at
 * the start of the step:
 * <ol>
 * <li>if the flash counter is not 0, it loses 1 in the first step of a frame only; at 0 the object can be hit
 * again;</li>
 * <li>else, if it was hit, it cannot be hit any more, the flash counter is set (7, or 9 for types 94 and 95), the
 * strength is taken from the hit points: below 0 it explodes and the step ends; with exactly 0 it lives.</li>
 * </ol>
 * There is no sound for the hit; the object goes on moving and shooting while it flashes. The hit points are those of
 * the {@link Actor}, which may go below 0 here.
 */
final class FlashHits
{
    /** Flash counter after a hit, frames. */
    static final int FLASH = 7;
    /** Flash counter after a hit of types 94 and 95, frames. */
    static final int FLASH_LONG = 9;

    /**
     * Private constructor.
     */
    private FlashHits()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Run the rule at the start of the step; an object killed explodes.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param flash The flash counter after a hit.
     * @return {@code true} if it exploded: the step ends.
     */
    static boolean check(Actors actors, long id, Actor actor, int flash)
    {
        if (isKilled(actors, actor, flash))
        {
            actors.explode(id);
            return true;
        }
        return false;
    }

    /**
     * Count the flash in the first step of a frame: at 0 the object can be hit again.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    static void countFlash(Actors actors, Actor actor)
    {
        if (ScreenUnits.isFirstStep(actors))
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
            if (actor.getFlashSteps() == 0)
            {
                actor.set(Actor.HITABLE);
            }
        }
    }

    /**
     * Run the rule at the start of the step, without the explosion.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param flash The flash counter after a hit.
     * @return {@code true} if a hit left it below 0 hit points.
     */
    static boolean isKilled(Actors actors, Actor actor, int flash)
    {
        if (actor.getFlashSteps() != 0)
        {
            countFlash(actors, actor);
        }
        else if (actor.getContacts().isGotHit())
        {
            actor.clear(Actor.HITABLE);
            actor.setFlashSteps(flash);
            final int left = actor.getHitPoints() - actor.getContacts().getStrength();
            actor.setHitPoints(left);
            return left < 0;
        }
        return false;
    }
}
