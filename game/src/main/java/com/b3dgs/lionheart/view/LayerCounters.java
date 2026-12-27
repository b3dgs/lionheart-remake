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
package com.b3dgs.lionheart.view;

import java.util.List;

import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.theme.ThemeBand;
import com.b3dgs.lionheart.theme.ThemeLayer;
import com.b3dgs.lionheart.theme.ThemeLayers;

/**
 * The counters of the layers, step by step: the counter of each band of clouds (docs/reference/formats/copper.md,
 * "Clouds": +speed at each step, minus the wrap when it reaches it) and the counter that replaces the horizontal camera
 * on the ride ("Parallax of the ride": +3 by step). The counters of the clouds are never set back: a play gives them
 * from stage to stage ({@link #continueFrom(LayerCounters)}).
 */
public final class LayerCounters
{
    /** Bits of the fraction of a counter. */
    private static final int FRACTION = 16;

    /** The bands, by layer then band. */
    private final ThemeBand[][] bands;
    /** The counters, by layer then band, 16.16. */
    private final int[][] counters;
    /** Speed of the counter of the ride, in pixels by step, 0 for none. */
    private final int rideSpeed;
    /** Counter of the ride, in pixels. */
    private int ride;
    /** Counter of the ride at the start of the last step, in pixels. */
    private int previousRide;
    /** Part of the last step drawn: 1 for its end. */
    private double part = 1.0;

    /**
     * Create the counters of layers, at their first values.
     * 
     * @param layers The layers, {@code null} for none.
     */
    public LayerCounters(ThemeLayers layers)
    {
        super();

        final List<ThemeLayer> list = layers == null ? List.of() : layers.list();
        bands = new ThemeBand[list.size()][];
        counters = new int[list.size()][];
        for (int i = 0; i < bands.length; i++)
        {
            bands[i] = list.get(i).bands().toArray(new ThemeBand[0]);
            counters[i] = new int[bands[i].length];
            for (int j = 0; j < bands[i].length; j++)
            {
                counters[i][j] = bands[i][j].counter() << FRACTION;
            }
        }
        rideSpeed = layers == null ? 0 : layers.counter();
    }

    /**
     * Take the counters of the clouds of the previous stage when they have the same bands.
     * 
     * @param previous The counters of the previous stage.
     */
    public void continueFrom(LayerCounters previous)
    {
        for (int i = 0; i < counters.length && i < previous.counters.length; i++)
        {
            if (counters[i].length == previous.counters[i].length)
            {
                System.arraycopy(previous.counters[i], 0, counters[i], 0, counters[i].length);
            }
        }
    }

    /**
     * Keep the counters of the same theme when the picture of a play is made again for a new map in place (the
     * airship of 5_1, bosses.md, "Metal dragon and airship": nothing is loaded): the clouds and the counter of the
     * ride go on, so the layers of the ride do not jump back to their first place.
     * 
     * @param previous The counters of the picture of the previous map.
     */
    public void keepFrom(LayerCounters previous)
    {
        continueFrom(previous);
        if (rideSpeed == previous.rideSpeed)
        {
            ride = previous.ride;
            previousRide = previous.previousRide;
        }
    }

    /**
     * Move the counters by one step.
     */
    public void step()
    {
        for (int i = 0; i < counters.length; i++)
        {
            for (int j = 0; j < counters[i].length; j++)
            {
                final int wrap = bands[i][j].wrap() << FRACTION;
                counters[i][j] += bands[i][j].speed();
                if (counters[i][j] >= wrap)
                {
                    counters[i][j] -= wrap;
                }
            }
        }
        previousRide = ride;
        ride += rideSpeed;
    }

    /**
     * Get the counter of a band.
     * 
     * @param layer The index of the layer, in the order of drawing.
     * @param band The index of the band, from the lowest.
     * @return The counter, in whole pixels.
     */
    public int getBand(int layer, int band)
    {
        return counters[layer][band] >> FRACTION;
    }

    /**
     * Tell if the horizontal camera of the layers is the counter of the ride.
     * 
     * @return {@code true} on the ride.
     */
    public boolean isRide()
    {
        return rideSpeed != 0;
    }

    /**
     * Set the part of the last step drawn, before a frame: the layers of the ride move between two steps as the tiles
     * over them (camera-display.md, "Display between steps").
     * 
     * @param alpha The part of a step elapsed since the last step: 0 for its start, 1 for its end, 1 until set.
     */
    public void setPart(double alpha)
    {
        part = alpha;
    }

    /**
     * Get the counter of the ride at the part of the step drawn ({@link #setPart(double)}).
     * 
     * @return The counter, in whole pixels.
     */
    public int getRide()
    {
        return (int) Math.round(Scale.interpolate(previousRide, ride, part));
    }
}
