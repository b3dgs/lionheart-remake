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

import java.util.function.Supplier;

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
 * Things that fall at one speed in the {@link Air}, everywhere in the view, as particles of the engine
 * ({@link Precipitation}) whose places are those of the air in meters, y upwards. None is under the surface of the
 * water. They are given to the renderer by {@link #make()}: the engine gives a texture for them, which nothing draws,
 * so each field is made in a step of its own until an emitter drawn by its painter takes none
 * (<a href="https://github.com/b3dgs/lionengine/issues/1446">engine change request 1446</a>).
 */
final class FallField
{
    /** The drag of the things, by second: they take the wind and the speed at once. */
    private static final double DRAG = 1.0E4;
    /** The speed that the gravity gives with the drag, meters by second: the wind gives what is missing. */
    private static final double SPEED = 1.0;
    /** The life of a thing, seconds: more than the time in which the slowest one crosses the largest view. */
    private static final double LIFE = 120.0;
    /** Things held at once by thing of the largest view, for those that wait around it or under a ground. */
    private static final double SPARE = 3.0;

    /** The things by square meter at the full strength. */
    private final double density;
    /** Creates the things. */
    private final Supplier<ParticleEmitter> maker;
    /** The things, {@code null} until they are made. */
    private ParticleEmitter emitter;
    /** What keeps as many of them in the view, {@code null} until they are made. */
    private Precipitation precipitation;

    /**
     * Create the field, its things not made yet.
     * 
     * @param setup What the ambience is drawn from.
     * @param density The things by square meter at the full strength.
     * @param sizes The sizes of the things, drawn for each one.
     * @param random The source of the things.
     */
    FallField(AmbienceSetup setup, double density, ParticleRange sizes, RandomSource random)
    {
        super();

        this.density = density;
        final double area = Scale.toMeters(setup.width()) * Scale.toMeters(setup.height());
        final int capacity = (int) Math.ceil(density * area * SPARE) + 1;
        final ParticleDefinition definition = new ParticleDefinitionBuilder().gravity(0.0, -SPEED * DRAG)
                                                                             .drag(DRAG)
                                                                             .speed(ParticleRange.of(0.0))
                                                                             .life(ParticleRange.of(LIFE))
                                                                             .size(sizes, sizes)
                                                                             .build();
        maker = () -> new ParticleEmitter(definition, capacity, random, setup.textures());
    }

    /**
     * Make the things, none in the air before the first step.
     * 
     * @return {@code true} if they were made and given to the renderer, {@code false} if they were before.
     */
    boolean make()
    {
        if (emitter != null)
        {
            return false;
        }
        emitter = maker.get();
        precipitation = new Precipitation(emitter);
        return true;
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
     * @param fall The speed of the fall, pixels by step.
     * @param wind The speed to the right, pixels by step.
     */
    void step(Air air, double part, double fall, double wind)
    {
        emitter.setWind(Scale.toSpeed(wind), SPEED - Scale.toSpeed(fall));
        emitter.setGround(-Scale.toMeters(air.getSurface()));
        precipitation.setDensity(density * part);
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
     * Release what the renderer was given for the things, if they were made.
     */
    void release()
    {
        if (emitter != null)
        {
            emitter.close();
        }
    }
}
