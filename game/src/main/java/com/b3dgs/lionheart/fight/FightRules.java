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
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.HeroFight;
import com.b3dgs.lionheart.input.Actions;

/**
 * The rules of the fight (docs/reference/specs/hero-fight.md, "Each frame" and "Events"), called by the moves of the
 * hero: the stroke counter before his moves, then the blocking objects, the hits taken ({@link HeroWounds}) and the
 * strokes given ({@link StrokeRoutines}) after them. The numbers of the blocking objects are those of
 * docs/reference/specs/collisions.md, "Contacts with the objects".
 */
final class FightRules implements HeroFight
{
    /** Middle of the hero left of a blocking object, from its left, m ({@code heroX = x1 - 20}, the middle at + 16). */
    static final double BLOCK_LEFT = Scale.toMeters(4.0);
    /** Middle of the hero right of a blocking object, from its right, m ({@code heroX = x2 - 11}). */
    static final double BLOCK_RIGHT = Scale.toMeters(5.0);
    /** Feet of the hero under a blocking object hit by his head, from its bottom, m ({@code heroY = y2 + 57}). */
    static final double BLOCK_HEAD = Scale.toMeters(57.0);
    /** Fall of the hero under a blocking object hit by his head, m/s ({@code speedY = -$10000}). */
    static final double BLOCK_FALL = Scale.toSpeed(1.0);
    /** Error of the sums of the positions, pixels: a tolerance of the remake. */
    private static final double PIXEL_EPSILON = 1.0E-6;
    /** The play. */
    private final Simulation simulation;
    /** The fight of each player. */
    private final Fighter[] fighters;
    /** The actors, {@code null} for none. */
    private final Actors actors;
    /** The body of the heroes for the contacts. */
    private final HeroBodies body;
    /** The hits the heroes take. */
    private final HeroWounds wounds;
    /** The strokes the heroes give. */
    private final StrokeRoutines routines;

    /**
     * Create the rules.
     * 
     * @param simulation The play.
     * @param strokes The tables of the strokes.
     * @param fighters The fight of each player.
     * @param actors The actors, {@code null} for none.
     * @param body The body of the heroes for the contacts.
     */
    FightRules(Simulation simulation, Strokes strokes, Fighter[] fighters, Actors actors, HeroBodies body)
    {
        super();

        this.simulation = simulation;
        this.fighters = fighters;
        this.actors = actors;
        this.body = body;
        wounds = new HeroWounds(simulation, fighters, actors, body);
        routines = new StrokeRoutines(simulation, strokes, actors);
    }

    /**
     * Set the factor of the strength of the strokes.
     * 
     * @param factor The factor of the difficulty, 1 for the original rule, 0.5 in Lionhard.
     */
    void setFactor(double factor)
    {
        routines.setFactor(factor);
    }

    /**
     * Keep the lives at a death, or lose one again.
     * 
     * @param kept {@code true} in the cheat mode: no life is lost (game-loop.md, "Cheat mode").
     */
    void setLivesKept(boolean kept)
    {
        wounds.setLivesKept(kept);
    }

    /**
     * Start the death of a hero (hero-fight.md, "Death"), as {@link HeroWounds#kill}.
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    void kill(Hero hero, Transformable transformable)
    {
        wounds.kill(hero, transformable);
    }

    /**
     * Get the hits the heroes take.
     * 
     * @return The hits.
     */
    HeroWounds getWounds()
    {
        return wounds;
    }

    /**
     * Get the strokes given.
     * 
     * @return The stroke routines.
     */
    StrokeRoutines getRoutines()
    {
        return routines;
    }

    @Override
    public boolean count(Hero hero)
    {
        final Fighter fighter = fighters[hero.getPlayer()];
        fighter.fire = !hero.getStick().isReleased()
                       && !hero.getStick().isFireTaken()
                       && simulation.getInput(hero.getPlayer()).isDown(Actions.ATTACK);
        boolean counts = true;
        if (fighter.fire && !hero.isClimbing())
        {
            fighter.counter++;
        }
        else
        {
            fighter.disabled = false;
            if (fighter.type != 0)
            {
                fighter.counter++;
            }
            else
            {
                counts = false;
                lower(fighter);
            }
        }
        final boolean keepsMoves = hero.isInAir() || hero.isRiding() || hero.isFlying();
        return counts && (fighter.flags & Fighter.FLAG_MOVE) == 0 && !keepsMoves;
    }

    /**
     * No fire and no stroke ("Stroke counter", point 2): the counter goes down to 0, then the flags are cleared.
     * 
     * @param fighter His fight.
     */
    private static void lower(Fighter fighter)
    {
        if (fighter.counter > 0)
        {
            fighter.counter--;
        }
        else
        {
            fighter.counter = 0;
            fighter.flags = 0;
        }
    }

    @Override
    public void block(Hero hero, Transformable transformable)
    {
        if (actors == null || hero.isDying())
        {
            return;
        }
        final long id = simulation.getHero(hero.getPlayer());
        final double middle = transformable.getX();
        // The whole pixel of the left, as the original compares it: any move to the left from heroX = x2 - 11 touches.
        final double left = Scale.toMeters(Math.floor(Scale.toPixels(body.getLeft(id)) + PIXEL_EPSILON));
        final double right = body.getRight(id);
        final double feet = body.getBottom(id);
        final double top = body.getTop(id);
        final double head = body.getOldHead(id);
        final World world = simulation.getWorld();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long enemy = actors.getOrdered(i);
            if (world.isAlive(enemy)
                && HeroWounds.isTouching(actors.get(enemy))
                && actors.get(enemy).has(Actor.BLOCKING)
                && HeroBodies.meets(actors, left, right, feet, top, enemy))
            {
                final boolean side = middle > actors.getCenterX(enemy);
                blockBy(hero, transformable, side, head <= actors.getBottom(enemy), enemy);
            }
        }
    }

    @Override
    public void strike(Hero hero, Transformable transformable)
    {
        final Fighter fighter = fighters[hero.getPlayer()];
        final long id = simulation.getHero(hero.getPlayer());
        fighter.trail = false;
        if (hero.hasLanded())
        {
            StrokeRoutines.land(fighter);
        }
        wounds.ground(hero, transformable, id);
        if (!hero.isDying())
        {
            wounds.contacts(hero, transformable, fighter, id);
            routines.test(hero, fighter, id);
            routines.routine(hero, transformable, fighter);
        }
    }

    /**
     * Correct him by a blocking object, which never hurts (collisions.md, "Contacts with the objects", second pass):
     * his head hit it from below, he is put under it, falling; else he is put at the side of his middle,
     * {@code heroX = x1 - 20} on the left, {@code heroX = x2 - 11} on the right, his speed x stopped. The fraction
     * {@code $F000} of the left is not kept: on the left the hero creeps by less than a pixel between two contacts,
     * on the same column, his picture the one of a hero without speed.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param right {@code true} if his middle is right of its center.
     * @param head {@code true} if his head was not above its bottom at the start of the step.
     * @param enemy The blocking object.
     */
    private void blockBy(Hero hero, Transformable transformable, boolean right, boolean head, long enemy)
    {
        if (head)
        {
            hero.blockHead(transformable, actors.getBottom(enemy) - BLOCK_HEAD, -BLOCK_FALL);
        }
        else
        {
            hero.setSpeed(0.0, hero.getSpeedY());
            final double x = right ? actors.getRight(enemy) + BLOCK_RIGHT : actors.getLeft(enemy) - BLOCK_LEFT;
            transformable.setPosition(x, transformable.getY());
        }
    }
}
