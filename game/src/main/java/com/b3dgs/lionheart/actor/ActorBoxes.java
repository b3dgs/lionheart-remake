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
package com.b3dgs.lionheart.actor;

import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionengine.traits.CollisionRole;
import com.b3dgs.lionheart.core.CollisionLayers;

/**
 * The boxes of the actors: their place and what they meet.
 */
final class ActorBoxes
{
    /**
     * Place the box of an actor and choose what it meets from its bits: a walkable one carries the hero (a platform), a
     * blocking one stops him at its sides (solid, collisions.md "Contacts with the objects", second pass).
     * 
     * @param actor The actor.
     * @param box Its box.
     */
    static void update(Actor actor, Collidable box)
    {
        final ActorKind kind = actor.getKind();
        final ActorBox read = kind.getFile().box();
        final double width = read != null ? read.width() : kind.getSheet().cellWidth();
        final double height = read != null ? read.height() : kind.getSheet().cellHeight();
        final double x = read != null ? read.x() : 0.0;
        final double top = read != null ? read.top() : 0.0;
        box.setSize(width, height);
        box.setOffset(x + width / 2.0 + actor.getOffsetX(), top - height / 2.0 + actor.getOffsetY());
        final boolean shown = actor.isShown();
        setRole(actor, box, shown);
        final int touching = Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING | Actor.WALKABLE;
        box.setMask(shown && actor.has(touching) ? CollisionLayers.HERO | CollisionLayers.STROKE : 0);
    }

    /**
     * Choose the role of the box of an actor: a walkable one is a platform, a blocking one whose behaviour is solid
     * stops the hero, the others are triggers on the layer of their behaviour.
     * 
     * @param actor The actor.
     * @param box Its box.
     * @param shown {@code true} if it is shown.
     */
    private static void setRole(Actor actor, Collidable box, boolean shown)
    {
        final boolean walkable = shown && actor.has(Actor.WALKABLE);
        final boolean blocking = shown && !walkable && actor.has(Actor.BLOCKING) && actor.getBehaviour().isSolid();
        if (walkable)
        {
            box.setRole(CollisionRole.PLATFORM);
            box.setLayer(CollisionLayers.PLATFORM);
        }
        else if (blocking)
        {
            box.setRole(CollisionRole.SOLID);
            box.setLayer(CollisionLayers.PLATFORM | actor.getBehaviour().getLayer());
        }
        else
        {
            box.setRole(CollisionRole.NONE);
            box.setLayer(actor.getBehaviour().getLayer());
        }
        box.setTrigger(!walkable && !blocking);
    }

    /**
     * No instance.
     */
    private ActorBoxes()
    {
        throw new UnsupportedOperationException();
    }
}
