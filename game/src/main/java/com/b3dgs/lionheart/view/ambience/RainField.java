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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.Values;
import com.b3dgs.lionengine.graphics.ParticleEmitter;
import com.b3dgs.lionengine.graphics.ParticlePainter;
import com.b3dgs.lionengine.graphics.ParticleRange;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.core.Scale;

/**
 * The drops of a rain, all of them before the tiles, wherever the view is in the level. A drop falls to the first
 * ground, slope or water under it and ends there in a splash. Another one starts a little under that ground, before the
 * stones, so it rains as much under a bridge or a floating rock as over it; none falls in the water. The drops are in
 * {@value #PACES} fields, each one with its own part of the speed, since the things of a field fall at one speed
 * (<a href="https://github.com/b3dgs/lionengine/issues/1445">engine change request 1445</a>), and the speed of its
 * field stands for the size of a drop that lands, which the engine does not tell
 * (<a href="https://github.com/b3dgs/lionengine/issues/1447">engine change request 1447</a>).
 */
final class RainField
{
    /** Number of pictures of a splash. */
    static final int SPLASHES = 4;
    /** Steps of a picture of a splash. */
    static final int SPLASH_STEPS = 3;
    /** Splashes held at once: more than those of the strongest rain in the largest view. */
    static final int SPLASH_COUNT = 384;
    /** The speed of a drop of a drizzle, pixels by step. */
    private static final double SLOW = 5.0;
    /** The speed of a drop of a downpour, pixels by step. */
    private static final double FAST = 9.0;
    /** Number of fields of drops, from the slowest one. */
    private static final int PACES = 5;
    /** The part of the speed that a drop may have more or less than the others. */
    private static final double SPREAD = 0.2;
    /** The way from a ground to the start of the next drop under it, meters: more than a step of a drop. */
    private static final ParticleRange GAP = new ParticleRange(0.75, 4.5);
    /** The way in which a drop that starts under a ground comes, meters. */
    private static final double FADE = 1.5;
    /** Pixels around the view where a splash is not lost. */
    private static final double AROUND = 16.0;

    /** The drops by pace. */
    private final FallField[] fields = new FallField[PACES];
    /** The source of the drops. */
    private final RandomSource random;
    /** The columns of the splashes in the air. */
    private final double[] splashX = new double[SPLASH_COUNT];
    /** The lines of the splashes in the air. */
    private final double[] splashY = new double[SPLASH_COUNT];
    /** The steps since each splash. */
    private final int[] splashSteps = new int[SPLASH_COUNT];
    /** {@code true} for the splash of a large drop. */
    private final boolean[] splashLarge = new boolean[SPLASH_COUNT];
    /** The next splash. */
    private int splash;
    /** The strength of the rain, from 0 to 1. */
    private double strength;
    /** The air of the step, whose ground the drops meet. */
    private Air above;

    /**
     * Create the rain, its drops not made yet.
     * 
     * @param setup What the ambience is drawn from.
     * @param density The drops by square meter in the strongest rain.
     * @param random The source of the drops.
     */
    RainField(AmbienceSetup setup, double density, RandomSource random)
    {
        super();

        this.random = random;
        for (int i = 0; i < PACES; i++)
        {
            final double pace = getPace(i);
            final ParticleRange sizes = new ParticleRange(Math.max(1.0 - SPREAD, pace - SPREAD / (PACES - 1)),
                                                          Math.min(1.0 + SPREAD, pace + SPREAD / (PACES - 1)));
            fields[i] = new FallField(setup, density / PACES, sizes, random);
        }
        Arrays.fill(splashSteps, SPLASHES * SPLASH_STEPS);
    }

    /**
     * Give the renderer the drops of the next field.
     * 
     * @return {@code true} if some were given, {@code false} once all are.
     */
    boolean makeNext()
    {
        for (final FallField field : fields)
        {
            if (field.make())
            {
                field.setFloor(this::getFloor, GAP);
                return true;
            }
        }
        return false;
    }

    /**
     * Move the drops and the splashes by one step.
     * 
     * @param air The air.
     * @param now The strength of the rain, from 0, no new drop, to 1, all of them.
     */
    void step(Air air, double now)
    {
        strength = now;
        for (int i = 0; i < SPLASH_COUNT; i++)
        {
            splashSteps[i]++;
        }
        above = air;
        for (int i = 0; i < PACES; i++)
        {
            final FallField field = fields[i];
            final double pace = getPace(i);
            field.step(air, strength, getFall() * pace, air.getWind() * pace);
            for (int j = 0; j < field.getLandingCount(); j++)
            {
                addSplash(air,
                          field.getLandingX(j),
                          field.getLandingY(j),
                          pace * strength > random.nextDouble());
            }
        }
    }

