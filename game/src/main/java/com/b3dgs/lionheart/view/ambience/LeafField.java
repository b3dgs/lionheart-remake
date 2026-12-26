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
package com.b3dgs.lionheart.view.ambience;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionheart.core.Scale;

/**
 * The leaves of a depth: each one swings at its own pace while it falls, slower at both ends of its swing.
 */
final class LeafField extends DriftField
{
    /** The leaves of the background. */
    static final Depth FAR = new Depth(0.6, 0.28, 0.6, 0.8);
    /** The leaves of the foreground, at the depth of the tiles. */
    static final Depth NEAR = new Depth(1.0, 0.45, 1.0, 1.0);
    /** Largest part added to the speed of a leaf and to the width of its swing. */
    private static final double SPREAD = 0.6;
    /** Width of the swing of a slow leaf of the foreground on each side, pixels. */
    private static final double SWING = 9.0;
    /** Shortest time of a swing, seconds. */
    private static final double SHORTEST = 2.2;
    /** Longest time of a swing, seconds. */
    private static final double LONGEST = 3.8;
    /** Part of the fall that stops at the ends of a swing. */
    private static final double HANG = 0.55;
    /** Lines under the surface of the water where a leaf is seen no more. */
    private static final double SINK = 14.0;
    /** A turn. */
    private static final double TURN = 2.0 * Math.PI;

    /** The depth. */
    private final Depth look;
    /** The source of the leaves. */
    private final RandomSource random;
    /** The place of each leaf in its swing, radians. */
    private final double[] phase;
    /** The pace of the swing, radians by step. */
    private final double[] pace;
    /** The size and the speed of the leaf in its fall. */
    private final double[] vigour;
    /** {@code true} for a leaf shown. */
    private final boolean[] shown;

    /**
     * Create the leaves of a depth.
     * 
     * @param setup What the ambience is drawn from.
     * @param density The leaves by square meter.
     * @param look The depth.
     * @param random The source of the leaves.
     */
    LeafField(AmbienceSetup setup, double density, Depth look, RandomSource random)
    {
        super(setup, density, look.depth(), random);

        this.look = look;
        this.random = random;
        phase = new double[getCount()];
        pace = new double[getCount()];
        vigour = new double[getCount()];
        shown = new boolean[getCount()];
    }

    @Override
    protected void enter(Air air, int index)
    {
        phase[index] = random.nextDouble(0.0, TURN);
        pace[index] = TURN * Scale.STEP_SECONDS / random.nextDouble(SHORTEST, LONGEST);
        vigour[index] = 1.0 + random.nextDouble(0.0, SPREAD);
        shown[index] = random.nextDouble() < air.getStrength();
    }

    @Override
    protected void move(Air air, int index)
    {
        phase[index] = (phase[index] + pace[index]) % TURN;
        final double across = Math.cos(phase[index]);
        final double fall = look.fall() * vigour[index] * (1.0 - HANG + 2.0 * HANG * across * across);
        final double swing = SWING * look.wind() * vigour[index] * pace[index] * across;
        move(index, swing + air.getWind() * look.wind(), fall);
    }

    /**
     * Get the picture of a leaf: flat in the middle of its swing, lifted on the side where it goes at each end.
     * 
     * @param index The index of the leaf.
     * @return The index of the picture in {@link LeafPictures}.
     */
    int getPicture(int index)
    {
        final int middle = LeafPictures.COUNT / 2;
        return middle + (int) Math.round(Math.sin(phase[index]) * middle);
    }

    /**
     * Get the opacity of a leaf.
     * 
     * @param air The air, at the part of the step drawn.
     * @param index The index of the leaf.
     * @return The opacity, from 0 to 1, 0 for one that is not shown.
     */
    double getOpacity(Air air, int index)
    {
        if (!shown[index])
        {
            return 0.0;
        }
        final double under = getDrawnY(air, index) - air.getDrawnY(air.getSurface(), 1.0);
        return look.opacity() * air.getPart() * Math.clamp(1.0 - under / SINK, 0.0, 1.0);
    }

    /**
     * How the leaves of a depth look.
     * 
     * @param depth The part of the way of the camera that they follow.
     * @param fall The speed of the fall of a slow leaf, pixels by step.
     * @param wind The part of the wind and of the swing that carries them.
     * @param opacity Their opacity.
     */
    record Depth(double depth, double fall, double wind, double opacity)
    {
        // Values only
    }
}
