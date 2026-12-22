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
package com.b3dgs.lionheart.sound;

/**
 * The songs of the menu, the intro and the extro (audio.md, "Which music plays when"). Those of a stage, its boss and
 * its amulet are in its rules ({@code stage.StageRules}).
 */
public final class Tracks
{
    /** Module of the intro. */
    public static final String INTRO = "intro";
    /** Module of the extro. */
    public static final String EXTRO = "extro";
    /**
     * Module of the sounds of the menu, {@code options_ping}: the current tune of the menu (audio.md, "Which music
     * plays when"), its effect {@link #MENU_PING} the tune effect of the menu (menu.md, "Input").
     */
    public static final String MENU = "options-ping";
    /** The effect of the menu: effect -1, "Ping of the options menu" (audio.md, effects table, lion.s:1006-1010). */
    public static final int MENU_PING = -1;
    /** Suffix of the module of a tune of the sound test. */
    private static final String STAGE_SUFFIX = "-x";
    /** The first song of a module. */
    private static final int FIRST_SONG = 0;

    /**
     * Get the song of the sound test of the options.
     * 
     * @param tune The tune, from 1: the module {@code <tune>-x}.
     * @return The song.
     */
    public static Track soundTest(int tune)
    {
        return new Track(tune + STAGE_SUFFIX, FIRST_SONG);
    }

    /**
     * Get the song of the intro.
     * 
     * @return The song.
     */
    public static Track introSong()
    {
        return new Track(INTRO, FIRST_SONG);
    }

    /**
     * Get the song of the extro at its start.
     * 
     * @return The song.
     */
    public static Track extroSong()
    {
        return new Track(EXTRO, FIRST_SONG);
    }

    /**
     * Get the song of the extro once its position reaches 50, for a hero with the amulet.
     * 
     * @return The song, the first.
     */
    public static Track extroEndWithAmulet()
    {
        return new Track(EXTRO, 1);
    }

    /**
     * Get the song of the extro once its position reaches 50, for a hero without the amulet.
     * 
     * @return The song, the second.
     */
    public static Track extroEndWithoutAmulet()
    {
        return new Track(EXTRO, 2);
    }

    /**
     * Private constructor.
     */
    private Tracks()
    {
        throw new UnsupportedOperationException();
    }
}
