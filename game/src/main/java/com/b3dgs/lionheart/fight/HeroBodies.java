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
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.HeroBody;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;

/**
 * The body of the heroes for their contacts with the objects (docs/reference/specs/collisions.md, "Contacts with the
 * objects"): {@code heroX + 12} to {@code heroX + 19}, the middle at {@code + 16}; the bottom at his feet, 52 pixels
 * under his hands on a rope; the top 32 pixels above when kneeling, 40 on the mount, 56 else. The same body takes
 * the pickups and the blows of the enemies.
 */
final class HeroBodies implements HeroBody
{
    /** Left of the body, from his middle, m ({@code heroX} + 12, the middle at + 16). */
    static final double LEFT = Scale.toMeters(-4.0);
    /** Right of the body, from his middle, m ({@code heroX} + 19). */
    static final double RIGHT = Scale.toMeters(3.0);
    /** Height of the body standing, m (56). */
    static final double STAND = Scale.toMeters(56.0);
    /** Height of the body kneeling, m (32). */
    static final double KNEEL = Scale.toMeters(32.0);
    /** Height of the body on the mount, m (collisions.md, "Contacts with the objects": 40 with {@code riding}). */
    static final double RIDE = Scale.toMeters(40.0);
    /** Feet under the hands of a hanging hero, m ("Contacts with the objects": + 52). */
    static final double HANG_FEET = Scale.toMeters(52.0);
    /** Head above the feet at the start of the step, m ({@code oldHeroY - 55}). */
    static final double OLD_HEAD = Scale.toMeters(55.0);

    /** The heroes. */
    private final TraitStorage<Hero> heroes;
    /** Positions of the objects. */
    private final TraitStorage<Transformable> transformables;

    /**
     * Create the body of the heroes.
     * 
     * @param heroes The heroes.
     * @param transformables The positions of the objects.
     */
    HeroBodies(TraitStorage<Hero> heroes, TraitStorage<Transformable> transformables)
    {
        super();

        this.heroes = heroes;
        this.transformables = transformables;
    }

    /**
     * Get the feet of a hero at the end of his moves.
     * 
     * @param transformable His position.
     * @return The feet, m, y upwards.
     */
    private static double feet(Transformable transformable)
    {
        return transformable.getY() - transformable.getHeight() / 2.0;
    }

    @Override
    public double getLeft(long hero)
    {
        return transformables.get(hero).getX() + LEFT;
    }

    @Override
    public double getRight(long hero)
    {
        return transformables.get(hero).getX() + RIGHT;
    }

    @Override
    public double getBottom(long hero)
    {
        final double feet = feet(transformables.get(hero));
        return heroes.has(hero) && heroes.get(hero).isHanging() ? feet - HANG_FEET : feet;
    }

    @Override
    public double getTop(long hero)
    {
        return getBottom(hero) + getHeight(hero);
    }

    /**
     * Get the height of the body of a hero.
     * 
     * @param hero The hero.
     * @return {@link #KNEEL} kneeling, {@link #RIDE} on the mount or the dragon ({@code flying}), else {@link #STAND}.
     */
    private double getHeight(long hero)
    {
        double height = STAND;
        if (heroes.has(hero) && heroes.get(hero).isKneeling())
        {
            height = KNEEL;
        }
        else if (heroes.has(hero) && (heroes.get(hero).isRiding() || heroes.get(hero).isFlying()))
        {
            height = RIDE;
        }
        return height;
    }

    @Override
    public double getOldHead(long hero)
    {
        final Transformable transformable = transformables.get(hero);
        return transformable.getPreviousY() - transformable.getHeight() / 2.0 + OLD_HEAD;
    }

    @Override
    public boolean isTouching(long hero)
    {
        return !heroes.has(hero) || !heroes.get(hero).getSteed().isCheatFlight();
    }

    /**
     * Tell whether a box meets the one of an actor (hero-fight.md, "A stroke hits"): {@code x2 >= ex1}, {@code x1 <=
     * ex2}, {@code y2 > ey1}, {@code y1 < ey2}, y downwards.
     * 
     * @param actors The actors.
     * @param left The left of the box, m.
     * @param right The right, m.
     * @param bottom The bottom, m, y upwards.
     * @param top The top, m.
     * @param enemy The actor.
     * @return {@code true} if they meet.
     */
    static boolean meets(Actors actors, double left, double right, double bottom, double top, long enemy)
    {
        return right >= actors.getLeft(enemy)
               && left <= actors.getRight(enemy)
               && bottom < actors.getTop(enemy)
               && top > actors.getBottom(enemy);
    }
}
