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
package com.b3dgs.lionheart.hero;

import com.b3dgs.lionengine.ecs.TraitType;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.core.Scale;

/**
 * The state of a hero, the variables of docs/reference/specs/hero.md, "State", in the units of the game: a trait of
 * the object of the hero, changed by {@link HeroSystem} and {@link HeroContacts} only, read by the view, the fight and
 * the panel. The position is the one of the object ({@code Transformable}): its box is the body, its bottom the feet
 * ({@code heroY} of the spec), its middle {@code heroX} + 16.
 */
public final class Hero
{
    /** Type of the trait. */
    public static final TraitType<Hero> TYPE = new TraitType<>()
    {
        @Override
        public Hero create()
        {
            return new Hero();
        }

        @Override
        public void reset(Hero trait)
        {
            trait.reset();
        }
    };

    /** Jump allowed: up was released since the last jump (hero.md, "Variables", {@code jump_power} negative). */
    static final double JUMP_ALLOWED = -1.0;
    /** Picture of the stand (hero.md, "Table of the pictures"). */
    static final int STAND = 11;
    /** Distance a drowned hero sinks in one step, pixels (hero.md, "3. Eaten or drowned"). */
    private static final double SINK_PER_STEP = 1.0;

    /** Player of the hero. */
    int player;
    /** Looks to the right (RIGHT). */
    boolean right;
    /** In the air (AIR). */
    boolean air;
    /** Hangs from a ledge (LEDGE). */
    boolean ledge;
    /** Wobbles at an edge or on a rope (WOBBLE). */
    boolean wobble;
    /** Hangs from a rope or a ledge (HANG). */
    boolean hang;
    /** Climbs up or down (CLIMB). */
    boolean climb;
    /** Stands on a rope (ONROPE). */
    boolean onRope;
    /** Kneels (KNEEL). */
    boolean kneel;
    /** Horizontal speed, m/s, positive to the right. */
    double speedX;
    /** Vertical speed, m/s, positive upwards. */
    double speedY;
    /** Horizontal speed at the start of the step, the stored one of the spec, m/s. */
    double storedSpeedX;
    /** Vertical speed at the start of the step, m/s. */
    double storedSpeedY;
    /** Jump: {@link #JUMP_ALLOWED}, 0 not allowed, positive the boost left, m/s. */
    double jumpPower;
    /** Ground type, -1 on an object, 0 to 7. */
    int ground;
    /** Ground type at the start of the step. */
    int oldGround;
    /** Ground type of the speed entry. */
    int entry;
    /** The speed entry is the one of the hanging table. */
    boolean entryHang;
    /** Middle of the body at the start of the step, m. */
    double startX;
    /** Feet at the start of the step, m. */
    double startFeet;
    /** Steps left on his knees after a landing. */
    int landed;
    /** Number of the picture wanted ({@code stage} of the spec). */
    int picture;
    /** Counter of the pictures of the run and of the rope, m. */
    double animCount;
    /** Progress of a climb. */
    int climbCount;
    /** Direction before a climb up. */
    boolean climbRight;
    /** Position of the swing, -3 to 3. */
    int swingFrame;
    /** Target of the swing. */
    int swingPower;
    /** Delay of the swing. */
    int swingLock;
    /** Picture of the wobble, 0 to 3. */
    int wackFrame;
    /** Delay of the wobble. */
    int wackCount;
    /** Steps of invulnerability left after a hit. */
    int pushed;
    /** No control and no change of direction. */
    boolean pushedFlag;
    /** Steps since he drowned, 0: not drowned. */
    int eaten;
    /** Left pressed in this step. */
    boolean left;
    /** Right pressed in this step. */
    boolean rightPressed;
    /** Down pressed in this step. */
    boolean down;
    /** Up or jump pressed in this step. */
    boolean up;
    /** He let go of a rope in this step: no test of the map. */
    boolean letGo;
    /** A tile stopped his rise in this step. */
    boolean ceiling;
    /** A tile stopped him on a side in this step. */
    boolean wall;
    /** A tile carried him up in this step. */
    boolean floor;
    /** The object under his feet in this step, {@link World#NO_OBJECT} for none. */
    long platform;
    /** Horizontal speed of the object that carried him, m/s. */
    double platformX;
    /** Vertical speed of the object that carried him, m/s. */
    double platformY;
    /** Marks of the damaging and deadly ground under his feet in this step. */
    int hazard;
    /** Assisted jump (requirement P4). */
    boolean assisted;
    /** Steps left to jump after he walked off an edge, with the assisted jump. */
    int coyote;
    /** Steps left of a jump asked in the air, with the assisted jump. */
    int buffer;
    /** Steps from the wish of a picture to its display (requirement P6). */
    int delay;
    /** Picture shown. */
    int shown;
    /** Direction of the picture shown. */
    boolean shownRight;
    /** Picture and direction (picture * 2 + 1 to the right) wanted in the previous step. */
    int wished;
    /** Picture and direction (picture * 2 + 1 to the right) being copied. */
    int pending;
    /** Steps the picture waiting was wanted in a row. */
    int pendingSteps;

