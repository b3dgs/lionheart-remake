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
package com.b3dgs.lionheart.actor.part;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 25: a part placed or driven by another object (docs/reference/specs/objects-swamp-tower.md, "Type 25: passive
 * part"): the tongue of type 24, the shell of type 26, the parts of the bosses. It has no animation and no bit of its
 * own: its creator chooses them, places it, and selects its behaviour by its marks.
 * 
 * <p>
 * Marks: {@link #DISAPPEAR} disappears in the next step; {@link #TRUNK} the trunk of a boss, wobbling, telling its
 * owner when it is hit; {@link #DRIVEN} moves by the speed its owner gives; {@link #HALF_RATE} advances its animation
 * every second step. Without a mark it stays where its owner puts it. The marks 5 to 7 of the flying dragon and its
 * neck are not written (docs/game.md, "Open points", "Passive parts of the dragon").
 */
public final class PassivePart implements ActorBehaviour
{
    /** Mark 0: disappear in the next step. */
    public static final int DISAPPEAR = 1;
    /** Mark 1: trunk of a boss. */
    public static final int TRUNK = 1 << 1;
    /** Mark 2: moved by the speed given by its owner. */
    public static final int DRIVEN = 1 << 2;
    /** Mark 3: the animation advances every second step. */
    public static final int HALF_RATE = 1 << 3;
    /** Mark 4: state of the mark 3. */
    public static final int HALF_STATE = 1 << 4;
    /** Shift of the wobble at the start ({@code var14} = 2). */
    public static final int WOBBLE_SHIFT = 2;
    /** Advance of the angle of the wobble per step ({@code var15} + 8). */
    public static final int WOBBLE_STEP = 8;
    /** Units of a turn of the sine. */
    public static final int TURN = 512;
    /** Amplitude of the sine table. */
    public static final int AMPLITUDE = 16384;
    /** Shift of an entry of the sine to pixels ({@code >> 8}). */
    private static final int SINE_SHIFT = 8;

    /** The marks. */
    private int marks;
    /** Result of the last advance of the animation ({@code var1}). */
    private int code = ActorAnimation.RUNNING;
    /** Shift of the wobble ({@code var14}). */
    private int wobbleShift = WOBBLE_SHIFT;
    /** Angle of the wobble ({@code var15}). */
    private int angle;
    /** Speed given by the owner, meters per step, to the right. */
    private double speedX;
    /** Speed given by the owner, meters per step, upwards. */
    private double speedY;
    /** Offset given by the owner, meters, to the right. */
    private double offsetX;
    /** Offset given by the owner, meters, upwards. */
    private double offsetY;
    /** {@code true} once the trunk was hit, until its owner takes it. */
    private boolean trunkHit;

    /**
     * Get an entry of the sine table ({@code sinus}, 33163): 16384 x sin(2 pi i / 512), cut towards 0.
     * 
     * @param index The entry, 0 to 511.
     * @return The value.
     */
    public static int sine(int index)
    {
        return (int) (AMPLITUDE * Math.sin(2.0 * Math.PI * index / TURN));
    }

    /**
     * Create the behaviour.
     */
    public PassivePart()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(0);
        marks = 0;
        wobbleShift = WOBBLE_SHIFT;
        angle = 0;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        advance(actor);
        if ((marks & DISAPPEAR) != 0)
        {
            actors.erase(id);
            return;
        }
        if ((marks & TRUNK) != 0)
        {
            trunk(actors, id, actor);
        }
        else if ((marks & DRIVEN) != 0)
        {
            actor.setMotion(speedX, speedY);
            final ActorAnimation animation = actor.getAnimation();
            actor.setOffset(animation.getFrameOffsetX(), animation.getFrameOffsetY() + offsetY);
        }
        if (actor.getFlashSteps() != 0)
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
        }
    }

    /**
     * Advance the animation, every second step with the mark 3 (point 2).
     * 
     * @param actor Its trait.
     */
    private void advance(Actor actor)
    {
        if ((marks & HALF_RATE) == 0)
        {
            code = actor.getAnimation().advance();
        }
        else
        {
            final boolean set = (marks & HALF_STATE) != 0;
            marks ^= HALF_STATE;
            code = set ? actor.getAnimation().advance() : ActorAnimation.RUNNING;
        }
    }

    /**
     * The trunk of a boss: tells its owner a hit, moves by its speed and wobbles (point 4).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void trunk(Actors actors, long id, Actor actor)
    {
        if (actor.getContacts().isGotHit())
        {
            actors.sound(id, HitCheck.SOUND_HIT);
            trunkHit = true;
        }
        angle += WOBBLE_STEP;
        final int wobble = (sine(angle & TURN - 1) >> SINE_SHIFT) >> wobbleShift;
        actor.setMotion(speedX, speedY);
        actor.setOffset(offsetX + Scale.toMeters(wobble), offsetY);
    }

    /**
     * Set the marks.
     * 
     * @param marks The marks: {@link #DISAPPEAR}, {@link #TRUNK}, {@link #DRIVEN}, {@link #HALF_RATE}.
     */
    public void setMarks(int marks)
    {
        this.marks = marks;
    }

    /**
     * Get the marks.
     * 
     * @return The marks.
     */
    public int getMarks()
    {
        return marks;
    }

    /**
     * Set the speed given by the owner, for the marks 1 and 2.
     * 
     * @param speedX The speed, meters per step, to the right.
     * @param speedY The speed, meters per step, upwards.
     */
    public void setSpeed(double speedX, double speedY)
    {
        this.speedX = speedX;
        this.speedY = speedY;
    }

    /**
     * Set the offset given by the owner, for the marks 1 and 2 (the mark 2 reads only its vertical part).
     * 
     * @param offsetX The offset, meters, to the right.
     * @param offsetY The offset, meters, upwards.
     */
    public void setPartOffset(double offsetX, double offsetY)
    {
        this.offsetX = offsetX;
        this.offsetY = offsetY;
    }

    /**
     * Set the shift of the wobble of a trunk ({@code var14}).
     * 
     * @param shift The shift, 2 at the start.
     */
    public void setWobbleShift(int shift)
    {
        wobbleShift = shift;
    }

    /**
     * Take the hit of the trunk: the mark 2 its owner gets in the original.
     * 
     * @return {@code true} if the trunk was hit since the last call.
     */
    public boolean takeTrunkHit()
    {
        final boolean hit = trunkHit;
        trunkHit = false;
        return hit;
    }

    /**
     * Get the result of the last advance of the animation ({@code var1}).
     * 
     * @return {@link ActorAnimation#RUNNING}, {@link ActorAnimation#END} or {@link ActorAnimation#LOOPED}.
     */
    public int getCode()
    {
        return code;
    }
}