    /**
     * Get the speed of the drops of a field.
     * 
     * @param index The index of the field.
     * @return The part of the speed of the rain, 1 for the field in the middle.
     */
    private static double getPace(int index)
    {
        return 1.0 - SPREAD + 2.0 * SPREAD * index / (PACES - 1);
    }

    /**
     * Get the ground that a drop meets.
     * 
     * @param x The column in the air, meters.
     * @param from The height in the air before, meters.
     * @param to The height now.
     * @return The height of the ground, {@link ParticleEmitter#NO_GROUND} for none.
     */
    private double getFloor(double x, double from, double to)
    {
        final double ground = AirGround.getCrossed(above,
                                                   Scale.toPixels(x),
                                                   -Scale.toPixels(from),
                                                   Math.nextUp(-Scale.toPixels(to)));
        return ground < Double.POSITIVE_INFINITY ? -Scale.toMeters(ground) : ParticleEmitter.NO_GROUND;
    }

    /**
     * Get the speed of a drop.
     * 
     * @return The speed, pixels by step, the higher the stronger the rain is.
     */
    private double getFall()
    {
        return Values.lerp(SLOW, FAST, strength);
    }

    /**
     * Add a splash, if it is in the view or beside it.
     * 
     * @param air The air.
     * @param x Its column in the air.
     * @param y Its line in the air.
     * @param large {@code true} for the one of a large drop.
     */
    void addSplash(Air air, double x, double y, boolean large)
    {
        final double column = x - air.getLeft();
        if (column >= -AROUND
            && column <= air.getDrawnWidth() + AROUND
            && Math.abs(y - air.getY()) <= air.getHeight() / 2.0 + AROUND)
        {
            splashX[splash] = x;
            splashY[splash] = y;
            splashSteps[splash] = 0;
            splashLarge[splash] = large;
            splash = (splash + 1) % SPLASH_COUNT;
        }
    }

    /**
     * Tell the rain of the last step, nothing in a dry time.
     * 
     * @param air The air.
     * @param ear The listener.
     */
    void tell(Air air, AmbienceEar ear)
    {
        if (strength > 0.0)
        {
            ear.hearRain(strength * air.getPart());
        }
    }

    /**
     * Get the picture of a splash.
     * 
     * @param index The index of the splash.
     * @return The index of the picture, {@value #SPLASHES} or more for one that ended.
     */
    int getSplashPicture(int index)
    {
        return splashSteps[index] / SPLASH_STEPS;
    }

    /**
     * Tell if a splash is the one of a large drop.
     * 
     * @param index The index of the splash.
     * @return {@code true} if it is.
     */
    boolean isSplashLarge(int index)
    {
        return splashLarge[index];
    }

    /**
     * Get the column where a splash is drawn.
     * 
     * @param air The air.
     * @param index The index of the splash.
     * @return The column, pixels from the left of the drawing.
     */
    double getSplashX(Air air, int index)
    {
        return air.getDrawnX(splashX[index], 1.0);
    }

    /**
     * Get the line where a splash is drawn.
     * 
     * @param air The air.
     * @param index The index of the splash.
     * @return The line of the ground, pixels from the top of the view.
     */
    double getSplashY(Air air, int index)
    {
        return air.getDrawnY(splashY[index], 1.0);
    }

    /**
     * Get the lean of the drops with the wind.
     * 
     * @param air The air.
     * @return The columns to the right for a line downwards.
     */
    double getLean(Air air)
    {
        return air.getWind() / getFall();
    }

    /**
     * Draw the drops that are seen.
     * 
     * @param commands The buffer.
     * @param air The air, at the part of the step drawn.
     * @param painter Draws each drop, with {@link #getSize} and {@link #getOpacity}, at the place of its head.
     */
    void render(CommandBuffer commands, Air air, ParticlePainter painter)
    {
        for (final FallField field : fields)
        {
            field.render(commands, air, painter);
        }
    }

    /**
     * Get the size of a drop.
     * 
     * @param drops The drops of its pace.
     * @param index The index of the drop.
     * @return The size, from 0, the smallest drop of a drizzle, to 1, the largest one of a downpour.
     */
    double getSize(ParticleEmitter drops, int index)
    {
        return Math.clamp(strength + drops.getParticleSize(index) - 1.0, 0.0, 1.0);
    }

    /**
     * Get how much a drop is there: more and more once it started under a ground.
     * 
     * @param drops The drops of its pace.
     * @param index The index of the drop.
     * @return The part of its opacity, from 0 to 1.
     */
    static double getOpacity(ParticleEmitter drops, int index)
    {
        return Math.min(1.0, drops.getParticleWay(index) / FADE);
    }

    /**
     * Get the releases of what the renderer was given for the drops and of what it will be, one handle each.
     * 
     * @return The releases.
     */
    List<Runnable> getReleases()
    {
        final List<Runnable> releases = new ArrayList<>(PACES);
        for (final FallField field : fields)
        {
            releases.add(field::release);
        }
        return releases;
    }
}
