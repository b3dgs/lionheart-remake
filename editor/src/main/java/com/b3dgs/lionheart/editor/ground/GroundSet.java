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
package com.b3dgs.lionheart.editor.ground;

import java.util.ArrayList;
import java.util.List;

/**
 * The grounds a tileset can draw, learnt from the maps that use it.
 * 
 * @param pairs The pairs seen in the maps.
 * @param walls The sides of the filled grounds.
 * @param samples The styles, the most used first, each with a line drawn with it.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
public record GroundSet(GroundPairs pairs, GroundWalls walls, List<Sample> samples)
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** The columns of a sample. */
    private static final int WIDTH = 10;
    /** The columns around it. */
    private static final int SIDE = 1;
    /** The rows of its map. */
    private static final int HEIGHT = 24;
    /** The height of its line, half tiles. */
    private static final int LINE = 32;
    /** The part of the columns of a sample that belong to its style. */
    private static final double OWN = 0.7;

    /**
     * Learn the grounds.
     * 
     * @param tiles The tiles.
     * @param maps The maps.
     * @return The grounds.
     */
    public static GroundSet learn(GroundTiles tiles, List<GroundMap> maps)
    {
        final GroundPairs pairs = new GroundPairs(tiles, maps);
        final GroundWalls walls = new GroundWalls(pairs, maps);
        final GroundLearner learner = new GroundLearner(pairs);
        maps.forEach(learner::learn);
        final List<Sample> samples = new ArrayList<>();
        for (final List<Integer> columns : new GroundStyles(learner, pairs.getOutside()).getStyles())
        {
            final Sample sample = draw(new GroundStyle(pairs, learner, columns), pairs, walls);
            if (sample != null)
            {
                samples.add(sample);
            }
        }
        return new GroundSet(pairs, walls, samples);
    }

    /**
     * Draw a sample of a style.
     * 
     * @param style The style.
     * @param pairs The pairs seen.
     * @param walls The sides of the filled grounds.
     * @return The sample, {@code null} if the style draws no line by itself.
     */
    private static Sample draw(GroundStyle style, GroundPairs pairs, GroundWalls walls)
    {
        final GroundMap map = new GroundMap(WIDTH + 2 * SIDE, HEIGHT, pairs.getOutside());
        final GroundBrush brush = new GroundBrush(pairs, walls, map);
        final GroundStroke stroke = new GroundStroke(SIDE, LINE, SIDE + WIDTH, LINE);
        final boolean filled = style.isFilled();
        final GroundMap drawn = brush.draw(style, stroke, new GroundOptions(filled, false, 1));
        int own = 0;
        for (int x = SIDE; x < SIDE + WIDTH; x++)
        {
            own += style.isOwn(drawn.get(x, LINE / 2 - 1)) ? 1 : 0;
        }
        return own >= OWN * WIDTH ? new Sample(style, drawn) : null;
    }

    /**
     * A style.
     * 
     * @param style The style.
     * @param map A map with a line of it.
     */
    public record Sample(GroundStyle style, GroundMap map)
    {
        // Data only.
    }
}
