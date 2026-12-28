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
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.HeroBody;
import com.b3dgs.lionheart.actor.HeroSight;
import com.b3dgs.lionheart.actor.Meals;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;

/**
 * The fight of a play (docs/reference/specs/hero-fight.md): the strokes of the heroes, the hits they give to the
 * actors and take from them and from the ground, their deaths. Created once per play by the scene, after the heroes
 * and the actors: it gives its rules to the moves of the heroes ({@link Heroes#setFight}) and adds, at
 * {@link Slots#FIGHT}, the end of the drowning and of the eaters. It gives the actors the body of the heroes and their
 * look ({@link HeroSight}). The hit points, the lives and the sword are those of {@link Simulation#getStock(int)}.
 * 
 * <p>
 * The stage restarts a player whose hero {@link #isRestartWanted(int) wants it}: it puts the hero at the restart
 * place, then calls {@link #restart(int)}.
 */
public final class Fights
{
    /** The play. */
    private final Simulation simulation;
    /** The heroes. */
    private final TraitStorage<Hero> heroes;
    /** The actors, {@code null} for none. */
    private final Actors actors;
    /** The fight of each player. */
    private final Fighter[] fighters;
    /** The rules. */
    private final FightRules rules;
    /** The body of the heroes, the one of the specs. */
    private final HeroBodies body;
    /** The strokes of the heroes on each other. */
    private final HeroDuel duel;

    /**
     * Create the fight of a play.
     * 
     * @param simulation The play.
     * @param heroes The heroes of the play.
     * @param strokes The tables of the strokes.
     * @param actors The actors of the play, {@code null} for none.
     */
    public Fights(Simulation simulation, Heroes heroes, Strokes strokes, Actors actors)
    {
        super();

        this.simulation = simulation;
        this.heroes = heroes.getStorage();
        this.actors = actors;
        fighters = new Fighter[simulation.getPlayerCount()];
        for (int player = 0; player < fighters.length; player++)
        {
            fighters[player] = new Fighter(simulation.getStock(player));
        }
        body = new HeroBodies(this.heroes, simulation.getTransformables());
        rules = new FightRules(simulation, strokes, fighters, actors, body);
        duel = new HeroDuel(simulation, this.heroes, fighters, body, rules.getWounds());
        if (actors != null)
        {
            actors.setHeroBody(body);
            showHeroes();
        }
        heroes.setFight(rules);
        simulation.getWorld().addSystem(this::step, Slots.FIGHT);
    }

    /**
     * Show the heroes to the actors that look at them ({@link HeroSight}). Called again when the actors start another
     * stage ({@link Actors#startStage}).
     */
    public void showHeroes()
    {
        HeroSight.get(actors).setLook(new HeroLooks(heroes, fighters));
    }

    /**
     * Create the fight of a play with the strokes of the game, {@link StrokesFile#FILE}.
     * 
     * @param simulation The play.
     * @param resources The resources of the game.
     * @param heroes The heroes of the play.
     * @param actors The actors of the play, {@code null} for none.
     * @return The fight.
     * @throws com.b3dgs.lionengine.resources.ResourceException If the file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If the file is refused.
     */
    public static Fights load(Simulation simulation, Resources resources, Heroes heroes, Actors actors)
    {
        return new Fights(simulation, heroes, new Strokes(StrokesFile.load(resources, StrokesFile.FILE)), actors);
    }

    /**
     * Get the fight of a player.
     * 
     * @param player The index of the player.
     * @return The fight.
     */
    public Fighter get(int player)
    {
        return fighters[player];
    }

    /**
     * Get the body of the heroes, the one of the specs (collisions.md, "Contacts with the objects"): standing, kneeling
     * or hanging.
     *
     * @return The body of the heroes.
     */
    public HeroBody getHeroBody()
    {
        return body;
    }

    /**
     * Get the rules.
     * 
     * @return The rules.
     */
    FightRules getRules()
    {
        return rules;
    }

    /**
     * Set the factor of the strength of the strokes, from the difficulty ({@code strength} of its file).
     * 
     * @param factor The factor: 1 for the original rule, 0.5 halves it as in Lionhard.
     */
    public void setStrength(double factor)
    {
        rules.setFactor(factor);
    }

