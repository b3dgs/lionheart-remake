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

/**
 * The sounds of the menu: the tune effect after a move, the tunes of the sound test (menu.md, "Options").
 */
public interface MenuSound
{
    /** No sound. */
    MenuSound SILENT = new MenuSound()
    {
        @Override
        public void ping()
        {
            // Nothing to play.
        }

        @Override
        public void tune(int number)
        {
            // Nothing to play.
        }
    };

    /**
     * Play the tune effect of the menu, after a move of the cursor or a change of value.
     */
    void ping();

    /**
     * Play a tune of the sound test.
     * 
     * @param number The tune, from 1 to {@link MenuModel#TUNES}; 0 gives back the tune of the menu (none).
     */
    void tune(int number);
}
