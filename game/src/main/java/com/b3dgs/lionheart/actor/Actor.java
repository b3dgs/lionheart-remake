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

import com.b3dgs.lionengine.ecs.TraitType;
import com.b3dgs.lionengine.ecs.World;

/**
 * The trait of an actor, an object of a stage other than the hero: its type, its behaviour, its record, its bits, its
 * hits, its animation and what it touched. An actor is an object of the world of the
 * {@link com.b3dgs.lionheart.core.Simulation} with this trait, its position
 * ({@link com.b3dgs.lionengine.traits.Transformable}, meters, y upwards), its speed
 * ({@link com.b3dgs.lionengine.traits.Movable}) and, when it touches something, its box
 * ({@link com.b3dgs.lionengine.traits.Collidable}). Its behaviour is created by the factory its type maps to in the
 * registry of its package ({@link ActorRegistry}).
 * 
 * <p>
 * The position of an actor is the position of the original ({@code geg_x}, {@code geg_y}, docs/reference/specs/
 * objects.md, "Object: one slot"): the top left corner of its picture when the frame has no offset. The box is placed
 * from it by the offset of the {@link ActorTypeFile}; the offset of the frame of this step ({@link #getOffsetX()})
 * moves the picture and the box, not the position.
 * 
 * <p>
 * Hits follow the original (objects.md, "Hit points and hits"): a hit takes its strength from the hit points, the
 * actor dies at 0 or less. An actor with {@link #CANNOT_BE_HIT} hit points counts no hit. A stroke
 * ({@link #strike(int, int)}) and a contact with a hero are seen by the behaviour in the next step, as {@code GOT_HIT}
 * and {@code COLLISION} of the original. The flash counts steps, never pictures of the screen (requirement V6); the
 * picture is drawn as a silhouette when it is odd.
 */
public final class Actor
{
    /** The trait type, registered once in the world of the play. */
    public static final TraitType<Actor> TYPE = new Type();
    /** Type of an actor not yet set. */
    public static final int NO_TYPE = -1;
    /** Hit points of an actor that counts no hit. */
    public static final int CANNOT_BE_HIT = -1;
    /** Bit: it stops the hero ({@code BLOCKING_NMY}). */
    public static final int BLOCKING = 1 << 15;
    /** Bit: the sword can hit it ({@code HITABLE_NMY}). */
    public static final int HITABLE = 1 << 14;
    /** Bit: the hero can stand on it ({@code WALKABLE_NMY}). */
    public static final int WALKABLE = 1 << 13;
    /** Bit: its contact with the hero is tested ({@code CHECKING_NMY}). */
    public static final int CHECKING = 1 << 12;
    /** Bit: its contact hurts the hero ({@code DAMAGING_NMY}). */
    public static final int DAMAGING = 1 << 11;
    /** Bit: its contact hurts without throwing the hero back, as a shot ({@code DAMAGING_ONLY}). */
    public static final int DAMAGING_ONLY = 1 << 10;
    /** Bit: part of a chain, never removed for its distance ({@code SPRITE_CHAIN}). */
    public static final int CHAIN = 1 << 9;
    /** Way of a stroke to the right. */
    public static final int RIGHT = 1;
    /** Way of a stroke to the left. */
    public static final int LEFT = -1;
    /** Clip line of an actor drawn whole: every line of the level is above it. */
    public static final double NO_CLIP = Double.NEGATIVE_INFINITY;

    /** The type: the column {@code tactic} of {@code original/enemies.tsv}. */
    private int actorType = NO_TYPE;
    /** Hit points left, {@link #CANNOT_BE_HIT} if it counts no hit. */
    private int hitPoints = CANNOT_BE_HIT;
    /** Steps of flash left. */
    private int flashSteps;
    /** The kind, {@code null} until created. */
    private ActorKind kind;
    /** The behaviour, {@code null} until created. */
    private ActorBehaviour behaviour;
    /** The record, {@code null} until created. */
    private Placed placed;
    /** The bits of the original. */
    private int bits;
    /** The animation. */
    private final ActorAnimation animation = new ActorAnimation();
    /** Horizontal offset of the frame of this step, meters. */
    private double offsetX;
    /** Vertical offset of the frame of this step, meters, y upwards. */
    private double offsetY;
    /** Horizontal motion of this step, meters. */
    private double motionX;
    /** Vertical motion of this step, meters, y upwards. */
    private double motionY;
    /** Initial delay: positive, steps before it lives; negative, steps before it is shown. */
    private int delay;
    /** Order of creation in the play. */
    private long sequence;
    /** {@code true} if it is drawn among the objects in front. */
    private boolean front;
    /** Next part of its chain, {@link World#NO_OBJECT} for none. */
    private long chainNext = World.NO_OBJECT;
    /** {@code true} if one of its pictures is in a view. */
    private boolean visible;
    /** {@code true} once erased: it disappears at the end of the step. */
    private boolean erased;
    /** What touched it: the heroes and the strokes. */
    private final ActorContacts contacts = new ActorContacts();
    /** Line under which it is not drawn, meters, y upwards, {@link #NO_CLIP} for none. */
    private double clip = NO_CLIP;

