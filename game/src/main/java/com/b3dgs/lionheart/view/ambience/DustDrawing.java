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

import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * Dust in the wind: grains ({@link ParticleDrawing}) in thin clouds of the same colour ({@link FogDrawing}), which grow
 * with the gusts.
 */
final class DustDrawing implements AmbienceEffect
{
    /** Opacity of the thickest cloud. */
    private static final double CLOUDS_OPACITY = 0.3;

    /** The clouds. */
    private final FogDrawing clouds;
    /** The grains. */
    private final ParticleDrawing grains;

    /**
     * Create the dust, none before the first step.
     * 
     * @param theme The ambience of the theme.
     * @param setup What the ambience is drawn from.
     * @param random The source of the ambience.
     */
    DustDrawing(ThemeAmbience theme, AmbienceSetup setup, RandomSource random)
    {
        super();

        grains = new ParticleDrawing(theme, setup, random);
        clouds = new FogDrawing(theme, CLOUDS_OPACITY, setup, random);
    }

    @Override
    public void step(Air air)
    {
        grains.step(air);
        clouds.step(air);
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        clouds.render(commands, air);
        grains.render(commands, air);
    }

    @Override
    public boolean makeNext()
    {
        return grains.makeNext() || clouds.makeNext();
    }

    @Override
    public List<Runnable> getReleases()
    {
        final List<Runnable> releases = grains.getReleases();
        releases.addAll(clouds.getReleases());
        return releases;
    }
}
