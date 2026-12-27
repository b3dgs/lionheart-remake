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

import java.util.List;
import java.util.Objects;

import com.b3dgs.lionheart.core.Events;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.sound.SoundPan;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.view.StagePicture;

/**
 * The sounds of the play of a stage and its music: the music of the stage from the start, the one of its boss part
 * from the switch, kept for the continues, the jingle of the victory, and the key M of the cheat mode. The steps of
 * one play of the jingle are counted, so the end of the stage awaits it (owner, 2026-12-21: the load of the next
 * stage cut its last seconds).
 */
final class PlayMusic
{
    /** The events of the play, heard by the effects. */
    private final Events events;
    /** Tells where the effects are heard. */
    private final SoundPan pan;
    /** The music of the stage, then of its boss part. */
    private Track music;
    /** The sounds, {@code null} until set. */
    private Sounds sounds;
    /** The sounds of the ambience, {@code null} until set. */
    private PlayAmbience ambience;
    /** The song played last, {@code null} once stopped. */
    private Track played;
    /** The songs started and stopped, whether sounds are set or not. */
    private int changes;
    /** The steps of the jingle left to its first end, 0 for none. */
    private int jingle;

    /**
     * Create the music of a play, silent until {@link #setSounds(Sounds)}.
     * 
     * @param events The events of the play.
     * @param music The music of the stage.
     * @param pan Tells where the effects are heard.
     */
    PlayMusic(Events events, Track music, SoundPan pan)
    {
        super();

        this.events = events;
        this.pan = pan;
        this.music = music;
        played = music;
    }

    /**
     * Create the music of a play, silent until {@link #setSounds(Sounds)}, from the music of its stage.
     * 
     * @param events The events of the play.
     * @param file The stage file.
     * @param pan Tells where the effects are heard.
     * @return The music.
     */
    static PlayMusic create(Events events, StageFile file, SoundPan pan)
    {
        return new PlayMusic(events, PlaySetup.getMusic(file), pan);
    }

    /**
     * Set the sounds of the play and start the music of the stage.
     * 
     * @param sounds The sounds.
     */
    void setSounds(Sounds sounds)
    {
        this.sounds = sounds;
        sounds.setPan(pan);
        ambience = new PlayAmbience(sounds.getAmbience());
        events.addListener(sounds.getEffects());
        sounds.play(music);
    }

    /**
     * Play what the ambience of the views did in the last step, after the effects of this step: a lightning and its
     * thunder start together.
     * 
     * @param pictures The pictures of the views, stepped, none while they are black.
     */
    void follow(List<StagePicture> pictures)
    {
        if (ambience != null)
        {
            ambience.step(pictures);
        }
    }

    /**
     * Follow a step where the views stand still, as in a pause: the rain goes silent, and comes back with the play.
     */
    void followStill()
    {
        follow(List.of());
    }

    /**
     * Go on with the music of the next stage, passed to without interruption: the music that plays goes on when it is
     * the same song, else the one of the stage starts (docs/remake/passage.md, "Change").
     * 
     * @param next The music of the next stage, {@code null} for none.
     */
    void change(Track next)
    {
        final boolean same = Objects.equals(music, next);
        music = next;
        if (!same && next == null)
        {
            stop();
        }
        else if (!same)
        {
            play();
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
        step(boss.takeSong(), boss.getMusic());
    }

    /**
     * Play a song asked for, then step the sounds: the music of the boss part, kept for the continues, or a jingle,
     * counted until its first end.
     * 
     * @param song The song asked for in this step, {@code null} for none.
     * @param part The music of the boss part, {@code null} before the switch.
     */
    void step(Track song, Track part)
    {
        if (song != null)
        {
            if (song.equals(part))
            {
                music = song;
            }
            played = song;
            changes++;
            if (sounds != null)
            {
                sounds.play(song);
                jingle = song.equals(part) ? 0 : (int) Math.ceil(sounds.getSeconds(song) * Scale.RATE);
            }
        }
        else if (jingle > 0)
        {
            jingle--;
        }
        if (sounds != null)
        {
            sounds.step();
        }
    }

    /**
     * Tell if the jingle of a victory has not played to its end once.
     * 
     * @return {@code true} while it plays its first time.
     */
    boolean isJinglePlaying()
    {
        return jingle > 0;
    }

    /**
     * Run a step of the jingle while the stage, ended, awaits its end: the play is not stepped.
     */
    void awaitJingle()
    {
        if (jingle > 0)
        {
            jingle--;
        }
        if (sounds != null)
        {
            sounds.step();
        }
        followStill();
    }

    /**
     * Play the music from its beginning: a continue, the key M of the cheat mode.
     */
    void play()
    {
        jingle = 0;
        played = music;
        changes++;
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
        jingle = 0;
        played = null;
        changes++;
        if (sounds != null)
        {
            sounds.stop();
        }
    }

    /**
     * Get the song played last.
     * 
     * @return The song, {@code null} without music.
     */
    Track getPlayed()
    {
        return played;
    }

    /**
     * Get the number of times a song was started or stopped after the first one.
     * 
     * @return The number.
     */
    int getChanges()
    {
        return changes;
    }

    /**
     * Step the sounds of a play that only shows the one of the host of a network game, and play its song.
     * 
     * @param song The song, {@code null} for none.
     * @param change The changes of the host ({@link #getChanges()}): the song is started when they are not those of
     *            this play.
     */
    void show(Track song, int change)
    {
        if (change != changes)
        {
            changes = change;
            played = song;
            if (sounds != null && song == null)
            {
                sounds.stop();
            }
            else if (sounds != null)
            {
                sounds.play(song);
            }
        }
        if (sounds != null)
        {
            sounds.step();
        }
    }
}
