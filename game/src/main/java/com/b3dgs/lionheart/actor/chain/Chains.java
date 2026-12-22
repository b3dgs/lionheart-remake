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
package com.b3dgs.lionheart.actor.chain;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Sine;

/**
 * What the chains share: the placing of a chain (docs/reference/specs/objects-swamp-tower.md, "Placing a chain").
 */
final class Chains
{
    /** Shift of a product by the sine ({@code (r * S) >> 14}). */
    static final int SINUS_SHIFT = 14;

    /**
     * Get the place of a link of a chain ({@code calcsin_kette}, objects-swamp-tower.md, "Placing a chain"): angle 0 is
     * above the centre, 128 on the right, 256 below, 384 on the left.
     * 
     * @param centreX The centre x, pixels.
     * @param centreY The centre y, pixels, y downwards.
     * @param radius The radius, pixels.
     * @param angle The angle, 0 to 511.
     * @return The target x and y, pixels, y downwards.
     */
    static int[] place(int centreX, int centreY, int radius, int angle)
    {
        final long sine = Sine.get(angle);
        final long cosine = -Sine.get(angle + Sine.QUARTER);
        return new int[]
        {
            centreX + (int) (radius * sine >> SINUS_SHIFT), centreY + (int) (radius * cosine >> SINUS_SHIFT)
        };
    }

    /**
     * Place the links of a chain: each one receives the target of its radius around its centre.
     * 
     * @param actors The actors of the play.
     * @param links The links, from the first.
     * @param count The number of links.
     * @param angle The angle, 0 to 511.
     */
    static void placeChain(Actors actors, long[] links, int count, int angle)
    {
        for (int i = 0; i < count; i++)
        {
            if (actors.exists(links[i]) && actors.get(links[i]).getBehaviour() instanceof final ChainLink link)
            {
                final int[] target = place(link.getCentreX(), link.getCentreY(), link.getRadius(), angle);
                link.setTarget(target[0], target[1]);
            }
        }
    }

    /**
     * Create a link of a chain, a part of the chain of its owner, never removed for its distance.
     * 
     * @param actors The actors of the play.
     * @param kind The kind of the link.
     * @param centreX The centre x, pixels: its place at the creation.
     * @param centreY The centre y, pixels, y downwards.
     * @param radius Its radius, pixels.
     * @param bits The bits added to its own, with {@link Actor#CHAIN}.
     * @return The link.
     */
    static long createLink(Actors actors, ActorKind kind, int centreX, int centreY, int radius, int bits)
    {
        final long id = ActorUnits.launch(actors, kind, centreX, centreY, 0);
        final Actor actor = actors.get(id);
        actor.set(bits | Actor.CHAIN);
        if (actor.getBehaviour() instanceof final ChainLink link)
        {
            link.setRadius(radius);
        }
        return id;
    }

    /**
     * Private constructor.
     */
    private Chains()
    {
        throw new UnsupportedOperationException();
    }
}
