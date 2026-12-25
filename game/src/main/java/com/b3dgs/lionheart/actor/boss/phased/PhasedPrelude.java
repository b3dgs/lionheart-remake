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
package com.b3dgs.lionheart.actor.boss.phased;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;

/**
 * The states of boss 7 before the demon (docs/reference/specs/bosses.md, "Boss 7: before the demon"): the figure
 * sleeps, the lava rises and goes down, the statue is waited for, then the figure stands up, comes to the front and
 * changes shape.
 */
final class PhasedPrelude
{
    /** Steps of the sleep, and of the wait after the change of animation. */
    static final int SLEEP_STEPS = 151;
    /** Steps between two pixels of the rise of the lava. */
    static final int RISE_RATE = 2;
    /** Fall of the lava counter by step while it goes down. */
    static final int SINK_SPEED = 4;
    /** Steps of the stand up: 26 pictures of 4 steps, then 25 more of 4. */
    static final int STAND_STEPS = 204;
    /** Steps to the front. */
    static final int FRONT_STEPS = 116;
    /** Move down to the front, pixels per step. */
    static final double FRONT_SPEED = 0.25;
    /** Steps of the change of shape: 69 pictures of 4 steps. */
    static final int SHAPE_STEPS = 276;
    /** Move in x at the end of the change of shape, pixels. */
    static final int SHAPE_X = -11;
    /** Move in y at the end of the change of shape, pixels. */
    static final int SHAPE_Y = -72;
    /** Part of the stand up. */
    private static final int STAND_PART = 5;
    /** Chunk of the change of shape. */
    static final String GELO = "gelo";

    /**
     * Not to be created.
     */
    private PhasedPrelude()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Run a state before the demon.
     *
     * @param boss The boss.
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param state The state.
     */
    static void step(PhasedBoss boss, Actors actors, Actor actor, int state)
    {
        final int steps = boss.count();
        switch (state)
        {
            case PhasedBoss.SLEEP -> sleep(boss, actors, actor, steps);
            case PhasedBoss.RISE -> rise(boss, actors, steps);
            case PhasedBoss.SINK -> sink(boss, actors, actor);
            case PhasedBoss.WAITING -> waitStatue(boss, actors, actor);
            default -> change(boss, actors, actor, state, steps);
        }
    }

    /**
     * State -1: sleeps 151 steps seated on the throne, changes its animation, waits 151 steps, then creates the flyer.
     *
     * @param boss The boss.
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param steps The steps in the state.
     */
    private static void sleep(PhasedBoss boss, Actors actors, Actor actor, int steps)
    {
        if (steps == SLEEP_STEPS)
        {
            actor.getAnimation().nextPart();
        }
        else if (steps >= SLEEP_STEPS * 2)
        {
            final int[] place = actor.getKind().getInts(PhasedBoss.FLYER_PLACE);
            final ActorKind kind = ActorUnits.getKind(actors, actor, PhasedBoss.FLYER_ENEMY);
            if (kind != null && place.length == 2)
            {
                final long flyer = MapUnits.launch(actors, kind, place[0], place[1], Placed.LARGE_WINDOW);
                PhasedFight.get(actors).setFlyer(flyer);
            }
            boss.enter(actors, PhasedBoss.RISE);
        }
    }

    /**
     * State 0: the lava rises 1 pixel each 2 steps, 116 at most, until the flyer dies.
     *
     * @param boss The boss.
     * @param actors The actors of the play.
     * @param steps The steps in the state.
     */
    private static void rise(PhasedBoss boss, Actors actors, int steps)
    {
        final PhasedFight fight = PhasedFight.get(actors);
        if (steps % RISE_RATE == 0 && fight.getLava() < PhasedBoss.LAVA_TOP)
        {
            PhasedStatue.setLava(actors, fight.getLava() + 1);
        }
        if (!actors.exists(fight.getFlyer()))
        {
            boss.enter(actors, PhasedBoss.SINK);
        }
    }

    /**
     * State 1: the lava goes down 4 pixels per step; below 0 the statue of the map becomes an object, palette 0.
     *
     * @param boss The boss.
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private static void sink(PhasedBoss boss, Actors actors, Actor actor)
    {
        final int lava = PhasedFight.get(actors).getLava() - SINK_SPEED;
        PhasedStatue.setLava(actors, Math.max(0, lava));
        if (lava < 0)
        {
            final ActorKind statue = actor.getKind();
            PhasedStatue.write(actors, statue.getInts(PhasedBoss.STATUE), statue.getInts(PhasedBoss.EMPTY), false);
            final int[] place = actor.getKind().getInts(PhasedBoss.STATUE_PLACE);
            final ActorKind kind = ActorUnits.getKind(actors, actor, PhasedBoss.STATUE_ENEMY);
            if (kind != null && place.length == 2)
            {
                MapUnits.launch(actors, kind, place[0], place[1], Placed.LARGE_WINDOW);
            }
            boss.setPalette(0);
            boss.enter(actors, PhasedBoss.WAITING);
        }
    }

    /**
     * State 2: waits until the statue dies, then stands up.
     *
     * @param boss The boss.
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private static void waitStatue(PhasedBoss boss, Actors actors, Actor actor)
    {
        if (PhasedFight.get(actors).isStatueDead())
        {
            actor.getAnimation().start(Chunks.WARN, STAND_PART);
            boss.enter(actors, PhasedBoss.STAND);
        }
    }

    /**
     * States 3 to 5: stands up, comes to the front (palette 1), changes shape, then becomes the demon.
     *
     * @param boss The boss.
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param state The state.
     * @param steps The steps in the state.
     */
    private static void change(PhasedBoss boss, Actors actors, Actor actor, int state, int steps)
    {
        if (state == PhasedBoss.STAND && steps >= STAND_STEPS)
        {
            actor.getAnimation().start(Chunks.ATCK);
            boss.enter(actors, PhasedBoss.FRONT);
        }
        else if (state == PhasedBoss.FRONT)
        {
            boss.move(0.0, FRONT_SPEED);
            if (steps >= FRONT_STEPS)
            {
                boss.setPalette(1);
                actor.getAnimation().start(GELO);
                boss.enter(actors, PhasedBoss.SHAPE);
            }
        }
        else if (state == PhasedBoss.SHAPE && steps >= SHAPE_STEPS)
        {
            boss.move(SHAPE_X, SHAPE_Y);
            boss.quicken();
            actor.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
            boss.standUp(actors, actor);
        }
    }
}
