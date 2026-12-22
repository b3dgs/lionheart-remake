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
package com.b3dgs.lionheart.reach;

import java.util.List;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.scene.StagePlay;

/**
 * A play of the stage by the keys of a route, with what the hero lost.
 */
final class Run implements AutoCloseable
{
    /** Pose of a hero at rest. */
    private static final String STAND = "stand";
    /** Distance of the actors around the hero, meters. */
    private static final double AROUND = 4.0;

    /** The play. */
    private final StagePlay play;
    /** The actions of the player in a step. */
    private final ActionFrame frame = new ActionFrame(Actions.LIST);
    /** The actions of every player. */
    private final List<ActionFrame> frames = List.of(frame);
    /** The keys of the last step. */
    private int keys;
    /** The steps played. */
    private int steps;
    /** The hit points lost. */
    private int hurts;

    /**
     * Create the run.
     * 
     * @param play The play, closed with the run.
     */
    Run(StagePlay play)
    {
        super();

        this.play = play;
    }

    /**
     * Play a route, until its end, a life lost or the end of the stage.
     * 
     * @param route The route.
     */
    void play(Route route)
    {
        for (final Hold hold : route.holds())
        {
            for (int i = 0; i < hold.steps() && !isOver(); i++)
            {
                step(hold.keys());
            }
        }
    }

    /**
     * Play a step.
     * 
     * @param held The actions held, a bit each.
     */
    void step(int held)
    {
        frame.clear();
        for (final Action action : Actions.LIST)
        {
            final int bit = Hold.bit(action);
            final boolean down = (held & bit) != 0;
            final boolean was = (keys & bit) != 0;
            if (down || was)
            {
                frame.setDigital(action, down, down && !was, !down);
            }
        }
        keys = held;
        final int before = play.getStock(0).getHitPoints();
        play.step(frames);
        hurts += Math.max(0, before - play.getStock(0).getHitPoints());
        steps++;
    }

    /**
     * Tell if the play is over for a route: a life lost or the stage ended.
     * 
     * @return {@code true} if over.
     */
    boolean isOver()
    {
        return isLost() || play.isEnded();
    }

    /**
     * Tell if the hero lost a life.
     * 
     * @return {@code true} if dying, eaten or restarted.
     */
    boolean isLost()
    {
        final Hero hero = getHero();
        return play.getRestarts(0) > 0 || hero.isDying() || hero.isEaten();
    }

    /**
     * Tell if the hero stands at rest on the ground of the level: no speed, no key held, the pose of the stand, not on
     * an object that may carry him away.
     * 
     * @return {@code true} at rest, on either side.
     */
    boolean isAtRest()
    {
        final Hero hero = getHero();
        final boolean still = keys == 0 && Double.compare(hero.getSpeedX(), 0.0) == 0 && hero.getPushed() == 0;
        return still && isStanding() && STAND.equals(play.getHeroes().getPose(hero)) && !isOver();
    }

    /**
     * Tell if the hero is on his feet on the ground of the level.
     * 
     * @return {@code true} if he is.
     */
    boolean isStanding()
    {
        final Hero hero = getHero();
        final boolean rope = hero.isHanging() || hero.isClimbing() || hero.isOnRope();
        return !rope && !hero.isInAir() && !hero.isKneeling() && hero.getGround() >= 0;
    }

    /**
     * Get what is left to the actors around the hero: the hit points of each, plus one for it. A foe hit is a state of
     * its own for a search.
     * 
     * @return The points.
     */
    int getFoes()
    {
        final Actors actors = play.getActors();
        int points = 0;
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && !actors.get(id).isDead() && Math.abs(actors.getCenterX(id) - getX()) <= AROUND)
            {
                points += Math.max(0, actors.get(id).getHitPoints()) + 1;
            }
        }
        return points;
    }

    /**
     * Get where the hero is and what he lost.
     * 
     * @return The arrival.
     */
    Arrival getArrival()
    {
        final LevelExit exit = play.getExit();
        final String name;
        if (exit == null)
        {
            name = null;
        }
        else
        {
            name = exit.name();
        }
        return new Arrival(getPlace(), steps, isAtRest() && getHero().isRight(), isLost(), hurts, name);
    }

    /**
     * Get the place of the hero.
     * 
     * @return The place.
     */
    Place getPlace()
    {
        return new Place(getX(), getFeet());
    }

    /**
     * Get the middle of the hero.
     * 
     * @return The x, meters.
     */
    double getX()
    {
        return play.getPlace(0).getX();
    }

    /**
     * Get the feet of the hero.
     * 
     * @return The feet, meters, y upwards.
     */
    double getFeet()
    {
        return play.getPlace(0).getY() - play.getPlace(0).getHeight() / 2.0;
    }

    /**
     * Get the hero.
     * 
     * @return The hero.
     */
    Hero getHero()
    {
        return play.getHeroes().get(play.getHero(0));
    }

    /**
     * Get the play.
     * 
     * @return The play.
     */
    StagePlay getPlay()
    {
        return play;
    }

    /**
     * Get the keys of the last step.
     * 
     * @return The actions held, a bit each.
     */
    int getKeys()
    {
        return keys;
    }

    /**
     * Get the steps played.
     * 
     * @return The steps.
     */
    int getSteps()
    {
        return steps;
    }

    /**
     * Get the hit points lost.
     * 
     * @return The hit points.
     */
    int getHurts()
    {
        return hurts;
    }

    @Override
    public void close()
    {
        play.close();
    }
}
