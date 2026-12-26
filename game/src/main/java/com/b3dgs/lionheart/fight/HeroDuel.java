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

import java.util.Arrays;

import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.hero.Hero;

/**
 * The strokes of the heroes on each other (docs/remake/versus.md, "Fight"), off until {@link #setOn(boolean)}: the
 * zone of a stroke that meets the body of another hero hurts him as the touch of an enemy, one heart, the throw away
 * from the striker and the time without a new hit.
 * 
 * <p>
 * Every zone of the step is compared with every body before any hero is hurt, once all of them have moved: the order
 * of the players gives nothing, and two heroes who strike each other in one step are both hurt, or both die.
 */
final class HeroDuel
{
    /** No player. */
    private static final int NONE = -1;

    /** The play. */
    private final Simulation simulation;
    /** The heroes. */
    private final TraitStorage<Hero> heroes;
    /** The fight of each player. */
    private final Fighter[] fighters;
    /** The body of the heroes. */
    private final HeroBodies body;
    /** The hits the heroes take. */
    private final HeroWounds wounds;
    /** The player who hits each player in this step, {@link #NONE} for none. */
    private final int[] strikers;
    /** The strokes hurt the heroes. */
    private boolean on;

    /**
     * Create the strokes between the heroes, off.
     * 
     * @param simulation The play.
     * @param heroes The heroes.
     * @param fighters The fight of each player.
     * @param body The body of the heroes.
     * @param wounds The hits the heroes take.
     */
    HeroDuel(Simulation simulation,
             TraitStorage<Hero> heroes,
             Fighter[] fighters,
             HeroBodies body,
             HeroWounds wounds)
    {
        super();

        this.simulation = simulation;
        this.heroes = heroes;
        this.fighters = fighters;
        this.body = body;
        this.wounds = wounds;
        strikers = new int[fighters.length];
    }

    /**
     * Set whether the strokes hurt the other heroes.
     * 
     * @param on {@code true} to hurt them.
     */
    void setOn(boolean on)
    {
        this.on = on;
    }

    /**
     * Give the hits of the strokes of this step, after the moves of every hero.
     */
    void step()
    {
        if (!on)
        {
            return;
        }
        Arrays.fill(strikers, NONE);
        for (int player = 0; player < fighters.length; player++)
        {
            strikers[player] = findStriker(player);
        }
        for (int player = 0; player < fighters.length; player++)
        {
            if (strikers[player] != NONE)
            {
                hit(player, strikers[player]);
            }
        }
    }

    /**
     * Find who hits a player in this step.
     * 
     * @param player The index of the player.
     * @return The index of the first player whose stroke meets his body, {@link #NONE} for none or if nothing can hurt
     *         him.
     */
    private int findStriker(int player)
    {
        final Hero hero = getHero(player);
        if (hero == null || !isOpen(hero))
        {
            return NONE;
        }
        int found = NONE;
        for (int other = 0; other < fighters.length && found == NONE; other++)
        {
            final Hero striker = other == player ? null : getHero(other);
            if (striker != null && isAlive(striker) && meets(fighters[other], simulation.getHero(player)))
            {
                found = other;
            }
        }
        return found;
    }

    /**
     * Tell whether a hit hurts a hero.
     * 
     * @param hero The hero.
     * @return {@code true} if he is alive, not in the time without a new hit, nor protected by the end of the fight.
     */
    private static boolean isOpen(Hero hero)
    {
        return isAlive(hero) && hero.getPushed() == 0 && !hero.isProtected();
    }

    /**
     * Tell whether a hero is alive.
     * 
     * @param hero The hero.
     * @return {@code true} if he is not dying, nor dead, nor eaten.
     */
    private static boolean isAlive(Hero hero)
    {
        return !hero.isDying() && !hero.isReallyDead() && !hero.isEaten();
    }

    /**
     * Tell whether the stroke of a player meets the body of a hero (hero-fight.md, "A stroke hits").
     * 
     * @param fighter The fight of the striker.
     * @param id The object of the hero.
     * @return {@code true} if a zone of this step meets him.
     */
    private boolean meets(Fighter fighter, long id)
    {
        final boolean across = fighter.zoneRight >= body.getLeft(id) && fighter.zoneLeft <= body.getRight(id);
        return fighter.pending
               && across
               && fighter.zoneBottom < body.getTop(id)
               && fighter.zoneTop > body.getBottom(id);
    }

    /**
     * Hit a player: he is hurt and thrown away from the striker, whose downward stroke bounces.
     * 
     * @param player The index of the player.
     * @param by The index of the striker.
     */
    private void hit(int player, int by)
    {
        final Hero striker = getHero(by);
        final long id = simulation.getHero(player);
        final long source = simulation.getHero(by);
        final Transformable place = simulation.getTransformables().get(id);
        final double from = simulation.getTransformables().get(source).getX();
        final int side = Double.compare(place.getX(), from);
        wounds.struck(getHero(player), place, fighters[player], side > 0 || side == 0 && striker.isRight(), source);
        StrokeRoutines.bounce(striker, fighters[by]);
    }

    /**
     * Get the hero of a player.
     * 
     * @param player The index of the player.
     * @return The hero, {@code null} for none.
     */
    private Hero getHero(int player)
    {
        final long id = simulation.getHero(player);
        return id == World.NO_OBJECT || !heroes.has(id) ? null : heroes.get(id);
    }
}
