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
package com.b3dgs.lionheart.fight;

import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionheart.actor.HeroLook;
import com.b3dgs.lionheart.hero.Hero;

/**
 * What the actors see of the heroes (docs/reference/specs/objects-swamp-tower.md, "Type 41: hooded fighter", "Walk
 * (0)" and "Defence"): the direction of the hero in this step, his stroke as {@code fightType} (the number of the
 * stroke x 4, the leg sweep 16, hero-fight.md "State"), his flicker after a hurt ({@code pushed} not 0) and his
 * kneeling.
 */
final class HeroLooks implements HeroLook
{
    /** {@code fightType} is the number of the stroke times this (hero-fight.md, "State"). */
    static final int FIGHT_TYPE = 4;

    /** The heroes. */
    private final TraitStorage<Hero> heroes;
    /** The fight of each player. */
    private final Fighter[] fighters;

    /**
     * Create the look of the heroes.
     * 
     * @param heroes The heroes.
     * @param fighters The fight of each player.
     */
    HeroLooks(TraitStorage<Hero> heroes, Fighter[] fighters)
    {
        super();

        this.heroes = heroes;
        this.fighters = fighters;
    }

    @Override
    public boolean isFacingRight(long hero)
    {
        return !heroes.has(hero) || heroes.get(hero).isRight();
    }

    @Override
    public int getFightType(long hero)
    {
        if (!heroes.has(hero))
        {
            return 0;
        }
        final int player = heroes.get(hero).getPlayer();
        return player >= 0 && player < fighters.length ? fighters[player].getType() * FIGHT_TYPE : 0;
    }

    @Override
    public int getStrength(long hero)
    {
        if (!heroes.has(hero))
        {
            return 0;
        }
        final int player = heroes.get(hero).getPlayer();
        return player >= 0 && player < fighters.length ? fighters[player].getStrength() : 0;
    }

    @Override
    public boolean isPushed(long hero)
    {
        return heroes.has(hero) && heroes.get(hero).getPushed() > 0;
    }

    @Override
    public boolean isKneeling(long hero)
    {
        return heroes.has(hero) && heroes.get(hero).isKneeling();
    }

    @Override
    public boolean isReaching(long hero)
    {
        return !heroes.has(hero)
               || !heroes.get(hero).isDying()
                  && !heroes.get(hero).isReallyDead()
                  && !heroes.get(hero).getSteed().isCheatFlight();
    }
}
