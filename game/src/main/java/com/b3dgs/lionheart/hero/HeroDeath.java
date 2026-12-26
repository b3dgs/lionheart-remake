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

import com.b3dgs.lionengine.traits.Movable;

/**
 * The death of a hero: the flight and the freeze of a death by a hit (docs/reference/specs/hero-fight.md, "Dying by a
 * hit") and the drowning (hero.md, "3. Eaten or drowned").
 */
final class HeroDeath
{
    /** Value of the counter of the drowning that ends it (hero.md, "3. Eaten or drowned": 50). */
    static final int DROWNED = 50;
    /** Steps of the death, {@code dead} at its start (hero-fight.md, "Damage and death": 75). */
    static final int DEATH_STEPS = 75;
    /** Below this number of steps of the death left he is frozen (hero-fight.md, "Damage and death": 50). */
    static final int DEATH_FREEZE = 50;
    /** Steps of the death left from which the second picture shows (hero-fight.md, "Dying by a hit": 66 to 60). */
    private static final int DEATH_SECOND = 66;
    /** Steps of the death left from which the third picture shows (hero-fight.md, "Dying by a hit": 59 to 50). */
    private static final int DEATH_THIRD = 59;
    /** Pictures of the frozen death by the steps left modulo 10 (hero-fight.md, "Dying by a hit": 49 to 1). */
    private static final int[] DEATH_FROZEN =
    {
        105, 105, 106, 106, 107, 107, 106, 106, 105, 105
    };
    /** First picture of the drowning (hero.md, "3. Eaten or drowned": 103). */
    private static final int DROWN_FIRST = 103;
    /** Counter of the drowning from which the second picture shows (hero.md, "3. Eaten or drowned": 10). */
    private static final int DROWN_SECOND = 10;
    /** Counter of the drowning from which the third picture shows (hero.md, "3. Eaten or drowned": 20). */
    private static final int DROWN_THIRD = 20;
    /** Tables of the moves. */
    private final Moves moves;

    /**
     * Create the death.
     * 
     * @param moves The tables of the moves.
     */
    HeroDeath(Moves moves)
    {
        super();

        this.moves = moves;
    }

    /**
     * A step of the death (hero-fight.md, "Dying by a hit"): the stick released, the stroke counter still counted, 25
     * steps of flight with the speeds of the hit, the air brake and the gravity, through the ground and the walls (his
     * box is a trigger: the collision does not stop him), then frozen. He looks right. When the steps are over the
     * stage must restart; a hero out of the play keeps the pictures of the freeze ({@link Hero#setOut(boolean)}).
     * 
     * @param hero The hero.
     * @param movable His velocity.
     * @param fight The fight, which still counts the stroke.
     */
    void die(Hero hero, Movable movable, HeroFight fight)
    {
        hero.hurt.dead--;
        if (hero.hurt.out && hero.hurt.dead == 0)
        {
            hero.hurt.dead = DEATH_FROZEN.length;
        }
        hero.stick.reset();
        hero.stick.released = true;
        hero.hurt.freeze = hero.hurt.dead < DEATH_FREEZE;
        hero.hurt.reallyDead = hero.hurt.dead == 0;
        fight.count(hero);
        hero.right = true;
        if (hero.hurt.freeze)
        {
            movable.setVelocity(0.0, 0.0);
        }
        else
        {
            final double brake = moves.accelerations.frictionAir;
            if (hero.speedX > 0.0)
            {
                hero.speedX = Math.max(0.0, hero.speedX - brake);
            }
            else
            {
                hero.speedX = Math.min(0.0, hero.speedX + brake);
            }
            movable.setVelocity(hero.speedX, hero.speedY);
            hero.speedY = Math.max(-moves.accelerations.fastestFall, hero.speedY - moves.accelerations.gravity);
        }
        if (hero.hurt.dead > 0)
        {
            hero.picture = getDeathPicture(hero.hurt.dead);
        }
    }

    /**
     * Get the picture of the death (hero-fight.md, "Dying by a hit").
     * 
     * @param dead The steps of the death left, after the decrease, 1 to 74.
     * @return The picture.
     */
    static int getDeathPicture(int dead)
    {
        final int picture;
        if (dead > DEATH_SECOND)
        {
            picture = HeroSystem.PICTURE_HIT;
        }
        else if (dead > DEATH_THIRD)
        {
            picture = HeroSystem.PICTURE_HIT + 1;
        }
        else if (dead >= DEATH_FREEZE)
        {
            picture = HeroSystem.PICTURE_HIT + 2;
        }
        else
        {
            picture = DEATH_FROZEN[dead % DEATH_FROZEN.length];
        }
        return picture;
    }

    /**
     * Drown (hero.md, "3. Eaten or drowned"): three pictures, then the end.
     * 
     * @param hero The hero.
     */
    static void drown(Hero hero)
    {
        hero.right = true;
        if (hero.hurt.eaten < DROWN_SECOND)
        {
            hero.picture = DROWN_FIRST;
        }
        else if (hero.hurt.eaten < DROWN_THIRD)
        {
            hero.picture = DROWN_FIRST + 1;
        }
        else
        {
            hero.picture = DROWN_FIRST + 2;
        }
        hero.hurt.pushed = 0;
        hero.hurt.eaten = Math.min(DROWNED, hero.hurt.eaten + 1);
        hero.hurt.reallyDead |= hero.hurt.eaten >= DROWNED;
    }
}
