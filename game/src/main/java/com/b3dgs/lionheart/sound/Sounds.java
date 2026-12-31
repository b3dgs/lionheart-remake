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

import com.b3dgs.lionengine.WorkerPool;
import com.b3dgs.lionengine.resources.Resources;

/**
 * The sounds of a play, for the scene (batch G11). It creates the effects and the music over the audio of the launcher
 * and the data files, and does what the scene has to call:
 * <ul>
 * <li>{@code simulation.getEvents().addListener(sounds.getEffects())}, once;</li>
 * <li>{@link #play(Track)} at each case of {@link Tracks} (a stage load, a boss, the amulet), {@link #stop()} at a
 * quit;</li>
 * <li>{@link #step()} in each step, after {@code Simulation.step}, which dispatched the events;</li>
 * <li>{@link #close()} at the end of the scene.</li>
 * </ul>
 */
public final class Sounds implements AutoCloseable
{
    /** The effects output. */
    private final AudioEffects effectsOutput;
    /** The music output. */
    private final AudioMusic musicOutput;
    /** The effects. */
    private final EffectService effects;
    /** The sound of the rain. */
    private final RainBed rain;
    /** The sounds of the ambience. */
    private final AmbientSounds ambience;
    /** The music. */
    private final MusicService music;
    /** The modules of the songs. */
    private final MusicTable table;

    /**
     * Read the data files and create the sounds.
     * 
     * @param setup The audio of the launcher.
     * @param resources The resources of the game.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a data file cannot be read.
     */
    public Sounds(AudioSetup setup, Resources resources)
    {
        super();

        effectsOutput = new AudioEffects(setup, resources);
        musicOutput = new AudioMusic(setup, resources);
        final SoundBank bank = SoundBank.load(resources);
        effects = new EffectService(bank, effectsOutput);
        rain = new RainBed(setup, resources);
        ambience = new AmbientSounds(bank, effects, rain);
        table = MusicTable.load(resources);
        music = new MusicService(table, musicOutput);
    }

    /**
     * Get the listener of the events of a simulation.
     * 
     * @return The effects.
     */
    public SoundService getEffects()
    {
        return effects;
    }

    /**
     * Get the sounds of the ambience of the stage, asked and stepped after {@link #step()}.
     * 
     * @return The sounds of the ambience.
     */
    public AmbientSounds getAmbience()
    {
        return ambience;
    }

    /**
     * Set who tells where the effects of a play are heard, at each play.
     * 
     * @param pan Tells the pan of an event.
     */
    public void setPan(SoundPan pan)
    {
        effects.setPan(pan);
    }

    /**
     * Play a song, and follow the module of sounds of its module for the effects: its own, or the one it names when it
     * has none ({@link MusicTable#getEffects(String)}).
     * 
     * @param track The song of {@link Tracks}, {@code null} to leave the music as it is.
     */
    public void play(Track track)
    {
        if (track != null)
        {
            music.play(track);
            effects.setModule(music.getEffects());
        }
    }

    /**
     * Read the module of a song that plays later and keep it in memory, so that the song starts without reading a file
     * (docs/remake/passage.md, "Preload"). Any thread. A module that cannot be read is logged.
     * 
     * @param track The song, {@code null} for none.
     */
    public void keep(Track track)
    {
        final MusicTable.Entry entry = track == null ? null : table.get(track);
        if (entry != null)
        {
            musicOutput.keep(entry.file());
        }
    }

    /**
     * Ask a worker for the module of a song that plays soon: the song then waits for it without holding the game, a
     * page has to download it.
     * 
     * @param track The song, {@code null} for none.
     * @param workers The workers.
     */
    public void prepare(Track track, WorkerPool workers)
    {
        final MusicTable.Entry entry = track == null ? null : table.get(track);
        if (entry != null)
        {
            musicOutput.prepare(entry.file(), workers);
        }
    }

    /**
     * Follow the effects of a module without playing its music, as the menu does with the module of its ping.
     * 
     * @param module The module such as {@link Tracks#MENU}, {@code null} for none.
     */
    public void setEffects(String module)
    {
        effects.setModule(module);
    }

    /**
     * Stop the music, and the sounds of the ambience: a stage is left.
     */
    public void stop()
    {
        ambience.stop();
        music.stop();
    }

    /**
     * Get the song played.
     * 
     * @return The song, {@code null} when the music is stopped.
     */
    public Track getPlaying()
    {
        return music.getPlaying();
    }

    /**
     * Get the length of one play of a song, before it loops.
     * 
     * @param track The song.
     * @return The seconds, 0 for a song the table of the music does not list.
     */
    public double getSeconds(Track track)
    {
        return music.getSeconds(track);
    }

    /**
     * End a step: play the effect kept, and the song that waited for its module.
     */
    public void step()
    {
        musicOutput.step();
        effects.step();
    }

    @Override
    public void close()
    {
        musicOutput.close();
        rain.close();
        effectsOutput.close();
    }
}
