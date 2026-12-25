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
package com.b3dgs.lionheart.actor.ambush;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 106, a type of the remake alone: hidden in the ground, it rises when the hero comes near, sways, goes back into
 * the ground and stays hidden for a while (docs/remake/desert.md, "Actors"). Hidden, rising or going back, it shows
 * no box: nothing meets it. Out, its contact hurts and it takes the strength of the strokes without push; the last hit
 * kills it after 5 steps of flash, then it explodes. It never moves.
 *
 * <p>
 * Parameter 1: the distance between its middle and the middle of the hero at which it rises, pixels; 2: the steps it
 * sways out of the ground, and the steps it stays hidden after; 3: the hit points. It rises looking at the hero.
 * Animations: {@value #RISE} and {@value #SINK} played once, {@value #SWAY} looped; part 0 looking right, 1 looking
 * left. Hidden, it shows no picture.
 */
public final class Lurker implements ActorBehaviour
{
    /** Hidden, waiting for the hero. */
    public static final int HIDDEN = 0;
    /** Rising. */
    public static final int RISING = 1;
    /** Out, swaying. */
    public static final int SWAYING = 2;
    /** Going back into the ground. */
    public static final int SINKING = 3;
    /** Hidden for a while, the hero ignored. */
    public static final int RESTING = 4;
    /** Animation of the rise. */
    public static final String RISE = "rise";
    /** Animation out of the ground, swaying: the chunk of the walk, as every actor has one of the first chunks. */
    public static final String SWAY = "move";
    /** Animation of the way back, the rise reversed. */
    public static final String SINK = "sink";
    /** Highest distance between the feet of the hero and its feet at which it rises, pixels. */
    public static final double REACH_Y = Scale.toMeters(48.0);
    /** Parameter of the distance. */
    private static final int PARAM_DISTANCE = 1;
    /** Parameter of the steps out and hidden. */
    private static final int PARAM_STEPS = 2;
    /** Parameter of the hit points. */
    private static final int PARAM_HIT_POINTS = 3;
    /** Bits while it is out. */
    private static final int OUT = Actor.HITABLE | Actor.CHECKING | Actor.DAMAGING;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** The phase. */
    private int phase;
    /** Steps left in the phase that counts them. */
    private int counter;
    /** {@code true} when it looks right. */
    private boolean right;

    /**
     * Create the behaviour.
     */
    public Lurker()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setHitPoints(actor.getRecord().getParam(PARAM_HIT_POINTS));
        hide(actor, HIDDEN);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (hits.check(actors, id, actor, HitCheck.NO_PUSH))
        {
            return;
        }
        final int code = actor.getAnimation().advance();
        switch (phase)
        {
            case HIDDEN -> watch(actors, id, actor);
            case RISING -> rise(actor, code);
            case SWAYING -> sway(actor);
            case SINKING -> sink(actor, code);
            default -> rest();
        }
    }

    /**
     * Sway out of the ground when the rise ends, for the steps of the record.
     *
     * @param actor The trait.
     * @param code The code of the step of the animation.
     */
    private void rise(Actor actor, int code)
    {
        if (code == ActorAnimation.END)
        {
            phase = SWAYING;
            counter = actor.getRecord().getParam(PARAM_STEPS);
            actor.setBits(OUT);
            actor.getAnimation().start(SWAY, getPart());
        }
    }

    /**
     * Sink when the steps of the sway are over.
     *
     * @param actor The trait.
     */
    private void sway(Actor actor)
    {
        counter--;
        if (counter <= 0)
        {
            phase = SINKING;
            actor.setBits(0);
            actor.getAnimation().start(SINK, getPart());
        }
    }

    /**
     * Rest in the ground when the sink ends, for the steps of the record.
     *
     * @param actor The trait.
     * @param code The code of the step of the animation.
     */
    private void sink(Actor actor, int code)
    {
        if (code == ActorAnimation.END)
        {
            hide(actor, RESTING);
            counter = actor.getRecord().getParam(PARAM_STEPS);
        }
    }

    /**
     * Watch again when the steps of the rest are over.
     */
    private void rest()
    {
        counter--;
        if (counter <= 0)
        {
            phase = HIDDEN;
        }
    }

    /**
     * Hide in the ground: no picture, no box.
     *
     * @param actor The trait.
     * @param hidden The phase, {@link #HIDDEN} or {@link #RESTING}.
     */
    private void hide(Actor actor, int hidden)
    {
        phase = hidden;
        actor.setBits(0);
        actor.getAnimation().clear();
    }

    /**
     * Rise when the hero is near, looking at him.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void watch(Actors actors, long id, Actor actor)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return;
        }
        final double middle = actors.getTransformable(id).getX() + actor.getKind().getSheet().cellWidth() / 2.0;
        final double heroX = actors.getSimulation().getTransformables().get(hero).getX();
        final double feet = actors.getTransformable(id).getY() - actor.getKind().getFile().baseLine();
        final double distance = Scale.toMeters(actor.getRecord().getParam(PARAM_DISTANCE));
        if (Math.abs(heroX - middle) <= distance && Math.abs(ActorUnits.feet(actors, hero) - feet) <= REACH_Y)
        {
            right = heroX > middle;
            phase = RISING;
            actor.getAnimation().start(RISE, getPart());
        }
    }

    /**
     * Get the part of its side.
     *
     * @return 0 looking right, 1 looking left.
     */
    private int getPart()
    {
        return right ? 0 : 1;
    }

    /**
     * Get the phase.
     *
     * @return {@link #HIDDEN}, {@link #RISING}, {@link #SWAYING}, {@link #SINKING} or {@link #RESTING}.
     */
    public int getPhase()
    {
        return phase;
    }

    /**
     * Tell if it looks right.
     *
     * @return {@code true} looking right.
     */
    public boolean isRight()
    {
        return right;
    }
}
