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

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;

/**
 * The hits the heroes take (docs/reference/specs/hero-fight.md, "Sources of damage", "What a hit does" and "Death"):
 * from the damaging and deadly ground, from the lava, from the enemies that touch them and from the strokes of the
 * other heroes ({@link HeroDuel}), and their deaths.
 */
final class HeroWounds
{
    /** Effect of a hit received (hero-fight.md, "What a hit does", point 3: 1). */
    static final int SOUND_HURT = 1;
    /** Effect of the death (hero-fight.md, "Death": 13). */
    static final int SOUND_DEATH = 13;
    /** Steps of invincibility after a hit (hero-fight.md, "Damage and death": 135). */
    private static final int PUSHED = 135;
    /** Hearts lost per hit, whatever the source (hero-fight.md, "Damage and death": 1). */
    private static final int HEARTS_PER_HIT = 1;
    /** Rise of a hero thrown back by an enemy, m/s (hero-fight.md, "Sources of damage": 6). */
    private static final double THROW_UP = Scale.toSpeed(6.0);
    /** Speed away from the enemy, m/s (hero-fight.md, "Sources of damage": 2). */
    private static final double THROW_AWAY = Scale.toSpeed(2.0);
    /** Speed away from the enemy while hanging, m/s (hero-fight.md, "Sources of damage": 2.5). */
    private static final double THROW_HANGING = Scale.toSpeed(2.5);
    /** Rise of the feet when thrown back, m (hero-fight.md, "Sources of damage": {@code heroY} - 1). */
    private static final double THROW_LIFT = Scale.toMeters(1.0);
    /** Rise of a hero hurt by an enemy with {@code DAMAGING_ONLY}, m/s (hero-fight.md, "Sources of damage": 3). */
    private static final double THROW_UP_ONLY = Scale.toSpeed(3.0);
    /**
     * Rise of the feet when hurt by an enemy with {@code DAMAGING_ONLY}, m (hero-fight.md, "Sources of damage": {@code
     * heroY} - 2).
     */
    private static final double THROW_LIFT_ONLY = Scale.toMeters(2.0);
    /** The play. */
    private final Simulation simulation;
    /** The fight of each player. */
    private final Fighter[] fighters;
    /** The actors, {@code null} for none. */
    private final Actors actors;
    /** The body of the heroes for the contacts. */
    private final HeroBodies body;
    /** No life is lost at a death: the cheat mode (game-loop.md, "Cheat mode"). */
    private boolean livesKept;

    /**
     * Create the hits taken.
     * 
     * @param simulation The play.
     * @param fighters The fight of each player.
     * @param actors The actors, {@code null} for none.
     * @param body The body of the heroes for the contacts.
     */
    HeroWounds(Simulation simulation, Fighter[] fighters, Actors actors, HeroBodies body)
    {
        super();

        this.simulation = simulation;
        this.fighters = fighters;
        this.actors = actors;
        this.body = body;
    }

    /**
     * Keep the lives at a death, or lose one again.
     * 
     * @param kept {@code true} in the cheat mode: no life is lost (game-loop.md, "Cheat mode").
     */
    void setLivesKept(boolean kept)
    {
        livesKept = kept;
    }

    /**
     * Start the death of a hero (hero-fight.md, "Death"): a life lost, unless the cheat mode keeps
     * them, the sound 13 unless he is eaten or drowns. Nothing if he dies already or is protected (requirement P11).
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    void kill(Hero hero, Transformable transformable)
    {
        if (!hero.isProtected() && hero.die(transformable))
        {
            final Fighter fighter = fighters[hero.getPlayer()];
            if (!livesKept)
            {
                fighter.stock.setLives(fighter.stock.getLives() - 1);
                fighter.lifeLost = true;
            }
            if (!hero.isEaten())
            {
                simulation.getEvents().heroSound(hero.getPlayer(),
                                                 SOUND_DEATH,
                                                 transformable.getX(),
                                                 transformable.getY());
            }
        }
    }

    /**
     * The damaging and deadly ground found under him in this step ("Sources of damage", "Death"): the throw is done by
     * his moves; deadly ground kills whatever the invincibility, but not again in the last step of a death.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param id His object.
     */
    void ground(Hero hero, Transformable transformable, long id)
    {
        final int hazard = hero.getHazard();
        if ((hazard & Marks.DEADLY) != 0)
        {
            if (!hero.isReallyDead())
            {
                kill(hero, transformable);
            }
        }
        else if ((hazard & Marks.DAMAGING) != 0)
        {
            hurt(hero, transformable, id, World.NO_OBJECT);
        }
        else if (isInLava(hero, transformable))
        {
            hero.stopClimb();
            hero.throwBack(transformable, hero.getSpeedX(), THROW_UP_ONLY, THROW_LIFT_ONLY);
            hurt(hero, transformable, id, World.NO_OBJECT);
        }
    }

    /**
     * Tell whether a hero is in the lava (hero.md, "4. Water and lava"; hero-fight.md, "Sources of damage": lava of
     * 7_2): not hurt, his feet 20 pixels or more under the line of the lava ({@code heroY - 20
     * >= realWaterLine}). He is then thrown up at 3 pixels per step, his feet 2 pixels higher, in the air, and loses a
     * heart.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @return {@code true} if the lava hurts him.
     */
    private boolean isInLava(Hero hero, Transformable transformable)
    {
        if (actors == null || hero.getPushed() != 0 || hero.isDying() || hero.isProtected())
        {
            return false;
        }
        final WaterLine water = WaterLine.get(actors);
        final double line = water.getLine();
        final double feet = transformable.getY() - transformable.getHeight() / 2.0;
        return water.isLava() && !Double.isNaN(line) && feet <= line - Heroes.LAVA_DEPTH;
    }

