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
package com.b3dgs.lionheart.actor;

/**
 * The box of a hero for his contacts with the objects (docs/reference/specs/collisions.md, "Contacts with the
 * objects"): not the box of his collision with the map, as his body is taller than his head for the ceilings (56
 * pixels standing, 32 kneeling, his feet 52 pixels under his hands on a rope). Meters, y upwards, at the end of his
 * moves. An object touches him if {@code left <= its right}, {@code right >= its left}, {@code bottom < its top} and
 * {@code top > its bottom}: the sides count, the top and the bottom do not, so a hero standing on an object does not
 * touch it.
 */
public interface HeroBody
{
    /**
     * Get the left of the body.
     * 
     * @param hero The object of the hero.
     * @return The left, m.
     */
    double getLeft(long hero);

    /**
     * Get the right of the body.
     * 
     * @param hero The object of the hero.
     * @return The right, m.
     */
    double getRight(long hero);

    /**
     * Get the bottom of the body.
     * 
     * @param hero The object of the hero.
     * @return The bottom, m, y upwards.
     */
    double getBottom(long hero);

    /**
     * Get the top of the body.
     * 
     * @param hero The object of the hero.
     * @return The top, m, y upwards.
     */
    double getTop(long hero);

    /**
     * Get the head at the start of the step ({@code oldHeroY - 55}): an object whose bottom is not under it was hit by
     * his head from below ({@code geg_headBang}).
     * 
     * @param hero The object of the hero.
     * @return The old head, m, y upwards.
     */
    double getOldHead(long hero);

    /**
     * Tell whether the body finds its contacts with the objects in this step. Not while he flies by the mouse of the
     * cheat mode: the flight ends the step of the hero before his contacts (docs/reference/specs/game-loop.md, "Inside
     * {@code DoHero}", point 3, before collisions.md, "Each frame", point 7), so he takes no pickup and stands on
     * nothing.
     * 
     * @param hero The object of the hero.
     * @return {@code true} if the objects can meet him.
     */
    boolean isTouching(long hero);
}
