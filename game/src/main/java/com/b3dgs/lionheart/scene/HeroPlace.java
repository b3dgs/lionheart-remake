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

import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;

/**
 * The place of a hero as the original keeps it, from the position of his object.
 */
final class HeroPlace
{
    /** Bits of the fraction of a position of the original. */
    private static final int FRACTION = 16;

    /**
     * Get {@code heroX} of the original, the left of the picture of the hero.
     * 
     * @param place The position of the hero.
     * @return The x, pixels in 16.16.
     */
    static int getX(Transformable place)
    {
        return getX(place.getX());
    }

    /**
     * Get {@code heroX} of the original from the horizontal place of the middle of the hero.
     * 
     * @param x The horizontal place of the middle of the hero, m.
     * @return The x, pixels in 16.16.
     */
    static int getX(double x)
    {
        return (int) Math.round((Scale.toPixels(x) - StageLevel.HERO_MIDDLE) * (1 << FRACTION));
    }

    /**
     * Get the whole column of the middle of the hero the camera follows: {@code heroX} without its fraction, as the
     * original draws him (hero.md, "Position": "The fractions are ignored").
     * 
     * @param x The horizontal place of the middle of the hero, m.
     * @return The column, pixels from the left of the level.
     */
    static int getColumn(double x)
    {
        return (getX(x) >> FRACTION) + StageLevel.HERO_MIDDLE;
    }

    /**
     * Get the whole line of the bottom of the box of the hero the camera follows.
     * 
     * @param y The vertical place of the middle of the box, m, y upwards.
     * @param height The height of the box, m.
     * @return The line, pixels from the bottom of the level, y upwards.
     */
    static int getLine(double y, double height)
    {
        return (int) Math.round(Scale.toPixels(y - height / 2.0));
    }

    /**
     * No instance.
     */
    private HeroPlace()
    {
        throw new UnsupportedOperationException();
    }
}
