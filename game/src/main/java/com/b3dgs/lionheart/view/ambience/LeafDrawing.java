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
import com.b3dgs.lionheart.theme.ThemeColor;

/**
 * Leaves that fall slowly, from side to side, carried by the wind: small ones behind the tiles, larger ones between the
 * tiles and the actors. Each line of a leaf has the colour of the sky at this line, as the copper of the Amiga would
 * give it, in three tones: a leaf changes with its height and with the hour of the stage. They fade under the surface
 * of the water.
 */
final class LeafDrawing implements AmbienceEffect
{
    /** The piece of the first index map. */
    private static final int MAPS = 2;
    /** The piece of the line palette. */
    private static final int PALETTE = 4;
    /** Tones of a leaf: its shadow, its body and its light. */
    private static final int TONES = 3;
    /** Part of black in the shadow. */
    private static final double SHADOW = 0.7;
    /** Part of black in the body. */
    private static final double BODY = 0.35;
    /** Part of white in the light. */
    private static final double LIGHT = 0.4;
    /** Part of white in a black sky. */
    private static final double LIFT = 0.45;
    /** Distance of the components from their mean, a part of the one in the sky. */
    private static final double VIVID = 1.5;
    /** Shift of the red. */
    private static final int RED = 16;
    /** Shift of the green. */
    private static final int GREEN = 8;
    /** Mask of a component. */
    private static final int BYTE = 0xFF;
    /** White. */
    private static final int WHITE = 0xFFFFFF;

    /** The store of the textures. */
    private final TextureStore textures;
    /** The pictures of the small leaves and of the large ones. */
    private final LeafPictures[] leaves =
    {
        LeafPictures.create(3.5, 1.8), LeafPictures.create(5.0, 2.9)
    };
    /** The textures of the pictures, their index maps, then the line palette of the leaves. */
    private final Pieces pieces;
    /** Its colours by line of the frame. */
    private final int[] table;
    /** The colour of the leaves, {@link ThemeAmbience#SKY} for the one of the sky. */
    private final int color;
    /** What the leaves are drawn from. */
    private final AmbienceSetup setup;
    /** The leaves behind the tiles. */
    private final LeafField far;
    /** The leaves between the tiles and the actors. */
    private final LeafField near;

    /**
     * Create the leaves.
     * 
     * @param theme The ambience of the theme.
     * @param setup What the ambience is drawn from.
     * @param random The source of the ambience.
     */
    LeafDrawing(ThemeAmbience theme, AmbienceSetup setup, RandomSource random)
    {
        super();

        this.setup = setup;
        textures = setup.textures();
        color = theme.color();
        table = new int[setup.lines() * TONES];
        pieces = new Pieces(textures,
                            List.of(() -> createTexture(leaves[0]),
                                    () -> createTexture(leaves[1]),
                                    () -> createMap(leaves[0]),
                                    () -> createMap(leaves[1]),
                                    () -> textures.createLinePalette(TONES, setup.lines(), table)));
        far = new LeafField(setup, theme.density() / 2.0, LeafField.FAR, random);
        near = new LeafField(setup, theme.density() / 2.0, LeafField.NEAR, random);
    }

    /**
     * Create the texture of the leaves of a size.
     * 
     * @param leaf The pictures.
     * @return The texture.
     */
    private int createTexture(LeafPictures leaf)
    {
        final byte[] slots = leaf.getSlots();
        final int[] pixels = new int[slots.length];
        for (int i = 0; i < pixels.length; i++)
        {
            pixels[i] = slots[i] == 0 ? 0 : ThemeColor.OPAQUE | WHITE;
        }
        return textures.create(leaf.getSize(), leaf.getSize() * LeafPictures.COUNT, pixels);
    }

    /**
     * Create the index map of the leaves of a size.
     * 
     * @param leaf The pictures.
     * @return The index map.
     */
    private int createMap(LeafPictures leaf)
    {
        final int size = leaf.getSize();
        return textures.createIndexMap(0, 0, size, size * LeafPictures.COUNT, TONES, leaf.getSlots());
    }

    /**
     * Compute the tones of the leaves by line.
     * 
     * @param air The air.
     */
    private void fill(Air air)
    {
        final int first = air.getFrameLine();
        final int end = Math.min(setup.lines(), first + air.getHeight());
        for (int line = Math.max(0, first); line < end; line++)
        {
            final int tone = enliven(color == ThemeAmbience.SKY ? air.getSky(line) : color);
            table[line * TONES] = ThemeColor.mix(tone, 0, SHADOW);
            table[line * TONES + 1] = ThemeColor.mix(tone, 0, BODY);
            table[line * TONES + 2] = ThemeColor.mix(tone, WHITE, LIGHT);
        }
        textures.update(pieces.get(PALETTE));
    }

    /**
     * Make a colour more vivid, and lighter if it is dark: a leaf is seen on a grey sky, at night and on dark tiles.
     * 
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @return The colour of the same hue.
     */
    private static int enliven(int rgb)
    {
        final int red = rgb >> RED & BYTE;
        final int green = rgb >> GREEN & BYTE;
        final int blue = rgb & BYTE;
        final double mean = (red + green + blue) / 3.0;
        final int vivid = stretch(red, mean) << RED | stretch(green, mean) << GREEN | stretch(blue, mean);
        return ThemeColor.mix(vivid, WHITE, LIFT * (1.0 - Math.max(red, Math.max(green, blue)) / (double) BYTE));
    }

    /**
     * Move a component away from the mean of its colour.
     * 
     * @param value The component.
     * @param mean The mean.
     * @return The component, from 0 to 255.
     */
    private static int stretch(int value, double mean)
    {
        return Math.clamp(Math.round(mean + (value - mean) * VIVID), 0, BYTE);
    }

    @Override
    public void step(Air air)
    {
        far.step(air);
        near.step(air);
    }

    @Override
    public void render(CommandBuffer commands, Air air)
    {
        fill(air);
        render(commands, air, far, 0, setup.behind());
        render(commands, air, near, 1, setup.among());
    }

    /**
     * Draw the leaves of a depth.
     * 
     * @param commands The buffer.
     * @param air The air.
     * @param field The leaves.
     * @param index The index of their size.
     * @param layer The layer.
     */
    private void render(CommandBuffer commands, Air air, LeafField field, int index, int layer)
    {
        final int size = leaves[index].getSize();
        for (int i = 0; i < field.getCount(); i++)
        {
            final double opacity = field.getOpacity(air, i);
            final long column = Math.round(field.getDrawnX(air, i)) - size / 2;
            final long line = Math.round(field.getDrawnY(air, i)) - size / 2;
            if (opacity > 0.0
                && Math.clamp(column, -size, air.getDrawnWidth()) == column
                && Math.clamp(line, -size, air.getHeight()) == line)
            {
                commands.add(pieces.get(index), 0, field.getPicture(i) * size, size, size)
                        .position((float) column, (float) line)
                        .alpha((float) opacity)
                        .layer(layer)
                        .raster(pieces.get(MAPS + index), pieces.get(PALETTE));
            }
        }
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
