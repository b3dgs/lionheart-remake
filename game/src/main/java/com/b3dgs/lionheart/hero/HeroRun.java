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

/**
 * Left and right (docs/reference/specs/hero.md, "Left and right"): the gain towards the limit of his ground or rope,
 * the friction towards its speed of rest, and the direction he looks to.
 */
final class HeroRun
{
    /** Picture of the first step of a slide, which keeps the direction (hero.md, "Left and right": 16). */
    private static final int PICTURE_SLIDE = 16;
    /** Tables of the moves. */
    private final Moves moves;
    /** The ropes and ledges. */
    private final HeroRopes ropes;

    /**
     * Create the run.
     * 
     * @param moves The tables of the moves.
     * @param ropes The ropes and ledges, along which he turns and swings.
     */
    HeroRun(Moves moves, HeroRopes ropes)
    {
        super();

        this.moves = moves;
        this.ropes = ropes;
    }

    /**
     * Speed of rest of the speed entry of a hero.
     * 
     * @param hero The hero.
     * @return The speed, m/s.
     */
    double rest(Hero hero)
    {
        return hero.entryHang ? moves.hangRest[hero.entry + 1] : moves.rest[hero.entry + 1];
    }

    /**
     * Left and right (hero.md, "Left and right").
     * 
     * @param hero The hero.
     */
    void horizontal(Hero hero)
    {
        final int index = hero.entry + 1;
        final double min = hero.entryHang ? moves.hangMin[index] : moves.min[index];
        final double max = hero.entryHang ? moves.hangMax[index] : moves.max[index];
        double v = hero.speedX;
        boolean limited = false;
        if (hero.stick.left)
        {
            final double a = acceleration(hero, hero.right);
            if (v >= min)
            {
                v -= a;
                limited = v <= min;
                v = Math.max(v, min);
            }
        }
        else if (hero.stick.right)
        {
            final double a = acceleration(hero, !hero.right);
            if (v <= max)
            {
                v += a;
                limited = v >= max;
                v = Math.min(v, max);
            }
        }
        if (!limited)
        {
            v = friction(hero, v);
        }
        hero.speedX = v;
        direction(hero, v);
    }

    /**
     * The gain of a step, doubled when he looks the other way, and the turn while hanging.
     * 
     * @param hero The hero.
     * @param away {@code true} if he looks away from the stick.
     * @return The gain, m/s.
     */
    private double acceleration(Hero hero, boolean away)
    {
        final double a;
        if (hero.air)
        {
            a = moves.accelerations.air;
        }
        else if (hero.kneel || hero.ledge)
        {
            a = moves.accelerations.slow;
        }
        else
        {
            a = moves.accelerations.ground;
        }
        if (away && hero.hang)
        {
            ropes.turnHanging(hero);
        }
        return away ? a * moves.accelerations.turn : a;
    }

    /**
     * Move a speed towards the speed of rest by the friction.
     * 
     * @param hero The hero.
     * @param v The speed, m/s.
     * @return The new speed, m/s.
     */
    private double friction(Hero hero, double v)
    {
        final boolean side = hero.stick.left || hero.stick.right;
        double f;
        if (hero.air)
        {
            f = moves.accelerations.frictionAir;
        }
        else
        {
            f = side ? moves.accelerations.frictionSide : moves.accelerations.frictionReleased;
        }
        if (side && hero.ground < HeroContacts.SLOPE_45)
        {
            f /= moves.accelerations.frictionSideDivisor;
        }
        final double rest = rest(hero);
        if (v > rest)
        {
            return Math.max(rest, v - f);
        }
        return Math.min(rest, v + f);
    }

    /**
     * The direction follows the speed (hero.md, "Left and right", point 5).
     * 
     * @param hero The hero.
     * @param v The new speed.
     */
    private static void direction(Hero hero, double v)
    {
        if (hero.hurt.pushedFlag || hero.picture == PICTURE_SLIDE)
        {
            return;
        }
        if (Double.compare(v, 0.0) == 0)
        {
            if (hero.hang)
            {
                HeroRopes.initiateSwinging(hero);
            }
        }
        else
        {
            hero.right = v > 0.0;
        }
    }
}
