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

import java.util.EnumMap;
import java.util.Map;

/**
 * The sounds of the ambience of a stage on the voice of the effects (docs/remake/sound.md, "Sounds of the ambience").
 * They are sounds of the picture and not of the play: one is heard only while no effect of the play sounds nor keeps
 * its lock, and changes nothing for the next ones ({@link EffectService}). What the views ask in a step gives one sound
 * at most.
 */
public final class AmbientSounds
{
    /** Fewest steps from a drop heard to the next one: one a second at most. */
    public static final int DROP_REST = 60;

    /** The effects, whose voice they take. */
    private final EffectService effects;
    /** The effect of each sound. */
    private final Map<AmbientSound, SoundEffect> rows = new EnumMap<>(AmbientSound.class);
    /** The sound asked in this step, {@code null} for none. */
    private AmbientSound asked;
    /** The change of its note, half tones. */
    private int notes;
    /** Where it is heard. */
    private double side;
    /** How far from the middle of its view it is. */
    private double distance;
    /** The rest that the sound asked leaves after it, steps. */
    private int pause;
    /** Steps before each sound can be heard again. */
    private final int[] rests = new int[AmbientSound.values().length];

    /**
     * Create the sounds.
     * 
     * @param bank The effects of the modules.
     * @param effects The effects, whose voice they take.
     */
    AmbientSounds(SoundBank bank, EffectService effects)
    {
        super();

        this.effects = effects;
        for (final AmbientSound sound : AmbientSound.values())
        {
            final SoundEffect row = sound.get(bank);
            if (row != null && row.isAudible())
            {
                rows.put(sound, row);
            }
        }
    }

    /**
     * Read the samples, at the load of a stage: nothing is read when they are played.
     */
    public void prepare()
    {
        rows.values().forEach(effects::prepare);
    }

    /**
     * Ask a sound in this step. The strongest is kept; between two of the same, seen in two views, the one nearest to
     * the middle of its view (docs/remake/sound.md, "Two players").
     * 
     * @param sound The sound.
     * @param variant The variant, which gives its note.
     * @param rest The steps from it, once heard, to the next one of its kind.
     * @param x The column of its source in the view, -1 at the left, 1 at the right.
     * @param y The line of its source in the view, -1 at the bottom, 1 at the top.
     */
    public void ask(AmbientSound sound, int variant, int rest, double x, double y)
    {
        final int change = sound.getNotes(variant);
        final double far = Math.max(Math.abs(x), Math.abs(y));
        if (change != AmbientSound.SILENT && isBefore(sound, far))
        {
            asked = sound;
            notes = change;
            side = Math.clamp(x, -1.0, 1.0) * SoundPan.MOST;
            distance = far;
            pause = rest;
        }
    }

    /**
     * Tell if a sound is kept rather than the one asked before in this step.
     * 
     * @param sound The sound.
     * @param far How far from the middle of its view it is.
     * @return {@code true} if it is.
     */
    private boolean isBefore(AmbientSound sound, double far)
    {
        return asked == null || sound.compareTo(asked) < 0 || sound == asked && far < distance;
    }

    /**
     * End the step, after the effects of the play: play the sound asked if the voice is free for it, else forget it.
     */
    public void step()
    {
        for (int i = 0; i < rests.length; i++)
        {
            rests[i] = Math.max(0, rests[i] - 1);
        }
        final AmbientSound kept = asked;
        asked = null;
        if (kept == null || rests[kept.ordinal()] > 0)
        {
            return;
        }
        final SoundEffect row = rows.get(kept);
        if (row != null && effects.playAmbient(kept, row, notes, side))
        {
            rests[kept.ordinal()] = pause;
        }
    }
}
