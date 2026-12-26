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
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.CollisionLayers;
import com.b3dgs.lionheart.core.Scale;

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
    /**
     * Bit of the record: it falls from its place to the first ground under it and stays there (docs/remake/battle.md,
     * "Actors"). No record of the original has it.
     */
    public static final int FALLS = 1 << 7;
    /** Effect of a crystal, a sword and an extra life (objects-common.md, "Type 5", "Type 54", "Type 40"). */
    public static final int SOUND_PICKUP = 0;
    /** Effect of the big potion (objects-common.md, "Type 39: big potion"). */
    public static final int SOUND_BIG_POTION = 3;
    /** Effect of the small potion (objects-common.md, "Type 38: small potion"). */
    public static final int SOUND_SMALL_POTION = 4;
    /** Gain of speed of the fall per step, 0.125 pixel, that of the walkers, 16.16. */
    static final int GRAVITY = 0x2000;
    /** Fastest fall, 6 pixels per step, that of the walkers, 16.16. */
    static final int FALL_MAX = 0x60000;
    /** Cells searched for the ground, from the bottom of the picture. */
    private static final int GROUND_CELLS = 1;
    /** One pixel in 16.16. */
    private static final double ONE = 0x10000;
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

    /** Speed of the fall, 16.16 pixels per step, downwards. */
    private int speed;
    /** It falls. */
    private boolean falling;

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
        falling = actor.getRecord() != null && actor.getRecord().hasFlag(FALLS);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (falling)
        {
            fall(actors, id, actor);
        }
        if (actor.getContacts().isTouched())
        {
            final int player = actor.getContacts().getContact();
            final Placed placed = actor.getRecord();
            final int parameter = placed == null ? 0 : placed.getParam(1);
            PickupEffect.apply(actors.getSimulation().getStock(player), actor.getType(), parameter);
            actors.getSimulation().getEvents().pickup(player, id, actor.getType());
            final int sound = getSound(actor.getType());
            if (sound != NO_SOUND)
            {
                ActorUnits.soundOfHero(actors, player, id, sound);
            }
            actors.stars(id);
        }
    }

    /**
     * Fall to the ground under the middle of the picture, then stay on it.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void fall(Actors actors, long id, Actor actor)
    {
        speed = Math.min(FALL_MAX, speed + GRAVITY);
        final double bottom = actors.getTransformable(id).getY() - Scale.TILE_METERS;
        double motion = -Scale.toMeters(speed / ONE);
        final ActorGround ground = actors.getGround();
        if (ground.find(actors.getCenterX(id), bottom, GROUND_CELLS) && ground.getHeight() >= bottom + motion)
        {
            motion = ground.getHeight() - bottom;
            falling = false;
        }
        actor.setMotion(0.0, motion);
    }

    @Override
    public int getLayer()
    {
        return CollisionLayers.PICKUP;
    }
}
