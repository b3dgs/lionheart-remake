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
import com.b3dgs.lionheart.actor.Placed;

/**
 * Type 97, {@code MagicFire}: a magic fire thrown by the caster of type 91
 * (docs/reference/specs/objects-castle-flight.md, "97 MagicFire"). It moves by the speed its caster gives, relative to
 * the screen, hurts, cannot be destroyed, and is removed once {@code x + 32} is left of the screen, or by its window.
 * Parameters: 1 the speed x, 2 the speed y, in 1/16 pixel by step, to the right and down.
 */
public final class MagicFire implements ActorBehaviour
{
    /** Margin of the removal at the left of the screen, pixels ({@code x + 32 < screenX}). */
    static final int LEFT_MARGIN = 32;
    /** Parameter of the speed x. */
    private static final int PARAM_X = 1;
    /** Parameter of the speed y. */
    private static final int PARAM_Y = 2;
    /** A sixteenth of a pixel in 16.16. */
    private static final int SIXTEENTH = ActorUnits.ONE / 16;

    /** Speed x, 16.16, to the right. */
    private int speedX;
    /** Speed y, 16.16, down. */
    private int speedY;

    /**
     * Create the behaviour.
     */
    public MagicFire()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE);
        final Placed placed = actor.getRecord();
        speedX = placed.getParamCount() >= PARAM_X ? placed.getParam(PARAM_X) * SIXTEENTH : 0;
        speedY = placed.getParamCount() >= PARAM_Y ? placed.getParam(PARAM_Y) * SIXTEENTH : 0;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (ScreenUnits.isLeftOfScreen(actors, id, LEFT_MARGIN))
        {
            actors.erase(id);
            return;
        }
        actor.getAnimation().advance();
        actor.setMotion(ScreenUnits.screen(actors, speedX), ActorUnits.down(speedY));
    }

    /**
     * Get the speed x.
     *
     * @return The speed, 16.16, to the right of the screen.
     */
    public int getSpeedX()
    {
        return speedX;
    }

    /**
     * Get the speed y.
     *
     * @return The speed, 16.16, down.
     */
    public int getSpeedY()
    {
        return speedY;
    }
}
