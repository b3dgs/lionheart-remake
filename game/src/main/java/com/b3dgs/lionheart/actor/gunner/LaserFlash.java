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
package com.b3dgs.lionheart.actor.gunner;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;

/**
 * Types 72 and 73: the flashes of the laser and its beam (docs/reference/specs/objects-castle-flight.md, "72, 73
 * LaserFlash"): the animation advances, the laser moves them. The flashes do not hurt; the beam hurts with the box of
 * its whole picture, 16 x 128 pixels, although its drawing is cut at the ground.
 */
public final class LaserFlash implements ActorBehaviour
{
    /**
     * Create the behaviour.
     */
    public LaserFlash()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(actor.getType() == GunnerRegistry.LASER_BEAM ? Actor.CHECKING | Actor.DAMAGING : 0);
        actor.getAnimation().start(Chunks.MOVE);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
    }
}