    /**
     * Create a hero in the state of the start of a life.
     */
    Hero()
    {
        super();

        reset();
    }

    /**
     * Get the number of the picture shown, the cell of {@code hero/hero.json}, with the delay of
     * {@link HeroSystem#PICTURE_DELAY} applied.
     * 
     * @return The picture shown.
     */
    public int getPicture()
    {
        return shown;
    }

    /**
     * Get the number of the picture wanted in this step, before the delay.
     * 
     * @return The picture wanted.
     */
    public int getPictureWanted()
    {
        return picture;
    }

    /**
     * Tell whether the picture shown looks to the right.
     * 
     * @return {@code true} to the right, {@code false} mirrored, to the left.
     */
    public boolean isFacingRight()
    {
        return shownRight;
    }

    /**
     * Tell whether he looks to the right in this step.
     * 
     * @return {@code true} to the right.
     */
    public boolean isRight()
    {
        return right;
    }

    /**
     * Get the player of the hero.
     * 
     * @return The index of the player.
     */
    public int getPlayer()
    {
        return player;
    }

    /**
     * Tell whether he is in the air.
     * 
     * @return {@code true} if jumping or falling.
     */
    public boolean isInAir()
    {
        return air;
    }

    /**
     * Tell whether he hangs from a rope or a ledge, climbing up included. His feet are then
     * {@link HeroSystem#HANG_DEPTH} under the bottom of his box, his hands on it.
     * 
     * @return {@code true} if hanging.
     */
    public boolean isHanging()
    {
        return hang;
    }

    /**
     * Tell whether he hangs from a ledge.
     * 
     * @return {@code true} at a ledge.
     */
    public boolean isAtLedge()
    {
        return ledge;
    }

    /**
     * Tell whether he climbs up or down.
     * 
     * @return {@code true} while climbing.
     */
    public boolean isClimbing()
    {
        return climb;
    }

    /**
     * Get the progress of a climb.
     * 
     * @return The counter, -1 to 55 up, 51 to 0 down.
     */
    public int getClimbCount()
    {
        return climbCount;
    }

    /**
     * Tell whether he stands on a rope.
     * 
     * @return {@code true} on a rope.
     */
    public boolean isOnRope()
    {
        return onRope;
    }

    /**
     * Tell whether he kneels.
     * 
     * @return {@code true} on his knees.
     */
    public boolean isKneeling()
    {
        return kneel;
    }

    /**
     * Tell whether he wobbles, at an edge or on a rope.
     * 
     * @return {@code true} if wobbling.
     */
    public boolean isWobbling()
    {
        return wobble;
    }

    /**
     * Get the horizontal speed.
     * 
     * @return The speed, m/s, positive to the right.
     */
    public double getSpeedX()
    {
        return speedX;
    }

    /**
     * Get the vertical speed.
     * 
     * @return The speed, m/s, positive upwards.
     */
    public double getSpeedY()
    {
        return speedY;
    }

    /**
     * Set both speeds, for a throw back of the fight.
     * 
     * @param x The horizontal speed, m/s.
     * @param y The vertical speed, m/s, positive upwards.
     */
    public void setSpeed(double x, double y)
    {
        speedX = x;
        speedY = y;
    }

    /**
     * Get the ground type.
     * 
     * @return -1 on an object, 0 to 7 (hero.md, "Speeds by ground type"), 0 in the air.
     */
    public int getGround()
    {
        return ground;
    }

