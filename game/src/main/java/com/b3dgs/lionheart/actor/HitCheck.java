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
package com.b3dgs.lionheart.actor;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;

/**
 * The common reaction of an actor to the strokes (docs/reference/specs/objects.md, "GegnerHitCheck"), one per
 * object, holding its push: the sound, the hit points, the flash, the push back and the death by explosion. During the
 * reaction the routine of the object stops and its animation does not advance. An object that dies by falling
 * explodes once its middle is under the water line ({@code realWaterLine}, {@link ActorGround#getWater()}) or its box
 * reaches the ground.
 */
public final class HitCheck
{
    /** Pose of a hit without push. */
    public static final int NO_PUSH = -1;
    /** Pose of a hit without push, the object falling when it dies. */
    public static final int FALLS = -2;
    /** Effect of a hit (objects.md, "GegnerHitCheck", A.2). */
    public static final int SOUND_HIT = 7;
    /** Steps of flash after a hit that leaves hit points (objects.md, "GegnerHitCheck", A.3). */
    public static final int FLASH_HIT = 10;
    /** Steps of flash after a fatal hit (objects.md, "GegnerHitCheck", A.4). */
    public static final int FLASH_DEATH = 5;
    /** Chunk of the pose when hit. */
    private static final String JUMP = "jump";
    /** Push after a hit, 2 pixels per step ({@code $20000}). */
    private static final double PUSH = Scale.toMeters(2.0);
    /** Change of the push per step, 0.125 pixel ({@code $2000}) (objects.md, "GegnerHitCheck"). */
    private static final double PUSH_CHANGE = Scale.toMeters(0.125);
    /** Step against a wall, 2 pixels. */
    private static final double WALL = Scale.toMeters(2.0);
    /** Start of the search of the ground above the feet, 16 pixels (objects.md, "GegnerHitCheck"). */
    private static final double GROUND_START = Scale.toMeters(16.0);
    /** Cells of the search of the ground (objects.md, "GegnerHitCheck"). */
    private static final int GROUND_CELLS = 3;
    /** Pixels the middle of a falling object goes under the water line before it explodes (C, {@code m > line}). */
    private static final double UNDER_WATER = 1.0;
    /** Error of the sums of the positions, pixels. */
    private static final double EPSILON = 1.0E-6;

    /** Horizontal push, meters per step, to the right. */
    private double pushX;
    /** Vertical push, meters per step, upwards. */
    private double pushY;

    /**
     * Create the reaction of an object.
     */
    public HitCheck()
    {
        super();
    }

    /**
     * Run the reaction of the step.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param pose The part of the chunk {@code jump} shown when hit, with a push; or {@link #NO_PUSH}, {@link #FALLS}.
     * @return {@code true} if the reaction runs: the routine of the object ends for this step.
     */
    public boolean check(Actors actors, long id, Actor actor, int pose)
    {
        final boolean runs;
        if (actor.getFlashSteps() == 0)
        {
            runs = actor.getContacts().isGotHit() && hit(actors, id, actor, pose);
        }
        else if (!actor.isDead())
        {
            pushed(actors, id, actor, pose);
            runs = true;
        }
        else
        {
            dying(actors, id, actor, pose);
            runs = true;
        }
        return runs;
    }

    /**
     * Take a hit seen in this step (A).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param pose The pose.
     * @return {@code true}.
     */
    private boolean hit(Actors actors, long id, Actor actor, int pose)
    {
        actors.sound(id, SOUND_HIT);
        actor.hit(actor.getContacts().getStrength());
        pushX = 0.0;
        pushY = 0.0;
        if (actor.isDead())
        {
            actor.clear(Actor.CHECKING);
            actor.setFlashSteps(pose == FALLS ? FLASH_HIT : FLASH_DEATH);
        }
        else
        {
            if (pose >= 0)
            {
                actor.getAnimation().start(JUMP, pose);
                pushX = PUSH * actor.getContacts().getWay();
            }
            actor.setFlashSteps(FLASH_HIT);
        }
        return true;
    }

