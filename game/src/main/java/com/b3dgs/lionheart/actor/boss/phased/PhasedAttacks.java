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
package com.b3dgs.lionheart.actor.boss.phased;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.ShotParams;
import com.b3dgs.lionheart.actor.boss.BossRandom;

/**
 * The attacks of the demon of boss 7 (docs/reference/specs/bosses.md, "Boss 7: the demon"): the platforms and homing
 * shots of its state 8, the balls of its state 10. It counts what was thrown.
 */
final class PhasedAttacks
{
    /** Effect of a platform. */
    static final int SOUND_PLATFORM = 69;
    /** Effect of a homing shot. */
    static final int SOUND_SHOT = 70;
    /** Steps of the platforms. */
    static final int[] PLATFORM_STEPS =
    {
        1, 12, 23
    };
    /** Goals of the platforms from their place, pixels aside and down. */
    static final int[][] PLATFORM_GOALS =
    {
        {
            50, 80
        },
        {
            110, 38
        },
        {
            70, -8
        }
    };
    /** Place of a platform from x, pixels. */
    static final int PLATFORM_X = 20;
    /** Line of a platform, pixels from the top of the map. */
    static final int PLATFORM_Y = 309;
    /** Steps of the homing shots. */
    static final int[] SHOT_STEPS =
    {
        34, 235, 436
    };
    /** Step of the end of the attack of the platforms. */
    static final int PLATFORMS_END = 637;
    /** Place of a homing shot from x, pixels. */
    static final int SHOT_X = 30;
    /** First speed of a homing shot, 16.16 pixels per step upwards: 2 down. */
    static final int SHOT_SPEED = -2 * ActorUnits.ONE;
    /** Homing strength of a shot. */
    static final int HOMING = 5;
    /** Highest speed of a shot, hundredths. */
    static final int LIMIT = 100;
    /** Balls of an attack. */
    static final int BALL_COUNT = 17;
    /** Steps between two balls. */
    static final int BALL_RATE = 13;
    /** Step of the end of the attack of the balls. */
    static final int BALLS_END = 248;
    /** Place of a ball from x, pixels. */
    static final int BALL_X = 22;
    /** Place of a ball from y, pixels. */
    static final int BALL_Y = -8;

    /** Platforms thrown. */
    private int platformCount;
    /** Homing shots. */
    private int shots;
    /** Balls thrown. */
    private int ballCount;

    /**
     * Create the attacks.
     */
    PhasedAttacks()
    {
        super();
    }

    /**
     * State 8: platforms at the steps 1, 12 and 23, homing shots at the steps 34, 235 and 436.
     * 
     * @param actors The actors of the play.
     * @param id The demon.
     * @param actor Its trait.
     * @param steps The steps in the state.
     * @param x Its left, pixels.
     * @param y Its top, pixels from the top of the map.
     * @param walkedRight {@code true} when its last walk went right.
     */
    void platforms(Actors actors, long id, Actor actor, int steps, double x, double y, boolean walkedRight)
    {
        for (int i = 0; i < PLATFORM_STEPS.length; i++)
        {
            if (steps == PLATFORM_STEPS[i])
            {
                throwPlatform(actors, id, actor, x, i, walkedRight);
            }
        }
        for (final int step : SHOT_STEPS)
        {
            if (steps == step)
            {
                shoot(actors, id, actor, x, y);
            }
        }
    }

    /**
     * Throw a platform from {@code x + 20}, 309, to its goal, on the left after a walk to the right.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param x The left of the demon, pixels.
     * @param index The platform, 0 to 2.
     * @param walkedRight {@code true} when its last walk went right.
     */
    private void throwPlatform(Actors actors, long id, Actor actor, double x, int index, boolean walkedRight)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, PhasedBoss.PLATFORM_ENEMY);
        if (kind != null)
        {
            final int aside = walkedRight ? -PLATFORM_GOALS[index][0] : PLATFORM_GOALS[index][0];
            final int down = PLATFORM_GOALS[index][1];
            MapUnits.launch(actors, kind, x + PLATFORM_X, PLATFORM_Y, Placed.LARGE_WINDOW, aside, down);
            actors.sound(id, SOUND_PLATFORM);
            platformCount++;
        }
    }

    /**
     * Shoot a homing shot of type 19 at {@code x + 30}, y without the offset: 2 pixels down first, homing 5, limit 1
     * pixel per step, destroyed by a hit.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param x The left of the demon, pixels.
     * @param y Its top, pixels from the top of the map.
     */
    private void shoot(Actors actors, long id, Actor actor, double x, double y)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, PhasedBoss.SHOT_ENEMY);
        if (kind != null)
        {
            MapUnits.launch(actors,
                         kind,
                         x + SHOT_X,
                         y,
                         Placed.LARGE_WINDOW | ShotParams.DESTRUCTIBLE,
                         ShotParams.of(0, SHOT_SPEED, HOMING, LIMIT));
            actors.sound(id, SOUND_SHOT);
            shots++;
        }
    }

    /**
     * State 10: a ball at the steps 1, 14, 27 and so on, 17 of them.
     * 
     * @param actors The actors of the play.
     * @param actor The trait of the demon.
     * @param steps The steps in the state.
     * @param x Its left, pixels.
     * @param y Its top, pixels from the top of the map.
     */
    void balls(Actors actors, Actor actor, int steps, double x, double y)
    {
        if ((steps - 1) % BALL_RATE == 0 && (steps - 1) / BALL_RATE < BALL_COUNT)
        {
            final ActorKind kind = ActorUnits.getKind(actors, actor, PhasedBoss.BALL_ENEMY);
            final int speedX = PhasedBalls.getSpeed(BossRandom.get(actors).next());
            if (kind != null)
            {
                MapUnits.launch(actors, kind, x + BALL_X, y + BALL_Y, Placed.LARGE_WINDOW, speedX);
                ballCount++;
            }
        }
    }

    /**
     * Get the platforms thrown.
     *
     * @return The count.
     */
    int getPlatforms()
    {
        return platformCount;
    }

    /**
     * Get the homing shots.
     *
     * @return The count.
     */
    int getShots()
    {
        return shots;
    }

    /**
     * Get the balls thrown.
     *
     * @return The count.
     */
    int getBalls()
    {
        return ballCount;
    }
}