    /**
     * Get the steps left on his knees after a landing.
     * 
     * @return The steps.
     */
    public int getLanded()
    {
        return landed;
    }

    /**
     * Get the steps of invulnerability left.
     * 
     * @return The steps, 0 for none.
     */
    public int getPushed()
    {
        return pushed;
    }

    /**
     * Start the invulnerability of a hit: from 135, the first 11 steps are without control (hero.md, "9. Pushed").
     * 
     * @param steps The steps of invulnerability.
     */
    public void setPushed(int steps)
    {
        pushed = steps;
    }

    /**
     * Get the marks of the damaging or deadly ground he touched in this step, for the fight.
     * 
     * @return The marks of {@code core.Marks}, 0 for none.
     */
    public int getHazard()
    {
        return hazard;
    }

    /**
     * Tell whether he drowned and the stage must restart (hero.md, "3. Eaten or drowned").
     * 
     * @return {@code true} at the end of the drowning.
     */
    public boolean isDrowned()
    {
        return eaten >= HeroSystem.DROWNED;
    }

    /**
     * Get the distance the picture sinks while he drowns.
     * 
     * @return The distance, m, downwards.
     */
    public double getSink()
    {
        return Scale.toMeters(eaten * SINK_PER_STEP);
    }

    /**
     * Tell whether the jump is assisted (requirement P4).
     * 
     * @return {@code true} if assisted.
     */
    public boolean isAssistedJump()
    {
        return assisted;
    }

    /**
     * Set the assisted jump (requirement P4, the option {@code assistedJump} of the player).
     * 
     * @param assisted {@code true} to assist the jump.
     */
    public void setAssistedJump(boolean assisted)
    {
        this.assisted = assisted;
    }

    /**
     * Get the steps from the wish of a picture to its display.
     * 
     * @return The steps.
     */
    public int getPictureDelay()
    {
        return delay;
    }

    /**
     * Set the steps from the wish of a picture to its display: {@link HeroSystem#PICTURE_DELAY} in the remake,
     * {@link HeroSystem#ORIGINAL_PICTURE_DELAY} to compare with the original (requirement P6). A picture must be wanted
     * that many steps in a row to be shown.
     * 
     * @param steps The steps, 0 or more.
     * @throws IllegalArgumentException If negative.
     */
    public void setPictureDelay(int steps)
    {
        if (steps < 0)
        {
            throw new IllegalArgumentException("Negative delay: " + steps);
        }
        delay = steps;
    }

    /**
     * Put the state of the start of a life: looking to the right, standing (hero.md, "Variables").
     */
    void reset()
    {
        resetFlags();
        speedX = 0.0;
        speedY = 0.0;
        storedSpeedX = 0.0;
        storedSpeedY = 0.0;
        jumpPower = JUMP_ALLOWED;
        ground = 0;
        oldGround = 0;
        entry = 0;
        entryHang = false;
        landed = 0;
        picture = STAND;
        animCount = 0.0;
        climbCount = 0;
        swingFrame = 0;
        swingPower = 0;
        swingLock = 0;
        wackFrame = 0;
        wackCount = 0;
        pushed = 0;
        eaten = 0;
        platform = World.NO_OBJECT;
        platformX = 0.0;
        platformY = 0.0;
        hazard = 0;
        resetOptions();
    }

    /**
     * Put the options and the display of the start: no assisted jump, no picture delay, standing to the right.
     */
    private void resetOptions()
    {
        assisted = false;
        coyote = 0;
        buffer = 0;
        delay = HeroSystem.PICTURE_DELAY;
        shown = STAND;
        shownRight = true;
        wished = STAND * 2 + 1;
        pending = wished;
        pendingSteps = 0;
    }

    /**
     * Put the flags of the start of a life: only RIGHT.
     */
    private void resetFlags()
    {
        right = true;
        air = false;
        ledge = false;
        wobble = false;
        hang = false;
        climb = false;
        onRope = false;
        kneel = false;
        climbRight = true;
        pushedFlag = false;
        left = false;
        rightPressed = false;
        down = false;
        up = false;
        letGo = false;
        ceiling = false;
        wall = false;
        floor = false;
    }
}