    /**
     * Pushed back with hit points left (B).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param pose The pose.
     */
    private void pushed(Actors actors, long id, Actor actor, int pose)
    {
        actor.setFlashSteps(actor.getFlashSteps() - 1);
        if (pose >= 0)
        {
            pushX = toward0(pushX);
            pushY -= PUSH_CHANGE;
            land(actors, id, actor);
            actor.setMotion(pushX, pushY);
        }
    }

    /**
     * Stop at the walls and land on the ground (B.3).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void land(Actors actors, long id, Actor actor)
    {
        final Transformable transformable = actors.getTransformable(id);
        final double baseLine = actor.getKind().getFile().baseLine();
        final double feet = transformable.getY() - baseLine;
        final ActorGround ground = actors.getGround();
        if (ground.find(actors.getCenterX(id), feet + GROUND_START, GROUND_CELLS))
        {
            wall(transformable, ground);
            if (feet < ground.getHeight())
            {
                transformable.setPosition(transformable.getX(), ground.getHeight() + baseLine);
                pushY = 0.0;
            }
        }
    }

    /**
     * Turn the push at a wall (B.3).
     * 
     * @param transformable The position of the object.
     * @param ground The ground found.
     */
    private void wall(Transformable transformable, ActorGround ground)
    {
        final int value = ground.getValue();
        if ((value & ActorGround.HURTS) == 0 && (value & ~ActorGround.SLOPE) != 0)
        {
            if (pushX < 0.0 && (value & ActorGround.WALL_LEFT) != 0)
            {
                transformable.setPosition(transformable.getX() + WALL, transformable.getY());
                pushX = -pushX;
            }
            else if (pushX >= 0.0 && (value & ActorGround.WALL_RIGHT) != 0)
            {
                transformable.setPosition(transformable.getX() - WALL, transformable.getY());
                pushX = -pushX;
            }
        }
    }

    /**
     * Dying, the flash running (C).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param pose The pose.
     */
    private void dying(Actors actors, long id, Actor actor, int pose)
    {
        if (pose == FALLS)
        {
            final int flash = actor.getFlashSteps() - 1;
            actor.setFlashSteps(Math.max(2, flash));
            pushY -= PUSH_CHANGE;
            final double middle = (actors.getTop(id) + actors.getBottom(id)) / 2.0;
            if (isUnderWater(actors.getGround().getWater(), middle) || isOnGround(actors, id, middle))
            {
                actors.explode(id);
            }
            else
            {
                actor.setMotion(pushX, pushY);
            }
        }
        else
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
            if (actor.getFlashSteps() == 0)
            {
                actors.explode(id);
            }
        }
    }

    /**
     * Tell if a falling object reached the ground: the search from 16 pixels over its middle finds a line at its bottom
     * or over it ({@code ground <= geg_y2}).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param middle The middle of its hit box, m, y upwards.
     * @return {@code true} on the ground.
     */
    private static boolean isOnGround(Actors actors, long id, double middle)
    {
        final double line = actors.getGround().findLine(actors.getCenterX(id), middle + GROUND_START, GROUND_CELLS);
        return !Double.isNaN(line) && line >= actors.getBottom(id);
    }

    /**
     * Tell if the middle of a falling object is under the water line ({@code m > realWaterLine}, unsigned, in whole
     * pixels downwards: one pixel under it at least).
     * 
     * @param water The water line, m, y upwards, {@link Double#NaN} for none.
     * @param middle The middle of the hit box, m, y upwards.
     * @return {@code true} if it is under the water.
     */
    private static boolean isUnderWater(double water, double middle)
    {
        return Scale.toPixels(water - middle) >= UNDER_WATER - EPSILON;
    }

    /**
     * Bring a push towards 0.
     * 
     * @param push The push.
     * @return The push 0.125 pixel nearer to 0, 0 at most.
     */
    private static double toward0(double push)
    {
        if (push > 0.0)
        {
            return Math.max(0.0, push - PUSH_CHANGE);
        }
        return Math.min(0.0, push + PUSH_CHANGE);
    }
}
