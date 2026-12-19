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
import com.b3dgs.lionengine.traits.Transformable;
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
    /** He sits on the mount of world 5: the line of his ground is the one of the ride ({@code riding}). */
    boolean riding;
    /** The picture of the mount of the ride, 0 to 13, from the counter of the play. Kept at a restart. */
    int mount;
    /** He stands on his dragon of world 6, or flew from it ({@code flying}). */
    boolean flying;
    /** Order of the dragon: up ({@code flying_up}), for the next step of the dragon. */
    boolean flyingUp;
    /** Order of the dragon: down ({@code flying_down}), for the next step of the dragon. */
    boolean flyingDown;
    /** Fire was pressed with the stick centred on the dragon: up makes him jump ({@code jumpAllowed}). */
    boolean flightJump;
    /** Counter of the pictures on the dragon ({@code blowingInTheWind}). */
    int blowing;
    /** Horizontal speed, m/s, positive to the right. */
    double speedX;
    /** Vertical speed, m/s, positive upwards. */
    double speedY;
    /** Jump: {@link #JUMP_ALLOWED}, 0 not allowed, positive the boost left, m/s. */
    double jumpPower;
    /** Ground type, -1 on an object, 0 to 7. */
    int ground;
    /** Ground type of the speed entry. */
    int entry;
    /** The speed entry is the one of the hanging table. */
    boolean entryHang;
    /** Steps left on his knees after a landing. */
    int landed;
    /** Number of the picture wanted ({@code stage} of the spec). */
    int picture;
    /** The state at the start of the step and what he met during it. */
    final HeroStep step = new HeroStep();
    /** The stick of the step. */
    final HeroStick stick = new HeroStick();
    /** The counters of the pictures. */
    final HeroCounters counters = new HeroCounters();
    /** The push of a hit and the drowning. */
    final HeroHurt hurt = new HeroHurt();
    /** The assisted jump. */
    final HeroAssist assist = new HeroAssist();
    /** The picture shown and its delay. */
    final HeroDisplay display = new HeroDisplay();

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
        return display.shown;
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
        return display.shownRight;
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
        return counters.climbCount;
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
     * Tell whether he sits on the mount (hero.md, "Ride, world 5": {@code riding}): the line of his ground is the one
     * of the ride, in the air too while nothing of the map is under him; on a platform he does not.
     * 
     * @return {@code true} if riding.
     */
    public boolean isRiding()
    {
        return riding;
    }

    /**
     * Tell whether he flies on his dragon (hero.md, "Flight, world 6": {@code flying}).
     * 
     * @return {@code true} if flying.
     */
    public boolean isFlying()
    {
        return flying;
    }

    /**
     * Set whether he flies: the saddle of the dragon decides it in a boss part (hero.md, "Flight, world 6": "In the
     * boss part, {@code flying} is decided by the dragon when it changes its picture").
     * 
     * @param flying {@code true} if the saddle carries him.
     */
    public void setFlying(boolean flying)
    {
        this.flying = flying;
    }

    /**
     * Tell whether he orders his dragon up ({@code flying_up}, hero.md, "8. Flight").
     * 
     * @return {@code true} for up.
     */
    public boolean isFlyingUp()
    {
        return flyingUp;
    }

    /**
     * Tell whether he orders his dragon down ({@code flying_down}, hero.md, "8. Flight"); down wins over up.
     * 
     * @return {@code true} for down.
     */
    public boolean isFlyingDown()
    {
        return flyingDown;
    }

    /**
     * Get the picture of the mount of the ride (copper.md, "Parallax of the ride": {@code fakeX / 8} mod 14).
     * 
     * @return The picture, 0 to 13, 0 outside a ride.
     */
    public int getMount()
    {
        return mount;
    }

    /**
     * Get the vertical offset of the mount and of its rider (hero.md, "Ride, world 5"): only the drawing changes.
     * 
     * @return The offset, pixels, y downwards: 0 when he does not ride.
     */
    public int getMountOffset()
    {
        return riding ? HeroRide.getOffset(mount) : 0;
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
        return hurt.pushed;
    }

    /**
     * Start the invulnerability of a hit: from 135, the first 11 steps are without control (hero.md, "9. Pushed").
     * 
     * @param steps The steps of invulnerability.
     */
    public void setPushed(int steps)
    {
        hurt.pushed = steps;
    }

    /**
     * Get the marks of the damaging or deadly ground he touched in this step, for the fight.
     * 
     * @return The marks of {@code core.Marks}, 0 for none.
     */
    public int getHazard()
    {
        return step.hazard;
    }

    /**
     * Tell whether he drowned and the stage must restart (hero.md, "3. Eaten or drowned").
     * 
     * @return {@code true} at the end of the drowning.
     */
    public boolean isDrowned()
    {
        return hurt.eaten >= HeroSystem.DROWNED;
    }

    /**
     * Get the distance the picture sinks while he drowns.
     * 
     * @return The distance, m, downwards.
     */
    public double getSink()
    {
        return Scale.toMeters(hurt.eaten * SINK_PER_STEP);
    }

    /**
     * Tell whether he is swallowed by an eater or sinks in the water (hero.md, "3. Eaten or drowned").
     * 
     * @return {@code true} from the first step of the drowning to the restart.
     */
    public boolean isEaten()
    {
        return hurt.eaten > 0;
    }

    /**
     * Start to be eaten by a plant (hero-fight.md, "Water and eaters"): the same pictures as the drowning, 49 steps,
     * then the death. Nothing if he is already eaten or drowning.
     */
    public void startEaten()
    {
        if (hurt.eaten == 0)
        {
            hurt.eaten = 1;
        }
    }

    /**
     * Tell whether he dies ({@code dead} of hero-fight.md, "State", not 0).
     * 
     * @return {@code true} from the hit that kills him to the restart.
     */
    public boolean isDying()
    {
        return hurt.dead > 0;
    }

    /**
     * Get the steps of the death left.
     * 
     * @return The steps, {@link HeroSystem#DEATH_STEPS} at the start of the death, 0 alive or at its end.
     */
    public int getDead()
    {
        return hurt.dead;
    }

    /**
     * Tell whether he no longer moves while dying ({@code freeze}).
     * 
     * @return {@code true} once {@link #getDead()} is under {@link HeroSystem#DEATH_FREEZE}.
     */
    public boolean isFrozen()
    {
        return hurt.freeze;
    }

    /**
     * Tell whether the death or the drowning is over and the stage must restart ({@code really_dead}).
     * 
     * @return {@code true} until {@link #restart()}.
     */
    public boolean isReallyDead()
    {
        return hurt.reallyDead;
    }

    /**
     * Start the death (hero-fight.md, "Death", {@code HeroDead}): the push and the joystick stop, {@link #getDead()}
     * is {@link HeroSystem#DEATH_STEPS}. If he was hanging he drops from the rope. The loss of the life is the fight's.
     * 
     * @param transformable His position.
     * @return {@code true} if the death starts, {@code false} if he was already dying.
     */
    public boolean die(Transformable transformable)
    {
        if (hurt.dead != 0)
        {
            return false;
        }
        hurt.pushedFlag = true;
        hurt.pushed = 0;
        hurt.dead = HeroSystem.DEATH_STEPS;
        picture = HeroSystem.PICTURE_HIT;
        if (hang)
        {
            hang = false;
            ledge = false;
            climb = false;
            air = true;
            final double feet = HeroSystem.feet(transformable) - HeroSystem.HANG_DEPTH;
            HeroSystem.place(transformable, transformable.getX(), feet);
        }
        return true;
    }

    /**
     * Throw him back after a hit (hero-fight.md, "Sources of damage"): in the air, without jump power, his feet raised.
     * 
     * @param transformable His position.
     * @param x The horizontal speed, m/s.
     * @param y The vertical speed, m/s, positive upwards.
     * @param lift The rise of his feet, m.
     */
    public void throwBack(Transformable transformable, double x, double y, double lift)
    {
        speedX = x;
        speedY = y;
        jumpPower = 0.0;
        air = true;
        hang = false;
        ledge = false;
        climb = false;
        onRope = false;
        wobble = false;
        kneel = false;
        landed = 0;
        HeroSystem.place(transformable, transformable.getX(), HeroSystem.feet(transformable) + lift);
    }

    /**
     * Stop a climb because of a hit (hero-fight.md, "What a hit does", point 2): the picture of the hit; up a rope he
     * still hangs, the next step decides whether he holds it.
     */
    public void stopClimb()
    {
        if (climb)
        {
            climb = false;
            picture = HeroSystem.PICTURE_HIT;
        }
    }

    /**
     * Put the state of the start of a life at a restart (hero-fight.md, "State": not pushed, alive, not eaten), the
     * player, the assisted jump and the picture delay kept. The place is the stage's.
     */
    public void restart()
    {
        final boolean assisted = assist.enabled;
        final int delay = display.delay;
        reset();
        assist.enabled = assisted;
        display.delay = delay;
    }

    /**
     * Set the picture wanted in this step ({@code stage} of the spec), by the fight after the moves.
     * 
     * @param picture The number of the picture, a cell of {@code hero/hero.json}.
     */
    public void setPicture(int picture)
    {
        this.picture = picture;
    }

    /**
     * Turn him.
     * 
     * @param right {@code true} to look to the right.
     */
    public void setRight(boolean right)
    {
        this.right = right;
    }

    /**
     * Put him on his knees or up, by the fight (hero-fight.md, "On the ground", "Kneeling").
     * 
     * @param kneel {@code true} to kneel.
     */
    public void setKneeling(boolean kneel)
    {
        this.kneel = kneel;
        if (kneel)
        {
            landed = 0;
            speedX = 0.0;
        }
    }

    /**
     * Tell whether he landed in this step.
     * 
     * @return {@code true} in the step of the landing.
     */
    public boolean hasLanded()
    {
        return step.landing;
    }

    /**
     * Tell whether the stick of this step is released for him: while pushed without control or dying.
     * 
     * @return {@code true} if the stick and fire are read as released.
     */
    public boolean isStickReleased()
    {
        return stick.released;
    }

    /**
     * Tell whether left is held in this step, as his moves read it.
     * 
     * @return {@code true} if held.
     */
    public boolean isHoldingLeft()
    {
        return stick.left;
    }

    /**
     * Tell whether right is held in this step, as his moves read it.
     * 
     * @return {@code true} if held.
     */
    public boolean isHoldingRight()
    {
        return stick.right;
    }

    /**
     * Tell whether up is held in this step, as his moves read it: up without down, or jump.
     * 
     * @return {@code true} if held.
     */
    public boolean isHoldingUp()
    {
        return stick.up;
    }

    /**
     * Tell whether down is held in this step, as his moves read it.
     * 
     * @return {@code true} if held.
     */
    public boolean isHoldingDown()
    {
        return stick.down;
    }

    /**
     * Tell whether the jump is assisted (requirement P4).
     * 
     * @return {@code true} if assisted.
     */
    public boolean isAssistedJump()
    {
        return assist.enabled;
    }

    /**
     * Set the assisted jump (requirement P4, the option {@code assistedJump} of the player).
     * 
     * @param assisted {@code true} to assist the jump.
     */
    public void setAssistedJump(boolean assisted)
    {
        assist.enabled = assisted;
    }

    /**
     * Get the steps from the wish of a picture to its display.
     * 
     * @return The steps.
     */
    public int getPictureDelay()
    {
        return display.delay;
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
        display.delay = steps;
    }

    /**
     * Put the state of the start of a life: looking to the right, standing (hero.md, "Variables").
     */
    void reset()
    {
        right = true;
        air = false;
        ledge = false;
        wobble = false;
        hang = false;
        climb = false;
        onRope = false;
        kneel = false;
        speedX = 0.0;
        speedY = 0.0;
        jumpPower = JUMP_ALLOWED;
        ground = 0;
        entry = 0;
        entryHang = false;
        landed = 0;
        picture = STAND;
        step.reset();
        stick.reset();
        counters.reset();
        hurt.reset();
        assist.reset();
        display.reset();
        riding = false;
        flying = false;
        flyingUp = false;
        flyingDown = false;
        flightJump = false;
    }
}
