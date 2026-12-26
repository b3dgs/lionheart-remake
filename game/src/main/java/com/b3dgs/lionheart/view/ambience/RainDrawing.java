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
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionheart.theme.ThemeAmbience;

/**
 * A rain that leans with the wind: most drops far behind the tiles, some between the tiles and the actors, which end on
 * the ground or on the water with a small splash and never fall under a roof ({@link RainField}).
 */
final class RainDrawing implements AmbienceEffect
{
    /** Part of the drops that are between the tiles and the actors. */
    private static final double NEAR_PART = 0.4;
    /** Side of a cell of the texture, pixels: the longest drop. */
    private static final int CELL = 12;
    /** Largest lean of a drop on its length, pixels on each side. */
    private static final int LEAN = 6;
    /** Cells of the texture: the drops by lean, then the pictures of a splash. */
    private static final int CELLS = 2 * LEAN + 1 + RainField.SPLASHES;
    /** The dots of the pictures of a splash: picture, column and line from the middle of the bottom of the cell. */
    private static final int[][] SPLASH =
    {
        {0, -1, 0}, {0, 0, 0}, {0, 1, 0}, {1, -2, 0}, {1, 2, 0}, {1, -1, 1}, {1, 1, 1}, {2, -3, 1}, {2, 3, 1}, {2, 0, 0}
    };
    /** White, without its opacity. */
    private static final int WHITE = 0xFFFFFF;
    /** Opaque. */
    private static final int OPAQUE = 0xFF;
    /** Shift of the opacity of a pixel. */
    private static final int ALPHA = 24;
    /** Opacity of the end of the tail of a drop. */
    private static final double TAIL = 0.25;

    /** The texture. */
    private final Pieces pieces;
    /** The colour, opaque. */
    private final int tint;
    /** The layer behind the tiles. */
    private final int behind;
    /** The layer between the tiles and the actors. */
    private final int among;
    /** The drops behind the tiles. */
    private final RainField far;
    /** The drops between the tiles and the actors. */
    private final RainField near;

    /**
     * Create the rain.
     * 
     * @param theme The ambience of the theme.
     * @param setup What the ambience is drawn from.
     * @param random The source of the ambience.
     */
    RainDrawing(ThemeAmbience theme, AmbienceSetup setup, RandomSource random)
    {
        super();

        final TextureStore textures = setup.textures();
        tint = OPAQUE << ALPHA | theme.color();
        behind = setup.behind();
        among = setup.among();
        pieces = new Pieces(textures, List.of(() -> textures.create(CELL * CELLS, CELL, createPixels())));
        far = new RainField(setup, theme.density() * (1.0 - NEAR_PART), RainField.FAR, random);
        near = new RainField(setup, theme.density() * NEAR_PART, RainField.NEAR, random);
    }

    /**
     * Draw the drops by lean, fading to their tail, and the pictures of a splash.
     * 
     * @return The pixels of the texture.
     */
    private static int[] createPixels()
    {
        final int width = CELL * CELLS;
        final int[] pixels = new int[width * CELL];
        for (int lean = -LEAN; lean <= LEAN; lean++)
        {
            for (int line = 0; line < CELL; line++)
            {
                final double part = (double) line / (CELL - 1);
                final int column = CELL / 2 + (int) Math.round(lean * (part - 1.0));
                final int alpha = (int) Math.round(OPAQUE * (TAIL + (1.0 - TAIL) * part));
                pixels[line * width + (lean + LEAN) * CELL + column] = alpha << ALPHA | WHITE;
            }
        }
        for (final int[] dot : SPLASH)
        {
            final int column = (2 * LEAN + 1 + dot[0]) * CELL + CELL / 2 + dot[1];
            pixels[(CELL - 1 - dot[2]) * width + column] = OPAQUE << ALPHA | WHITE;
        }
        return pixels;
    }

    @Override
    public void step(Air air)
    {
        far.step(air);
        near.step(air);
        near.stepSplashes();
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        renderDrops(commands, air, far, behind);
        renderDrops(commands, air, near, among);
        for (int i = 0; i < RainField.SPLASH_COUNT; i++)
        {
            final int picture = near.getSplashPicture(i);
            if (picture < RainField.SPLASHES)
            {
                add(commands,
                    2 * LEAN + 1 + picture,
                    CELL,
                    near.getSplashX(air, i),
                    near.getSplashY(air, i),
                    near.getLook().opacity() * air.getPart(),
                    among);
            }
        }
    }

    /**
     * Draw the drops of a depth.
     * 
     * @param commands The buffer.
     * @param air The air.
     * @param field The drops.
     * @param layer The layer.
     */
    private void renderDrops(CommandBuffer commands, Air air, RainField field, int layer)
    {
        final RainField.Depth look = field.getLook();
        final int lean = Math.clamp(Math.round(field.getLean(air) * CELL), -LEAN, LEAN);
        final int height = air.getHeight();
        final int width = air.getDrawnWidth();
        for (int i = 0; i < field.getCount(); i++)
        {
            if (field.isShown(i))
            {
                final double column = field.getDrawnX(air, i);
                final double line = field.getDrawnY(air, i);
                if (column > -CELL && column < width + CELL && line > 0.0 && line < height + CELL)
                {
                    add(commands, lean + LEAN, look.length(), column, line, look.opacity() * air.getPart(), layer);
                }
            }
        }
    }

    /**
     * Draw the lower lines of a cell of the texture.
     * 
     * @param commands The buffer.
     * @param cell The cell.
     * @param length The lines drawn.
     * @param column The column of the middle of its bottom.
     * @param line The line under its bottom.
     * @param opacity The opacity.
     * @param layer The layer.
     */
    private void add(CommandBuffer commands,
                     int cell,
                     int length,
                     double column,
                     double line,
                     double opacity,
                     int layer)
    {
        final long left = Math.round(column) - CELL / 2;
        final long top = Math.round(line) - length;
        commands.add(pieces.get(0), cell * CELL, CELL - length, CELL, length)
                .position((float) left, (float) top)
                .tint(tint)
                .alpha((float) opacity)
                .layer(layer);
    }

    @Override
    public boolean makeNext()
    {
        return pieces.makeNext();
    }

    @Override
    public List<Runnable> getReleases()
    {
        return pieces.getReleases();
    }
}
