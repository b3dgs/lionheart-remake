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

import com.b3dgs.lionheart.core.Event;

/**
 * The sound events of the steps, played through an {@link EffectOutput}: the effects asked in a step go through the
 * {@link SoundArbiter}, and {@link #step()}, called after the dispatch of the events, plays the one that is kept. The
 * number of an effect is read in the module of sounds in use ({@link #setModule(String)}); an effect unknown to it, or
 * synthetic (no sample), plays nothing. The sounds of the ambience take the same voice while no effect of the play has
 * it ({@link AmbientSounds}).
 */
public final class EffectService implements SoundService
{
    /** The effects. */
    private final SoundBank bank;
    /** Where to play. */
    private final EffectOutput output;
    /** The choice. */
    private final SoundArbiter arbiter = new SoundArbiter();
    /** Module of sounds in use, {@code null} for none. */
    private String module;
    /** Change of the note of the kept effect, in half tones. */
    private int notes;
    /** Where the kept effect is heard. */
    private double side;
    /** The sound of the ambience played last, {@code null} once an effect of the play cut it. */
    private AmbientSound ambient;
    /** Tells where the effects of the events are heard. */
    private SoundPan pan = SoundPan.CENTERED;

    /**
     * Create the service.
     * 
     * @param bank The effects of the modules.
     * @param output Where to play.
     */
    public EffectService(SoundBank bank, EffectOutput output)
    {
        super();

        this.bank = bank;
        this.output = output;
    }

    /**
     * Set the module of sounds in use, the one of the music of the stage, and forget the lock.
     * 
     * @param module The module such as {@code 1-x}, {@code null} for none.
     */
    public void setModule(String module)
    {
        this.module = module;
        arbiter.reset();
    }

    /**
     * Set who tells where the effects of the events are heard: the play whose events come.
     * 
     * @param pan Tells the pan of an event.
     */
    public void setPan(SoundPan pan)
    {
        this.pan = pan;
    }

    @Override
    public double getPan(Event event)
    {
        return pan.getPan(event.getPlayer(), event.getX(), event.getY());
    }

    @Override
    public void play(int effect, double pan)
    {
        if (module != null)
        {
            final SoundEffect row = bank.get(module, effect);
            if (row != null && arbiter.offer(row))
            {
                notes = 0;
                side = pan;
            }
        }
    }

    @Override
    public void shift(int notes)
    {
        if (arbiter.isWaiting())
        {
            this.notes += notes;
        }
    }

    /**
     * End the step, after the dispatch of its events: play the effect kept, if it has a sample.
     */
    public void step()
    {
        final SoundEffect kept = arbiter.step();
        if (kept != null && kept.isAudible())
        {
            ambient = null;
            output.play(kept, notes, side);
        }
        notes = 0;
    }

    /**
     * Read the sample of an effect that plays later.
     * 
     * @param effect The effect.
     */
    void prepare(SoundEffect effect)
    {
        output.prepare(effect);
    }

    /**
     * Play a sound of the ambience, after {@link #step()}: only if no effect of the play sounds nor keeps its lock. It
     * cuts a weaker sound of the ambience, never the same one nor a stronger one. The arbiter knows nothing of it, so
     * that it neither refuses nor delays the next effect of the play, which cuts it.
     * 
     * @param sound The sound.
     * @param effect Its effect, with a sample.
     * @param change The change of its note, in half tones.
     * @param place Where it is heard.
     * @return {@code true} if it plays.
     */
    boolean playAmbient(AmbientSound sound, SoundEffect effect, int change, double place)
    {
        final boolean over = ambient != null && sound.compareTo(ambient) < 0;
        if (!arbiter.isFree() || output.isPlaying() && !over)
        {
            return false;
        }
        ambient = sound;
        output.play(effect, change, place);
        return true;
    }

    /**
     * Cut the sound of the ambience, if it is the one that plays.
     */
    void stopAmbient()
    {
        if (ambient != null)
        {
            ambient = null;
            output.stop();
        }
    }
}
