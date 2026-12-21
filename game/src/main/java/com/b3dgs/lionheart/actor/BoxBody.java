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
package com.b3dgs.lionheart.actor;

import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionengine.traits.Transformable;

/**
 * The body of a hero read from his box of collision, for a play without the fight that gives the body of the specs
 * ({@link Actors#setHeroBody(HeroBody)}): its sides now, its top at the start of the step as his old head.
 */
final class BoxBody implements HeroBody
{
    /** Positions of the objects. */
    private final TraitStorage<Transformable> transformables;
    /** Boxes of the objects. */
    private final TraitStorage<Collidable> collidables;

    /**
     * Create the body.
     * 
     * @param transformables The positions of the objects.
     * @param collidables The boxes of the objects.
     */
    BoxBody(TraitStorage<Transformable> transformables, TraitStorage<Collidable> collidables)
    {
        super();

        this.transformables = transformables;
        this.collidables = collidables;
    }

    @Override
    public double getLeft(long hero)
    {
        final Collidable box = collidables.get(hero);
        return transformables.get(hero).getX() + box.getOffsetX() - box.getWidth() / 2.0;
    }

    @Override
    public double getRight(long hero)
    {
        final Collidable box = collidables.get(hero);
        return transformables.get(hero).getX() + box.getOffsetX() + box.getWidth() / 2.0;
    }

    @Override
    public double getBottom(long hero)
    {
        final Collidable box = collidables.get(hero);
        return transformables.get(hero).getY() + box.getOffsetY() - box.getHeight() / 2.0;
    }

    @Override
    public double getTop(long hero)
    {
        final Collidable box = collidables.get(hero);
        return transformables.get(hero).getY() + box.getOffsetY() + box.getHeight() / 2.0;
    }

    @Override
    public double getOldHead(long hero)
    {
        final Collidable box = collidables.get(hero);
        return transformables.get(hero).getPreviousY() + box.getOffsetY() + box.getHeight() / 2.0;
    }

    @Override
    public boolean isTouching(long hero)
    {
        return true;
    }
}
