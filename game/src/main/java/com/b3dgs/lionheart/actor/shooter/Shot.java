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
package com.b3dgs.lionheart.actor.shooter;

import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;

/**
 * Type 19: a shot, made by the shooters of every world or placed (docs/reference/specs/objects-swamp-tower.md,
 * "Type 19: shot"). It flies at its stored speed, may home on the hero, and explodes at a contact with the hero, at a
 * stroke or in a wall.
 * 
 * <p>
 * Parameters, words: 1-2 and 3-4 the stored speeds x and y (longs, 16.16, positive to the left and up), 5 the homing
 * strength (0 for none), 6 the highest speed in hundredths. Low bits of the flags of its record: {@link #DESTRUCTIBLE},
 * {@link #THROUGH_WALLS}, {@link #COUNTED}. A counted shot lowers the count of the nest that made it at its end
 * (requirement B15: each nest counts its own).
 */
public final class Shot implements ActorBehaviour
{
    /** Bit of the record: a stroke can destroy it. */
    public static final int DESTRUCTIBLE = 1;
    /** Bit of the record: it goes through walls. */
    public static final int THROUGH_WALLS = 1 << 1;
    /** Bit of the record: it lowers the count of its nest at its end, removed when far from the screen. */
    public static final int COUNTED = 1 << 3;
    /** Steps before the walls are looked at: from the 11th step on (point 4). */
    public static final int WALL_DELAY = 10;
    /** Margin out of the screen that ends a counted shot, pixels (point 2). */
    public static final int MARGIN = 64;
    /** Width of the screen of the test, more than the view of 320 pixels (point 2: {@code screenX + 336}). */
    private static final int SCREEN_EXTRA = 16;
    /** Line looked at under the position for the walls, pixels (point 4: {@code y + 3}). */
    private static final int WALL_LINE = 3;
    /** Random range of the aim of the homing ({@code random & 127}). */
    private static final int AIM_RANGE = 128;
    /** Half of the random range of the aim. */
    private static final int AIM_HALF = 64;
    /** Height of the aim over the feet of the hero, pixels ({@code heroY - 30}). */
    private static final int AIM_HEIGHT = 30;
    /** Shift of the homing over its strength ({@code strength + 8}). */
    private static final int HOMING_SHIFT = 8;
    /** Shift of the friction ({@code v >> 8}). */
    private static final int FRICTION = 8;
    /** Bits of a word. */
    private static final int WORD = 16;
    /** Mask of a word. */
    private static final int WORD_MASK = 0xFFFF;
    /** First parameter of the speed x. */
    private static final int PARAM_X = 1;
    /** First parameter of the speed y. */
    private static final int PARAM_Y = 3;
    /** Parameter of the homing strength. */
    private static final int PARAM_STRENGTH = 5;
    /** Parameter of the highest speed. */
    private static final int PARAM_LIMIT = 6;
    /** Small height inside a cell, meters. */
    private static final double INSIDE = 1.0E-6;

    /** Stored speed x, 16.16, positive to the left. */
    private int speedX;
    /** Stored speed y, 16.16, positive upwards. */
    private int speedY;
    /** Homing strength, 0 for none. */
    private int strength;
    /** Highest speed of the homing, 16.16. */
    private int limit;
    /** Steps before the walls are looked at. */
    private int wallDelay;
    /** The nest that made it, {@code null} for none. */
    private Nest owner;

    /**
     * Get the parameters of the record of a shot.
     * 
     * @param speedX The stored speed x, 16.16, positive to the left.
     * @param speedY The stored speed y, 16.16, positive upwards.
     * @param strength The homing strength, 0 for none.
     * @param limit The highest speed in hundredths, used only when homing.
     * @return The parameters, words.
     */
    public static int[] params(int speedX, int speedY, int strength, int limit)
    {
        return new int[]
        {
            speedX >> WORD, speedX & WORD_MASK, speedY >> WORD, speedY & WORD_MASK, strength, limit
        };
    }

    /**
     * Get a long of two words of a record.
     * 
     * @param placed The record.
     * @param first The number of the high word.
     * @return The long.
     */
    private static int getLong(Placed placed, int first)
    {
        return placed.getParam(first) << WORD | placed.getParam(first + 1) & WORD_MASK;
    }

