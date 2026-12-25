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
package com.b3dgs.lionheart.actor.boss.phased;

/**
 * Colours of the last boss (docs/reference/specs/bosses.md, "Colours of boss 7").
 */
final class PhasedColours
{
    /** Colours 0 to 6, always the same (bosses.md, "Colours of boss 7"). */
    private static final int[] FIXED_COLOURS =
    {
        0x000, 0xDDC, 0x8A9, 0x665, 0x543, 0x433, 0x222
    };
    /**
     * Colours 7 to 15 of the stage, before the first palette: those of the palette of 7_2
     * ({@code original/stages.tsv}), the colours the sheets of its set are converted with.
     */
    private static final int[] STAGE_COLOURS =
    {
        0x967, 0x745, 0x534, 0x323, 0x300, 0x572, 0x252, 0xA53, 0x000
    };
    /** Points of a palette of the demon: "Palette after a hit = (269 - hit points) / 53 + 1". */
    private static final int PALETTE_POINTS = 53;
    /** Colours 7 to 15 of each palette ("Colours of boss 7"). */
    private static final int[][] PALETTES =
    {
        {
            0x669, 0x447, 0x335, 0xE42, 0x300, 0x572, 0x252, 0x821, 0x000
        },
        {
            0x880, 0x861, 0x640, 0x420, 0x300, 0x572, 0x252, 0x821, 0x000
        },
        {
            0x980, 0xA60, 0x840, 0x520, 0x400, 0x572, 0x252, 0x811, 0x000
        },
        {
            0xB80, 0xB50, 0x940, 0x720, 0x400, 0x572, 0x252, 0x811, 0x000
        },
        {
            0xC80, 0xC40, 0xA30, 0x810, 0x400, 0x572, 0x252, 0x811, 0x000
        },
        {
            0xF80, 0xF30, 0xC00, 0x900, 0x400, 0x572, 0x252, 0x811, 0x000
        }
    };

    /**
     * Get the palette of the demon after a hit ("Colours of boss 7").
     *
     * @param hitPoints The hit points left.
     * @return The palette: 1 from 217 points, 2 from 164, 3 from 111, 4 from 58, 5 from 5, else 6.
     */
    static int getPalette(int hitPoints)
    {
        return (PhasedBoss.HIT_POINTS - hitPoints) / PALETTE_POINTS + 1;
    }

    /**
     * Get the colours 0 to 15 of a palette ("Colours of boss 7"): 0 to 6 always the same, 7 to 15 those of the stage
     * for -1, else of the palette. The palette 6, the 1 to 4 last points, keeps the palette 5: the original has no such
     * palette and reads its own code there, whose words for the colours 3, 4, 6 and 7 are halves of memory addresses,
     * other ones on each machine ("Edge cases").
     *
     * @param palette The palette, -1 to 6.
     * @param colours The colours 0 to 15, written as 12-bit words {@code 0xRGB}, {@code BossBody.COLOURS} long.
     */
    static void get(int palette, int[] colours)
    {
        System.arraycopy(FIXED_COLOURS, 0, colours, 0, FIXED_COLOURS.length);
        final int[] high = palette < 0 ? STAGE_COLOURS : PALETTES[Math.min(palette, PALETTES.length - 1)];
        System.arraycopy(high, 0, colours, FIXED_COLOURS.length, high.length);
    }

    /**
     * Hidden constructor.
     */
    private PhasedColours()
    {
        throw new java.lang.UnsupportedOperationException();
    }
}
