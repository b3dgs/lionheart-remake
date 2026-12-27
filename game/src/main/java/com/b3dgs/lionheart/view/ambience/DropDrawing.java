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
 * Drops of water that fall now and then from the ceilings ({@link DropField}), over the actors and the heroes, with
 * their splashes ({@link DropPictures}).
 */
final class DropDrawing implements AmbienceEffect
{
    /** Index of the picture of the drops. */
    private static final int DROPS = 0;
    /** Index of the picture of the splashes. */
    private static final int SPLASHES = 1;

    /** The pictures. */
    private final TilePictures pictures;
    /** The layer before the tiles, over the actors and the heroes. */
    private final int layer;
    /** The drops. */
    private final DropField field;

    /**
     * Create the drops.
     * 
     * @param theme The ambience of the theme.
     * @param setup What the ambience is drawn from.
     * @param random The source of the ambience.
     */
    DropDrawing(ThemeAmbience theme, AmbienceSetup setup, RandomSource random)
    {
        super();

        layer = setup.before();
        pictures = new TilePictures(setup.textures(),
                                    List.of(() -> DropPictures.createDrops(theme),
                                            () -> DropPictures.createSplashes(theme)));
        field = new DropField(setup, theme.density(), random);
    }

    @Override
    public void step(Air air)
    {
        field.step(air);
    }

    @Override
    public void tell(Air air, AmbienceEar ear)
    {
        for (int i = 0; i < field.getCount(); i++)
        {
            if (field.isSplashed(i))
            {
                final double x = air.getSideX(field.getSplashColumn(i));
                final double y = air.getSideY(field.getSplashLine(air, i));
                if (Math.abs(x) <= 1.0 && Math.abs(y) <= 1.0)
                {
                    ear.hearDrop(field.getSplashSize(i), x, y);
                }
            }
        }
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        for (int i = 0; i < field.getCount(); i++)
        {
            if (field.isShown(i))
            {
                final int height = DropPictures.HEIGHT;
                add(commands,
                    air,
                    DROPS,
                    field.getPicture(i) * DropPictures.WIDTH,
                    0,
                    DropPictures.WIDTH,
                    height,
                    field.getColumn(i),
                    field.getLine(air, i) - (field.isFalling(i) ? height : 0));
            }
            final int splash = field.getSplash(i);
            if (splash < DropPictures.SPLASHES)
            {
                add(commands,
                    air,
                    SPLASHES,
                    splash * DropPictures.SPLASH_WIDTH,
                    field.getSplashSize(i) * DropPictures.SPLASH_HEIGHT,
                    DropPictures.SPLASH_WIDTH,
                    DropPictures.SPLASH_HEIGHT,
                    field.getSplashColumn(i),
                    field.getSplashLine(air, i) - DropPictures.SPLASH_HEIGHT);
            }
        }
    }

    /**
     * Draw a cell of a picture, if it is seen.
     * 
     * @param commands The buffer.
     * @param air The air.
     * @param picture The index of the picture.
     * @param x The column of the cell.
     * @param y The line of the cell.
     * @param width The width of the cell, odd.
     * @param height The height of the cell.
     * @param column The column of its middle in the air.
     * @param line The line of its top in the air.
     */
    private void add(CommandBuffer commands,
                     Air air,
                     int picture,
                     int x,
                     int y,
                     int width,
                     int height,
                     double column,
                     double line)
    {
        final long left = Math.round(air.getDrawnX(column, 1.0)) - width / 2;
        final long top = Math.round(air.getDrawnY(line, 1.0));
        if (Math.clamp(left, 1 - width, air.getDrawnWidth() - 1) == left
            && Math.clamp(top, 1 - height, air.getHeight() - 1) == top)
        {
            pictures.add(commands, air, picture, x, y, width, height)
                    .position((float) left, (float) top)
                    .alpha((float) air.getPart())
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
