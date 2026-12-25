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
 * The sound events of the steps, played through an {@link EffectOutput}: the effects asked in a step go through the
 * {@link SoundArbiter}, and {@link #step()}, called after the dispatch of the events, plays the one that is kept. The
 * number of an effect is read in the module of sounds in use ({@link #setModule(String)}); an effect unknown to it, or
 * synthetic (no sample), plays nothing.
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
    /** Place of the source of the kept effect. */
    private double sourceX;
    /** Place of the source of the kept effect. */
    private double sourceY;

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

    @Override
    public void play(int effect, double x, double y)
    {
        if (module != null)
        {
            final SoundEffect row = bank.get(module, effect);
            if (row != null && arbiter.offer(row))
            {
                notes = 0;
                sourceX = x;
                sourceY = y;
            }
        }
    }

    /**
     * End the step: play the effect kept, if it has a sample.
     */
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
            output.play(kept, notes, sourceX, sourceY);
        }
        notes = 0;
    }
}