    /**
     * Create an actor in the reset state.
     */
    Actor()
    {
        super();
    }

    /**
     * Get the type.
     * 
     * @return The type, {@link #NO_TYPE} if not set.
     */
    public int getType()
    {
        return actorType;
    }

    /**
     * Set the type.
     * 
     * @param type The type: the column {@code tactic} of {@code original/enemies.tsv}.
     */
    void setType(int type)
    {
        actorType = type;
    }

    /**
     * Get the hit points left.
     * 
     * @return The hit points, {@link #CANNOT_BE_HIT} if it counts no hit.
     */
    public int getHitPoints()
    {
        return hitPoints;
    }

    /**
     * Set the hit points.
     * 
     * @param hitPoints The hit points, {@link #CANNOT_BE_HIT} if it counts no hit.
     */
    public void setHitPoints(int hitPoints)
    {
        this.hitPoints = hitPoints;
    }

    /**
     * Tell if the actor counts hits.
     * 
     * @return {@code true} if it has hit points.
     */
    public boolean isHittable()
    {
        return hitPoints != CANNOT_BE_HIT;
    }

    /**
     * Take a hit: its strength goes from the hit points, if the actor counts hits. The hit points stop at 0.
     * 
     * @param strength The strength of the hit, positive.
     * @return {@code true} if the hit kills the actor.
     */
    public boolean hit(int strength)
    {
        if (!isHittable() || isDead())
        {
            return false;
        }
        hitPoints = Math.max(0, hitPoints - strength);
        return isDead();
    }

    /**
     * Tell if the hits killed the actor.
     * 
     * @return {@code true} if it counts hits and has no hit point left.
     */
    public boolean isDead()
    {
        return isHittable() && hitPoints <= 0;
    }

    /**
     * Get the steps of flash left.
     * 
     * @return The number of steps, 0 when it does not flash.
     */
    public int getFlashSteps()
    {
        return flashSteps;
    }

    /**
     * Set the steps of flash left.
     * 
     * @param flashSteps The number of steps, 0 to stop.
     */
    public void setFlashSteps(int flashSteps)
    {
        this.flashSteps = flashSteps;
    }

    /**
     * Tell if the picture is drawn as a silhouette in this step: the flash is odd (objects.md, "Hit points and hits").
     * 
     * @return {@code true} if it flashes.
     */
    public boolean isFlashShown()
    {
        return (flashSteps & 1) != 0;
    }

    /**
     * Get the kind.
     * 
     * @return The kind, {@code null} until created.
     */
    public ActorKind getKind()
    {
        return kind;
    }

    /**
     * Get the behaviour.
     * 
     * @return The behaviour, {@code null} until created.
     */
    public ActorBehaviour getBehaviour()
    {
        return behaviour;
    }

    /**
     * Get the record.
     * 
     * @return The record, the one of its creator for an object created by another, {@code null} until created.
     */
    public Placed getRecord()
    {
        return placed;
    }

    /**
     * Get the animation.
     * 
     * @return The animation.
     */
    public ActorAnimation getAnimation()
    {
        return animation;
    }

    /**
     * Tell if bits are set.
     * 
     * @param mask The bits.
     * @return {@code true} if one of them is set.
     */
    public boolean has(int mask)
    {
        return (bits & mask) != 0;
    }

    /**
     * Get the bits.
     * 
     * @return The bits of the original: {@link #WALKABLE}, {@link #CHECKING}, {@link #DAMAGING},
     *         {@link #DAMAGING_ONLY}, {@link #HITABLE}.
     */
    public int getBits()
    {
        return bits;
    }

    /**
     * Set the bits.
     * 
     * @param bits The bits.
     */
    public void setBits(int bits)
    {
        this.bits = bits;
    }

