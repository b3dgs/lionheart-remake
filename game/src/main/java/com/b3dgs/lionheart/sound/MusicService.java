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

import com.b3dgs.lionheart.sound.MusicTable.Entry;

/**
 * The music of the game: plays the song of a case of {@link Tracks} through a {@link MusicOutput}, and tells the module
 * in use and the module of sounds it gives, which the effects follow. A song the file does not have is not played and
 * stops the music before it.
 */
public final class MusicService
{
    /** The songs. */
    private final MusicTable table;
    /** Where to play. */
    private final MusicOutput output;
    /** The song that plays, {@code null} if none. */
    private Track playing;

    /**
     * Create the service.
     * 
     * @param table The modules and their songs.
     * @param output Where to play.
     */
    public MusicService(MusicTable table, MusicOutput output)
    {
        super();

        this.table = table;
        this.output = output;
    }

    /**
     * Play a song from its start, stopping the one that plays first.
     * 
     * @param track The song, {@code null} to leave the music as it is.
     */
    public void play(Track track)
    {
        if (track == null)
        {
            return;
        }
        stop();
        final Entry entry = table.get(track);
        if (entry != null)
        {
            output.play(entry.file(), entry.track());
            playing = track;
        }
    }

    /**
     * Get the length of one play of a song, before it loops, at the rate of the player
     * ({@link AudioSetup#REPLAY_RATE}).
     * 
     * @param track The song.
     * @return The seconds, 0 for a song the table does not list.
     */
    public double getSeconds(Track track)
    {
        return table.getTicks(track) / AudioSetup.REPLAY_RATE;
    }

    /**
     * Stop the music (quit of a stage, game over, end of the intro, the extro, the options).
     */
    public void stop()
    {
        if (playing != null)
        {
            output.stop();
            playing = null;
        }
    }

    /**
     * Get the song that plays.
     * 
     * @return The song, {@code null} if none.
     */
    public Track getPlaying()
    {
        return playing;
    }

    /**
     * Get the module in use, the one of the song that plays.
     * 
     * @return The module, {@code null} if none.
     */
    public String getModule()
    {
        return playing == null ? null : playing.module();
    }

    /**
     * Get the module of sounds of the effects, the one of the module in use ({@link MusicTable#getEffects(String)}).
     * 
     * @return The module of sounds, {@code null} if no song plays.
     */
    public String getEffects()
    {
        return playing == null ? null : table.getEffects(playing.module());
    }
}