    /**
     * Make the strokes of the heroes hurt each other ({@link HeroDuel}), or not, as in every play where nobody asks
     * for it.
     * 
     * @param on {@code true} to hurt them.
     */
    public void setDuel(boolean on)
    {
        duel.setOn(on);
    }

    /**
     * Keep the lives at a death, or lose one again (game-loop.md, "Cheat mode": no life is lost).
     * 
     * @param kept {@code true} while the cheat mode is on.
     */
    public void setLivesKept(boolean kept)
    {
        rules.setLivesKept(kept);
    }

    /**
     * Kill the hero of a player at once, as a hit that takes his last hit point: the key D of the cheat mode
     * (game-loop.md, "Keys"). Nothing if he has no hero or dies already.
     * 
     * @param player The index of the player.
     */
    public void kill(int player)
    {
        final Hero hero = getHero(player);
        if (hero != null)
        {
            rules.kill(hero, simulation.getTransformables().get(simulation.getHero(player)));
        }
    }

    /**
     * Tell whether the stage must restart for a player: his death or drowning is over ({@code really_dead}).
     * 
     * @param player The index of the player.
     * @return {@code true} if it must restart.
     */
    public boolean isRestartWanted(int player)
    {
        final Hero hero = getHero(player);
        return hero != null && hero.isReallyDead();
    }

    /**
     * Tell whether the hero of a player is swallowed by a plant (objects-common.md, "Type 8: Mampfer", point 1:
     * {@code sprPri}): he is then drawn behind the tiles and the objects, the plant included, in front of the second
     * playfield (camera-display.md, "Layers, from front to back"). A hero who drowns is not.
     * 
     * @param player The index of the player.
     * @return {@code true} from the step the plant eats him to the restart, never for a protected hero, whom it
     *         bites without effect (requirement P11).
     */
    public boolean isSwallowed(int player)
    {
        final Hero hero = getHero(player);
        return actors != null && hero != null && hero.isEaten() && Meals.get(actors).getPlant(player) != Meals.NO_PLANT;
    }

    /**
     * Restart a player (hero-fight.md, "State"): the hit points at the hearts, the hero alive, not pushed, not eaten,
     * released by the plant that ate him. The stroke counter and the stroke are kept, as in the original; the place of
     * the hero is the stage's.
     * 
     * @param player The index of the player.
     */
    public void restart(int player)
    {
        final Stock stock = fighters[player].stock;
        stock.setHitPoints(stock.getHearts());
        fighters[player].lifeLost = false;
        fighters[player].trail = false;
        final Hero hero = getHero(player);
        if (hero != null)
        {
            hero.restart();
        }
        if (actors != null)
        {
            Meals.get(actors).release(player);
        }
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
        if (id == World.NO_OBJECT || !heroes.has(id))
        {
            return null;
        }
        return heroes.get(id);
    }

    /**
     * The step of the fight after the contacts: the strokes of the heroes on each other, then (hero-fight.md, "Water
     * and eaters") a hero eaten by a plant starts to sink, a hero at the end of the drowning dies (no second life if he
     * was dying). A protected hero is not eaten; if he was dying at the victory, the life of this death is given back
     * (requirement P11): he restarts, the victory goes on.
     * 
     * @param stepSeconds The duration of the step, seconds.
     */
    private void step(double stepSeconds)
    {
        duel.step();
        for (int player = 0; player < fighters.length; player++)
        {
            final Hero hero = getHero(player);
            if (hero != null)
            {
                if (hero.isProtected() && fighters[player].lifeLost)
                {
                    final Stock stock = fighters[player].stock;
                    stock.setLives(stock.getLives() + 1);
                    fighters[player].lifeLost = false;
                }
                if (actors != null && !hero.isProtected() && !hero.isEaten()
                    && Meals.get(actors).getPlant(player) != Meals.NO_PLANT)
                {
                    hero.startEaten();
                }
                if (hero.isDrowned())
                {
                    rules.kill(hero, simulation.getTransformables().get(simulation.getHero(player)));
                }
            }
        }
    }
}
