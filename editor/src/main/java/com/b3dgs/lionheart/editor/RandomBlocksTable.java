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
package com.b3dgs.lionheart.editor;

import java.util.List;

/**
 * The table of the blocks of the random levels (docs/remake/random-levels.md, "The blocks"): where each one is cut from
 * the maps of the swamp. {@link RandomBlocks} makes the blocks file from it.
 */
final class RandomBlocksTable
{
    /** First stage of the swamp. */
    private static final String ONE = "1-1";
    /** Second stage of the swamp. */
    private static final String TWO = "1-2";
    /** Third stage of the swamp. */
    private static final String THREE = "1-3";

    /** The first tile of plain grass. */
    private static final Integer A = Integer.valueOf(144);
    /** The second tile of plain grass. */
    private static final Integer B = Integer.valueOf(145);

    /** The tile of the sky in the maps. */
    static final int SKY = 12;
    /** The first tile of the creepers, which go from a path of the maps to another. */
    static final int FIRST_CREEPER = 943;
    /** The first tile of the grass with the foot of a creeper. */
    static final int FIRST_FOOT = 975;
    /** The last tile of the grass with the foot of a creeper. */
    static final int LAST_FOOT = 977;
    /** The ground repeated on both sides of a cut: its 11 columns, from the sky under it to its floor. */
    static final Cut PATTERN = new Cut("pattern", ONE, 73, 83, 38, 43, 42, 42);
    /**
     * The grass over the floor of each column of {@link #PATTERN}: the two plain tiles of the maps, where no map has
     * them over 11 columns, in an order that lets the edges of the cuts follow or come before.
     */
    static final List<Integer> GRASS = List.of(A, B, A, B, A, A, B, B, A, B, B);
    /** The blocks, in the order of the file. */
    static final List<Cut> CUTS = List.of(new Cut("flat-crag", THREE, 457, 461, 42, 56, 47, 47),
                                          new Cut("flat-stones", THREE, 462, 472, 42, 56, 47, 47),
                                          new Cut("flat-creepers", TWO, 395, 404, 37, 57, 43, 43),
                                          new Cut("flat-bump", TWO, 63, 70, 46, 63, 50, 50),
                                          new Cut("flat-dip", THREE, 424, 434, 8, 26, 14, 14),
                                          new Cut("flat-spires", THREE, 299, 308, 23, 38, 29, 29),
                                          new Cut("flat-mound", ONE, 278, 283, -3, 12, 3, 3),
                                          new Cut("hut", ONE, 128, 143, 44, 63, 50, 50),
                                          new Cut("nook", ONE, 278, 281, 7, 22, 13, 13),
                                          new Cut("spikes-crystals", ONE, 176, 184, 0, 14, 5, 5),
                                          new Cut("spikes-pairs", THREE, 482, 496, 42, 57, 47, 47),
                                          new Cut("spikes-row", THREE, 502, 508, 42, 57, 47, 47),
                                          new Cut("hole-1", THREE, 304, 316, 23, 38, 29, 29),
                                          new Cut("holes-1-2", THREE, 34, 50, 27, 38, 32, 32),
                                          new Cut("hole-3", THREE, 24, 37, 27, 38, 32, 32),
                                          new Cut("hole-4", TWO, 124, 129, 12, 24, 19, 19),
                                          new Cut("hump", TWO, 408, 424, 62, 79, 69, 69),
                                          new Cut("pit-rope-short", TWO, 93, 124, 48, 69, 58, 58),
                                          new Cut("pit-rope-long", TWO, 362, 393, 33, 53, 43, 43),
                                          new Cut("chasm-rope", ONE, 167, 193, 0, 18, 8, 8),
                                          new Cut("valley", TWO, 337, 363, 60, 82, 69, 69),
                                          new Cut("slope-up", ONE, 109, 127, 38, 60, 42, 50),
                                          new Cut("slope-up-palms", TWO, 123, 142, 50, 78, 58, 66),
                                          new Cut("slope-up-short", ONE, 67, 78, 0, 22, 6, 10),
                                          new Cut("slope-down", TWO, 107, 123, 13, 36, 27, 19),
                                          new Cut("slope-down-short", TWO, 306, 318, 22, 40, 31, 27),
                                          new Cut("slope-down-spire", TWO, 408, 425, 74, 92, 84, 80));

    /**
     * Create the table.
     */
    private RandomBlocksTable()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Where a block is cut.
     * 
     * @param name The name of the block.
     * @param stage The stage.
     * @param left The first column.
     * @param right The last column.
     * @param bottom The lowest row, from the bottom of the map; a row under the map is sky.
     * @param top The row over the highest one.
     * @param entry The row of the ground on the left, where the hero enters.
     * @param exit The row of the ground on the right, where he leaves.
     */
    record Cut(String name, String stage, int left, int right, int bottom, int top, int entry, int exit)
    {
        // Record
    }
}
