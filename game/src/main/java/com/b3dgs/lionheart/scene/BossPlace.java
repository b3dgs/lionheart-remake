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
package com.b3dgs.lionheart.scene;

import java.util.List;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Movable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.view.StageCamera;

/**
 * The place of the boss part: the size of the map played, the left limit of its cameras, its cage, the centre and the
 * line of the hero, the speed of the forced scrolling.
 */
final class BossPlace
{
    /** The pair of values of a point. */
    static final int PAIR = 2;

    /** Width of the map, pixels. */
    int mapWidth;
    /** Height of the map, pixels. */
    int mapHeight;
    /** Left limit of the cameras in the boss part, pixels: the left of the camera of its placement. */
    int leftLimit;
    /** Left of the cage, {@code heroX}, pixels. */
    int cageLeft;
    /** Right of the cage, {@code heroX}, pixels. */
    int cageRight;
    /** Wanted {@code heroY - screenY}. */
    int heroCenter;
    /** Last {@code heroY - screenY}. */
    int heroCenterEnd;
    /** The line of the hero in the picture of the boss part, {@link BossSwitch#NO_LINE} for the one of the stage. */
    int heroLine = BossSwitch.NO_LINE;
    /** Speed of the forced scrolling of the boss part, 16.16 pixels by step. */
    int force;

    /**
     * Create the state of the start.
     * 
     * @param mapWidth Width of the map of the stage, pixels.
     * @param mapHeight Height of the map of the stage, pixels.
     */
    BossPlace(int mapWidth, int mapHeight)
    {
        super();

        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
    }

    /**
     * Remove the cage and keep the hero at the usual line of the camera, for a fight in the stage itself.
     */
    void openCage()
    {
        cageLeft = 0;
        cageRight = mapWidth;
        heroCenter = StageCamera.HERO_CENTER;
        heroCenterEnd = StageCamera.HERO_CENTER;
    }

    /**
     * Set the cage of a boss part with its own map.
     * 
     * @param cage The left and the right of the cage, tiles from the left and from the right of the map.
     */
    void setCage(int[] cage)
    {
        cageLeft = cage[0] * Scale.TILE_PIXELS;
        cageRight = mapWidth - cage[1] * Scale.TILE_PIXELS;
    }

    /**
     * Set the centre of the hero of a boss part with its own map.
     * 
     * @param center The first and the last {@code heroY - screenY}; without them, the present one kept.
     * @param cameras The cameras of the original of each player.
     */
    void setCenter(int[] center, List<StageCamera> cameras)
    {
        final boolean given = center.length == PAIR;
        final int present = cameras.isEmpty() ? StageCamera.HERO_CENTER : cameras.get(0).getHeroCenter();
        heroCenter = given ? center[0] : present;
        heroCenterEnd = given ? center[1] : present;
    }

    /**
     * Keep each hero in the cage, limits included: out of it, on the limit with no horizontal speed (bosses.md, "Start
     * of the fight of boss 1"). From the next step on the limits stop him as walls, before his pose is chosen
     * ({@link Heroes#setCage(double, double)}).
     * 
     * @param simulation The play.
     * @param heroes The heroes.
     */
    void confine(Simulation simulation, Heroes heroes)
    {
        final double left = Scale.toMeters((double) cageLeft + StageLevel.HERO_MIDDLE);
        final double right = Scale.toMeters((double) cageRight + StageLevel.HERO_MIDDLE);
        heroes.setCage(left, right);
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final long id = simulation.getHero(player);
            if (id != World.NO_OBJECT && simulation.getWorld().isAlive(id))
            {
                final Transformable place = simulation.getTransformables().get(id);
                final double x = Math.clamp(place.getX(), left, right);
                if (Double.compare(x, place.getX()) != 0)
                {
                    place.setPosition(x, place.getY());
                    final Movable movable = simulation.getMovables().get(id);
                    movable.setVelocity(0.0, movable.getVelocityY());
                    final Hero hero = heroes.get(id);
                    hero.setSpeed(0.0, hero.getSpeedY());
                }
            }
        }
    }
}
