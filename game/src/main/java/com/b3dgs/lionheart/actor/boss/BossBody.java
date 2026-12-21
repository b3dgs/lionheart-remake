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
package com.b3dgs.lionheart.actor.boss;

/**
 * A boss whose body is a picture of tiles drawn behind the objects, as the playfield of the original
 * (docs/reference/specs/bosses.md, "Body of boss 1", "Hardware": "A port can draw it as one picture at boss position +
 * sway"). The scene draws the picture chosen from the bank of the level of the boss part, at the position of the boss,
 * shifted by its sway, in its colours. The bank, the place of the body against the position and the pictures are values
 * of the type file of the boss ({@link #BANK}, {@link #OFFSET}). A boss without a body ({@link #NO_PICTURE}) gives only
 * the colours of the objects of its set: boss 7 writes the registers 7 to 15.
 */
public interface BossBody
{
    /** Name of the value of the type file: the bank, left column, top row from the top, columns and rows. */
    String BANK = "bodyBank";
    /** Name of the value of the type file: the top left corner of the body from the position, pixels, y down. */
    String OFFSET = "bodyOffset";
    /**
     * Name of the value of the type file: the colours 1 to 7 (boss 1) or 1 to 15 (boss 7) of the bank and of the
     * sheets of the boss part, 12-bit words, drawn in the colours of the boss.
     */
    String PALETTE = "bodyColours";
    /** A body not drawn. */
    int NO_PICTURE = -1;
    /** Number of colours of a boss: the registers 0 to 15 (boss 1 writes 0 to 7, the rest stays 0). */
    int COLOURS = 16;

    /**
     * Get the picture of the body shown.
     * 
     * @return The column of the picture in the bank, added to its left column; {@link #NO_PICTURE} for none.
     */
    int getPicture();

    /**
     * Get the horizontal shift of the drawing of the body and its parts: the sway.
     * 
     * @return The shift, pixels to the right.
     */
    int getShiftX();

    /**
     * Get the vertical shift of the drawing of the body and its parts: the sway.
     * 
     * @return The shift, pixels downwards.
     */
    int getShiftY();

    /**
     * Tell if the boss writes its colours in this step. A boss that does not leaves the objects of its set in the
     * colours of the stage, with the line palette of its tiles (boss 7 before the statue).
     * 
     * @return {@code true} if {@link #getColours(int[])} gives the colours of this step.
     */
    default boolean hasColours()
    {
        return true;
    }

    /**
     * Get the colours of the body in this step.
     * 
     * @param colours The colours 0 to 15, written as 12-bit words {@code 0xRGB}, {@link #COLOURS} long.
     */
    void getColours(int[] colours);
}