    /**
     * A hit received (hero-fight.md, "What a hit does"): a heart less, the climb stopped, then the death at 0 or
     * the sound 1 and the invincibility. Nothing while invincible, dying or protected (requirement P11),
     * nor in the last step of a death, which runs as a living one: it would take a second life.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param id His object.
     * @param source The object that hurts, {@link World#NO_OBJECT} for the ground.
     */
    private void hurt(Hero hero, Transformable transformable, long id, long source)
    {
        if (hero.getPushed() != 0 || hero.isDying() || hero.isReallyDead() || hero.isProtected())
        {
            return;
        }
        final Stock stock = fighters[hero.getPlayer()].stock;
        stock.setHitPoints(Math.max(0, stock.getHitPoints() - HEARTS_PER_HIT));
        hero.stopClimb();
        simulation.getEvents().hit(source, id, HEARTS_PER_HIT);
        if (stock.getHitPoints() == 0)
        {
            kill(hero, transformable);
        }
        else
        {
            simulation.getEvents().heroSound(hero.getPlayer(),
                                                 SOUND_HURT,
                                                 transformable.getX(),
                                                 transformable.getY());
            hero.setPushed(PUSHED);
        }
    }

    /**
     * The contacts with the enemies that hurt (collisions.md, "Contacts with the objects", second pass): the first
     * enemy that hurts and touches his body, in the order of the list, while he is not invincible, throws him back
     * and takes a heart, and the zone of his stroke is then deleted. Every contact is tested with his body at the
     * start of the pass. The blocking objects, which never hurt, corrected him before his picture
     * ({@link FightRules#block(Hero, Transformable)}).
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     * @param id His object.
     */
    void contacts(Hero hero, Transformable transformable, Fighter fighter, long id)
    {
        if (actors == null || hero.getPushed() != 0 || hero.isProtected())
        {
            return;
        }
        final double left = body.getLeft(id);
        final double right = body.getRight(id);
        final double feet = body.getBottom(id);
        final double top = body.getTop(id);
        final World world = simulation.getWorld();
        boolean hurt = false;
        for (int i = 0; i < actors.getCount() && !hurt; i++)
        {
            final long enemy = actors.getOrdered(i);
            if (world.isAlive(enemy)
                && isHurting(actors.get(enemy))
                && HeroBodies.meets(actors, left, right, feet, top, enemy))
            {
                damage(hero, transformable, fighter, id, enemy);
                hurt = true;
            }
        }
    }

    /**
     * Tell whether an actor hurts at a contact: tested, with {@code DAMAGING}, without {@code BLOCKING}.
     * 
     * @param actor The actor.
     * @return {@code true} if it hurts.
     */
    private static boolean isHurting(Actor actor)
    {
        return isTouching(actor) && actor.has(Actor.DAMAGING) && !actor.has(Actor.BLOCKING);
    }

    /**
     * Throw him back from an enemy that hurts and take a heart; his stroke of this step is lost.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     * @param id His object.
     * @param enemy The enemy.
     */
    private void damage(Hero hero, Transformable transformable, Fighter fighter, long id, long enemy)
    {
        final boolean only = actors.get(enemy).has(Actor.DAMAGING_ONLY)
                             && (hero.isHanging() || fighter.stock.getHitPoints() > HEARTS_PER_HIT);
        throwBack(hero, transformable, transformable.getX() > actors.getCenterX(enemy), only);
        hurt(hero, transformable, id, enemy);
        fighter.pending = false;
    }

    /**
     * Throw him back from another hero whose stroke hits him and take a heart, as an enemy that touches him; his own
     * stroke of this step is lost.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     * @param right {@code true} to throw him to the right.
     * @param striker The object of the other hero.
     */
    void struck(Hero hero, Transformable transformable, Fighter fighter, boolean right, long striker)
    {
        throwBack(hero, transformable, right, false);
        hurt(hero, transformable, simulation.getHero(hero.getPlayer()), striker);
        fighter.pending = false;
    }

    /**
     * Tell whether an actor is tested for the contacts: shown, with {@code CHECKING}.
     * 
     * @param actor The actor.
     * @return {@code true} if tested.
     */
    static boolean isTouching(Actor actor)
    {
        return actor.isShown() && actor.has(Actor.CHECKING);
    }

    /**
     * Throw him back from an enemy ("Sources of damage"): up and away, on a rope away only, climbing up not at all. An
     * enemy with {@code DAMAGING_ONLY} lifts him less and keeps his speed x, and leaves him on a rope; with his last
     * heart it throws him back as any enemy (collisions.md, "Throw back").
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param right {@code true} to the right.
     * @param only {@code true} for the throw of {@code DAMAGING_ONLY}.
     */
    private static void throwBack(Hero hero, Transformable transformable, boolean right, boolean only)
    {
        final double way = right ? 1.0 : -1.0;
        if (hero.isHanging())
        {
            if (!only && !hero.isClimbing())
            {
                hero.setSpeed(THROW_HANGING * way, hero.getSpeedY());
            }
        }
        else if (only)
        {
            hero.stopClimb();
            hero.throwBack(transformable, hero.getSpeedX(), THROW_UP_ONLY, THROW_LIFT_ONLY);
        }
        else
        {
            hero.stopClimb();
            hero.throwBack(transformable, THROW_AWAY * way, THROW_UP, THROW_LIFT);
        }
    }
}
