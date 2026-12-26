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
 * Squares of whole pixels fixed to the level, snow, embers and dust, of the same density wherever the camera moves, in
 * two depths, each half of the density ({@link GrainField}). The near ones are large, fast and carried by the whole
 * wind, the far ones small, slow and of the darkest register of the theme. Snow and embers are over the whole scene;
 * dust is behind the tiles and between them and the actors. Snow and dust stop on the surface of the water.
 */
final class ParticleDrawing implements AmbienceEffect
{
    /** Depths. */
    private static final int DEPTHS = 2;
    /** Snow, the farthest depth first. */
    private static final GrainField.Depth[] SNOW =
    {
        new GrainField.Depth(1, -1.2, 0.6, 0.8, true), new GrainField.Depth(2, -2.0, 1.0, 1.0, true)
    };
    /** Embers. */
    private static final GrainField.Depth[] EMBERS =
    {
        new GrainField.Depth(1, 0.8, 0.6, 0.7, false), new GrainField.Depth(2, 1.5, 1.0, 1.0, false)
    };
    /** Dust. */
    private static final GrainField.Depth[] DUST =
    {
        new GrainField.Depth(1, -0.05, 0.6, 0.6, true), new GrainField.Depth(2, -0.15, 1.0, 0.5, true)
    };

    /** The picture: a pixel by depth, the farthest first. */
    private final TilePictures pictures;
    /** The grains by depth, the farthest first. */
    private final GrainField[] fields;
    /** The layers by depth. */
    private final int[] layers;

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
        final GrainField.Depth[] looks = switch (theme.kind())
        {
            case SNOW -> SNOW;
            case EMBERS -> EMBERS;
            case DUST -> DUST;
            default -> throw new IllegalArgumentException("Not particles: " + theme.kind());
        };
        fields = new GrainField[]
        {
            new GrainField(setup, density, looks[0], random), new GrainField(setup, density, looks[1], random)
        };
        final boolean dust = theme.kind() == ThemeAmbience.Kind.DUST;
        layers = new int[]
        {
            dust ? setup.behind() : setup.front(), dust ? setup.among() : setup.front()
        };
    }

    @Override
    public void step(Air air)
    {
        for (final GrainField field : fields)
        {
            field.step(air);
        }
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        for (int i = 0; i < DEPTHS; i++)
        {
            final GrainField field = fields[i];
            final int size = field.getLook().pixels();
            final float opacity = (float) (field.getLook().opacity() * air.getPart());
            for (int j = 0; j < field.getCount(); j++)
            {
                final long column = Math.round(field.getDrawnX(air, j));
                final long line = Math.round(field.getDrawnY(air, j));
                if (field.isShown(air, j)
                    && Math.clamp(column, -size, air.getDrawnWidth()) == column
                    && Math.clamp(line, -size, air.getHeight()) == line)
                {
                    pictures.add(commands, air, 0, i, 0, 1, 1)
                            .position((float) column, (float) line)
                            .scale(size, size)
                            .alpha(opacity)
                            .layer(layers[i]);
                }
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
