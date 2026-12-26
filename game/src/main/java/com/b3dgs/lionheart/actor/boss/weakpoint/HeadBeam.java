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
 *
 * <p>
 * Its {@link #getReach() reach} tells the drawing of a view wider than the original how far right of its left the beam
 * may be drawn: to the head, 2 columns left of it, so a picture of {@value #WIDTH} placed at {@code screenX + 16}
 * reaches the right edge of a wider view while the head is beyond it. Its box stays the one of its picture.
 * </p>
 */
public final class HeadBeam implements ActorBehaviour, BeamBody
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
    /** Columns of its picture. */
    public static final int WIDTH = 288;

    /** Steps since its creation. */
    private int stepCount;
    /** Columns from its left to the end of the beam at the head, {@value #WIDTH} at least. */
    private int reach = WIDTH;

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
     * Get the columns from the left of the beam to its end at the head: 2 columns left of the head.
     *
     * @param headX The x of the head, pixels.
     * @param x The x of the beam, pixels ({@link #getX(int, int)}).
     * @return The columns, {@value #WIDTH} at least: its picture when the head is near.
     */
    static int getReach(int headX, int x)
    {
        return Math.max(WIDTH, headX - BACK + WIDTH - x);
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
        reach = WIDTH;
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
        final int x = getX(fight.getHeadX(), screenX);
        reach = getReach(fight.getHeadX(), x);
        final double left = Scale.toMeters(x);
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
    int getSteps()
    {
        return stepCount;
    }

    /**
     * Get the columns from the left of the beam to its end at the head, for the drawing of a wider view: the picture of
     * {@value #WIDTH} is drawn at its left, its middle repeated left of it to the left of the view and right of it up
     * to the head or the right of the view.
     *
     * @return The columns, {@value #WIDTH} at least.
     */
    @Override
    public int getReach()
    {
        return reach;
    }
}
