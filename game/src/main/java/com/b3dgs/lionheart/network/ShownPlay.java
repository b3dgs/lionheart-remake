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
package com.b3dgs.lionheart.network;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionheart.sound.SoundPan;

/**
 * What the host shows of the play as a whole.
 */
public final class ShownPlay
{
    /** Identifier of the object, which is alone. */
    public static final String OBJECT = "lionheart:play";

    /** The play goes on. */
    public static final int RUNS = 0;
    /** The host paused it. */
    public static final int PAUSED = 1;
    /** The host waits for the guest. */
    public static final int WAITS = 2;
    /** The host is asked for a continue. */
    public static final int ASKED = 3;
    /** The fight is over, its end is told. */
    public static final int TOLD = 4;

    /** Flag: the picture is black. */
    public static final int BLACK = 1;
    /** Flag: the play moved in the last step. */
    public static final int STEPPED = 1 << 1;

    /** Sounds kept, so that a lost message loses none. */
    public static final int SOUNDS = 12;
    /** Highest number of a sound: twice {@link #NOTES}, the notes being around the first. */
    private static final int MOST_SOUND = 4096;
    /** Number of the sound for no note: a lower one is an effect, those around the notes under and over it. */
    public static final int NOTES = 2048;
    /** Number of the most of a sound to one side: its pan is sent in parts of it. */
    public static final int SIDE = 50;
    /** Ways a boss part starts. */
    private static final int SWITCHES = 3;
    /** Music tracks at most. */
    private static final int TRACKS = 1023;

    /** The state. */
    public static final ShownKind PLAY = new ShownKind(OBJECT);
    /** What the play does: {@link #RUNS} to {@link #TOLD}. */
    public static final ShownField STATE = PLAY.field(RUNS, TOLD);
    /** The flags. */
    public static final ShownField FLAGS = PLAY.field(0, BLACK | STEPPED);
    /** How the boss part started, 0 before. */
    public static final ShownField SWITCHED = PLAY.field(0, SWITCHES);
    /** The player who won, -1 for nobody. */
    public static final ShownField WINNER = PLAY.field(-1, ShownHero.PLAYERS - 1);
    /** Changes of the music. */
    public static final ShownField MUSIC_CHANGES = PLAY.field(0, Integer.MAX_VALUE);
    /** The music played, by its number in the table of the music, -1 for none. */
    public static final ShownField MUSIC = PLAY.field(-1, TRACKS);

    /** What changes at each step. */
    public static final ShownKind CLOCK = new ShownKind("lionheart:play-clock");
    /** Steps of the play. */
    public static final ShownField STEPS = CLOCK.field(0, Integer.MAX_VALUE);
    /** Steps of the clock of the mode, -1 without time: after the cheat mode. */
    public static final ShownField TIME = CLOCK.field(-1, Integer.MAX_VALUE);
    /** Line of the water, from the top of the map, in pixels. */
    public static final ShownField WATER = CLOCK.field(-ShownMap.FARTHEST, ShownMap.FARTHEST);
    /** Counter of the waves. */
    public static final ShownField WAVES = CLOCK.field(0, ShownMap.FARTHEST);

    /** The last sounds. */
    public static final ShownKind HEARD = new ShownKind("lionheart:play-sounds");
    /** Sounds since the start of the stage. */
    public static final ShownField HEARD_COUNT = HEARD.field(0, Integer.MAX_VALUE);
    /** The last sounds: the sound {@code n} at the place {@code n} modulo {@link #SOUNDS}. */
    public static final List<ShownField> LAST_SOUNDS = List.copyOf(createSounds(0, MOST_SOUND));
    /** Where each of the last sounds is heard by the guest, at the same places, from {@link #SIDE} left to right. */
    public static final List<ShownField> LAST_SIDES = List.copyOf(createSounds(-SIDE, SIDE));

    /**
     * Declare a number of each of the last sounds.
     * 
     * @param low The lowest number.
     * @param high The highest number.
     * @return The fields.
     */
    private static List<ShownField> createSounds(int low, int high)
    {
        final List<ShownField> sounds = new ArrayList<>(SOUNDS);
        for (int i = 0; i < SOUNDS; i++)
        {
            sounds.add(HEARD.field(low, high));
        }
        return sounds;
    }

    /**
     * Get the number sent for a shift of the note of a sound.
     * 
     * @param shift The notes.
     * @return The number, {@link #NOTES} or more.
     */
    public static int toHeard(int shift)
    {
        return NOTES + NOTES / 2 + Math.clamp(shift, -NOTES / 2, NOTES / 2);
    }

    /**
     * Get the shift of the note of a number sent.
     * 
     * @param number The number, {@link #NOTES} or more.
     * @return The notes.
     */
    public static int toShift(int number)
    {
        return number - NOTES - NOTES / 2;
    }

    /**
     * Get the number sent for the pan of a sound.
     * 
     * @param pan The pan ({@link SoundPan}).
     * @return The number, from {@code -}{@link #SIDE} to {@link #SIDE}.
     */
    public static int toSide(double pan)
    {
        return (int) Math.round(pan / SoundPan.MOST * SIDE);
    }

    /**
     * Get the pan of a number sent.
     * 
     * @param side The number.
     * @return The pan.
     */
    public static double toPan(int side)
    {
        return side * SoundPan.MOST / SIDE;
    }

    /**
     * Private constructor.
     */
    private ShownPlay()
    {
        throw new UnsupportedOperationException();
    }
}
