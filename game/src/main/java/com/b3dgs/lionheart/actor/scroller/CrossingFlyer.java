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

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;

/**
 * Type 94, {@code QuerDurch}: a flyer of 6_1 that comes from behind the hero and crosses the screen
 * (docs/reference/specs/objects-castle-flight.md, "94 QuerDurch"). No parameter; the x of its record only says when it
 * appears: its first step puts it at {@code screenX} - {@value #BEHIND}, at the height of its record. Its
 * {@code screenX} is the one of a picture of the original at the left of the window of the logic
 * (docs/remake/views.md, "Decisions", 3): it enters from outside every view drawn. Hit rule C with
 * {@value FlashHits#FLASH_LONG} ({@link FlashHits}). Relative to the screen:
 * <ol>
 * <li>enter: {@value #ENTER} pixels to the right by step while {@code x <= screenX}; the step that finds it inside
 * still moves; the animation does not advance;</li>
 * <li>rest: {@value #REST} steps without movement nor animation;</li>
 * <li>charge: the effect of its value {@value #CHARGE_SOUND} in its first step, then {@value #CHARGE} pixels to the
 * right by step with the animation, through the screen.</li>
 * </ol>
 */
public final class CrossingFlyer implements ActorBehaviour
{
    /** Name of the value of the type file: the effect of the charge. */
    public static final String CHARGE_SOUND = "chargeSound";
    /** Phase: it enters. */
    public static final int ENTER_PHASE = 0;
    /** Phase: it rests. */
    public static final int REST_PHASE = 1;
    /** Phase: it charges. */
    public static final int CHARGE_PHASE = 2;
    /** Columns left of the screen where it appears. */
    static final int BEHIND = 64;
    /** Speed of the entry, pixels by step. */
    static final int ENTER = 2;
    /** Steps of rest. */
    static final int REST = 49;
    /** Speed of the charge, pixels by step. */
    static final int CHARGE = 4;

    /** The phase. */
    private int phase = ENTER_PHASE;
    /** {@code true} once placed behind the screen. */
    private boolean placed;
    /** Steps of rest left. */
    private int counter;
    /** {@code true} once the effect of the charge is asked. */
    private boolean charged;

    /**
     * Create the behaviour.
     */
    public CrossingFlyer()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE);
        phase = ENTER_PHASE;
        placed = false;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final Transformable transformable = actors.getTransformable(id);
        if (!placed)
        {
            placed = true;
            ScreenUnits.jump(actors, id, ScreenUnits.screenLeft(actors) - BEHIND, ActorUnits.y(transformable.getY()));
        }
        if (FlashHits.check(actors, id, actor, FlashHits.FLASH_LONG))
        {
            return;
        }
        switch (phase)
        {
            case ENTER_PHASE -> enter(actors, actor, ActorUnits.x(transformable.getX()));
            case REST_PHASE -> rest(actors, actor);
            default -> charge(actors, id, actor);
        }
    }

    /**
     * Enter from the left until inside the screen.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param x Its x, pixels.
     */
    private void enter(Actors actors, Actor actor, int x)
    {
        if (x > ScreenUnits.screenLeft(actors))
        {
            phase = REST_PHASE;
            counter = REST;
        }
        actor.setMotion(ScreenUnits.screen(actors, ENTER * ActorUnits.ONE), 0.0);
    }

    /**
     * Rest without movement nor animation.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void rest(Actors actors, Actor actor)
    {
        actor.setMotion(ScreenUnits.screen(actors, 0), 0.0);
        counter--;
        if (counter <= 0)
        {
            phase = CHARGE_PHASE;
        }
    }

    /**
     * Charge through the screen.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void charge(Actors actors, long id, Actor actor)
    {
        if (!charged)
        {
            charged = true;
            ActorUnits.sound(actors, id, actor, CHARGE_SOUND);
        }
        actor.getAnimation().advance();
        actor.setMotion(ScreenUnits.screen(actors, CHARGE * ActorUnits.ONE), 0.0);
    }

    /**
     * Get the phase.
     *
     * @return {@link #ENTER_PHASE}, {@link #REST_PHASE} or {@link #CHARGE_PHASE}.
     */
    public int getPhase()
    {
        return phase;
    }
}
