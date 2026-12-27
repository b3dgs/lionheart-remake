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
 * Fireflies before the trees ({@link FireflyField}), some behind the tiles, the others over the actors
 * and the heroes ({@link FireflyPictures}).
 */
final class FireflyDrawing implements AmbienceEffect
{
    /** The pictures. */
    private final TilePictures pictures;
    /** The layer behind the tiles. */
    private final int behind;
    /** The layer before the tiles, over the actors and the heroes. */
    private final int before;
    /** The fireflies. */
    private final FireflyField field;

    /**
     * Create the fireflies.
     * 
     * @param theme The ambience of the theme.
     * @param setup What the ambience is drawn from.
     * @param random The source of the ambience.
     */
    FireflyDrawing(ThemeAmbience theme, AmbienceSetup setup, RandomSource random)
    {
        super();

        behind = setup.behind();
        before = setup.before();
        pictures = new TilePictures(setup.textures(), List.of(() -> FireflyPictures.create(theme)));
        field = new FireflyField(setup, theme.density(), random);
    }

    @Override
    public void step(Air air)
    {
        field.step(air);
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        final int side = FireflyPictures.SIDE;
        for (int i = 0; i < field.getCount(); i++)
        {
            final double opacity = field.isHere(i) ? field.getOpacity(i, air.getAlpha()) * air.getPart() : 0.0;
            final long left = Math.round(air.getDrawnX(field.getColumn(i, air.getAlpha()), 1.0)) - side / 2;
            final long top = Math.round(air.getDrawnY(field.getLine(air, i, air.getAlpha()), 1.0)) - side / 2;
            if (opacity > 0.0
                && Math.clamp(left, 1 - side, air.getDrawnWidth() - 1) == left
                && Math.clamp(top, 1 - side, air.getHeight() - 1) == top)
            {
                pictures.add(commands, air, 0, field.getSize(i) * side, 0, side, side)
                        .position((float) left, (float) top)
                        .alpha((float) opacity)
                        .layer(field.isBehind(i) ? behind : before);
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
