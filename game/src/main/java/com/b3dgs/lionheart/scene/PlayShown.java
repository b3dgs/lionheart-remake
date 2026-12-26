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
package com.b3dgs.lionheart.scene;

/**
 * What a play shows on this machine: every view, or the one of its player in a network game; its own state, or the one
 * of the host when it is a mirror, which is never stepped (docs/remake/network.md, "Mirror").
 */
final class PlayShown
{
    /** Every view is drawn. */
    static final int EVERY = -1;

    /** The looks of the heroes. */
    private final HeroLook[] looks;
    /** The view drawn, {@link #EVERY} for all of them. */
    private int own = EVERY;
    /** {@code true} for the play of the guest. */
    private boolean mirror;
    /** {@code true} while the host is black. */
    private boolean black = true;
    /** {@code true} if the host stepped. */
    private boolean stepped;

    /**
     * Create the state of a play that is stepped and draws every view.
     * 
     * @param players The number of players.
     */
    private PlayShown(int players)
    {
        super();

        looks = new HeroLook[players];
        for (int player = 0; player < players; player++)
        {
            looks[player] = new HeroLook();
        }
    }

    /**
     * Create the state of a play that is stepped and draws every view.
     * 
     * @param players The number of players.
     * @return The state.
     */
    static PlayShown create(int players)
    {
        return new PlayShown(players);
    }

    /**
     * Draw one view only.
     * 
     * @param view The view, {@link #EVERY} for all of them.
     */
    void setOwn(int view)
    {
        own = view;
    }

    /**
     * Get the only view drawn.
     * 
     * @return The view, {@link #EVERY} for all of them.
     */
    int getOwn()
    {
        return own;
    }

    /**
     * Make the play a mirror, black until the first state of the host.
     */
    void setMirror()
    {
        mirror = true;
    }

    /**
     * Tell if the play is a mirror.
     * 
     * @return {@code true} if so.
     */
    boolean isMirror()
    {
        return mirror;
    }

    /**
     * Show a step of the host.
     * 
     * @param hostBlack {@code true} while its picture is black.
     * @param hostStepped {@code true} if its play moved.
     */
    void show(boolean hostBlack, boolean hostStepped)
    {
        black = hostBlack;
        stepped = hostStepped;
    }

    /**
     * Tell if the picture of the host is black.
     * 
     * @return {@code true} if so.
     */
    boolean isBlack()
    {
        return black;
    }

    /**
     * Tell if the play of the host moved.
     * 
     * @return {@code true} if so.
     */
    boolean isStepped()
    {
        return stepped;
    }

    /**
     * Get the look of a hero.
     * 
     * @param play The play.
     * @param player The player.
     * @return The look, read from the hero unless the play is a mirror.
     */
    HeroLook getLook(StagePlay play, int player)
    {
        return mirror ? looks[player] : looks[player].read(play, player);
    }
}
