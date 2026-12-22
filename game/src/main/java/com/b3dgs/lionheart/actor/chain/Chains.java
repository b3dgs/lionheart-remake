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

/**
 * What the chains share: the table of the sine (docs/reference/specs/objects-swamp-tower.md, "Root and sine") and the
 * placing of a chain ("Placing a chain").
 */
final class Chains
{
    /** Entries of the table of the sine ({@code sinus}, 33163): 640 words. */
    static final int SINUS_LENGTH = 640;
    /** Units of a turn. */
    static final int TURN = 512;
    /** Units of a quarter of a turn: the cosine of {@code a} is the entry {@code a + 128}. */
    static final int QUARTER = 128;
    /** Scale of the sine: one is 16384. */
    static final int SINUS_ONE = 16_384;
    /** Shift of a product by the sine ({@code (r * S) >> 14}). */
    static final int SINUS_SHIFT = 14;
    /** The table of the sine: entry {@code i} is 16384 x sin(2 pi i / 512), cut towards 0. */
    private static final int[] SINUS = new int[SINUS_LENGTH];

    static
    {
        for (int i = 0; i < SINUS_LENGTH; i++)
        {
            SINUS[i] = (int) (SINUS_ONE * Math.sin(2.0 * Math.PI * i / TURN));
        }
    }

    /**
     * Get an entry of the table of the sine.
     * 
     * @param index The entry, 0 to 639.
     * @return The sine, 16384 for one.
     */
    static int sinus(int index)
    {
        return SINUS[index];
    }

    /**
     * Get the place of a link of a chain ({@code calcsin_kette}, 13958-13988): angle 0 is above the centre, 128 on
     * the right, 256 below, 384 on the left.
     * 
     * @param centreX The centre x, pixels.
     * @param centreY The centre y, pixels, y downwards.
     * @param radius The radius, pixels.
     * @param angle The angle, 0 to 511.
     * @return The target x and y, pixels, y downwards.
     */
    static int[] place(int centreX, int centreY, int radius, int angle)
    {
        final long sine = SINUS[angle];
        final long cosine = -SINUS[angle + QUARTER];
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
