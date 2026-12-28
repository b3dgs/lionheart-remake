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

import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.Values;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * Breaths of wind: thin lines that run with the wind along a slow wave, fading at both ends. They come by gusts: many,
 * then none. They are behind every actor; each one goes by behind the tiles or before them, at random.
 */
final class WindDrawing implements AmbienceEffect
{
    /** Length of a piece of a line, pixels. */
    private static final int PIECE = 4;
    /** Shortest line, pixels. */
    private static final double SHORT = 60.0;
    /** Longest line, pixels. */
    private static final double LONG = 150.0;
    /** Shortest life of a line, seconds. */
    private static final double SHORTEST = 1.4;
    /** Longest life of a line, seconds. */
    private static final double LONGEST = 2.8;
    /** Longest wait between two lines, seconds. */
    private static final double WAIT = 1.5;
    /** Largest height of the wave of a line, pixels. */
    private static final double WAVE_HEIGHT = 7.0;
    /** Shortest wave, pixels. */
    private static final double WAVE_SHORT = 110.0;
    /** Longest wave, pixels. */
    private static final double WAVE_LONG = 260.0;
    /** Largest part added to the speed of a line. */
    private static final double SPREAD = 0.5;
    /** Largest opacity of a line. */
    private static final double MOST_OPACITY = 0.5;
    /** Largest part taken from the opacity of a line. */
    private static final double FAINT = 0.5;
    /** A half. */
    private static final double HALF = 0.5;
    /** A turn. */
    private static final double FULL_TURN = 2.0 * Math.PI;

    /** The lines by square meter in the strongest breath. */
    private final double density;
    /** The source of the lines. */
    private final RandomSource random;
    /** The picture: one pixel. */
    private final TilePictures pictures;
    /** The part of the lines that go by behind the tiles, 0 to 1. */
    private final double part;
    /** The layer behind the tiles. */
    private final int behind;
    /** The layer over the tiles, under the objects. */
    private final int over;
    /** The columns of the heads in the air. */
    private final double[] x;
    /** The columns of the heads in the air at the start of the step. */
    private final double[] previousX;
    /** The lines of the middle of the waves in the air. */
    private final double[] y;
    /** The speeds of the lines, a part of the wind. */
    private final double[] speed;
    /** The lengths of the lines, pixels. */
    private final double[] length;
    /** The heights of the waves, pixels. */
    private final double[] wave;
    /** The turns of the waves by pixel, radians. */
    private final double[] turn;
    /** The largest opacity of the lines. */
    private final double[] opacity;
    /** {@code true} for the lines behind the tiles. */
    private final boolean[] deep;
    /** The steps since the lines came, negative before. */
    private final int[] age;
    /** The steps of the life of the lines. */
    private final int[] life;
    /** The side where the wind goes: 1 to the right, -1 to the left. */
    private int side = 1;

    /**
     * Create the lines, none before the first step.
     * 
     * @param theme The ambience of the theme.
     * @param density The lines by square meter in the strongest breath.
     * @param part The part of the lines that go by behind the tiles, 0 to 1.
     * @param setup What the ambience is drawn from.
     * @param random The source of the ambience.
     */
    WindDrawing(ThemeAmbience theme, double density, double part, AmbienceSetup setup, RandomSource random)
    {
        super();

        this.density = density;
        this.random = random;
        pictures = new TilePictures(setup.textures(), List.of(() -> TilePicture.dots(theme.getRegister(0, 1))));
        this.part = part;
        behind = setup.behind();
        over = setup.over();
        final int count = getCount(setup.width(), setup.height());
        x = new double[count];
        previousX = new double[count];
        y = new double[count];
        speed = new double[count];
        length = new double[count];
        wave = new double[count];
        turn = new double[count];
        opacity = new double[count];
        deep = new boolean[count];
        age = new int[count];
        life = new int[count];
        Arrays.setAll(age, index -> -(int) Scale.toSteps(random.nextDouble(0.0, WAIT)));
    }

