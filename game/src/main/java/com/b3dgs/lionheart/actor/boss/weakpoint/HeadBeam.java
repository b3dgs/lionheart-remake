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
package com.b3dgs.lionheart.actor.boss.weakpoint;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 98, {@code DracheBeam}: the beam of the metal dragon, a picture of 288 x 11 pixels (docs/reference/specs/
 * objects-castle-flight.md, "98 DracheBeam"). Each step its animation advances; it is removed after {@value #STEPS}
 * steps. Its x is the smaller, unsigned, of (head x - {@value #BACK}) and ({@code screenX} + {@value #SCREEN}): a head
 * left of x 290 gives {@code screenX} + 16; its y is the one of the head, both from the point 0 of the neck
 * ({@link DragonFight#getHeadX()}). It hurts from its {@value #HURT_FIRST}th to its {@value #HURT_LAST}st step.
 */
public final class HeadBeam implements ActorBehaviour
{
    /** Steps of the beam. */
    static final int STEPS = 66;
    /** First step that hurts. */
    static final int HURT_FIRST = 24;
    /** Last step that hurts. */
    static final int HURT_LAST = 41;
    /** Columns of the beam left of the head. */
    static final int BACK = 290;
    /** Columns right of the screen of the beam at most. */
    static final int SCREEN = 16;

    /** Steps since its creation. */
    private int stepCount;

    /**
     * Get the x of the beam.
     *
     * @param headX The x of the head, pixels.
     * @param screenX The left of the screen, pixels.
     * @return The x: the smaller, unsigned, of {@code headX - 290} and {@code screenX + 16}.
     */
    static int getX(int headX, int screenX)
    {
        final int back = headX - BACK;
        final int screen = screenX + SCREEN;
        return Integer.compareUnsigned(back, screen) < 0 ? back : screen;
    }

    /**
     * Create the behaviour.
     */
    public HeadBeam()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(0);
        actor.getAnimation().start(Chunks.MOVE);
        stepCount = 0;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        stepCount++;
        actor.getAnimation().advance();
        if (stepCount > STEPS)
        {
            actors.erase(id);
            return;
        }
        actor.setBits(stepCount >= HURT_FIRST && stepCount <= HURT_LAST ? Actor.CHECKING | Actor.DAMAGING : 0);
        final DragonFight fight = DragonFight.get(actors);
        final int screenX = (int) Math.floor(Scale.toPixels(actors.getGround().getScreenX()));
        final double left = Scale.toMeters(getX(fight.getHeadX(), screenX));
        final double top = BossPart.get(actors).toMetersY(fight.getHeadY());
        final Transformable transformable = actors.getTransformable(id);
        if (stepCount == 1)
        {
            transformable.setPosition(left, top);
            transformable.setPreviousPosition(left, top);
        }
        else
        {
            actor.setMotion(left - transformable.getX(), top - transformable.getY());
        }
    }

    /**
     * Get the steps since its creation.
     *
     * @return The steps.
     */
    public int getSteps()
    {
        return stepCount;
    }
}
