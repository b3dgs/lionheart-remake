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
package com.b3dgs.lionheart.actor.boss.deep;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * A play with the actors of the stage of the boss of a pit, their type files included, over an empty map.
 */
final class PitPlay
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The stage file. */
    private static final StageFile FILE = StageFile.load(RESOURCES,
                                                         new ResourceKey("worlds/underworld/levels/u-e/stage.json"));
    /** Left of the view, m: the boss in its middle. */
    private static final double VIEW = 4.0;

    /**
     * Create a play, the hero far from everything.
     * 
     * @return The play.
     */
    static ActorFixture create()
    {
        final ActorCatalog catalog = new ActorCatalog();
        final ActorSet set = ActorSet.load(RESOURCES, FILE.actors(), FILE.objects(), catalog::getFactory);
        final ActorFixture play = new ActorFixture(1, set);
        play.view(0, VIEW, 0.0);
        play.hero(0, -50.0, 1.0);
        return play;
    }

    /**
     * Create an actor by its number in the stage, alive at the next step.
     * 
     * @param play The play.
     * @param enemy The number.
     * @param x The left of its picture, pixels.
     * @param top The top of its picture, pixels from the bottom of the map.
     * @return The actor.
     */
    static long create(ActorFixture play, int enemy, double x, double top)
    {
        final long id = play.create(play.getActors().getSet().getEnemy(enemy), Scale.toMeters(x), Scale.toMeters(top));
        play.getSimulation().getWorld().flush();
        return id;
    }

    /**
     * Find the actors of a type.
     * 
     * @param play The play.
     * @param type The type.
     * @return The actors, in the order of their creation.
     */
    static List<Long> find(ActorFixture play, int type)
    {
        final List<Long> found = new ArrayList<>();
        final Actors actors = play.getActors();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getType() == type)
            {
                found.add(Long.valueOf(id));
            }
        }
        return found;
    }

    /**
     * Get the middle of the picture of an actor.
     * 
     * @param play The play.
     * @param id The actor.
     * @return The middle, pixels.
     */
    static double getMiddle(ActorFixture play, long id)
    {
        final Transformable place = play.getActors().getTransformable(id);
        return Scale.toPixels(place.getX() + place.getWidth() / 2.0);
    }

    /**
     * Get the feet of an actor.
     * 
     * @param play The play.
     * @param id The actor.
     * @return The feet, pixels from the bottom of the map.
     */
    static double getFeet(ActorFixture play, long id)
    {
        final double baseLine = play.getActors().get(id).getKind().getFile().baseLine();
        return Scale.toPixels(play.getActors().getTransformable(id).getY() - baseLine);
    }

    /**
     * Create the helper, never used.
     */
    private PitPlay()
    {
        throw new UnsupportedOperationException();
    }
}
