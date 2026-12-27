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
 * Wisps that wander in the open air ({@link WispField}), over the actors and the heroes: a glow, whose light goes up
 * and down, and a heart that stays brighter ({@link WispPictures}).
 */
final class WispDrawing implements AmbienceEffect
{
    /** The part of the opacity of a glow left at the weakest of the pulse. */
    static final double WEAKEST_GLOW = 0.55;
    /** The part of the opacity of a heart left at the weakest of the pulse. */
    static final double WEAKEST_HEART = 0.75;

    /** The pictures. */
    private final TilePictures pictures;
    /** The layer before the tiles, over the actors and the heroes. */
    private final int layer;
    /** The wisps. */
    private final WispField field;

    /**
     * Create the wisps.
     * 
     * @param theme The ambience of the theme.
     * @param setup What the ambience is drawn from.
     * @param random The source of the ambience.
     */
    WispDrawing(ThemeAmbience theme, AmbienceSetup setup, RandomSource random)
    {
        super();

        layer = setup.before();
        pictures = new TilePictures(setup.textures(), List.of(() -> WispPictures.create(theme)));
        field = new WispField(setup, theme.density(), random);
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
            if (field.isHere(i))
            {
                final double opacity = field.getOpacity(i, air.getAlpha()) * air.getPart();
                final double pulse = field.getPulse(i, air.getAlpha());
                add(commands, air, i, field.getTone(i), opacity * (WEAKEST_GLOW + (1.0 - WEAKEST_GLOW) * pulse));
                add(commands, air, i, WispPictures.TONES, opacity * (WEAKEST_HEART + (1.0 - WEAKEST_HEART) * pulse));
            }
        }
    }

    /**
     * Draw a part of a wisp, if it is seen.
     * 
     * @param commands The buffer.
     * @param air The air.
     * @param index The index of the wisp.
     * @param line The line of its cell.
     * @param opacity Its opacity.
     */
    private void add(CommandBuffer commands, Air air, int index, int line, double opacity)
    {
        final int side = WispPictures.SIDE;
        final long left = Math.round(air.getDrawnX(field.getColumn(index, air.getAlpha()), 1.0)) - side / 2;
        final long top = Math.round(air.getDrawnY(field.getLine(air, index, air.getAlpha()), 1.0)) - side / 2;
        if (Math.clamp(left, 1 - side, air.getDrawnWidth() - 1) == left
            && Math.clamp(top, 1 - side, air.getHeight() - 1) == top)
        {
            pictures.add(commands, air, 0, field.getSize(index) * side, line * side, side, side)
                    .position((float) left, (float) top)
                    .alpha((float) opacity)
                    .layer(layer);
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
