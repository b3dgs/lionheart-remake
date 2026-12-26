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

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossBody;
import com.b3dgs.lionheart.network.Shown;
import com.b3dgs.lionheart.network.ShownBoss;

/**
 * The behaviour of an actor that a guest shows and never runs: what the drawing reads of a boss.
 */
class MirrorBehaviour implements ActorBehaviour, BossBody
{
    /** The colours of the body. */
    private final int[] colours = new int[COLOURS];
    /** The picture of the body. */
    private int picture = NO_PICTURE;
    /** {@code true} if the colours are used. */
    private boolean coloured;

    /**
     * Create the behaviour of an actor without a body.
     */
    MirrorBehaviour()
    {
        super();
    }

    /**
     * Show the body of a boss.
     * 
     * @param shown The body of the host.
     */
    final void show(Shown shown)
    {
        picture = shown.get(ShownBoss.PICTURE);
        coloured = shown.get(ShownBoss.COLOURED) != 0;
        for (int i = 0; i < colours.length; i++)
        {
            colours[i] = shown.get(ShownBoss.BODY_COLOURS.get(i));
        }
    }

    @Override
    public final void init(Actors actors, long id, Actor actor)
    {
        // The host starts it.
    }

    @Override
    public final void step(Actors actors, long id, Actor actor)
    {
        // The host runs it.
    }

    @Override
    public final int getPicture()
    {
        return picture;
    }

    @Override
    public final boolean hasColours()
    {
        return coloured;
    }

    @Override
    public final void getColours(int[] values)
    {
        System.arraycopy(colours, 0, values, 0, colours.length);
    }
}