    /**
     * Set bits.
     * 
     * @param mask The bits.
     */
    public void set(int mask)
    {
        bits |= mask;
    }

    /**
     * Clear bits.
     * 
     * @param mask The bits.
     */
    public void clear(int mask)
    {
        bits &= ~mask;
    }

    /**
     * Get the horizontal offset of the frame of this step: the one of its behaviour and the one of the chunk played
     * ({@code drawX = x + d2 + geg_chunkOffX}, docs/reference/specs/objects.md, "One object in the step", 7).
     * 
     * @return The offset, meters.
     */
    public double getOffsetX()
    {
        return offsetX + animation.getChunkOffsetX();
    }

    /**
     * Get the vertical offset of the frame of this step: the one of its behaviour and the one of the chunk played.
     * 
     * @return The offset, meters, y upwards.
     */
    public double getOffsetY()
    {
        return offsetY + animation.getChunkOffsetY();
    }

    /**
     * Set the offset of the frame of this step: it moves the picture and the box, not the position.
     * 
     * @param offsetX The horizontal offset, meters.
     * @param offsetY The vertical offset, meters, y upwards.
     */
    public void setOffset(double offsetX, double offsetY)
    {
        this.offsetX = offsetX;
        this.offsetY = offsetY;
    }

    /**
     * Set the offset of the frame of this step to the one of the frame shown (objects.md, "GetOffset"): the pictures of
     * a direction, a turn or a jump are not all drawn at the same place of their cell. To call once the frame of the
     * step is chosen.
     * 
     * @param up The height of the behaviour added to it, meters, y upwards.
     */
    public void setFrameOffset(double up)
    {
        setOffset(animation.getFrameOffsetX(), animation.getFrameOffsetY() + up);
    }

    /**
     * Get the line under which it is not drawn: the view draws only the lines of its picture above it, as the spike
     * above the line of its record and the alien with a tongue above the bottom of its area
     * (docs/reference/specs/objects-swamp-tower.md, "Type 17: spike" and "Type 24: alien with a tongue").
     * 
     * @return The line, meters, y upwards, {@link #NO_CLIP} if it is drawn whole.
     */
    public double getClip()
    {
        return clip;
    }

    /**
     * Set the line under which it is not drawn. It changes nothing of the play, only its picture.
     * 
     * @param clip The line, meters, y upwards, {@link #NO_CLIP} to draw it whole.
     */
    public void setClip(double clip)
    {
        this.clip = clip;
    }

    /**
     * Get the horizontal motion of this step.
     * 
     * @return The motion, meters.
     */
    public double getMotionX()
    {
        return motionX;
    }

    /**
     * Get the vertical motion of this step.
     * 
     * @return The motion, meters, y upwards.
     */
    public double getMotionY()
    {
        return motionY;
    }

    /**
     * Set the motion of this step, applied by the movement of the engine after the behaviours. It is 0 at the start of
     * each step.
     * 
     * @param motionX The horizontal motion, meters.
     * @param motionY The vertical motion, meters, y upwards.
     */
    public void setMotion(double motionX, double motionY)
    {
        this.motionX = motionX;
        this.motionY = motionY;
    }

    /**
     * Get the initial delay.
     * 
     * @return Positive: steps before it lives; negative: steps before it is shown; 0 when it lives.
     */
    public int getDelay()
    {
        return delay;
    }

    /**
     * Tell if the actor is drawn and its contacts tested: not in the first steps of an object created by another.
     * 
     * @return {@code true} if it is shown.
     */
    public boolean isShown()
    {
        return delay >= 0 && !erased;
    }

    /**
     * Get the order of drawing: the objects in front after those behind, each half in the order of creation
     * (objects.md, "Draw order"). Lower is drawn first.
     * 
     * @return The order.
     */
    public long getDrawOrder()
    {
        if (front)
        {
            return Long.MAX_VALUE / 2 + sequence;
        }
        return sequence;
    }

    /**
     * Get the order of creation.
     * 
     * @return The order, from 1.
     */
    public long getSequence()
    {
        return sequence;
    }

    /**
     * Tell if the actor is drawn in front.
     * 
     * @return {@code true} if it is among the objects in front.
     */
    public boolean isFront()
    {
        return front;
    }

    /**
     * Get the next part of its chain.
     * 
     * @return The next part, {@link World#NO_OBJECT} for none.
     */
    public long getChainNext()
    {
        return chainNext;
    }

