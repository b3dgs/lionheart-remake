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
package com.b3dgs.lionheart.actor.boss.crumbling;

import java.util.Arrays;

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.part.PassivePart;
import com.b3dgs.lionheart.core.Scale;

/**
 * The parts of the boss of bones and the boxes that follow them (docs/remake/desert.md, "Boss"): each an actor of
 * type 25 ({@link PassivePart} with {@link PassivePart#NECK}, placed by its owner) at the place of the head, which
 * shows at each step the picture of the animation of the mode, part 0 looking right and 1 left, and the corner of the
 * picture at the offset of that frame. They are drawn in the order of their enemy index, from the back to the front.
 * In the rise only the head and the rising parts show, lowered, cut at the ground line as in the death; the parts
 * that hurt do so from the assemble, until the fall or the death.
 */
final class BoneParts
{
    /** Name of the value of the type file: the first and the last enemy index of the parts. */
    static final String PARTS = "parts";
    /** Name of the value of the type file: the enemies of the parts that are boxes without picture. */
    static final String BOXES = "boxParts";
    /** Name of the value of the type file: the enemies of the parts that hurt. */
    static final String HURTING = "hurtingParts";
    /** Name of the value of the type file: the enemies of the parts shown in the rise. */
    static final String RISING = "risingParts";
    /** Animation of the stand, and of the rise. */
    static final String STAND = "stand";
    /** Bits of a part that hurts. */
    private static final int HURTS = Actor.CHECKING | Actor.DAMAGING;

    /** The parts, in the order of their enemy index. */
    private long[] ids = new long[0];
    /** The enemy of each part. */
    private int[] enemies = new int[0];
    /** The parts are created. */
    private boolean created;
    /** The enemies of the parts shown in the rise, read once. */
    private int[] risingEnemies = new int[0];
    /** The enemies of the parts that hurt, read once. */
    private int[] hurtingEnemies = new int[0];

    /**
     * Create the helper.
     */
    BoneParts()
    {
        super();
    }

    /**
     * Tell if the parts are created.
     *
     * @return {@code true} once created.
     */
    boolean isCreated()
    {
        return created;
    }

    /**
     * Create the parts at the place of the head, shown at once.
     *
     * @param actors The actors of the play.
     * @param id The head.
     * @param actor Its trait.
     */
    void create(Actors actors, long id, Actor actor)
    {
        created = true;
        risingEnemies = actor.getKind().getInts(RISING);
        hurtingEnemies = actor.getKind().getInts(HURTING);
        final int[] range = actor.getKind().getInts(PARTS);
        if (range.length != 2 || range[1] < range[0])
        {
            return;
        }
        final Transformable place = actors.getTransformable(id);
        final long[] made = new long[range[1] - range[0] + 1];
        final int[] kinds = new int[made.length];
        int count = 0;
        for (int enemy = range[0]; enemy <= range[1]; enemy++)
        {
            final ActorKind kind = actors.getSet().getEnemy(enemy);
            if (kind != null)
            {
                final Placed placed = new Placed(Placed.NO_RECORD,
                                                 enemy,
                                                 kind.getType(),
                                                 new PlacedArea(place.getX(), place.getY(), 0.0, 0.0),
                                                 Placed.NO_RECORD,
                                                 0,
                                                 Placed.LARGE_WINDOW,
                                                 new int[0]);
                final long part = actors.create(kind, placed, place.getX(), place.getY(), 0, false);
                final Actor added = actors.get(part);
                added.setBits(Actor.CHAIN);
                if (added.getBehaviour() instanceof final PassivePart passive)
                {
                    passive.setMarks(PassivePart.NECK);
                }
                made[count] = part;
                kinds[count] = enemy;
                count++;
            }
        }
        ids = Arrays.copyOf(made, count);
        enemies = Arrays.copyOf(kinds, count);
    }

