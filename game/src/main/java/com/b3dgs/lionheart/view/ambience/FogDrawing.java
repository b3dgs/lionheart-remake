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
import java.util.function.Supplier;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * Banks of fog here and there over the ground ({@link FogField}), between the tiles and the actors, clear air between
 * them.
 */
final class FogDrawing implements AmbienceEffect
{
    /** The pictures of the clouds. */
    private final TilePictures pictures;
    /** The clouds. */
    private final FogField field;
    /** The opacity of a cloud where it is the thickest. */
    private final double opacity;
    /** The layer. */
    private final int layer;

    /**
     * Create the fog.
     * 
     * @param theme The ambience of the theme.
     * @param opacity The opacity of a cloud where it is the thickest, from 0 to 1.
     * @param setup What the ambience is drawn from.
     * @param random The source of the ambience.
     */
    FogDrawing(ThemeAmbience theme, double opacity, AmbienceSetup setup, RandomSource random)
    {
        super();

        final int register = theme.getRegister(0, 1);
        final List<Supplier<TilePicture>> clouds = new ArrayList<>();
        for (int i = 0; i < FogBanks.COUNT; i++)
        {
            final long seed = random.nextLong();
            clouds.add(() -> TilePicture.shaded(FogBanks.WIDTH,
                                                FogBanks.HEIGHT,
                                                register,
                                                FogBanks.create(new RandomSource(seed))));
        }
        this.opacity = opacity;
        layer = setup.among();
        pictures = new TilePictures(setup.textures(), clouds);
        field = new FogField(random);
    }

    @Override
    public void step(Air air)
    {
        field.step(air);
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        for (int i = 0; i < FogField.COUNT; i++)
        {
            final double shown = opacity * field.getOpacity(air, i);
            final long column = Math.round(field.getDrawnX(air, i)) - FogBanks.WIDTH / 2;
            final long line = Math.round(field.getDrawnY(air, i)) - FogBanks.GROUND;
            if (field.isHere(i)
                && shown > 0.0
                && Math.clamp(column, -FogBanks.WIDTH, air.getDrawnWidth()) == column
                && Math.clamp(line, -FogBanks.HEIGHT, air.getHeight()) == line)
            {
                pictures.add(commands, air, field.getPicture(i), 0, 0, FogBanks.WIDTH, FogBanks.HEIGHT)
                        .position((float) column, (float) line)
                        .alpha((float) shown)
                        .layer(layer);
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
