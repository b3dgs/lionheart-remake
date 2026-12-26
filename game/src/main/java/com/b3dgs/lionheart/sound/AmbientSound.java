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

import java.util.List;

/**
 * A sound of the ambience of a stage, that the original does not have (docs/remake/sound.md, "Sounds of the ambience"):
 * an effect of a module of sounds as the others, always of the same module, whatever the music that plays. From the
 * strongest to the weakest: one cuts those after it.
 */
public enum AmbientSound
{
    /** The thunder of a lightning: a kettledrum of the music of the ancient town, on three notes. */
    THUNDER(AmbientSound.TOWN, 73, List.of(0, 2, 4)),
    /** The end of a drop: the smallest ones are silent, a larger one is lower. */
    DROP("underworld", 74, List.of(AmbientSound.SILENT, 7, 3, 0)),
    /** A splash of the rain of the ancient town: a larger one is lower. */
    SPLASH(AmbientSound.TOWN, 75, List.of(6, 3, 0));

    /** No sound, in place of a change of the note. */
    static final int SILENT = Integer.MIN_VALUE;

    /** The module of the ancient town. */
    private static final String TOWN = "3-x";

    /** The module of sounds. */
    private final String module;
    /** The number of the effect. */
    private final int effect;
    /** The change of its note by variant, half tones. */
    private final List<Integer> notes;

    /**
     * Create the sound.
     * 
     * @param module The module of sounds.
     * @param effect The number of the effect.
     * @param notes The change of its note by variant, half tones, {@link #SILENT} for none.
     */
    AmbientSound(String module, int effect, List<Integer> notes)
    {
        this.module = module;
        this.effect = effect;
        this.notes = notes;
    }

    /**
     * Get the effect.
     * 
     * @param bank The effects of the modules.
     * @return The effect, {@code null} if the bank does not have it.
     */
    SoundEffect get(SoundBank bank)
    {
        return bank.get(module, effect);
    }

    /**
     * Get the note of a variant.
     * 
     * @param variant The variant.
     * @return The change of the note of the effect, half tones, {@link #SILENT} for no sound.
     */
    int getNotes(int variant)
    {
        return notes.get(variant).intValue();
    }
}