    /**
     * Get the number of lines of a view in the strongest breath.
     * 
     * @param width Its width.
     * @param height Its height.
     * @return The number.
     */
    private int getCount(int width, int height)
    {
        return (int) Math.ceil(density * Scale.toMeters(width) * Scale.toMeters(height));
    }

    /**
     * Start a line in the view, or wait again: the stronger the breath, the more lines, and only the first ones in a
     * view smaller than the largest one.
     * 
     * @param air The air.
     * @param index The index of the line.
     */
    private void start(Air air, int index)
    {
        if (index >= getCount(air.getDrawnWidth(), air.getHeight()) || random.nextDouble() >= air.getStrength())
        {
            age[index] = -1 - (int) Scale.toSteps(random.nextDouble(0.0, WAIT));
            return;
        }
        life[index] = (int) Scale.toSteps(random.nextDouble(SHORTEST, LONGEST));
        speed[index] = 1.0 + random.nextDouble(0.0, SPREAD);
        length[index] = random.nextDouble(SHORT, LONG);
        wave[index] = random.nextDouble(0.0, WAVE_HEIGHT);
        turn[index] = FULL_TURN / random.nextDouble(WAVE_SHORT, WAVE_LONG);
        opacity[index] = MOST_OPACITY * (1.0 - random.nextDouble(0.0, FAINT));
        deep[index] = random.nextDouble() < part;
        final double middle = air.getX() + (random.nextDouble() - HALF) * air.getDrawnWidth();
        x[index] = middle - air.getWind() * speed[index] * life[index] / 2.0 + side * length[index] / 2.0;
        previousX[index] = x[index];
        y[index] = air.getY() + (random.nextDouble() - HALF) * air.getHeight();
    }

    @Override
    public void step(Air air)
    {
        side = air.getWind() < 0.0 ? -1 : 1;
        for (int i = 0; i < age.length; i++)
        {
            age[i]++;
            if (age[i] == 0)
            {
                start(air, i);
            }
            else if (age[i] > 0)
            {
                previousX[i] = x[i];
                x[i] += air.getWind() * speed[i];
                if (age[i] >= life[i])
                {
                    age[i] = -1 - (int) Scale.toSteps(random.nextDouble(0.0, WAIT));
                }
            }
        }
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        for (int i = 0; i < age.length; i++)
        {
            if (age[i] > 0)
            {
                final double shown = Math.sin(Math.PI * (age[i] - 1.0 + air.getAlpha()) / life[i]);
                renderLine(commands, air, i, opacity[i] * air.getPart() * shown);
            }
        }
    }

    /**
     * Draw a line piece by piece, each one at its place on the wave, which does not move with the line.
     * 
     * @param commands The buffer.
     * @param air The air.
     * @param index The index of the line.
     * @param strength The opacity of its middle.
     */
    private void renderLine(CommandBuffer commands, Air air, int index, double strength)
    {
        final double head = Values.lerp(previousX[index], x[index], air.getAlpha());
        final long column = Math.round(air.getDrawnX(head, 1.0));
        final int count = (int) (length[index] / PIECE);
        for (int i = 0; i < count; i++)
        {
            final int back = i * PIECE * side;
            final long left = column - back;
            if (left > -PIECE && left < air.getDrawnWidth())
            {
                final double rise = wave[index] * Math.sin((head - back) * turn[index]);
                final double shown = Math.sin(Math.PI * (i + HALF) / count);
                pictures.add(commands, air, 0, 0, 0, 1, 1)
                        .position((float) left, (float) Math.round(air.getDrawnY(y[index] + rise, 1.0)))
                        .scale(PIECE, 1.0F)
                        .alpha((float) (strength * shown))
                        .layer(deep[index] ? behind : over);
            }
        }
    }

    @Override
    public boolean makeNext()
    {
        return pictures.makeNext();
    }

    @Override
    public List<Runnable> getReleases()
    {
        return pictures.getReleases();
    }
}