    /**
     * Show the picture of this step on the head and each part, give them their bits and their flash, and bring them
     * to the place of the head after its motion.
     *
     * @param actors The actors of the play.
     * @param id The head.
     * @param actor Its trait.
     * @param boss Its behaviour.
     */
    void place(Actors actors, long id, Actor actor, CrumblingBoss boss)
    {
        final int mode = boss.getMode();
        final boolean rise = mode == CrumblingBoss.RISE;
        final Transformable place = actors.getTransformable(id);
        final double clip = getClip(mode, place.getY());
        final int way = boss.isRight() ? 0 : 1;
        final double lift = -Scale.toMeters(boss.getSunk());
        show(actor, boss.getChunk(), way, boss.getPicture(), lift);
        actor.setClip(clip);
        actor.setBits(Actor.CHAIN | (boss.isHurting() ? HURTS : 0) | (boss.isOpen() ? Actor.HITABLE : 0));
        for (int i = 0; i < ids.length; i++)
        {
            if (actors.exists(ids[i]))
            {
                final Actor part = actors.get(ids[i]);
                if (rise && !contains(risingEnemies, enemies[i]))
                {
                    part.getAnimation().clear();
                    part.setBits(Actor.CHAIN);
                }
                else
                {
                    show(part, boss.getChunk(), way, boss.getPicture(), lift);
                    part.setBits(Actor.CHAIN | (isHurting(boss, hurtingEnemies, enemies[i]) ? HURTS : 0));
                }
                follow(part, clip, boss.getFlashSteps(), place.getX() + actor.getMotionX(), place.getY());
            }
        }
    }

    /**
     * Get the clip line of the head and the parts: the ground line in the rise and the death.
     *
     * @param mode The mode of the head.
     * @param ground The ground line, meters, y upwards.
     * @return The clip line, {@link Actor#NO_CLIP} for none.
     */
    private static double getClip(int mode, double ground)
    {
        if (mode == CrumblingBoss.RISE || mode == CrumblingBoss.DIE)
        {
            return ground;
        }
        return Actor.NO_CLIP;
    }

    /**
     * Tell if a part hurts in this step: from the assemble, until the fall or the death.
     *
     * @param boss The behaviour of the head.
     * @param hurting The enemies of the parts that hurt.
     * @param enemy The enemy of the part.
     * @return {@code true} if it hurts.
     */
    private static boolean isHurting(CrumblingBoss boss, int[] hurting, int enemy)
    {
        return boss.getMode() != CrumblingBoss.RISE && boss.isHurting() && contains(hurting, enemy);
    }

    /**
     * Give a part the clip and the flash of the head, and its place after the motion of the head.
     *
     * @param part The part.
     * @param clip The clip line, meters, y upwards.
     * @param flash The flash counter.
     * @param x The place of the head after its motion, meters.
     * @param y The place of the head, meters, y upwards.
     */
    private static void follow(Actor part, double clip, int flash, double x, double y)
    {
        part.setClip(clip);
        part.setFlashSteps(flash);
        if (part.getBehaviour() instanceof final PassivePart passive)
        {
            passive.setPlace(x, y);
        }
    }

    /**
     * Show a picture of an animation and the offset of its frame.
     *
     * @param actor The head or a part.
     * @param chunk The animation.
     * @param way The part of the animation: 0 looking right, 1 left.
     * @param index The picture, index in the animation.
     * @param lift The offset added upwards, meters.
     */
    static void show(Actor actor, String chunk, int way, int index, double lift)
    {
        final ActorAnimation animation = actor.getAnimation();
        if (!chunk.equals(animation.getChunk()) || animation.getPart() != way || animation.getIndex() > index)
        {
            animation.start(chunk, way);
        }
        int advances = 0;
        while (animation.getIndex() < index && advances <= CrumblingBoss.DEATH_LENGTH)
        {
            animation.advance();
            advances++;
        }
        actor.setOffset(animation.getFrameOffsetX(), animation.getFrameOffsetY() + lift);
    }

    /**
     * Tell if a list holds a value.
     *
     * @param values The list.
     * @param value The value.
     * @return {@code true} if it holds it.
     */
    private static boolean contains(int[] values, int value)
    {
        for (final int found : values)
        {
            if (found == value)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * End the parts: each drawn part explodes (the effect 12), each box is erased.
     *
     * @param actors The actors of the play.
     * @param head The kind of the head.
     */
    void explode(Actors actors, ActorKind head)
    {
        final int[] boxes = head.getInts(BOXES);
        for (int i = 0; i < ids.length; i++)
        {
            if (actors.exists(ids[i]))
            {
                if (contains(boxes, enemies[i]))
                {
                    actors.erase(ids[i]);
                }
                else
                {
                    actors.explode(ids[i]);
                }
            }
        }
        ids = new long[0];
        enemies = new int[0];
    }

    /**
     * Get the parts.
     *
     * @return A copy of the parts, in the order of their enemy index.
     */
    long[] getIds()
    {
        return ids.clone();
    }
}
