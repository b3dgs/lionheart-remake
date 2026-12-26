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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.graphics.ParticleDefinition;
import com.b3dgs.lionengine.graphics.ParticleDefinitionBuilder;
import com.b3dgs.lionengine.graphics.ParticleEmitter;
import com.b3dgs.lionengine.graphics.ParticleRange;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.scenery.Precipitation;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * The particles of the ambience of a theme ({@link ThemeAmbience}, docs/remake/themes.md, "Ambience") in the view of a
 * player: the precipitation of the engine, fixed to the world, of the same density wherever the camera moves. Squares
 * of whole pixels in two depths, each half of the density: the near ones large, fast and carried by the whole wind,
 * the far ones small and slow. Snow and dust stop on the surface of the water. They move in the step, from a seeded
 * source of the drawing ({@link #SEED}) that the play never reads.
 */
final class AmbienceDrawing implements AutoCloseable
{
    /** Seed of the random source of the particles, a source of the drawing (game.md, "Rules of the code"). */
    static final long SEED = 0xF1A_4E5L;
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
    /** Lines from the top of the waves to the surface where a flake stops: the middle of the waves. */
    private static final int SURFACE = StagePicture.WAVE_HEIGHT / 2;

    /** The view. */
    private final PlayerView view;
    /** The particles of each depth, the farthest first. */
    private final List<ParticleEmitter> emitters;
    /** What moves them in the view. */
    private final List<Precipitation> fields;
    /** Tell if the particles stop on the water. */
    private final boolean stopped;
    /** The particles of each depth by square meter. */
    private final double density;

    /**
     * Create the particles of a view, none in it before the first step.
     * 
     * @param theme The ambience of the theme.
     * @param view The view of the player.
     * @param textures The texture store of the renderer.
     */
    AmbienceDrawing(ThemeAmbience theme, PlayerView view, TextureStore textures)
    {
        super();

        this.view = view;
        stopped = theme.kind() != ThemeAmbience.Kind.EMBERS;
        final Look look = Look.of(theme.kind());
        final RandomSource random = new RandomSource(SEED);
        emitters = List.of(createEmitter(theme, look.far(), random, textures),
                           createEmitter(theme, look.near(), random, textures));
        fields = emitters.stream().map(Precipitation::new).toList();
        density = theme.density() / DEPTHS;
        setPart(1.0);
    }

    /**
     * Set the part of the particles shown while the colours slide to or from another theme: new ones come with the
     * fall, those there end it.
     * 
     * @param part The part of the density of the theme, from 0 to 1.
     */
    void setPart(double part)
    {
        for (int i = 0; i < DEPTHS; i++)
        {
            fields.get(i).setDensity(density * part);
        }
    }

    /**
     * Create the particles of a depth.
     * 
     * @param theme The ambience of the theme.
     * @param depth The depth.
     * @param random The source of the particles.
     * @param textures The texture store of the renderer.
     * @return The particles.
     */
    private ParticleEmitter createEmitter(ThemeAmbience theme, Depth depth, RandomSource random, TextureStore textures)
    {
        final ParticleRange size = ParticleRange.of(Scale.toMeters(depth.pixels()));
        final ParticleDefinition definition = new ParticleDefinitionBuilder().gravity(0.0, depth.speed() * DRAG)
                                                                             .drag(DRAG)
                                                                             .life(ParticleRange.of(LIFE))
                                                                             .size(size, size)
                                                                             .color(theme.color(), theme.color())
                                                                             .opacity(depth.opacity(), depth.opacity())
                                                                             .build();
        final double area = Scale.toMeters(view.getLargestDrawn().width())
                            * Scale.toMeters(view.getLargestDrawn().height());
        final int capacity = (int) Math.ceil(ThemeAmbience.MAX_DENSITY * area * RESERVE / DEPTHS);
        final ParticleEmitter emitter = new ParticleEmitter(definition, capacity, random, textures);
        emitter.setWind(theme.wind() * depth.wind(), 0.0);
        emitter.setLayer(StagePicture.LAYER_AMBIENCE);
        return emitter;
    }

    /**
     * Move the particles by one step in what the view shows at its end.
     * 
     * @param water The line of the top of the waves, pixels of the level from its bottom, y upwards;
     *            {@link Double#NEGATIVE_INFINITY} without water.
     */
    void step(double water)
    {
        final double left = Scale.toMeters((double) view.getPixelLeft(1.0) - view.getGuardLeft());
        final double bottom = Scale.toMeters((double) view.getPixelTop(1.0) - view.getHeight());
        final double width = Scale.toMeters(view.getDrawnWidth());
        final double height = Scale.toMeters(view.getHeight());
        for (int i = 0; i < DEPTHS; i++)
        {
            final ParticleEmitter emitter = emitters.get(i);
            if (stopped)
            {
                emitter.setGround(Double.isInfinite(water) ? ParticleEmitter.NO_GROUND
                                                           : Scale.toMeters(water - SURFACE));
            }
            fields.get(i).update(Scale.STEP_SECONDS, left, bottom, width, height);
            if (stopped)
            {
                emitter.keepAboveGround();
            }
        }
    }

    /**
     * Draw the particles, over the whole scene.
     * 
     * @param commands The buffer of the frame, with the viewport of the view.
     * @param alpha The part of the step drawn, from 0 to 1.
     */
    void render(CommandBuffer commands, double alpha)
    {
        final double offsetX = (double) view.getGuardLeft() - view.getPixelLeft(alpha);
        final double offsetY = view.getPixelTop(alpha);
        for (int i = 0; i < DEPTHS; i++)
        {
            emitters.get(i).render(commands, Scale.PIXELS_PER_METER, offsetX, offsetY, alpha);
        }
    }

    /**
     * Get the number of particles alive, in the view and around it.
     * 
     * @return The number.
     */
    int getCount()
    {
        return emitters.stream().mapToInt(ParticleEmitter::getCount).sum();
    }

    @Override
    public void close()
    {
        emitters.forEach(ParticleEmitter::close);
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
        private static final Look DUST = new Look(new Depth(1, -0.05, 0.6, 0.4), new Depth(1, -0.15, 1.0, 0.8));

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
            };
        }
    }
}
