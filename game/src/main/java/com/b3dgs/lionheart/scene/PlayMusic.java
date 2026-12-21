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

import com.b3dgs.lionheart.core.Events;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * The sounds of the play of a stage and its music: the music of the stage from the start, the one of its boss part
 * from the switch, kept for the continues, the jingle of the victory, and the key M of the cheat mode.
 */
final class PlayMusic
{
    /** The events of the play, heard by the effects. */
    private final Events events;
    /** The music of the stage, then of its boss part. */
    private Track music;
    /** The sounds, {@code null} for none. */
    private Sounds sounds;

    /**
     * Create the music of a play, silent until {@link #setSounds(Sounds)}.
     * 
     * @param events The events of the play.
     * @param music The music of the stage.
     */
    PlayMusic(Events events, Track music)
    {
        super();

        this.events = events;
        this.music = music;
    }

    /**
     * Create the music of a play, silent until {@link #setSounds(Sounds)}, from the music of its stage.
     * 
     * @param events The events of the play.
     * @param file The stage file.
     * @return The music.
     */
    static PlayMusic create(Events events, StageFile file)
    {
        return new PlayMusic(events, PlaySetup.getMusic(file));
    }

    /**
     * Set the sounds of the play and start the music of the stage.
     * 
     * @param sounds The sounds, {@code null} for none.
     */
    void setSounds(Sounds sounds)
    {
        this.sounds = sounds;
        if (sounds != null)
        {
            events.addListener(sounds.getEffects());
            sounds.play(music);
        }
    }

    /**
     * Play the music the boss part asks for, then step the sounds: its music at the switch, kept for the continues;
     * its jingle at the victory.
     * 
     * @param boss The switch to the boss part.
     */
    void step(BossSwitch boss)
    {
        final Track song = boss.takeSong();
        if (song != null)
        {
            if (song.equals(boss.getMusic()))
            {
                music = song;
            }
            if (sounds != null)
            {
                sounds.play(song);
            }
        }
        if (sounds != null)
        {
            sounds.step();
        }
    }

    /**
     * Play the music from its beginning: a continue, the key M of the cheat mode.
     */
    void play()
    {
        if (sounds != null)
        {
            sounds.play(music);
        }
    }

    /**
     * Stop the music at once: a stage key of the cheat mode, its key M.
     */
    void stop()
    {
        if (sounds != null)
        {
            sounds.stop();
        }
    }
}
