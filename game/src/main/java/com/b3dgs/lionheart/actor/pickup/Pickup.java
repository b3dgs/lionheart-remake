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
package com.b3dgs.lionheart.actor.pickup;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.CollisionLayers;

/**
 * Types 5, 38, 39, 40, 54, 60: what the hero takes by touching it (docs/reference/specs/objects-common.md, "Pickups").
 * It plays its stars; when a hero touched it in the last step, it posts the pickup with the player and its type, asks
 * for its sound even if it is not visible, and ends as stars. Its record stays used: it does not come back, not even
 * after a death.
 * 
 * <p>
 * The effect on the player is {@link PickupEffect}, applied in the same step to the stock of the player
 * ({@link com.b3dgs.lionheart.core.Simulation#getStock(int)}) with the parameter 1 of its record, the level of a sword;
 * the event then tells the listeners (panel, stage).
 */
public final class Pickup implements ActorBehaviour
{
    /** Effect of a crystal, a sword and an extra life (objects-common.md, "Type 5", "Type 54", "Type 40"). */
    public static final int SOUND_PICKUP = 0;
    /** Effect of the big potion (objects-common.md, "Type 39: big potion"). */
    public static final int SOUND_BIG_POTION = 3;
    /** Effect of the small potion (objects-common.md, "Type 38: small potion"). */
    public static final int SOUND_SMALL_POTION = 4;
    /** No effect: the amulet starts a song instead (objects-common.md, "Type 60: amulet"). */
    public static final int NO_SOUND = -1;

    /**
     * Get the effect of a type.
     * 
     * @param type The type of the pickup.
     * @return The number of the effect, {@link #NO_SOUND} for none.
     */
    public static int getSound(int type)
    {
        return switch (type)
        {
            case PickupRegistry.BIG_POTION -> SOUND_BIG_POTION;
            case PickupRegistry.SMALL_POTION -> SOUND_SMALL_POTION;
            case PickupRegistry.AMULET -> NO_SOUND;
            default -> SOUND_PICKUP;
        };
    }

    /**
     * Create the behaviour.
     */
    public Pickup()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.STAR);
        actor.setBits(Actor.CHECKING);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (actor.getContacts().isTouched() && !actors.getSimulation().isCheating())
        {
            final int player = actor.getContacts().getContact();
            final Placed placed = actor.getRecord();
            final int parameter = placed == null ? 0 : placed.getParam(1);
            PickupEffect.apply(actors.getSimulation().getStock(player), actor.getType(), parameter);
            actors.getSimulation().getEvents().pickup(player, id, actor.getType());
            final int sound = getSound(actor.getType());
            if (sound != NO_SOUND)
            {
                actors.soundAlways(id, sound);
            }
            actors.stars(id);
        }
    }

    @Override
    public int getLayer()
    {
        return CollisionLayers.PICKUP;
    }
}
