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
import com.b3dgs.lionengine.graphics.ParticleEmitter;
import com.b3dgs.lionengine.graphics.ParticlePainter;
import com.b3dgs.lionengine.graphics.ParticleRange;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * Squares of whole pixels fixed to the level, snow, of the same density wherever the camera moves, in
 * two depths, each half of the density ({@link FallField}). The near ones are large, fast and carried by the whole
 * wind, the far ones small, slow and of the darkest register of the theme. They are over the whole scene and stop on
 * the surface of the water.
 */
final class ParticleDrawing implements AmbienceEffect
{
    /** Depths. */
    private static final int DEPTHS = 2;
    /** Size of a flake for the engine: each depth draws its own. */
    private static final ParticleRange SIZE = ParticleRange.of(1.0);
    /** Snow, the farthest depth first. */
    private static final Depth[] SNOW =
    {
        new Depth(1, -1.2, 0.6, 0.8), new Depth(2, -2.0, 1.0, 1.0)
    };

    /** The picture: a pixel by depth, the farthest first. */
    private final TilePictures pictures;
    /** The grains by depth, the farthest first. */
    private final FallField[] fields;
    /** The layer. */
    private final int layer;
    /** Draws a flake. */
    private final ParticlePainter painter = this::renderFlake;
    /** The air of the picture. */
    private Air shown;
    /** The depth drawn. */
    private int depth;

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

        final double density = theme.density() / DEPTHS;
        pictures = new TilePictures(setup.textures(),
                                    List.of(() -> TilePicture.dots(theme.getRegister(0, DEPTHS),
                                                                   theme.getRegister(1, DEPTHS))));
        fields = new FallField[]
        {
            new FallField(setup, density, SIZE, random), new FallField(setup, density, SIZE, random)
        };
        layer = setup.front();
    }

    @Override
    public void step(Air air)
    {
        for (int i = 0; i < DEPTHS; i++)
        {
            final Depth look = SNOW[i];
            fields[i].step(air,
                           air.getStrength(),
                           -Scale.toPixels(look.speed()) * Scale.STEP_SECONDS,
                           air.getWind() * look.wind());
        }
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        shown = air;
        for (depth = 0; depth < DEPTHS; depth++)
        {
            fields[depth].render(commands, air, painter);
        }
    }

    /**
     * Draw a flake, if it is in the drawing.
     * 
     * @param commands The buffer.
     * @param flakes The flakes of its depth.
     * @param index The index of the flake.
     * @param x The column.
     * @param y The line.
     */
    private void renderFlake(CommandBuffer commands, ParticleEmitter flakes, int index, double x, double y)
    {
        final int size = SNOW[depth].pixels();
        final long column = Math.round(x);
        final long line = Math.round(y);
        if (Math.clamp(column, -size, shown.getDrawnWidth()) == column
            && Math.clamp(line, -size, shown.getHeight()) == line)
        {
            pictures.add(commands, shown, 0, depth, 0, 1, 1)
                    .position((float) column, (float) line)
                    .scale((float) size, (float) size)
                    .alpha((float) (SNOW[depth].opacity() * shown.getPart()))
                    .layer(layer);
        }
    }

    @Override
    public boolean makeNext()
    {
        boolean made = pictures.makeNext();
        for (int i = 0; i < DEPTHS && !made; i++)
        {
            made = fields[i].make();
        }
        return made;
    }

    @Override
    public List<Runnable> getReleases()
    {
        final List<Runnable> releases = new ArrayList<>(pictures.getReleases());
        for (final FallField field : fields)
        {
            releases.add(field::release);
        }
        return releases;
    }

    /**
     * How the flakes of a depth look.
     * 
     * @param pixels The side of a flake, pixels.
     * @param speed The speed on y, meters per second, y upwards.
     * @param wind The part of the wind that carries it.
     * @param opacity Its opacity.
     */
    private record Depth(int pixels, double speed, double wind, double opacity)
    {
        // Values only
    }
}
