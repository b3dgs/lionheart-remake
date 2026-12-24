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
package com.b3dgs.lionheart.view;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.theme.ThemeBubbles;
import com.b3dgs.lionheart.theme.ThemeWater;

/**
 * The bubbles of the surface of a water that has them ({@link ThemeBubbles}, docs/remake/desert.md, "Quicksand"):
 * bubbles that grow on the surface then burst. The map is cut in places of {@code spacing} pixels from its left, as
 * many as fit in its width. Each place counts the steps of its period from a start drawn at random; during the
 * first {@code pictures x steps} steps of each period it shows its bubble, a new picture every {@code steps} steps,
 * at a column drawn at random in the place at the start of the period; then nothing until the next period. The
 * draws come from a seeded source of the drawing ({@link #SEED}). The state moves in the step; the columns are kept
 * in meters and turned to pixels when drawn.
 */
public final class SurfaceBubbles
{
    /** Seed of the random source of the bubbles, a source of the drawing (game.md, "Rules of the code"). */
    public static final long SEED = 0xB0B_B1E5L;
    /** No picture: the place shows no bubble. */
    public static final int NONE = -1;

    /** The bubbles of the theme. */
    private final ThemeBubbles bubbles;
    /** The number of pictures of a bubble. */
    private final int pictures;
    /** The random source of the columns. */
    private final RandomSource random;
    /** The step of the period of each place at the step 0. */
    private final int[] phases;
    /** The left of the bubble of each place, meters from the left of the map. */
    private final double[] lefts;
    /** The steps since the creation. */
    private int counter;

    /**
     * Create the bubbles of a map: the start of the period of each place and the column of its first bubble.
     * 
     * @param bubbles The bubbles of the theme.
     * @param pictures The number of pictures of a bubble, positive.
     * @param mapWidth The width of the map, in pixels.
     * @param random The random source.
     * @throws IllegalArgumentException If the number of pictures is not positive.
     */
    public SurfaceBubbles(ThemeBubbles bubbles, int pictures, int mapWidth, RandomSource random)
    {
        super();

        if (pictures < 1)
        {
            throw new IllegalArgumentException("A bubble needs a picture");
        }
        this.bubbles = bubbles;
        this.pictures = pictures;
        this.random = random;
        final int count = Math.max(0, mapWidth / bubbles.spacing());
        phases = new int[count];
        lefts = new double[count];
        for (int i = 0; i < count; i++)
        {
            phases[i] = random.nextInt(bubbles.period());
            lefts[i] = drawLeft(i);
        }
    }

    /**
     * Create the bubbles of the water of a theme, if it has some, with the seeded source of the drawing.
     * 
     * @param water The water of the theme.
     * @param pictures The pictures of a bubble, {@code null} without bubbles.
     * @param mapWidth The width of the map, in pixels.
     * @return The bubbles, {@code null} if the water has none.
     */
    static SurfaceBubbles create(ThemeWater water, IndexedPicture pictures, int mapWidth)
    {
        if (water == null || water.bubbles() == null || pictures == null)
        {
            return null;
        }
        return new SurfaceBubbles(water.bubbles(),
                                  pictures.width() / pictures.height(),
                                  mapWidth,
                                  new RandomSource(SEED));
    }

    /**
     * Draw the column of the bubble of a place.
     * 
     * @param place The place.
     * @return The left of the bubble, meters from the left of the map.
     */
    private double drawLeft(int place)
    {
        return Scale.toMeters((double) place * bubbles.spacing() + random.nextInt(bubbles.spacing()));
    }

    /**
     * Get the step of the period of a place.
     * 
     * @param place The place.
     * @return The step, from 0 to the period excluded.
     */
    private int getAge(int place)
    {
        return (counter + phases[place]) % bubbles.period();
    }

    /**
     * Move the bubbles by one step: a place whose period starts again draws the column of its next bubble.
     */
    public void step()
    {
        counter = (counter + 1) % bubbles.period();
        for (int i = 0; i < phases.length; i++)
        {
            if (getAge(i) == 0)
            {
                lefts[i] = drawLeft(i);
            }
        }
    }

    /**
     * Get the number of places.
     * 
     * @return The number.
     */
    public int getCount()
    {
        return phases.length;
    }

    /**
     * Get the picture of the bubble of a place.
     * 
     * @param place The place, from 0 to {@link #getCount()} excluded.
     * @return The picture, from 0 to the number of pictures excluded, {@value #NONE} if the place shows no bubble.
     */
    public int getPicture(int place)
    {
        final int picture = getAge(place) / bubbles.steps();
        return picture < pictures ? picture : NONE;
    }

    /**
     * Get the left of the bubble of a place.
     * 
     * @param place The place, from 0 to {@link #getCount()} excluded.
     * @return The left, meters from the left of the map.
     */
    public double getLeft(int place)
    {
        return lefts[place];
    }

    /**
     * Draw the bubbles shown, opaque, in the layer of the waves: their pictures are squares of the height of the
     * picture side by side, their top {@code line} pixels from the top of the waves.
     * 
     * @param commands The buffer.
     * @param picture The pictures of a bubble.
     * @param palette The line palette of the waves.
     * @param left The left of the drawing, in pixels of the map.
     * @param top The line of the view of the top of the waves.
     * @param width The width of the drawing.
     * @param height The height of the view.
     */
    void render(CommandBuffer commands, IndexedPicture picture, int palette, int left, int top, int width, int height)
    {
        final int size = picture.height();
        final int line = top + bubbles.line();
        if (line >= height || line + size <= 0)
        {
            return;
        }
        for (int i = 0; i < phases.length; i++)
        {
            final int shown = getPicture(i);
            final int x = (int) Math.round(Scale.toPixels(lefts[i])) - left;
            if (shown != NONE && x + size > 0 && x < width)
            {
                commands.add(picture.texture(), shown * size, 0, size, size)
                        .position((float) x, (float) line)
                        .layer(StagePicture.LAYER_WAVES)
                        .raster(picture.indexMap(), palette);
            }
        }
    }
}
