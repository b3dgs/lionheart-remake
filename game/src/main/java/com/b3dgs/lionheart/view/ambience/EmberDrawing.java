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
 * Embers over a lava ({@link EmberField}), over the actors and the heroes: a heart of whole pixels in the tones of the
 * tiles as it cools, a glow around it and a tail behind its way while it is hot.
 */
final class EmberDrawing implements AmbienceEffect
{
    /** The picture of the points. */
    private static final int DOTS = 0;
    /** The picture of the glows. */
    private static final int GLOWS = 1;

    /** The pictures: the points, then the glows. */
    private final TilePictures pictures;
    /** The layer before the tiles, over the actors and the heroes. */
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

        pictures = new TilePictures(setup.textures(),
                                    List.of(() -> EmberPictures.createDots(theme),
                                            () -> EmberPictures.createGlows(theme)));
        layer = setup.before();
        field = new EmberField(setup, theme.density(), random);
    }

    /**
     * Draw an ember.
     * 
     * @param commands The buffer of the frame.
     * @param air The air.
     * @param index The index of the ember.
     */
    private void render(CommandBuffer commands, Air air, int index)
    {
        final double alpha = air.getAlpha();
        final int size = field.getSize(index);
        final int tone = field.getTone(index);
        final long column = getColumn(air, field.getColumn(index, alpha));
        final long line = getLine(air, field.getLine(index, alpha));
        final double glow = field.getGlow(air, index, alpha);
        final long top = line - size;
        if (glow > 0.0)
        {
            final int side = EmberPictures.SIDE;
            final long glowColumn = column - EmberPictures.AROUND;
            final long glowLine = top - EmberPictures.AROUND;
            pictures.add(commands, air, GLOWS, tone * side, 0, side, side)
                    .position((float) glowColumn, (float) glowLine)
                    .alpha((float) (glow * air.getPart()))
                    .layer(layer);
        }
        for (int i = EmberField.TAIL; i > 0; i--)
        {
            final double tail = field.getTail(air, index, i, alpha);
            if (tail > 0.0)
            {
                // As wide as the heart next to it
                final int width = i == 1 ? size : 1;
                final long tailLine = line + i - 1;
                addDot(commands, air, tone, width, 1, tail)
                        .position((float) getColumn(air, field.getTailColumn(index, i, alpha)), (float) tailLine);
            }
        }
        addDot(commands, air, tone, size, size, field.getOpacity(index, alpha)).position((float) column, (float) top);
    }

    /**
     * Add a point to the frame.
     * 
     * @param commands The buffer of the frame.
     * @param air The air.
     * @param tone The tone.
     * @param width The width, pixels.
     * @param height The height, pixels.
     * @param opacity The opacity.
     * @return The buffer, to set the position.
     */
    private CommandBuffer addDot(CommandBuffer commands, Air air, int tone, int width, int height, double opacity)
    {
        return pictures.add(commands, air, DOTS, tone, 0, 1, 1)
                       .scale((float) width, (float) height)
                       .alpha((float) (opacity * air.getPart()))
                       .layer(layer);
    }

    /**
     * Get the column in the view of a column of the air.
     * 
     * @param air The air.
     * @param column The column of the air.
     * @return The whole pixel.
     */
    private static long getColumn(Air air, double column)
    {
        return Math.round(air.getDrawnX(column, 1.0));
    }

    /**
     * Get the line in the view of a line of the air.
     * 
     * @param air The air.
     * @param line The line of the air.
     * @return The whole pixel.
     */
    private static long getLine(Air air, double line)
    {
        return Math.round(air.getDrawnY(line, 1.0));
    }

    @Override
    public void step(Air air)
    {
        field.step(air);
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        final int side = EmberPictures.SIDE;
        for (int i = 0; i < field.getCount(); i++)
        {
            if (field.isHere(i))
            {
                final long column = getColumn(air, field.getColumn(i, air.getAlpha()));
                final long line = getLine(air, field.getLine(i, air.getAlpha()));
                if (Math.clamp(column, -side, air.getDrawnWidth() + side) == column
                    && Math.clamp(line, -side, air.getHeight() + side) == line)
                {
                    render(commands, air, i);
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
