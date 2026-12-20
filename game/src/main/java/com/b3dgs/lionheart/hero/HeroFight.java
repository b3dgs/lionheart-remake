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
package com.b3dgs.lionheart.hero;

import com.b3dgs.lionengine.traits.Transformable;

/**
 * The fight of the heroes, called by their moves at the places of docs/reference/specs/hero-fight.md, "Each frame": the
 * package {@code fight} gives it through {@link Heroes#setFight(HeroFight)}, so that the hero knows nothing of the
 * fight but these calls. Without a fight he never strikes and nothing hurts him.
 */
public interface HeroFight
{
    /**
     * Count the stroke counter, point 6 of "Each frame", after the stick is read and the push counted: also while he
     * dies, with the stick released.
     * 
     * @param hero The hero.
     * @return {@code true} if he stops: the moves left, right, down, up and jump are skipped in this step
     *         (hero-fight.md, "Stroke counter", point 4).
     */
    boolean count(Hero hero);

    /**
     * Correct him by the objects that block him (collisions.md, "Contacts with the objects", second pass, the objects
     * with {@code BLOCKING_NMY}), after his ground and before his picture: the speed x that the picture of the step
     * looks at is 0 after a contact with the side of a blocking object (hero.md, "18. Collisions", 28284-28285), so a
     * hero who walks into it stands. Not called while he dies, drowns or is eaten.
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    void block(Hero hero, Transformable transformable);

    /**
     * Run the fight after his moves, his ground and his picture, points 7 to 11 of "Each frame": the damage of the
     * ground, the contacts with the enemies that hurt, the test of the stroke of the last step and the advance of the
     * stroke. Not called while he dies, drowns or is eaten.
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    void strike(Hero hero, Transformable transformable);
}
