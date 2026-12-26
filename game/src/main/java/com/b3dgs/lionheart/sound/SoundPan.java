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
 * Where an effect is heard, from the left to the right, by the place of its source in the view of who hears it
 * (docs/remake/sound.md, "Stereo").
 */
@FunctionalInterface
public interface SoundPan
{
    /** The pan of the middle. */
    double CENTER = 0.0;
    /** The most of an effect to one side: 50 % (owner, 2026-12-25). */
    double MOST = 0.5;
    /** Everything in the middle. */
    SoundPan CENTERED = (player, x, y) -> CENTER;

    /**
     * Get the pan of an effect.
     * 
     * @param player The player of the hero whose effect it is, {@link com.b3dgs.lionheart.core.Event#NONE} for none.
     * @param x The horizontal place of its source, meters.
     * @param y The vertical place of its source, meters, y upwards.
     * @return The pan, from {@link #MOST} to the left (negative) to {@link #MOST} to the right.
     */
    double getPan(int player, double x, double y);
}