    /**
     * Create the behaviour.
     */
    public Shot()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        actor.getAnimation().start(Chunks.MOVE);
        actor.setBits(Actor.CHECKING
                      | Actor.DAMAGING
                      | Actor.DAMAGING_ONLY
                      | (placed.hasFlag(DESTRUCTIBLE) ? Actor.HITABLE : 0));
        speedX = getLong(placed, PARAM_X);
        speedY = getLong(placed, PARAM_Y);
        strength = placed.getParam(PARAM_STRENGTH);
        limit = placed.getParam(PARAM_LIMIT) * Units.HUNDREDTHS;
        wallDelay = WALL_DELAY;
        owner = null;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        final Placed placed = actor.getRecord();
        if (placed.hasFlag(COUNTED) && isFar(actors, id))
        {
            release();
            actors.erase(id);
        }
        else if (actor.getContacts().isTouched() || actor.getContacts().isGotHit() || isInWall(actors, id, placed))
        {
            end(actors, id, placed);
        }
        else
        {
            if (strength > 0)
            {
                home(actors, id);
            }
            final ShotField field = ShotField.get(actors);
            final int returned = field.isBoss() ? speedX : speedX - field.getForceX();
            actor.setMotion(Units.motionX(returned), Units.motionY(speedY));
        }
    }

    /**
     * Tell if it is in a wall: any ground in the cell under its position, from the 11th step on (point 4).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param placed Its record.
     * @return {@code true} if it ends in a wall.
     */
    private boolean isInWall(Actors actors, long id, Placed placed)
    {
        if (placed.hasFlag(THROUGH_WALLS))
        {
            return false;
        }
        wallDelay = Math.max(-1, wallDelay - 1);
        final Transformable transformable = actors.getTransformable(id);
        final double y = transformable.getY() - Scale.toMeters(WALL_LINE);
        final ActorGround ground = actors.getGround();
        return wallDelay < 0 && ground.find(transformable.getX(), y, 1) && ground.getHeight() > Math.floor(y) + INSIDE;
    }

    /**
     * End by an explosion, lowering the count of its nest (point 3).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param placed Its record.
     */
    private void end(Actors actors, long id, Placed placed)
    {
        if (placed.hasFlag(COUNTED))
        {
            release();
        }
        actors.explode(id);
    }

    /**
     * Give the shot the nest that made it, which counts it until it ends: the nest sets it at the creation.
     * 
     * @param nest The nest.
     */
    void setOwner(Nest nest)
    {
        owner = nest;
    }

    /**
     * Lower the count of its nest, once.
     */
    private void release()
    {
        if (owner != null)
        {
            owner.release();
            owner = null;
        }
    }

    /**
     * Tell if it is more than 64 pixels out of the screen of every view (point 2).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @return {@code true} if far from every view.
     */
    private static boolean isFar(Actors actors, long id)
    {
        final Simulation simulation = actors.getSimulation();
        final Transformable transformable = actors.getTransformable(id);
        final double margin = Scale.toMeters(MARGIN);
        final double extra = Scale.toMeters(SCREEN_EXTRA);
        boolean far = true;
        for (int i = 0; i < simulation.getCameraCount(); i++)
        {
            final CameraView view = simulation.getCamera(i).getView();
            final double left = view.getLeft(1.0);
            final double bottom = view.getBottom(1.0);
            final double x = transformable.getX();
            final double y = transformable.getY();
            far &= x < left - margin
                   || x > left + view.getWidth(1.0) + extra + margin
                   || y > bottom + view.getHeight(1.0) + margin
                   || y < bottom - extra - margin;
        }
        return far;
    }

    /**
     * Home on the hero, with a random aim, then the friction and the highest speed ("Homing").
     * 
     * @param actors The actors of the play.
     * @param id The object.
     */
    private void home(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return;
        }
        final Transformable transformable = actors.getTransformable(id);
        final int x = Units.x(transformable.getX());
        final int y = Units.y(transformable.getY());
        final int targetY = Units.heroY(actors, hero)
                            + actors.getRandom().nextInt(AIM_RANGE)
                            - AIM_HALF
                            - AIM_HEIGHT
                            - y;
        final int targetX = Units.heroX(actors, hero)
                            + actors.getRandom().nextInt(AIM_RANGE)
                            - AIM_HALF
                            + Units.HERO_MIDDLE
                            - x;
        final long sum = Math.max(1L, (long) Math.abs(targetX) + Math.abs(targetY));
        final int shift = strength + HOMING_SHIFT;
        speedX -= (int) (((long) targetX << shift) / sum);
        speedY -= (int) (((long) targetY << shift) / sum);
        speedX -= speedX >> FRICTION;
        speedY -= speedY >> FRICTION;
        speedX = Math.max(-limit, Math.min(limit, speedX));
        speedY = Math.max(-limit, Math.min(limit, speedY));
    }

    /**
     * Get the stored speed x.
     * 
     * @return The speed, 16.16, positive to the left.
     */
    public int getSpeedX()
    {
        return speedX;
    }

    /**
     * Get the stored speed y.
     * 
     * @return The speed, 16.16, positive upwards.
     */
    public int getSpeedY()
    {
        return speedY;
    }
}
