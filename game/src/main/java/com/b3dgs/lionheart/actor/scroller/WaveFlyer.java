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
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Sine;

/**
 * Type 90, {@code FlyShadow}: a flyer of 6_1 that waves under its record
 * (docs/reference/specs/objects-castle-flight.md, "90 FlyShadow"). No parameter. Each step its animation advances, then
 * hit rule C ({@link FlashHits}); then its angle, {@value #ANGLE_START} at the start, grows by {@value #ANGLE_STEP}, it
 * moves {@value #SPEED} pixels to the left of the screen, and it is drawn and tested at {@code y + 64 + (sin >> 8)}: 0
 * to 128 pixels under its record, a wave of 128 steps.
 */
public final class WaveFlyer implements ActorBehaviour
{
    /** Angle at the start, entry of the sine. */
    static final int ANGLE_START = 128;
    /** Angle added by step. */
    static final int ANGLE_STEP = 4;
    /** Speed to the left of the screen, pixels by step. */
    static final int SPEED = 2;
    /** Middle of the wave under the record, pixels. */
    static final int MIDDLE = 64;
    /** Shift of the sine into pixels ({@code sin >> 8}). */
    private static final int WAVE_SHIFT = 8;

    /** The angle, entry of the sine. */
    private int angle = ANGLE_START;
    /** The drop under the record of this step, pixels. */
    private int drop;

    /**
     * Get the drop of an angle under the record: {@code 64 + (sin >> 8)}.
     *
     * @param angle The angle, entry of the sine.
     * @return The drop, pixels, downwards.
     */
    static int drop(int angle)
    {
        return MIDDLE + (Sine.get(angle) >> WAVE_SHIFT);
    }

    /**
     * Create the behaviour.
     */
    public WaveFlyer()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE);
        angle = ANGLE_START;
        drop = drop(angle);
        actor.setOffset(0.0, -Scale.toMeters(drop));
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (FlashHits.check(actors, id, actor, FlashHits.FLASH))
        {
            return;
        }
        angle += ANGLE_STEP;
        drop = drop(angle);
        actor.setMotion(ScreenUnits.screen(actors, -SPEED * ActorUnits.ONE), 0.0);
        actor.setOffset(0.0, -Scale.toMeters(drop));
    }

    /**
     * Get the drop under the record of this step.
     *
     * @return The drop, pixels, downwards.
     */
    public int getDrop()
    {
        return drop;
    }
}
