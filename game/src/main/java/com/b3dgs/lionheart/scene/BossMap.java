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
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.scroller.Mount;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.stage.StageDifficulty;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.view.StageCamera;

/**
 * The map of a boss part that has one of its own, put in place of the map of the stage in the same play (game-loop.md,
 * "Boss sets"; bosses.md, "Metal dragon and airship"): its level, its actors, the screen, the heroes and their flight.
 */
final class BossMap
{
    /** Columns of a tile, for the screen of a switch: {@code screenX mod 16}. */
    private static final int TILE = 16;

    /** The resources of the game. */
    private final Resources resources;
    /** The play. */
    private final Simulation simulation;
    /** The heroes. */
    private final Heroes heroes;
    /** The actors. */
    private final Actors actors;
    /** The cameras of the original of each player. */
    private final List<StageCamera> cameras;
    /** The stage played. */
    private final StageLevel stage;
    /** The place of the boss part. */
    private final BossPlace place;
    /** Feet of the hero at the switch of the map, m, y upwards. */
    private double restartFeet;

    /**
     * Create the switch of the map.
     * 
     * @param resources The resources of the game.
     * @param simulation The play.
     * @param heroes The heroes.
     * @param actors The actors.
     * @param cameras The cameras of the original of each player.
     * @param stage The stage loaded.
     * @param place The place of the boss part.
     */
    BossMap(Resources resources,
            Simulation simulation,
            Heroes heroes,
            Actors actors,
            List<StageCamera> cameras,
            StageLevel stage,
            BossPlace place)
    {
        super();

        this.resources = resources;
        this.simulation = simulation;
        this.heroes = heroes;
        this.actors = actors;
        this.cameras = cameras;
        this.stage = stage;
        this.place = place;
    }

    /**
     * Get the feet of the hero at a restart in the map of the boss part: his feet at the switch.
     * 
     * @return The feet, m, y upwards.
     */
    double getRestartFeet()
    {
        return restartFeet;
    }

    /**
     * Switch to the map of a boss part in place (game-loop.md, "Boss sets"; bosses.md, "Metal dragon and airship"):
     * its level and its placement, every actor removed, the screen at {@code screenX mod 16} plus its columns, each
     * hero moved by the same columns at the same height over the bottom of the map, the cage, the forced scrolling and
     * the centre of the hero of the boss part.
     * 
     * @param bossPart The stage file of the boss part.
     * @param file The boss part, read.
     * @param set The kinds of the boss part.
     */
    void enter(ResourceKey bossPart, StageFile file, ActorSet set)
    {
        final int oldHeight = place.mapHeight;
        stage.switchMap(bossPart);
        place.mapWidth = stage.getWidthPixels();
        place.mapHeight = stage.getHeightPixels();
        heroes.setMapWidth(Scale.toMeters(place.mapWidth));
        placePart(set);
        final ActorKind values = findValues(bossPart, set);
        place.setCage(values.getInts(BossSwitch.CAGE));
        place.force = values.getInt(BossSwitch.FORCE, 0);
        ShotField.get(actors).setForceX(place.force);
        ShotField.get(actors).setBoss(true);
        place.setCenter(values.getInts(BossSwitch.HERO_CENTER), cameras);
        final int screen = values.getInt(BossSwitch.SCREEN, 0);
        place.leftLimit = readLeftLimit(file);
        final boolean shared = cameras.size() < simulation.getPlayerCount();
        for (int view = 0; view < cameras.size(); view++)
        {
            cameras.get(view).setLeftLimit(place.leftLimit);
            final double columns = move(cameras.get(view), screen, place.mapHeight - oldHeight);
            for (int player = shared ? 0 : view; player < (shared ? simulation.getPlayerCount() : view + 1); player++)
            {
                move(player, columns);
            }
        }
        startFlight(set);
        place.heroLine = file.rules().heroLine();
    }

    /**
     * Read the left limit of the cameras in the boss part: the left of the camera of its placement, written by the
     * converter (camera-display.md, "Limits of the camera": 9136 in 1_e, bosses.md, "Start of the fight of boss 1",
     * 3), 0 without a placement.
     * 
     * @param file The boss part.
     * @return The limit, pixels from the left of the map.
     */
    int readLeftLimit(StageFile file)
    {
        final StageDifficulty difficulty = file.getDifficultyOrFirst(stage.getDifficulty().levels());
        final PlacementFile placement = file.loadPlacement(resources, difficulty);
        return placement == null ? 0 : (int) Math.round(Scale.toPixels(placement.cameraX()));
    }

