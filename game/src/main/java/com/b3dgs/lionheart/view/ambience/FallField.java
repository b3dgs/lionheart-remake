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
import com.b3dgs.lionengine.graphics.ParticleDefinition;
import com.b3dgs.lionengine.graphics.ParticleDefinitionBuilder;
import com.b3dgs.lionengine.graphics.ParticleEmitter;
import com.b3dgs.lionengine.graphics.ParticleFloor;
import com.b3dgs.lionengine.graphics.ParticlePainter;
import com.b3dgs.lionengine.graphics.ParticleRange;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.scenery.Precipitation;
import com.b3dgs.lionheart.core.Scale;

/**
 * Things that fall in the {@link Air}, everywhere in the view, as particles of the engine
 * ({@link Precipitation}) whose places are those of the air in meters, y upwards. None is under the surface of the
 * water. A {@link ParticlePainter} draws them: nothing is given to the renderer for them, so nothing is released.
 */
final class FallField
{
    /** The drag of the things, by second: they take the wind and the speed at once. */
    private static final double DRAG = 1.0E4;
    /**
     * The speed that the gravity gives with the drag, meters by second, more than that of the fastest fall: the wind
     * takes what is too much, and the spread is a part of it.
     */
    private static final double SPEED = 32.0;
    /** The life of a thing, seconds: more than the time in which the slowest one crosses the largest view. */
    private static final double LIFE = 120.0;
    /** Things held at once by thing of the largest view, for those that wait around it or under a ground. */
    private static final double SPARE = 3.0;

    /** The things by square meter at the full strength. */
    private final double density;
    /** The part of the speed that the largest things have more and the smallest ones less. */
    private final double spread;
    /** The things. */
    private final ParticleEmitter emitter;
    /** What keeps as many of them in the view. */
    private final Precipitation precipitation;

    /**
     * Create the field, nothing in the air before the first step.
     * 
     * @param setup What the ambience is drawn from.
     * @param density The things by square meter at the full strength.
     * @param sizes The sizes of the things, drawn for each one.
     * @param spread The part of the speed that the largest things have more and the smallest ones less, 0 for one
     *            speed.
     * @param random The source of the things.
     */
    FallField(AmbienceSetup setup, double density, ParticleRange sizes, double spread, RandomSource random)
    {
        super();

        this.density = density;
        this.spread = spread;
        final double area = Scale.toMeters(setup.width()) * Scale.toMeters(setup.height());
        final int capacity = (int) Math.ceil(density * area * SPARE) + 1;
        final ParticleDefinition definition = new ParticleDefinitionBuilder().gravity(0.0, -SPEED * DRAG)
                                                                             .drag(DRAG)
                                                                             .speed(ParticleRange.of(0.0))
                                                                             .life(ParticleRange.of(LIFE))
                                                                             .size(sizes, sizes)
                                                                             .build();
        emitter = new ParticleEmitter(definition, capacity, random, setup.textures());
        precipitation = new Precipitation(emitter);
    }

    /**
     * Make the things end on a floor, and come again a little under it.
     * 
     * @param floor The floor.
     * @param gap The way from the floor to the place where a thing comes again, meters.
     */
    void setFloor(ParticleFloor floor, ParticleRange gap)
    {
        emitter.setFloor(floor);
        emitter.setFloorGap(gap);
    }

    /**
     * Move the things by one step.
     * 
     * @param air The air.
     * @param part The part of the density that falls, from 0 to 1.
     * @param fall The speed of the fall of a thing of the middle size, pixels by step.
     * @param wind The speed to the right, pixels by step.
     */
    void step(Air air, double part, double fall, double wind)
    {
        final double speed = Scale.toSpeed(fall);
        emitter.setWind(Scale.toSpeed(wind), SPEED - speed);
        emitter.setGround(-Scale.toMeters(air.getSurface()));
        precipitation.setDensity(density * part);
        precipitation.setFallSpread(spread * speed / SPEED);
        precipitation.update(Scale.STEP_SECONDS,
                             Scale.toMeters(air.getLeft()),
                             -Scale.toMeters(air.getY() + air.getHeight() / 2.0),
                             Scale.toMeters(air.getDrawnWidth()),
                             Scale.toMeters(air.getHeight()));
        emitter.keepAboveGround();
    }

    /**
     * Draw the things.
     * 
     * @param commands The buffer.
     * @param air The air, at the part of the step drawn.
     * @param painter Draws each one that is seen, at its place in the drawing.
     */
    void render(CommandBuffer commands, Air air, ParticlePainter painter)
    {
        emitter.render(commands,
                       Scale.PIXELS_PER_METER,
                       air.getDrawnX(0.0, 1.0),
                       air.getDrawnY(0.0, 1.0),
                       air.getAlpha(),
                       painter);
    }

    /**
     * Get the number of things that ended on a floor or on the water in the last step.
     * 
     * @return The number.
     */
    int getLandingCount()
    {
        return emitter.getLandingCount();
    }

    /**
     * Get the column where a thing ended.
     * 
     * @param index The index, less than {@link #getLandingCount()}.
     * @return The column in the air.
     */
    double getLandingX(int index)
    {
        return Scale.toPixels(emitter.getLandingX(index));
    }

    /**
     * Get the line where a thing ended.
     * 
     * @param index The index, less than {@link #getLandingCount()}.
     * @return The line in the air, y downwards.
     */
    double getLandingY(int index)
    {
        return -Scale.toPixels(emitter.getLandingY(index));
    }

    /**
     * Get the size of a thing that ended.
     * 
     * @param index The index, less than {@link #getLandingCount()}.
     * @return Its size, one of those of the field.
     */
    double getLandingSize(int index)
    {
        return emitter.getLandingSize(index);
    }
}
