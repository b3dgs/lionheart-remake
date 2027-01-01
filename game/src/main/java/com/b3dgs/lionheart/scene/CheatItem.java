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

/**
 * The buttons of the cheat menu ({@link CheatMenu}), in the order of their places: each does what a key of the cheat
 * mode does ({@link PlayCheats}).
 */
enum CheatItem
{
    /** The cheat mode on or off. */
    MODE("cheat.mode", false, false),
    /** The stages, on their own page. */
    STAGE("cheat.stage", true, false),
    /** The flight. */
    FLIGHT("cheat.flight", true, true),
    /** The stick pushed up jumps too, or the jump button only. */
    JUMP("cheat.jump", true, false),
    /** The death without a life lost. */
    DIE("cheat.die", true, true),
    /** The pose of the victory, then the extro. */
    POSE("cheat.pose", true, true),
    /** The music off or on. */
    MUSIC("cheat.music", true, false),
    /** The test sound, then the next one. */
    SOUND("cheat.sound", true, true),
    /** The earthquake. */
    QUAKE("cheat.quake", true, true),
    /** The alternation of the sky, which works without the mode. */
    SKY("cheat.sky", false, false),
    /** The single step. */
    STEP("cheat.step", true, true),
    /** Back to the pause. */
    BACK("cheat.back", false, false);

    /** The key of the text. */
    private final String key;
    /** Does nothing while the mode is off. */
    private final boolean cheat;
    /** Goes back to the play. */
    private final boolean played;

    /**
     * Create a button.
     * 
     * @param key The key of the text.
     * @param cheat {@code true} if it does nothing while the mode is off.
     * @param played {@code true} if it goes back to the play, where its effect is seen.
     */
    CheatItem(String key, boolean cheat, boolean played)
    {
        this.key = key;
        this.cheat = cheat;
        this.played = played;
    }

    /**
     * Get the key of the text.
     * 
     * @return The key, in the strings files.
     */
    String getKey()
    {
        return key;
    }

    /**
     * Tell whether the button does something.
     * 
     * @param on {@code true} if the cheat mode is on.
     * @return {@code true} if it does.
     */
    boolean isEnabled(boolean on)
    {
        return on || !cheat;
    }

    /**
     * Tell whether the button goes back to the play, where its effect is seen.
     * 
     * @return {@code true} if it ends the pause.
     */
    boolean isPlayed()
    {
        return played;
    }
}