    /**
     * Give the actors the boss part: every actor removed, its set ({@link Actors#setSet(ActorSet)}), the records of its
     * placement, the values of its stage.
     * 
     * @param set The kinds of the boss part.
     */
    private void placePart(ActorSet set)
    {
        actors.getSpawn().restart(true);
        actors.setSet(set);
        actors.getSpawn().setPlacement(stage.getObjects() == null ? empty() : stage.getObjects());
        BossPart.get(actors).start(set, place.mapHeight);
        StageActors.setStageValues(actors, stage);
    }

    /**
     * Move a camera to the map of the boss part: the screen at {@code screenX mod 16} plus its columns.
     * 
     * @param camera The camera.
     * @param screen The columns added to {@code screenX mod 16}.
     * @param lines The lines added to the map, at its top.
     * @return The columns the screen moved to the left, m, for the heroes of its view.
     */
    private double move(StageCamera camera, int screen, int lines)
    {
        final int oldX = camera.getScreenX();
        final int newX = Math.floorMod(oldX, TILE) + screen;
        camera.setMap(place.mapWidth, place.mapHeight);
        camera.setForced(camera.isForced(), place.force);
        camera.enter(newX, camera.getScreenY() + lines);
        return Scale.toMeters((double) oldX - newX);
    }

    /**
     * Move the hero of a player to the map of the boss part by the columns of his camera, his height over the bottom
     * of the map kept, so that the new tiles fall on the old ones.
     * 
     * @param player The player.
     * @param columns The columns to the left, m.
     */
    private void move(int player, double columns)
    {
        final long id = simulation.getHero(player);
        if (id != World.NO_OBJECT && simulation.getWorld().isAlive(id))
        {
            final Transformable body = simulation.getTransformables().get(id);
            final double x = body.getX() - columns;
            body.setPosition(x, body.getY());
            body.setPreviousPosition(x, body.getY());
            restartFeet = body.getY() - body.getHeight() / 2.0;
        }
    }

    /**
     * Start the flight of a boss part whose set has the dragon of the hero (objects-castle-flight.md, "82 Flugdrache":
     * created once by the switch to 6_e): the saddle decides if he flies, and each hero gets a new dragon. As in the
     * flight before the switch ({@link StagePlay}) there is no invented ground: the first step of the dragon clears
     * {@code fakeGround}, so a hero thrown up by a hit or falling from the deck lands on his saddle wherever it is. The
     * actors take the windows of world 6 from the top of the new map
     * ({@link com.b3dgs.lionheart.actor.ActorSpawn#setFlight(boolean, double)}).
     * 
     * @param set The kinds of the boss part.
     */
    private void startFlight(ActorSet set)
    {
        if (Mount.findKind(set) != null)
        {
            heroes.setFlight(true, true);
            actors.getSpawn().setFlight(true, Scale.toMeters(place.mapHeight));
            for (int player = 0; player < simulation.getPlayerCount(); player++)
            {
                final long id = simulation.getHero(player);
                if (id != World.NO_OBJECT && simulation.getWorld().isAlive(id))
                {
                    Mount.create(actors, id);
                }
            }
        }
    }

    /**
     * Get a placement without records.
     * 
     * @return The placement, over the map played.
     */
    private PlacementFile empty()
    {
        return new PlacementFile(0.0, 0.0, Scale.toMeters(place.mapWidth), Scale.toMeters(place.mapHeight), List.of());
    }

    /**
     * Find the kind that holds the values of the switch of a boss part with a map of its own: the first with a
     * {@value BossSwitch#CAGE}.
     * 
     * @param bossPart The stage file of the boss part.
     * @param set The kinds of the boss part.
     * @return The kind.
     * @throws IllegalStateException If no kind of the set has the values of the switch.
     */
    private static ActorKind findValues(ResourceKey bossPart, ActorSet set)
    {
        for (final ActorKind kind : set.getEnemies().values())
        {
            if (kind.getInts(BossSwitch.CAGE).length == BossPlace.PAIR)
            {
                return kind;
            }
        }
        throw new IllegalStateException("No " + BossSwitch.CAGE + " in the kinds of " + bossPart.path());
    }
}
