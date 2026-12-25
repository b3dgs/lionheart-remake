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
package com.b3dgs.lionheart.theme;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonValue;

/**
 * The speed of a layer on y, the optional member {@code rise} of a layer: the part of the vertical camera that moves it
 * down the screen while the camera climbs, added to the movement of its anchor. The layer is at the line of its
 * {@code place} at the bottom of the map; {@code c} pixels higher, it is {@code c x num / den} lines lower, rounded
 * down. A negative speed moves it up.
 * 
 * <pre>
 * "rise": {"num": 1, "den": 8}
 * </pre>
 * 
 * @param numerator The numerator, at most the denominator on both sides of 0: a layer is never faster than the tiles.
 * @param denominator The denominator, from 1 to {@value #MAX_DENOMINATOR}.
 */
public record ThemeRise(int numerator, int denominator)
{
    /** No speed: the layer follows its anchor alone. */
    public static final ThemeRise NONE = new ThemeRise(0, 1);
    /** Largest denominator. */
    public static final int MAX_DENOMINATOR = 1024;
    /** Member of the numerator. */
    private static final String MEMBER_NUM = "num";
    /** Member of the denominator. */
    private static final String MEMBER_DEN = "den";

    /**
     * Read the speed of a layer.
     * 
     * @param rise The member of the layer.
     * @return The speed.
     * @throws com.b3dgs.lionengine.DefinitionException If the member is refused.
     */
    static ThemeRise read(JsonValue rise)
    {
        final JsonObject object = ThemeJson.object(rise);
        ThemeJson.checkMembers(object, MEMBER_NUM, MEMBER_DEN);
        final int denominator = ThemeJson.integer(object, MEMBER_DEN, 1, MAX_DENOMINATOR);
        return new ThemeRise(ThemeJson.integer(object, MEMBER_NUM, -denominator, denominator), denominator);
    }

    /**
     * Get the lines a layer is moved down.
     * 
     * @param climb The pixels from the lowest camera of the map to the camera, upwards.
     * @return The lines, negative upwards.
     */
    public int lines(int climb)
    {
        return Math.floorDiv(climb * numerator, denominator);
    }
}
