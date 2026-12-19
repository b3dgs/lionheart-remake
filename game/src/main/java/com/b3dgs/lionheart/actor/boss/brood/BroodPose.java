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

import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.boss.BossBody;

/**
 * The pose of the boss of the swamp: the pose wanted, the pose shown, the wings and the pictures of each pose.
 */
final class BroodPose
{
    /** Steps of a picture of the wings. */
    private static final int WING_STEPS = 2;

    /** The pictures of the body of each pose, by picture of the wings. */
    private final int[][] pictures = new int[BroodBoss.POSE_LYING + 1][];
    /** Pose wanted. */
    private int wanted = BroodBoss.POSE_TRUNK;
    /** Pose shown. */
    private int shown = BroodBoss.POSE_TRUNK;
    /** Steps of the wings. */
    private int wings;

    /**
     * Create the pose, the trunk.
     */
    BroodPose()
    {
        super();
    }

    /**
     * Read the pictures of each pose from the type file.
     * 
     * @param kind The kind of the boss.
     */
    void load(ActorKind kind)
    {
        pictures[BroodBoss.POSE_FLYING] = kind.getInts(BroodBoss.PICTURES_FLYING);
        pictures[BroodBoss.POSE_TRUNK] = kind.getInts(BroodBoss.PICTURES_TRUNK);
        pictures[BroodBoss.POSE_LYING] = kind.getInts(BroodBoss.PICTURES_LYING);
    }

    /**
     * Want a pose.
     * 
     * @param pose The pose wanted.
     */
    void want(int pose)
    {
        wanted = pose;
    }

    /**
     * Show the pose wanted.
     * 
     * @return {@code true} if lying comes or goes: an earthquake.
     */
    boolean change()
    {
        if (wanted != shown)
        {
            final boolean shake = wanted == BroodBoss.POSE_LYING || shown == BroodBoss.POSE_LYING;
            shown = wanted;
            return shake;
        }
        return false;
    }

    /**
     * Beat the wings one step.
     */
    void advance()
    {
        wings++;
    }

    /**
     * Get the pose shown.
     * 
     * @return The pose shown.
     */
    int getShown()
    {
        return shown;
    }

    /**
     * Get the picture of the wings shown: they change each second step, except lying.
     * 
     * @return 0 or 1.
     */
    int getWings()
    {
        return shown == BroodBoss.POSE_LYING ? 0 : wings / WING_STEPS % WING_STEPS;
    }

    /**
     * Get the picture of the body.
     * 
     * @return The column of the picture, {@link BossBody#NO_PICTURE} for none.
     */
    int getPicture()
    {
        final int[] current = pictures[shown];
        if (current == null || current.length == 0)
        {
            return BossBody.NO_PICTURE;
        }
        return current[getWings() % current.length];
    }
}
