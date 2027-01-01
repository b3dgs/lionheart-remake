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
import java.util.Map;

/**
 * The grounds a tileset can draw, learnt from the maps that use it.
 * 
 * @param pairs The pairs seen in the maps.
 * @param walls The sides of the filled grounds.
 * @param examples The styles, the most used first, each with a line drawn with it.
 */
// CHECKSTYLE OFF: ClassDataAbstractionCoupling
public record GroundSet(GroundPairs pairs, GroundWalls walls, List<Example> examples)
// CHECKSTYLE ON: ClassDataAbstractionCoupling
{
    /** The columns of an example. */
    private static final int WIDTH = 10;
    /** The columns of the one of a rope. */
    private static final int ROPE = 6;
    /** The columns around it. */
    private static final int SIDE = 1;
    /** The rows of its map. */
    private static final int HEIGHT = 24;
    /** The height of its line, half tiles. */
    private static final int LINE = 32;
    /** The part of the columns of an example that belong to its style. */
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
        final List<Example> examples = new ArrayList<>();
        final Map<Integer, Integer> styles = new GroundStyles(learner, pairs.getOutside()).getStyles();
        for (final GroundFamilies.Family family : new GroundFamilies(learner, styles).getFamilies())
        {
            final Example example = draw(new GroundStyle(pairs, learner, family), pairs, walls);
            if (example != null)
            {
                examples.add(example);
            }
        }
        return new GroundSet(pairs, walls, examples);
    }

    /**
     * Draw an example of a style.
     * 
     * @param style The style.
     * @param pairs The pairs seen.
     * @param walls The sides of the filled grounds.
     * @return The example, {@code null} if the style draws no line by itself.
     */
    private static Example draw(GroundStyle style, GroundPairs pairs, GroundWalls walls)
    {
        final GroundMap map = new GroundMap(WIDTH + 2 * SIDE, HEIGHT, pairs.getOutside());
        final GroundBrush brush = new GroundBrush(pairs, walls, map);
        final GroundStroke stroke = getLine(style);
        final boolean filled = style.isFilled();
        final GroundMap drawn = brush.draw(style, stroke, new GroundOptions(filled, false, 1));
        int own = 0;
        for (final GroundScan.Found found : new GroundScan(pairs, drawn).getFound())
        {
            own += style.isOwn(drawn.get(found.x(), found.y())) ? 1 : 0;
        }
        return own >= OWN * stroke.width() ? new Example(style, drawn) : null;
    }

    /**
     * Get the line of an example: a floor, or the first slope of a rope.
     * 
     * @param style The style.
     * @return The line.
     */
    private static GroundStroke getLine(GroundStyle style)
    {
        int slope = 0;
        int width = WIDTH;
        if (!style.hasSlope(0) && !style.getSlopes().isEmpty())
        {
            slope = style.getSlopes().last().intValue();
            width = ROPE;
        }
        final int start = (slope < 0 ? LINE : LINE - slope * width) - (style.isEnd(slope, 0) ? 0 : 1);
        return new GroundStroke(SIDE, start, SIDE + width, start + slope * width);
    }

    /**
     * A style.
     * 
     * @param style The style.
     * @param map A map with a line of it.
     */
    public record Example(GroundStyle style, GroundMap map)
    {
        // Data only.
    }
}
