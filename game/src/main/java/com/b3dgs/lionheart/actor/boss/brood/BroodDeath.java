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
package com.b3dgs.lionheart.actor.boss.brood;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.BossRandom;
import com.b3dgs.lionheart.core.OriginalRandom;

/**
 * The death of the boss of the swamp (docs/reference/specs/bosses.md, "Death of boss 1"): it sinks, an explosion every
 * 4 steps for 139 steps, then every 32 steps.
 */
final class BroodDeath
{
    /** Delay of the death, steps. */
    private static final int DEATH_DELAY = 20140;
    /** Delay above which the explosions are fast. */
    private static final int DEATH_FAST = 20000;
    /** Period of the fast explosions, steps. */
    private static final int DEATH_FAST_PERIOD = 4;
    /** Period of the slow explosions, steps. */
    private static final int DEATH_SLOW_PERIOD = 32;
    /** Explosion left of the boss, pixels. */
    private static final int EXPLOSION_X = -70;
    /** Explosion under the top of the boss, pixels. */
    private static final int EXPLOSION_Y = -20;
    /** Mask of the random shift in x. */
    private static final int EXPLOSION_SHIFT_X = 255;
    /** Shift in x from which it is made smaller. */
    private static final int EXPLOSION_LIMIT = 200;
    /** Mask of the small shift in x. */
    private static final int EXPLOSION_SHIFT_SMALL = 127;
    /** Mask of the random shift in y. */
    private static final int EXPLOSION_SHIFT_Y = 63;

    /** Delay of the death. */
    private int delay;

    /**
     * Create the death, not started.
     */
    BroodDeath()
    {
        super();
    }

    /**
     * Start the death.
     */
    void start()
    {
        delay = DEATH_DELAY;
    }

    /**
     * The death: it sinks, an explosion every 4 steps for 139 steps, then every 32 steps, each with the effect
     * {@value BroodBoss#SOUND_LAND} asked whether seen or not (audio.md effects table): heard even before the new
     * explosion is visible.
     * 
     * @param actors The actors of the play.
     * @param actor The trait of the boss.
     * @param x The x of the boss, pixels.
     * @param y The y of the boss, pixels.
     */
    void step(Actors actors, Actor actor, int x, int y)
    {
        delay--;
        final boolean fast = delay > DEATH_FAST && delay % DEATH_FAST_PERIOD == 0;
        final boolean slow = delay <= DEATH_FAST && delay % DEATH_SLOW_PERIOD == 0;
        if (fast || slow)
        {
            final OriginalRandom random = BossRandom.get(actors);
            final int first = random.next();
            final boolean big = (first & 1) != 0;
            int shiftX = first & EXPLOSION_SHIFT_X;
            if (shiftX >= EXPLOSION_LIMIT)
            {
                shiftX &= EXPLOSION_SHIFT_SMALL;
            }
            final int shiftY = random.next() & EXPLOSION_SHIFT_Y;
            final int explosionX = x + EXPLOSION_X + shiftX;
            final int explosionY = y + EXPLOSION_Y + shiftY;
            final long explosion = Brood.create(actors,
                                                BossPart.get(actors).getKind(actor, BroodBoss.EXPLOSION),
                                                explosionX,
                                                explosionY,
                                                true);
            if (explosion != World.NO_OBJECT)
            {
                RisingExplosion.setSize(actors.get(explosion), big);
                actors.soundAlways(explosion, BroodBoss.SOUND_LAND);
            }
            BroodColours.get(actors).setPlace(BroodColours.EXPLOSION, explosionX, explosionY);
        }
    }
}
