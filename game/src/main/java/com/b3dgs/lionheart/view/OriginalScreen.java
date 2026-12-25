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

import com.b3dgs.lionengine.render.Viewport;

/**
 * The screen of the original display (requirement V1, desktop argument {@code --original}): the frame is the base
 * view of 320 x 240, the display window of the loading pictures (hardware {@code $3081}-{@code $20c1}, hud-text.md,
 * "Loading pictures"), where the loading pictures and every other scene use the whole frame. Only the play draws its
 * picture of 280 x 208 (camera-display.md, "Size of the picture"), at the place the Amiga gave it on the same screen:
 * from the hardware x {@code $94} = 148 with one playfield and {@code $98} = 152 with two, from the hardware line
 * {@code $30} = 48 (copper.md, "Screen"; hud-text.md, "Scope"), the rest black.
 */
public final class OriginalScreen
{
    /** The frame: the base view, the window of the loading pictures. */
    public static final ViewSize FRAME = ViewMode.BASE.size(ViewMode.BASE.getMinWidth(), ViewMode.BASE.getHeight());
    /** Hardware x of the left of the frame, {@code $81} (hud-text.md, "Loading pictures"). */
    public static final int FRAME_LEFT = 0x81;
    /** Hardware line of the top of the frame, {@code $30} (hud-text.md, "Loading pictures"). */
    public static final int FRAME_TOP = 0x30;
    /** Hardware x of the left of the picture of the play with one playfield, {@code $94} (copper.md, "Screen"). */
    public static final int PICTURE_LEFT_ONE = 0x94;
    /** Hardware x of the left of the picture of the play with two playfields, {@code $98} (copper.md, "Screen"). */
    public static final int PICTURE_LEFT_TWO = 0x98;
    /** Hardware line of the top of the picture of the play, {@code $30} (copper.md, "Position"). */
    public static final int PICTURE_TOP = 0x30;
    /** Width of the picture of the play. */
    public static final int PICTURE_WIDTH = PlayerView.ORIGINAL_WIDTH;
    /** Height of the picture of the play. */
    public static final int PICTURE_HEIGHT = PlayerView.ORIGINAL_HEIGHT;

    /**
     * Get the left of the picture of the play in the frame, for a stage with two playfields (worlds 1 and 4, the
     * ride).
     * 
     * @return The left, in pixels of the frame: 23.
     */
    public static int getLeftTwo()
    {
        return PICTURE_LEFT_TWO - FRAME_LEFT;
    }

    /**
     * Get the left of the picture of the play in the frame, for a stage with one playfield.
     * 
     * @return The left, in pixels of the frame: 19.
     */
    public static int getLeftOne()
    {
        return PICTURE_LEFT_ONE - FRAME_LEFT;
    }

    /**
     * Get the top of the picture of the play in the frame.
     * 
     * @return The top, in pixels of the frame: 0.
     */
    public static int getTop()
    {
        return PICTURE_TOP - FRAME_TOP;
    }

    /**
     * Get the viewport of a player in the picture of the play: the picture split side by side between the players,
     * the odd pixels to the last one.
     * 
     * @param left The left of the picture in the frame, {@link #getLeftTwo()} or {@link #getLeftOne()}.
     * @param player The player, from 0.
     * @param players The number of players, at least 1.
     * @return The viewport, in pixels of the frame.
     * @throws IllegalArgumentException If the player is not one of the players.
     */
    public static Viewport getViewport(int left, int player, int players)
    {
        if (players < 1 || player < 0 || player >= players)
        {
            throw new IllegalArgumentException("Player " + player + " of " + players);
        }
        final int width = PICTURE_WIDTH / players;
        final int x = left + player * width;
        final int last = player == players - 1 ? PICTURE_WIDTH - width * players : 0;
        return new Viewport(x, getTop(), width + last, PICTURE_HEIGHT);
    }

    /**
     * Private constructor.
     */
    private OriginalScreen()
    {
        throw new UnsupportedOperationException();
    }
}