    /**
     * Set the next part of its chain: the parts go with the head when it is removed for its distance.
     * 
     * @param chainNext The next part, {@link World#NO_OBJECT} for none.
     */
    public void setChainNext(long chainNext)
    {
        this.chainNext = chainNext;
    }

    /**
     * Tell if one of its pictures was in a view at the last test.
     * 
     * @return {@code true} if it is visible.
     */
    public boolean isVisible()
    {
        return visible;
    }

    /**
     * Tell if it was erased in this step.
     * 
     * @return {@code true} if it disappears at the end of the step.
     */
    public boolean isErased()
    {
        return erased;
    }

    /**
     * Get what touched it: the contact of a hero, a hero standing on it, the stroke of a sword.
     * 
     * @return The contacts.
     */
    public ActorContacts getContacts()
    {
        return contacts;
    }

    /**
     * Strike the actor without telling who strikes ({@link #strike(int, int, long)}).
     * 
     * @param strength The strength of the stroke, positive.
     * @param way The way it is pushed: {@link #RIGHT} or {@link #LEFT}.
     * @return {@code true} if the stroke counts: the actor has {@link #HITABLE}.
     */
    public boolean strike(int strength, int way)
    {
        return strike(strength, way, World.NO_OBJECT);
    }

    /**
     * Strike the actor: the fight gives the stroke of a hero that meets its box (package fight). The behaviour sees it
     * in the next step ({@code GOT_HIT}, objects.md "From a stroke to the reaction"), only if the actor can be hit.
     * 
     * @param strength The strength of the stroke, positive.
     * @param way The way the hero pushes it: {@link #RIGHT} or {@link #LEFT}.
     * @param hero The hero who strikes, {@link World#NO_OBJECT} if unknown.
     * @return {@code true} if the stroke counts: the actor has {@link #HITABLE}.
     */
    public boolean strike(int strength, int way, long hero)
    {
        if (!has(HITABLE))
        {
            return false;
        }
        contacts.strike(strength, way, hero);
        return true;
    }

    /**
     * Start a step: the contacts and strokes of the last step are seen, the motion and the offset start at 0.
     */
    void latch()
    {
        contacts.latch();
        motionX = 0.0;
        motionY = 0.0;
    }

    /**
     * Prepare a new object.
     * 
     * @param kind The kind.
     * @param behaviour The behaviour.
     * @param placed The record.
     * @param delay The initial delay.
     * @param sequence The order of creation.
     * @param front {@code true} to draw it among the objects in front.
     */
    void prepare(ActorKind kind, ActorBehaviour behaviour, Placed placed, int delay, long sequence, boolean front)
    {
        this.kind = kind;
        this.behaviour = behaviour;
        this.placed = placed;
        this.delay = delay;
        this.sequence = sequence;
        this.front = front;
        actorType = kind.getType();
        hitPoints = kind.getFile().hits();
        animation.setSheet(kind.getSheet());
    }

    /**
     * Count the initial delay of one step.
     * 
     * @return {@code true} if the behaviour runs in this step.
     */
    boolean countDelay()
    {
        final boolean runs = delay <= 0;
        if (delay > 0)
        {
            delay--;
        }
        else if (delay < 0)
        {
            delay++;
        }
        return runs;
    }

    /**
     * Set if one of its pictures is in a view.
     * 
     * @param visible {@code true} if it is visible.
     */
    void setVisible(boolean visible)
    {
        this.visible = visible;
    }

    /**
     * Erase it: it disappears at the end of the step.
     */
    void erase()
    {
        erased = true;
    }

    /**
     * Put the actor back in its reset state.
     */
    void reset()
    {
        actorType = NO_TYPE;
        hitPoints = CANNOT_BE_HIT;
        flashSteps = 0;
        kind = null;
        behaviour = null;
        placed = null;
        bits = 0;
        animation.setSheet(null);
        offsetX = 0.0;
        offsetY = 0.0;
        motionX = 0.0;
        motionY = 0.0;
        delay = 0;
        sequence = 0L;
        front = false;
        chainNext = World.NO_OBJECT;
        visible = false;
        erased = false;
        contacts.reset();
        clip = NO_CLIP;
    }

    /**
     * The trait type of the actors.
     */
    private static final class Type implements TraitType<Actor>
    {
        /**
         * Create the type.
         */
        Type()
        {
            super();
        }

        @Override
        public Actor create()
        {
            return new Actor();
        }

        @Override
        public void reset(Actor trait)
        {
            trait.reset();
        }
    }
}
