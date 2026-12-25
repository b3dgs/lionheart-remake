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

import com.b3dgs.lionengine.traits.Jumpable;
import com.b3dgs.lionheart.core.Scale;

/**
 * Up (docs/reference/specs/hero.md, "Up"): the jump and its boost, the assisted jump (requirement P4), and the climb
 * asked from a rope or a ledge.
 */
final class HeroJumps
{
    /** Divisor of the speed of an object added to a jump from it: a quarter (hero.md, "Up", "Jump"). */
    private static final double PLATFORM_JUMP = 4.0;
    /**
     * Steps of the assisted jump after a walk off an edge and before a landing, the windows of the engine (requirement
     * P4).
     */
    static final int ASSIST_STEPS = (int) Scale.toSteps(Jumpable.DEFAULT_COYOTE_TIME);
    /** Picture of a jump (hero.md, "Up": 12). */
    static final int PICTURE_JUMP = 12;
    /** Picture of the rise (hero.md, "Up": 13). */
    static final int PICTURE_RISE = 13;
    /** A boost this small is gone, m/s: a tolerance of the remake. */
    private static final double EPSILON = 1.0E-9;
    /** Tables of the moves. */
    private final Moves moves;

    /**
     * Create the jumps.
     * 
     * @param moves The tables of the moves.
     */
    HeroJumps(Moves moves)
    {
        super();

        this.moves = moves;
    }

    /**
     * Up (hero.md, "Up"): climb, boost or jump.
     * 
     * @param hero The hero.
     * @param rest The speed of rest of his speed entry, m/s.
     */
    void up(Hero hero, double rest)
    {
        hero.assist.coyote = Math.max(0, hero.assist.coyote - 1);
        hero.assist.buffer = Math.max(0, hero.assist.buffer - 1);
        if (!hero.stick.up)
        {
            released(hero, rest);
        }
        else if (hero.hang)
        {
            HeroRopes.climbUp(hero, rest);
        }
        else if (hero.air)
        {
            inAir(hero, rest);
        }
        else if (hero.jumpPower < 0.0 && !hero.climb)
        {
            jump(hero, rest);
        }
    }

    /**
     * Up is released: the next jump is allowed. A jump asked in the air with the assisted jump is made at the landing.
     * 
     * @param hero The hero.
     * @param rest The speed of rest of his speed entry, m/s.
     */
    private void released(Hero hero, double rest)
    {
        hero.jumpPower = Hero.JUMP_ALLOWED;
        if (hero.air && !hero.hurt.pushedFlag)
        {
            hero.picture = PICTURE_RISE;
        }
        if (!hero.air && !hero.climb && !hero.hang && hero.assist.buffer > 0)
        {
            jump(hero, rest);
        }
    }

    /**
     * Up in the air: the boost, or with the assisted jump, a late jump or a jump asked before the landing.
     * 
     * @param hero The hero.
     * @param rest The speed of rest of his speed entry, m/s.
     */
    private void inAir(Hero hero, double rest)
    {
        if (hero.assist.enabled && hero.jumpPower < 0.0)
        {
            if (hero.assist.coyote > 0)
            {
                jump(hero, rest);
                return;
            }
            hero.assist.buffer = ASSIST_STEPS;
        }
        boost(hero);
    }

    /**
     * The boost of a jump (hero.md, "Up", "Boost").
     * 
     * @param hero The hero.
     */
    private void boost(Hero hero)
    {
        if (hero.jumpPower > 0.0)
        {
            hero.jumpPower -= moves.jump.boostLoss;
            if (hero.jumpPower <= EPSILON)
            {
                hero.jumpPower = 0.0;
            }
            else
            {
                hero.speedY += hero.jumpPower;
            }
            if (hero.jumpPower <= moves.jump.boostPicture + EPSILON)
            {
                rise(hero);
            }
        }
    }

    /**
     * Show the rise, unless pushed.
     * 
     * @param hero The hero.
     */
    private static void rise(Hero hero)
    {
        if (!hero.hurt.pushedFlag)
        {
            hero.picture = PICTURE_RISE;
        }
    }

    /**
     * Jump (hero.md, "Up", "Jump"): from an object with a quarter of its speed, from a 60 degree slope down the slope.
     * 
     * @param hero The hero.
     * @param rest The speed of rest of his speed entry, m/s.
     */
    private void jump(Hero hero, double rest)
    {
        hero.air = true;
        hero.wobble = false;
        hero.onRope = false;
        hero.ledge = false;
        hero.speedY = moves.jump.speed;
        hero.picture = PICTURE_JUMP;
        hero.jumpPower = hero.counters.flying ? moves.jump.boostFlying : moves.jump.boost;
        hero.assist.coyote = 0;
        hero.assist.buffer = 0;
        if (hero.ground < 0)
        {
            hero.speedX += hero.step.platformX / PLATFORM_JUMP;
            hero.speedY += hero.step.platformY / PLATFORM_JUMP;
        }
        else if (hero.ground >= HeroContacts.STEEP)
        {
            hero.jumpPower = moves.jump.boostSteep;
            hero.speedX = rest < 0.0 ? -moves.jump.speedSteep : moves.jump.speedSteep;
        }
    }
}
