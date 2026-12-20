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
package com.b3dgs.lionheart.cinematic;

/**
 * A text drawn by a scene, on the screen of the part, in pixels from its top left, y downwards.
 * 
 * @param key The key of the string, its lines separated by a line feed.
 * @param large {@code true} for the large font, {@code false} for the small one.
 * @param x The left of the lines.
 * @param y The top of the first line.
 * @param line The rows from a line to the next.
 * @param color The colour, 0xRRGGBB.
 * @param alpha The opacity, from 0 to 1.
 * @param literal {@code true} when the key is the text itself, in the language of the original (the credits of the
 *            extro).
 */
public record Text(String key, boolean large, int x, int y, int line, int color, float alpha, boolean literal)
    implements Item
{
    /**
     * Create a text of the strings.
     * 
     * @param key The key of the string, its lines separated by a line feed.
     * @param large {@code true} for the large font, {@code false} for the small one.
     * @param x The left of the lines.
     * @param y The top of the first line.
     * @param line The rows from a line to the next.
     * @param color The colour, 0xRRGGBB.
     * @param alpha The opacity, from 0 to 1.
     */
    public Text(String key, boolean large, int x, int y, int line, int color, float alpha)
    {
        this(key, large, x, y, line, color, alpha, false);
    }
}
