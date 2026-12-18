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
package com.b3dgs.lionheart.view;

/**
 * The options of the picture of a stage (requirements V4 and V7, and "What 240 lines ask for").
 * 
 * @param flicker {@code true} for the option "original flicker": the two colours of the sky and the waves shown one
 *            step out of two, as the original. {@code false} by default: their mean, without flicker.
 * @param groundContinued {@code true} to continue the 2.5D ground below its 96 lines of the original with the same
 *            progression, the default; {@code false} to stop it there, as the original.
 */
public record PictureOptions(boolean flicker, boolean groundContinued)
{
    /** The options by default: no flicker, the ground continued. */
    public static final PictureOptions DEFAULT = new PictureOptions(false, true);
    /** The options of the original: flicker, the ground of 96 lines. */
    public static final PictureOptions ORIGINAL = new PictureOptions(true, false);
}
