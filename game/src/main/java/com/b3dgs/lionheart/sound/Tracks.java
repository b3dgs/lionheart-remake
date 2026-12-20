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
 * The song to play in each case of audio.md, "Which music plays when". A case with no music gives {@code null}: the
 * music goes on (or is silent) as it was.
 */
public final class Tracks
{
    /** Module of the music of a boss of the worlds 1 and 4, and of the jingles. */
    public static final String BOSS_1 = "1-e";
    /** Module of the music of the boss of the world 6. */
    public static final String BOSS_6 = "6-e";
    /** Stage with its own song. */
    public static final String STAGE_7_2 = "7-2";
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
    /** Suffix of the module of the stages of a world. */
    private static final String STAGE_SUFFIX = "-x";
    /** The first world, with its boss music. */
    private static final int WORLD_SWAMP = 1;
    /** The world of the boss of the world 4 music. */
    private static final int WORLD_VOLCANO = 4;
    /** The sixth world, with its boss music. */
    private static final int WORLD_FLYING_CITADEL = 6;
    /** The seventh world. */
    private static final int WORLD_LAST_BOSS = 7;
    /** The world of the secret stage. */
    private static final int WORLD_SECRET = 8;
    /** The song of a stage. */
    private static final int STAGE_SONG = 0;
    /** The song of the stage 7-2. */
    private static final int SONG_7_2 = 1;
    /** The jingle of the defeat of a boss of the worlds 1, 4 and 6. */
    private static final int JINGLE_BOSS = 2;
    /** The jingle of the defeat of the boss of the world 7. */
    private static final int JINGLE_BOSS_7 = 3;
    /** The jingle of the amulet. */
    private static final int JINGLE_AMULET = 1;

    /**
     * Get the song of a stage, at its start, its reload, and after a game over.
     * 
     * @param world The world, from 1.
     * @param stage The stage, such as {@code 7-2}.
     * @param boss {@code true} for a boss stage loaded with the monster flag (the worlds 1 and 6 have a music for it).
     * @return The song.
     */
    public static Track stage(int world, String stage, boolean boss)
    {
        final Track track;
        if (boss && world == WORLD_SWAMP)
        {
            track = new Track(BOSS_1, STAGE_SONG);
        }
        else if (boss && world == WORLD_FLYING_CITADEL)
        {
            track = new Track(BOSS_6, STAGE_SONG);
        }
        else
        {
            track = new Track(world + STAGE_SUFFIX, STAGE_7_2.equals(stage) ? SONG_7_2 : STAGE_SONG);
        }
        return track;
    }

    /**
     * Get the song of the boss of the world 4 when it appears, or when the load point 5555 is touched.
     * 
     * @return The song.
     */
    public static Track boss4()
    {
        return new Track(BOSS_1, STAGE_SONG);
    }

    /**
     * Get the jingle of the defeat of a boss.
     * 
     * @param world The world, from 1.
     * @return The jingle, {@code null} for a world whose boss has none (the music of the stage goes on).
     */
    public static Track bossDefeat(int world)
    {
        return switch (world)
        {
            case WORLD_SWAMP, WORLD_VOLCANO -> new Track(BOSS_1, JINGLE_BOSS);
            case WORLD_FLYING_CITADEL -> new Track(BOSS_6, JINGLE_BOSS);
            case WORLD_LAST_BOSS -> new Track(WORLD_LAST_BOSS + STAGE_SUFFIX, JINGLE_BOSS_7);
            default -> null;
        };
    }

    /**
     * Get the jingle of the pick-up of the amulet, in the stage 8-1.
     * 
     * @return The jingle.
     */
    public static Track amulet()
    {
        return new Track(WORLD_SECRET + STAGE_SUFFIX, JINGLE_AMULET);
    }

    /**
     * Get the song of the sound test of the options.
     * 
     * @param world The world, from 1.
     * @return The song.
     */
    public static Track soundTest(int world)
    {
        return new Track(world + STAGE_SUFFIX, STAGE_SONG);
    }

    /**
     * Get the song of the intro.
     * 
     * @return The song.
     */
    public static Track introSong()
    {
        return new Track(INTRO, STAGE_SONG);
    }

    /**
     * Get the song of the extro at its start.
     * 
     * @return The song.
     */
    public static Track extroSong()
    {
        return new Track(EXTRO, STAGE_SONG);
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
