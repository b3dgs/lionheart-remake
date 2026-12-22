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
package com.b3dgs.lionheart.menu;

import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Saves;

/**
 * The seed of the mode whose level is made from one ({@link GameMode#hasSeed()}), kept in the options of the player.
 */
public final class LauncherSeed
{
    /** The options and the saves. */
    private final Saves saves;
    /** The sounds. */
    private final MenuSound sound;

    /**
     * Create the seed.
     * 
     * @param saves The options and the saves.
     * @param sound The sounds.
     */
    LauncherSeed(Saves saves, MenuSound sound)
    {
        super();

        this.saves = saves;
        this.sound = sound;
    }

    /**
     * Get the seed chosen.
     * 
     * @return The seed, from 0 to {@link Options#SEEDS} - 1.
     */
    public int get()
    {
        return saves.getOptions().seed();
    }

    /**
     * Change the seed: the next one or the one before, as a ring, with the tune effect of a change.
     * 
     * @param direction -1 or +1.
     */
    public void change(int direction)
    {
        move(direction);
        sound.ping();
    }

    /**
     * Take the next seed after the level of the seed was ended, and write the options.
     */
    public void next()
    {
        move(1);
        saves.write();
    }

    /**
     * Move the seed in the options.
     * 
     * @param direction -1 or +1.
     */
    private void move(int direction)
    {
        saves.setOptions(saves.getOptions()
                              .change()
                              .seed(Math.floorMod(get() + direction, Options.SEEDS))
                              .build());
    }
}
