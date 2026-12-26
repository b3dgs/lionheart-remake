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
package com.b3dgs.lionheart.convert.sound;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The three effects that the remake adds for the ambience of its stages (docs/remake/sound.md, "Sounds of the
 * ambience"), in the columns of {@code original/sounds/effects.tsv} and {@code instruments.tsv}: they are played by the
 * player of the original, as every other effect, from what its modules hold.
 * <ul>
 * <li>The thunder: the kettledrum of the music of the ancient town, the instrument 5 of {@code 3_x}, at a low
 * note.</li>
 * <li>The splash of the rain: the noise of the effect 29 of the town, the instrument 18 of {@code 3_x}, short and high.
 * </li>
 * <li>The drop: a synthetic instrument of the module of Underworld. Its waveform and its volume table are those that
 * the score made for its instrument {@code far}, a drop far away; that instrument itself plays another table, with
 * which it swells for a second.</li>
 * </ul>
 * They have no lock and the lowest priority: the game never gives them to the arbiter of the effects.
 */
final class AmbienceEffects
{
    /** Module of the thunder and of the rain. */
    static final String TOWN = "3_x";
    /** Module of the drop. */
    static final String UNDERWORLD = "underworld";
    /** Column of the volume, that the table of the original does not have: its effects are all at the loudest. */
    static final int VOLUME = 10;
    /**
     * The thunder: module, effect, instrument, name, sample, note, period, lock, priority, bytes, volume. At this
     * volume its loudest part is 1.3 times as loud as the one of the explosion, effect 12 (owner, 2026-12-26).
     */
    private static final String THUNDER = "3_x 73 5 Pau52 4 43 1208 0 0 5828 49";
    /** The splash of the rain: the same columns; its loudest part is 12 dB under the quietest effect of the play. */
    private static final String SPLASH = "3_x 75 18 Fx104 13 59 480 0 0 732 17";
    /** The drop: the same columns, without sample; the volume is the one of its instrument. */
    private static final String DROP = "underworld 74 10 drop  75 190 0 0  6";
    /**
     * The instrument of the drop: the waveform 3 (8 words), the volume 6, about half of the 11 that the score gives to
     * {@code far}, since many drops fall (docs/remake/sound.md, "To be defined"), the volume table 5 (17 steps
     * of a tick), and a slow vibrato that goes up first, by three half tones: the note of a drop rises.
     */
    private static final String INSTRUMENT = "underworld 10 drop 1 3 8 0 6 0 0 0 248 17 0 1 0 0"
                                             + " 5 1 17 0 0 0 0 0 0 0 1 ";
    /** Separator of the columns. */
    private static final String SEPARATOR = " ";

    /**
     * Private constructor.
     */
    private AmbienceEffects()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Add the effects to those of the original, after those of their module.
     *
     * @param modules The rows of the effects by module, completed.
     */
    static void add(Map<String, List<String[]>> modules)
    {
        modules.computeIfAbsent(TOWN, m -> new ArrayList<>()).addAll(List.of(row(THUNDER), row(SPLASH)));
        modules.computeIfAbsent(UNDERWORLD, m -> new ArrayList<>()).add(row(DROP));
    }

    /**
     * Get the instrument that the modules do not have.
     *
     * @return The row of the instrument of the drop.
     */
    static String[] getInstrument()
    {
        return row(INSTRUMENT);
    }

    /**
     * Get the volume of an effect.
     *
     * @param row The row of the effect.
     * @return The volume of its instrument, {@link PaulaWave#FULL_VOLUME} for one of the original.
     */
    static int getVolume(String[] row)
    {
        return row.length <= VOLUME ? PaulaWave.FULL_VOLUME : Integer.parseInt(row[VOLUME]);
    }

    /**
     * Get a row of a table.
     *
     * @param columns The columns.
     * @return The row.
     */
    private static String[] row(String columns)
    {
        return columns.split(SEPARATOR, -1);
    }
}
