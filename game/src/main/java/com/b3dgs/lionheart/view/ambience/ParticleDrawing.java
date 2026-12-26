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
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.graphics.ParticleDefinition;
import com.b3dgs.lionengine.graphics.ParticleDefinitionBuilder;
import com.b3dgs.lionengine.graphics.ParticleEmitter;
import com.b3dgs.lionengine.graphics.ParticleRange;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.scenery.Precipitation;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * Squares of whole pixels fixed to the level, snow, embers and dust: the precipitation of the engine, of the same
 * density wherever the camera moves, in two depths, each half of the density. The near ones are large, fast and carried
 * by the whole wind, the far ones small and slow. Snow and embers are over the whole scene; dust is behind the tiles
 * and between them and the actors. Snow and dust stop on the surface of the water.
 */
final class ParticleDrawing implements AmbienceEffect
{
    /**
     * Drag of the particles, by second: they reach their speed, the wind and their fall, in less than a second.
     */
    private static final double DRAG = 3.0;
    /** Life of a particle, seconds: longer than the way across a view. */
    private static final double LIFE = 600.0;
    /** Particles held for one of the density in the view: the ones around it, blown in by the wind, come with. */
    private static final double RESERVE = 3.0;
    /** Depths. */
    private static final int DEPTHS = 2;

    /** How the particles look. */
    private final Look look;
    /** The particles of each depth, the farthest first, once created. */
    private final List<ParticleEmitter> emitters = new ArrayList<>(DEPTHS);
    /** What moves them in the view. */
    private final List<Precipitation> fields = new ArrayList<>(DEPTHS);
    /** The ambience of the theme. */
    private final ThemeAmbience theme;
    /** What the ambience is drawn from. */
    private final AmbienceSetup setup;
    /** The source of the ambience. */
    private final RandomSource random;
    /** Tell if the particles stop on the water. */
    private final boolean stopped;
    /** The particles of each depth by square meter. */
    private final double density;

    /**
     * Create the particles, none before the first step.
     * 
     * @param theme The ambience of the theme.
     * @param setup What the ambience is drawn from.
     * @param random The source of the ambience.
     */
    ParticleDrawing(ThemeAmbience theme, AmbienceSetup setup, RandomSource random)
    {
        super();

        this.theme = theme;
        this.setup = setup;
        this.random = random;
        stopped = theme.kind() != ThemeAmbience.Kind.EMBERS;
        look = Look.of(theme.kind());
        density = theme.density() / DEPTHS;
    }

    /**
     * Create the particles of a depth.
     * 
     * @param depth The depth.
     * @return The particles.
     */
    private ParticleEmitter createEmitter(Depth depth)
    {
        final ParticleRange size = ParticleRange.of(Scale.toMeters(depth.pixels()));
        final ParticleDefinition definition = new ParticleDefinitionBuilder().gravity(0.0, depth.speed() * DRAG)
                                                                             .drag(DRAG)
                                                                             .life(ParticleRange.of(LIFE))
                                                                             .size(size, size)
                                                                             .color(theme.color(), theme.color())
                                                                             .opacity(depth.opacity(), depth.opacity())
                                                                             .build();
        final double area = Scale.toMeters(setup.width()) * Scale.toMeters(setup.height());
        final int capacity = (int) Math.ceil(ThemeAmbience.MAX_DENSITY * area * RESERVE / DEPTHS);
        return new ParticleEmitter(definition, capacity, random, setup.textures());
    }

    @Override
    public void step(Air air)
    {
        final double left = Scale.toMeters(air.getLeft());
        final double bottom = -Scale.toMeters(air.getY() + air.getHeight() / 2.0);
        final double width = Scale.toMeters(air.getDrawnWidth());
        final double height = Scale.toMeters(air.getHeight());
        final double wind = Scale.toSpeed(air.getWind());
        for (int i = 0; i < DEPTHS; i++)
        {
            final ParticleEmitter emitter = emitters.get(i);
            final Depth depth = i == 0 ? look.far() : look.near();
            emitter.setWind(wind * depth.wind(), 0.0);
            fields.get(i).setDensity(density * air.getStrength() * air.getPart());
            if (stopped)
            {
                emitter.setGround(Double.isInfinite(air.getSurface()) ? ParticleEmitter.NO_GROUND
                                                                      : -Scale.toMeters(air.getSurface()));
            }
            fields.get(i).update(Scale.STEP_SECONDS, left, bottom, width, height);
            if (stopped)
            {
                emitter.keepAboveGround();
            }
        }
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        final double offsetX = air.getDrawnX(0.0, 1.0);
        final double offsetY = air.getDrawnY(0.0, 1.0);
        for (int i = 0; i < DEPTHS; i++)
        {
            emitters.get(i).render(commands, Scale.PIXELS_PER_METER, offsetX, offsetY, air.getAlpha());
        }
    }

    @Override
    public boolean makeNext()
    {
        final int index = emitters.size();
        if (index == DEPTHS)
        {
            return false;
        }
        final ParticleEmitter emitter = createEmitter(index == 0 ? look.far() : look.near());
        if (theme.kind() == ThemeAmbience.Kind.DUST)
        {
            emitter.setLayer(index == 0 ? setup.behind() : setup.among());
        }
        else
        {
            emitter.setLayer(setup.front());
        }
        emitters.add(emitter);
        fields.add(new Precipitation(emitter));
        return true;
    }

    @Override
    public List<Runnable> getReleases()
    {
        final List<Runnable> releases = new ArrayList<>();
        for (int i = 0; i < DEPTHS; i++)
        {
            final int index = i;
            releases.add(() ->
            {
                if (index < emitters.size())
                {
                    emitters.get(index).close();
                }
            });
        }
        return releases;
    }

    /**
     * How the particles of a depth look.
     * 
     * @param pixels The side of a particle, pixels.
     * @param speed The speed it reaches on y, meters per second, y upwards.
     * @param wind The part of the wind that carries it.
     * @param opacity Its opacity.
     */
    private record Depth(int pixels, double speed, double wind, double opacity)
    {
        // Values only
    }

    /**
     * How the particles of a kind look.
     * 
     * @param far The far depth.
     * @param near The near depth.
     */
    private record Look(Depth far, Depth near)
    {
        /** Snow. */
        private static final Look SNOW = new Look(new Depth(1, -1.2, 0.6, 0.8), new Depth(2, -2.0, 1.0, 1.0));
        /** Embers. */
        private static final Look EMBERS = new Look(new Depth(1, 0.8, 0.6, 0.7), new Depth(2, 1.5, 1.0, 1.0));
        /** Dust. */
        private static final Look DUST = new Look(new Depth(1, -0.05, 0.6, 0.6), new Depth(2, -0.15, 1.0, 0.5));

        /**
         * Get the look of a kind.
         * 
         * @param kind The kind.
         * @return Its look.
         */
        static Look of(ThemeAmbience.Kind kind)
        {
            return switch (kind)
            {
                case SNOW -> SNOW;
                case EMBERS -> EMBERS;
                case DUST -> DUST;
                default -> throw new IllegalArgumentException("Not particles: " + kind);
            };
        }
    }
}
