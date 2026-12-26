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
 * Embers over a lava ({@link EmberField}): points of whole pixels between the tiles and the actors, in three tones of
 * the tiles as they cool.
 */
final class EmberDrawing implements AmbienceEffect
{
    /** The picture: a pixel by tone, the darkest first. */
    private final TilePictures pictures;
    /** The layer between the tiles and the actors. */
    private final int layer;
    /** The embers. */
    private final EmberField field;

    /**
     * Create the embers.
     * 
     * @param theme The ambience of the theme.
     * @param setup What the ambience is drawn from.
     * @param random The source of the ambience.
     */
    EmberDrawing(ThemeAmbience theme, AmbienceSetup setup, RandomSource random)
    {
        super();

        final int[] registers = new int[EmberField.TONES];
        for (int i = 0; i < registers.length; i++)
        {
            registers[i] = theme.getRegister(i, registers.length);
        }
        pictures = new TilePictures(setup.textures(), List.of(() -> TilePicture.dots(registers)));
        layer = setup.among();
        field = new EmberField(setup, theme.density(), random);
    }

    @Override
    public void step(Air air)
    {
        field.step(air);
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        for (int i = 0; i < field.getCount(); i++)
        {
            final int size = field.getSize(i);
            final long column = Math.round(air.getDrawnX(field.getColumn(i, air.getAlpha()), 1.0));
            final long line = Math.round(air.getDrawnY(field.getLine(i, air.getAlpha()), 1.0)) - size;
            if (field.isHere(i)
                && Math.clamp(column, 1 - size, air.getDrawnWidth() - 1) == column
                && Math.clamp(line, 1 - size, air.getHeight() - 1) == line)
            {
                pictures.add(commands, air, 0, field.getTone(i), 0, 1, 1)
                        .position((float) column, (float) line)
                        .scale((float) size, (float) size)
                        .alpha((float) (field.getOpacity(i, air.getAlpha()) * air.getPart()))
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
