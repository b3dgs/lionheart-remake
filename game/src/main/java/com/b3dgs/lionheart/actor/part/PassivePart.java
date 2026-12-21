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

import com.b3dgs.lionengine.traits.Transformable;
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
 * every second step; {@link #DRAGON} and {@link #SADDLE} the flying dragon of the hero; {@link #NECK} a part of the
 * neck of the metal dragon, moved to the place its owner gives. Without a mark it stays where its owner puts it, its
 * picture and its box at the offset of the frame shown ({@code GetOffset}, objects.md) plus the offset its owner gives
 * ({@link #setPartOffset(double, double)}, none by default): a piece of the tongue of type 24 is drawn 2 pixels under
 * its place, on the line of the bar of the tip; the head of the big spider takes the offset of the body.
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
    /**
     * Mark 5: a part of the flying dragon of the hero (objects-swamp-tower.md, "Type 25", "Flying dragon"): its
     * vertical speed and its x are given by the dragon, its animation advances every third step.
     */
    public static final int DRAGON = 1 << 5;
    /** Mark 6, with {@link #DRAGON}: the saddle, which carries the hero and moves by its own table. */
    public static final int SADDLE = 1 << 6;
    /**
     * Mark 7: a part of the neck of the metal dragon (objects-swamp-tower.md, "Type 25", "Neck"): it goes to the place
     * its owner gives from the {@code drachenTable}, without speed nor offset of its own.
     */
    public static final int NECK = 1 << 7;
    /** Steps of a picture of the flying dragon ({@code var14} from 2 down to below 0). */
    public static final int DRAGON_RATE = 3;
    /** Moves of the saddle up at each picture, pixels ({@code s}, objects-swamp-tower.md, "Flying dragon", 2). */
    private static final int[] SADDLE_Y =
    {
        -1, 1, 1, 1, 1, 1, 1, 0, -1, -1, -1, -1, -1
    };
    /** {@code dracheOffset} of each picture of the saddle ({@code o}, "Flying dragon", 4). */
    private static final int[] DRACHE_OFFSETS =
    {
        -1, 0, 1, 2, 3, 4, 5, 5, 4, 3, 2, 1, 0
    };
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
    /** Steps before the next picture of the flying dragon ({@code var14}). */
    private int dragonSteps;
    /** Picture of the saddle ({@code var15}), 0 to 12. */
    private int saddleSteps;
    /** The hero stood on the saddle when it last changed its picture. */
    private boolean carrying;
    /** Place given by the owner of a part of the neck, left, meters, {@link Double#NaN} for none. */
    private double placeX = Double.NaN;
    /** Place given by the owner of a part of the neck, top, meters, y upwards. */
    private double placeTop;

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
        dragonSteps = DRAGON_RATE - 1;
        saddleSteps = 0;
        carrying = false;
        placeX = Double.NaN;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if ((marks & DRAGON) != 0)
        {
            dragon(actor);
        }
        else if ((marks & NECK) != 0)
        {
            neck(actors, id, actor);
        }
        else
        {
            part(actors, id, actor);
        }
    }

    /**
     * A step of a part that is not of the flying dragon: its animation, then its marks 0 to 4, else the offset of its
     * frame (point 7).
     * 
     * @param actors The actors of the play.
     * @param id The part.
     * @param actor Its trait.
     */
    private void part(Actors actors, long id, Actor actor)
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
        else
        {
            final ActorAnimation animation = actor.getAnimation();
            actor.setOffset(animation.getFrameOffsetX() + offsetX, animation.getFrameOffsetY() + offsetY);
        }
        if (actor.getFlashSteps() != 0)
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
        }
    }

    /**
     * A step of a part of the neck: it goes to the place of its owner.
     * 
     * @param actors The actors of the play.
     * @param id The part.
     * @param actor Its trait.
     */
    private void neck(Actors actors, long id, Actor actor)
    {
        if (!Double.isNaN(placeX))
        {
            final Transformable place = actors.getTransformable(id);
            actor.setMotion(placeX - place.getX(), placeTop - place.getY());
        }
    }

    /**
     * Give the place of a part of the neck ({@link #NECK}), reached in its next step.
     * 
     * @param x The left, meters.
     * @param top The top, meters, y upwards.
     */
    public void setPlace(double x, double top)
    {
        placeX = x;
        placeTop = top;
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
     * A step of a part of the flying dragon (objects-swamp-tower.md, "Type 25", "Flying dragon"): the vertical speed
     * given by the dragon; every third step its picture advances, and the saddle tells whether the hero stands on it,
     * goes to its next picture of 13 and moves by its table, upwards; the hover ({@code realSchweben}) is not done.
     * 
     * @param actor The trait of the part.
     */
    private void dragon(Actor actor)
    {
        double up = 0.0;
        dragonSteps--;
        if (dragonSteps < 0)
        {
            dragonSteps = DRAGON_RATE - 1;
            code = actor.getAnimation().advance();
            if ((marks & SADDLE) != 0)
            {
                carrying = actor.getContacts().isStoodOn();
                saddleSteps = (saddleSteps + 1) % SADDLE_Y.length;
                up = Scale.toMeters(SADDLE_Y[saddleSteps]);
            }
        }
        actor.setMotion(0.0, speedY + up);
        final ActorAnimation animation = actor.getAnimation();
        actor.setOffset(animation.getFrameOffsetX(), animation.getFrameOffsetY());
    }

    /**
     * Tell whether the hero stood on the saddle when it last changed its picture: he flies ({@code flying}).
     * 
     * @return {@code true} if the saddle carries him.
     */
    public boolean isCarrying()
    {
        return carrying;
    }

    /**
     * Get the {@code dracheOffset} of the saddle: the drop of the vertical camera of the flight.
     * 
     * @return The offset of its picture, pixels, -1 to 5.
     */
    public int getDracheOffset()
    {
        return DRACHE_OFFSETS[saddleSteps];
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
     * Set the offset given by the owner, for the marks 1 and 2 (the mark 2 reads only its vertical part) and without a
     * mark.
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
