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
import java.util.Map;
import java.util.TreeMap;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.LevelHeight;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.boss.phased.PhasedBoss;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;
import com.b3dgs.lionheart.actor.scroller.Mount;
import com.b3dgs.lionheart.actor.shooter.TimedShooter;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.theme.ThemeWater;
import com.b3dgs.lionheart.view.StageCamera;

/**
 * The actors of a stage in a play: the kinds of its stage file (each enemy index and each role) from the catalog, the
 * records of the placement of its level, the cells of its level.
 */
final class StageActors
{
    /** The placement of a level without placement file, for actors that had one before. */
    private static final PlacementFile NONE = new PlacementFile(0.0, 0.0, 0.0, 0.0, List.of());

    /**
     * Create the actors of a stage. A type file not written yet is left out, so the objects of its type are not
     * created; a level without placement file has no object.
     * 
     * @param resources The resources of the game.
     * @param simulation The play.
     * @param stage The stage.
     * @return The actors.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    static Actors create(Resources resources, Simulation simulation, StageLevel stage)
    {
        final ActorCatalog catalog = new ActorCatalog();
        final StageFile file = stage.getFile();
        final Actors actors = new Actors(simulation,
                                         ActorSet.load(resources,
                                                       existing(resources, file.actors()),
                                                       existing(resources, file.objects()),
                                                       catalog::getFactory),
                                         stage.getActorCells());
        if (stage.getObjects() != null)
        {
            actors.getSpawn().setPlacement(stage.getObjects());
        }
        setStageValues(actors, stage);
        return actors;
    }

    /**
     * Give the actors the next stage in the same play (docs/remake/passage.md, "Change"): those of the stage left are
     * removed, those of the next one appear as at its start. The wave of the water goes on, one step further.
     * 
     * @param actors The actors of the play.
     * @param set The kinds of the next stage.
     * @param stage The stage, already the next one.
     */
    static void change(Actors actors, ActorSet set, StageLevel stage)
    {
        actors.startStage(set);
        final PlacementFile placement = stage.getObjects();
        actors.getSpawn().setPlacement(placement == null ? NONE : placement);
        setStageValues(actors, stage);
        WaterLine.get(actors).step();
    }

    /**
     * Give the actors what they read of their stage: no boss set; on the ride the forced scrolling of the ride the
     * shots follow ({@code forceX}, {@link StageCamera#RIDE_SPEED}) and the ground of the objects where the map has
     * none ({@code realFakeGround}, {@link ActorGround#RIDE}), else neither (objects-castle-flight.md, "State"); the
     * line of the water ({@code realWaterLine}: the water of the theme, which moves at each step, else the line of the
     * rules, none without water), the height of the level (objects-swamp-tower.md,
     * types 19, 22 and 23).
     * 
     * @param actors The actors of the stage.
     * @param stage The stage.
     */
    static void setStageValues(Actors actors, StageLevel stage)
    {
        final boolean ride = stage.getFile().rules().ride();
        final ShotField field = ShotField.get(actors);
        field.setForceX(getForce(ride, Mount.findKind(actors.getSet()) != null));
        field.setBoss(false);
        actors.getGround().setRide(ride ? ActorGround.RIDE : Double.NaN);
        setWater(WaterLine.get(actors), stage);
        actors.getGround().setWater(WaterLine.get(actors)::getLine);
        LevelHeight.get(actors).set(Scale.toMeters(stage.getHeightPixels()));
        start(actors);
    }

    /**
     * Give the line of the water its stage: the water of the theme (copper.md, "Water": rest line, wave, rise at each
     * start), else the line of the rules without wave, else none.
     * 
     * @param line The line of the water of the play.
     * @param stage The stage.
     */
    private static void setWater(WaterLine line, StageLevel stage)
    {
        final ThemeWater water = stage.getParts().water();
        if (water != null)
        {
            final int height = stage.getHeightPixels();
            line.setWater(height, height + water.line(), water.shift(), water.climb());
            line.setPeriod(water.period());
            final ThemeWater.Tide tide = water.tide();
            line.setTide(tide.depth(), tide.speed(), tide.raise(), tide.raiseSpeed());
        }
        else
        {
            line.set(stage.hasWater() ? stage.getWaterLine() : Double.NaN);
        }
    }

