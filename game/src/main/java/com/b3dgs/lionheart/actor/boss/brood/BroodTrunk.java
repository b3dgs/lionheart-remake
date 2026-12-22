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
package com.b3dgs.lionheart.actor.boss.brood;

import java.util.Arrays;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;

/**
 * The trunk of the boss of the swamp (docs/reference/specs/bosses.md, "Boss 1", 15828-15921): a trunk of segments that
 * hurt, created one every 4 steps, kept 10,000 steps or until a hit, then removed one every 4 steps from the lowest.
 */
final class BroodTrunk
{
    /** Segments right of the boss, pixels. */
    private static final int SEGMENT_X = 47;
    /** First segment under the boss, pixels. */
    private static final int SEGMENT_Y = 80;
    /** Space between two segments, pixels. */
    private static final int SEGMENT_SPACE = 12;
    /** Period of the creation and removal of the segments. */
    private static final int SEGMENT_PERIOD = 4;
    /** Delay of the trunk once hit, or once 10,000 steps waited. */
    private static final int TRUNK_LEAVE = -10000;
    /** Flash of the trunk hit. */
    private static final int TRUNK_FLASH = 30;
    /** Swing of each segment: the sine is shifted right by it. */
    private static final int[] SEGMENT_SHIFTS =
    {
        6, 6, 5, 4, 3
    };
    /** Angle step of the swing, per step. */
    private static final int SWING_STEP = 8;
    /** Start angle of a segment, times its index, subtracted. */
    private static final int SWING_START = 4;
    /** Circle of the angle. */
    private static final int CIRCLE = 512;
    /** Amplitude of the sine, a signed byte. */
    private static final int SINE = 127;

    /**
     * Get the swing of a segment: sine(angle) &gt;&gt; shift, the sine a signed byte on a circle of 512.
     * 
     * @param angle The angle.
     * @param shift The shift of the segment.
     * @return The swing, pixels to the right.
     */
    static int swing(int angle, int shift)
    {
        final int sine = (int) (SINE * StrictMath.sin(2.0 * StrictMath.PI * Math.floorMod(angle, CIRCLE) / CIRCLE));
        return sine >> shift;
    }

    /** Segments of the trunk, by index from the top. */
    private final long[] segments = new long[BroodBoss.SEGMENTS];
    /** Angle of the swing of each segment. */
    private final int[] angles = new int[BroodBoss.SEGMENTS];
    /** Segments created. */
    private int created;
    /** Segments alive, from the top. */
    private int alive;
    /** Flash counter of the trunk. */
    private int flash;
    /** Delay of the trunk. */
    private int delay;
    /** A trunk segment was hit. */
    private boolean hit;

    /**
     * Create the trunk, no segment.
     */
    BroodTrunk()
    {
        super();

        Arrays.fill(segments, World.NO_OBJECT);
    }

    /**
     * Start the trunk: no segment, the delay before the first one.
     */
    void start()
    {
        delay = BroodBoss.WAIT_STEPS;
        created = 0;
        alive = 0;
    }

    /**
     * The trunk routine (15828-15921): creates a segment every 4 steps, waits 10,000 steps or a hit, then removes one
     * every 4 steps from the lowest.
     * 
     * @param actors The actors of the play.
     * @param actor The trait of the boss.
     * @param x The x of the boss, pixels.
     * @param y The y of the boss, pixels.
     * @return {@code true} once no segment is left.
     */
    boolean step(Actors actors, Actor actor, int x, int y)
    {
        takeHits(actors);
        if (hit && flash == 0)
        {
            flash = TRUNK_FLASH;
            delay = TRUNK_LEAVE;
        }
        hit = false;
        flash = Math.max(0, flash - 1);
        delay--;
        if (delay >= 0)
        {
            if (delay % SEGMENT_PERIOD == 0 && created < BroodBoss.SEGMENTS)
            {
                createSegment(actors, actor, x, y);
            }
        }
        else if (delay <= TRUNK_LEAVE && delay % SEGMENT_PERIOD == 0)
        {
            removeSegment(actors);
        }
        return created > 0 && alive == 0 && delay < 0;
    }

