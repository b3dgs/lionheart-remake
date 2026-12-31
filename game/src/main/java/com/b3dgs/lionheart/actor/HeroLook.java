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
 * What the actors see of a hero beyond his place (docs/reference/specs/objects-swamp-tower.md, "Type 41: hooded
 * fighter", "Walk (0)" and "Defence"; bosses.md, "Boss 7: the demon"): his direction, his attack, his flicker after a
 * hurt and whether he kneels. The actors do not reach the hero package: the play gives this look ({@link HeroSight});
 * without it they see no attack, no flicker and no kneeling.
 */
public interface HeroLook
{
    /** The look of a play that gives none: no attack, no flicker, looking to the right. */
    HeroLook NONE = new HeroLook()
    {
        @Override
        public boolean isFacingRight(long hero)
        {
            return true;
        }

        @Override
        public int getFightType(long hero)
        {
            return 0;
        }

        @Override
        public boolean isPushed(long hero)
        {
            return false;
        }
    };

    /** The {@code fightType} of the leg sweep. */
    int LEG_SWEEP = 16;

    /**
     * Tell if a hero looks to the right.
     *
     * @param hero The hero.
     * @return {@code true} if he looks to the right.
     */
    boolean isFacingRight(long hero);

    /**
     * Get the attack of a hero ({@code fightType}).
     *
     * @param hero The hero.
     * @return The attack running, 0 for none, {@link #LEG_SWEEP} for the leg sweep.
     */
    int getFightType(long hero);

    /**
     * Get the strength of the last hitting step of a hero ({@code currHitStrength}), as the objects read it in the step
     * after the hit test (collisions.md, "Each frame"; bosses.md, "Boss 7: the demon").
     *
     * @param hero The hero.
     * @return The strength, 0 when the look does not know it: the object then takes the one given with the hit.
     */
    default int getStrength(long hero)
    {
        return 0;
    }

    /**
     * Tell if a hero flickers after a hurt ({@code pushed}).
     *
     * @param hero The hero.
     * @return {@code true} if he flickers.
     */
    boolean isPushed(long hero);

    /**
     * Tell if a hero kneels, read by the swinging platforms he stands on.
     *
     * @param hero The hero.
     * @return {@code true} if he kneels.
     */
    default boolean isKneeling(long hero)
    {
        return false;
    }

    /**
     * Tell if a hero reaches a checkpoint by its column: he neither dies (collisions.md, "Edge cases", 8) nor flies by
     * the mouse of the cheat mode.
     *
     * @param hero The hero.
     * @return {@code true} if he can.
     */
    default boolean isReaching(long hero)
    {
        return true;
    }
}
