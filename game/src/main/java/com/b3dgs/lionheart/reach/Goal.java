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

import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionheart.scene.StagePlay;
import com.b3dgs.lionheart.stage.StageProgress;

/**
 * What a route has to reach: a place where the hero ends at rest, a checkpoint he touches or an exit he takes.
 */
public final class Goal
{
    /** Finest tolerance of a place, meters: under the rounding of the positions of the game. */
    static final double EXACT = 1.0E-6;
    /** Rows of the body of the hero over his feet: an area is met by the body, over the feet. */
    private static final int BODY = 3;
    /** Half a pixel, meters: the feet of two places on the same ground. */
    private static final double SAME_FEET = 1.0 / 32.0;

    /** The name of the checkpoint or of the exit, empty for a place. */
    private final String name;
    /** The checkpoint, {@code null} for none. */
    private final LevelCheckpoint checkpoint;
    /** {@code true} to end at rest. */
    private final boolean rest;
    /** The area, the one of the feet for a place. */
    private final LevelArea area;
    /** The place where the hero ends, {@code null} for an area. */
    private final Place place;
    /** The most distance to the place, meters. */
    private final double tolerance;

    /**
     * Create a goal.
     * 
     * @param name The name of the checkpoint or of the exit, empty for a place.
     * @param checkpoint The checkpoint, {@code null} for none.
     * @param area The area.
     * @param place The place where the hero ends at rest, {@code null} for an area.
     * @param tolerance The most distance to the place, meters.
     */
    private Goal(String name, LevelCheckpoint checkpoint, LevelArea area, Place place, double tolerance)
    {
        super();

        this.name = name;
        this.checkpoint = checkpoint;
        this.area = area;
        this.place = place;
        this.tolerance = tolerance;
        rest = place != null;
    }

    /**
     * End at rest at a place, looking to the right, so that another route can start there.
     * 
     * @param place The place, its feet on the ground.
     * @param tolerance The most distance between the middle of the hero and the place, meters, 0 for exactly there.
     * @return The goal.
     */
    public static Goal stand(Place place, double tolerance)
    {
        final LevelArea area = new LevelArea(place.x(), place.feet(), EXACT, EXACT);
        return new Goal("", null, area, place, Math.max(EXACT, tolerance));
    }

    /**
     * Touch a checkpoint of the level.
     * 
     * @param checkpoint The checkpoint.
     * @return The goal.
     */
    public static Goal checkpoint(LevelCheckpoint checkpoint)
    {
        return new Goal(checkpoint.name(), checkpoint, checkpoint.area(), null, 0.0);
    }

    /**
     * Take an exit of the level.
     * 
     * @param exit The exit.
     * @return The goal.
     */
    public static Goal exit(LevelExit exit)
    {
        return new Goal(exit.name(), null, exit.area(), null, 0.0);
    }

    /**
     * Tell if the hero has to end at rest.
     * 
     * @return {@code true} for a place, {@code false} for a checkpoint or an exit.
     */
    boolean isRest()
    {
        return rest;
    }

    /**
     * Tell if a run meets the goal in its last step, the life of the hero kept.
     * 
     * @param run The run.
     * @return {@code true} if met.
     */
    boolean isMet(Run run)
    {
        final boolean met;
        if (run.isLost())
        {
            met = false;
        }
        else if (rest)
        {
            met = run.isAtRest() && run.getHero().isRight() && isLevel(run) && Math.abs(getAside(run)) <= tolerance;
        }
        else if (checkpoint == null)
        {
            met = name.equals(run.getArrival().exit());
        }
        else
        {
            met = run.getPlay().getProgress().getOrder() == checkpoint.order() || isTouched(run.getPlay());
        }
        return met;
    }

    /**
     * Tell if the body of the hero touches the area, as {@link StageProgress} does.
     * 
     * @param play The play.
     * @return {@code true} if he touches it.
     */
    private boolean isTouched(StagePlay play)
    {
        final Box body = new Box();
        StageProgress.setBox(body, play.getFights().getHeroBody(), play.getHero(0));
        return body.overlaps(new Box(area.x() + area.width() / 2.0,
                                     area.y() + area.height() / 2.0,
                                     area.width(),
                                     area.height()));
    }

    /**
     * Tell if the feet of the hero are on the ground of the place.
     * 
     * @param run The run.
     * @return {@code true} if they are.
     */
    boolean isLevel(Run run)
    {
        return Math.abs(run.getFeet() - place.feet()) <= SAME_FEET;
    }

    /**
     * Get the way from the hero to the place.
     * 
     * @param run The run.
     * @return The distance, meters, positive when the place is on his right.
     */
    double getAside(Run run)
    {
        return place.x() - run.getX();
    }

    /**
     * Get the most distance to the place.
     * 
     * @return The distance, meters.
     */
    double getTolerance()
    {
        return tolerance;
    }

    /**
     * Get the first column of the feet that meet the goal.
     * 
     * @return The column.
     */
    int getLeft()
    {
        return (int) Math.floor(area.x());
    }

    /**
     * Get the last column of the feet that meet the goal.
     * 
     * @return The column.
     */
    int getRight()
    {
        return Math.max(getLeft(), (int) Math.ceil(area.x() + area.width()) - 1);
    }

    /**
     * Get the first row of the feet that meet the goal: an area is met by the body, over them.
     * 
     * @return The row, from the bottom.
     */
    int getBottom()
    {
        final int row = (int) Math.floor(area.y() + SAME_FEET);
        if (rest)
        {
            return row;
        }
        return Math.max(0, row - BODY);
    }

    /**
     * Get the last row of the feet that meet the goal.
     * 
     * @return The row, from the bottom.
     */
    int getTop()
    {
        return Math.max(getBottom(), (int) Math.ceil(area.y() + area.height()) - 1);
    }

    @Override
    public String toString()
    {
        if (rest)
        {
            return place.toString();
        }
        return name;
    }
}
