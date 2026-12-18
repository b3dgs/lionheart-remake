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
package com.b3dgs.lionheart.actor.device;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.core.CollisionLayers;

/**
 * Type 6: a special object that flashes when hit and does nothing else (docs/reference/specs/objects-common.md, "Type
 * 6: special object"). No stage has it. It cannot be destroyed, hurts nobody and makes no sound.
 */
public final class Target implements ActorBehaviour
{
    /** Steps of flash after a hit. */
    public static final int FLASH = 30;

    /**
     * Create the behaviour.
     */
    public Target()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.STAR);
        actor.setBits(Actor.CHECKING | Actor.HITABLE);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (actor.getFlashSteps() != 0)
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
        }
        if (actor.getContacts().isGotHit())
        {
            actor.setFlashSteps(FLASH);
        }
        actor.getAnimation().advance();
    }

    @Override
    public int getLayer()
    {
        return CollisionLayers.DEVICE;
    }
}