    /**
     * Get the forced scrolling the shots and the objects follow ({@code forceX}).
     * 
     * @param ride {@code true} on the ride.
     * @param flight {@code true} in a stage of the flight.
     * @return {@link StageCamera#RIDE_SPEED} on the ride, {@link StageCamera#FLIGHT_SPEED} in the flight, else 0.
     */
    private static int getForce(boolean ride, boolean flight)
    {
        if (ride)
        {
            return StageCamera.RIDE_SPEED;
        }
        return flight ? StageCamera.FLIGHT_SPEED : 0;
    }

    /**
     * Start the stage again for the actors: the stumps of the timed shooters are forgotten (objects-swamp-tower.md,
     * "Type 18"); the water is back at its rest line with the speed of its rise (game-loop.md, "Start and restart",
     * point 7: the original does it in world 7 only, the only world where the line moves); the last fight starts again,
     * the statue in the map and the water as lava (bosses.md, "Boss 7: before the demon"). Called at the load of a
     * stage and at each restart.
     * 
     * @param actors The actors of the stage.
     */
    static void start(Actors actors)
    {
        TimedShooter.revive(actors);
        WaterLine.get(actors).start();
        PhasedBoss.setUp(actors);
    }

    /**
     * Move the water of the stage by one step, before the heroes and the actors, and give its line to the heroes, who
     * drown under it (copper.md, "Water"; hero.md, "4. Water and lava": {@code realWaterLine}). A stage without the
     * water of a theme keeps the line given at the load. Nobody drowns in the lava: it hurts ({@link
     * WaterLine#isLava()}, the fight).
     * 
     * @param actors The actors of the stage.
     * @param heroes The heroes.
     */
    static void stepWater(Actors actors, Heroes heroes)
    {
        final WaterLine water = WaterLine.get(actors);
        water.step();
        if (water.isMoving())
        {
            heroes.setWaterLine(water.isLava() ? Double.NEGATIVE_INFINITY : water.getLine());
        }
    }

    /**
     * Tell the heroes if the stage is one of the ride (hero.md, "Ride, world 5"), whose ground is
     * {@link Heroes#RIDE_GROUND}.
     * 
     * @param heroes The heroes.
     * @param stage The stage.
     * @return {@code true} for a stage of the ride.
     */
    static boolean startRide(Heroes heroes, StageLevel stage)
    {
        final boolean rides = stage.getFile().rules().ride();
        if (rides)
        {
            heroes.setRideGround(Heroes.RIDE_GROUND);
        }
        return rides;
    }

    /**
     * Tell the heroes if the stage is one of the flight: its set has a dragon of the hero (hero.md, "Flight, world 6").
     * The flight has no invented ground: the first step of the dragon clears {@code fakeGround}
     * (objects-castle-flight.md, "82 Flugdrache"), so a hero thrown up by a hit falls back on his saddle wherever it
     * is, in the boss part too (BossSwitch). The actors are created and removed with the windows of world 6, from the
     * top of the map ({@link com.b3dgs.lionheart.actor.ActorSpawn#setFlight(boolean, double)}).
     * 
     * @param actors The actors of the stage.
     * @param heroes The heroes.
     * @param stage The stage.
     * @return {@code true} for a stage of the flight.
     */
    static boolean startFlight(Actors actors, Heroes heroes, StageLevel stage)
    {
        final boolean flies = Mount.findKind(actors.getSet()) != null;
        actors.getSpawn().setFlight(flies, Scale.toMeters(stage.getHeightPixels()));
        if (flies)
        {
            heroes.setFlight(true, false);
        }
        return flies;
    }

    /**
     * Keep the actor type files that exist.
     * 
     * @param <K> The type of the key.
     * @param resources The resources of the game.
     * @param files The type files.
     * @return The type files that exist, in the order of their keys.
     */
    static <K> Map<K, ResourceKey> existing(Resources resources, Map<K, ResourceKey> files)
    {
        final Map<K, ResourceKey> found = new TreeMap<>();
        for (final Map.Entry<K, ResourceKey> entry : files.entrySet())
        {
            if (resources.exists(entry.getValue()))
            {
                found.put(entry.getKey(), entry.getValue());
            }
        }
        return found;
    }

    /**
     * Private constructor.
     */
    private StageActors()
    {
        throw new UnsupportedOperationException();
    }
}