    /**
     * Remove the lowest segment of the trunk.
     * 
     * @param actors The actors of the play.
     */
    private void removeSegment(Actors actors)
    {
        if (alive > 0)
        {
            alive--;
            if (actors.exists(segments[alive]))
            {
                actors.erase(segments[alive]);
            }
            segments[alive] = World.NO_OBJECT;
        }
    }

    /**
     * Create the next segment of the trunk, with the effect {@value BroodBoss#SOUND_SEGMENT}, asked by {@code PLAYFX}
     * (15889, audio.md effects table): the new segment is not yet visible, and the sound does not wait for it.
     * 
     * @param actors The actors of the play.
     * @param actor The trait of the boss.
     * @param x The x of the boss, pixels.
     * @param y The y of the boss, pixels.
     */
    private void createSegment(Actors actors, Actor actor, int x, int y)
    {
        final int k = created;
        final int segmentX = x + SEGMENT_X;
        final int segmentY = y + SEGMENT_Y + SEGMENT_SPACE * k;
        final ActorKind kind = BossPart.get(actors).getKind(actor, BroodBoss.TRUNK_PART);
        final long segment = Brood.create(actors, kind, segmentX, segmentY, false);
        created++;
        angles[k] = -SWING_START * k;
        if (segment != World.NO_OBJECT)
        {
            final Actor part = actors.get(segment);
            part.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
            part.getAnimation().start(Chunks.STAR);
            segments[k] = segment;
            alive = k + 1;
            actors.soundAlways(segment, BroodBoss.SOUND_SEGMENT);
        }
        if (created == BroodBoss.SEGMENTS)
        {
            BroodColours.get(actors).setPlace(BroodColours.TRUNK, segmentX, segmentY);
        }
    }

    /**
     * See the hits of the segments: flag 2, the effect of a hit, no damage to the boss.
     * 
     * @param actors The actors of the play.
     */
    private void takeHits(Actors actors)
    {
        for (int k = 0; k < alive; k++)
        {
            if (actors.exists(segments[k]) && actors.get(segments[k]).getContacts().isGotHit())
            {
                actors.sound(segments[k], HitCheck.SOUND_HIT);
                hit = true;
            }
        }
    }

    /**
     * Remove all the segments.
     * 
     * @param actors The actors of the play.
     */
    void clear(Actors actors)
    {
        for (int k = 0; k < BroodBoss.SEGMENTS; k++)
        {
            if (segments[k] != World.NO_OBJECT && actors.exists(segments[k]))
            {
                actors.erase(segments[k]);
            }
            segments[k] = World.NO_OBJECT;
        }
        alive = 0;
    }

    /**
     * Place the segments with their swing, and flash them.
     * 
     * @param actors The actors of the play.
     * @param x The x of the boss, pixels.
     * @param y The y of the boss, pixels.
     * @param shiftX The shift of the boss in x, pixels.
     * @param shiftY The shift of the boss in y, pixels.
     */
    void place(Actors actors, int x, int y, int shiftX, int shiftY)
    {
        final BossPart part = BossPart.get(actors);
        for (int k = 0; k < alive; k++)
        {
            final long segment = segments[k];
            if (segment != World.NO_OBJECT && actors.exists(segment))
            {
                angles[k] += SWING_STEP;
                final int segmentX = x + SEGMENT_X + swing(angles[k], SEGMENT_SHIFTS[k]) + shiftX;
                final int segmentY = y + SEGMENT_Y + SEGMENT_SPACE * k + shiftY;
                actors.getTransformable(segment).setPosition(Scale.toMeters(segmentX), part.toMetersY(segmentY));
                actors.get(segment).setFlashSteps(flash);
            }
        }
    }

    /**
     * Get the segments alive.
     * 
     * @return The count.
     */
    int getAlive()
    {
        return alive;
    }
}
