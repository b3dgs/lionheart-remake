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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.level.LevelReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.tilemap.TileMarks;
import com.b3dgs.lionengine.traits.CollisionSystem;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;
import com.b3dgs.lionheart.core.DataExamples;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * The test stage {@code worlds/test/levels/moves} played headless by one hero or more, with the fight, the actors and
 * its training dummy. Positions in pixels of the map, y upwards, for the numbers of the specs.
 */
final class FightStage
{
    /** Line of the floor, pixels. */
    static final double FLOOR = 48.0;
    /** Place on the flat, pixels. */
    static final double FLAT_X = 100.0;
    /** Damaging floor, pixels. */
    static final double DAMAGING_X = 107 * 16.0 + 8.0;
    /** Deadly floor, pixels. */
    static final double DEADLY_X = 110 * 16.0 + 8.0;
    /** In the pit, pixels. */
    static final double PIT_X = 2000.0;
    /** Floor of the pit, pixels. */
    static final double PIT = 16.0;
    /** The stage. */
    private static final String STAGE = "worlds/test/levels/moves/";
    /** The training dummy. */
    private static final ResourceKey DUMMY = new ResourceKey("worlds/test/sprites/dummy-type.json");
    /** The plant that eats. */
    private static final ResourceKey EATER = new ResourceKey("worlds/world-1/sprites/eater-type.json");
    /** Type of the eater. */
    private static final int EATER_TYPE = 8;
    /** Type of the dummy. */
    private static final int DUMMY_TYPE = 6;
    /** Seed of the play. */
    private static final long SEED = 7L;

    /** The play. */
    private final Simulation simulation;
    /** The heroes. */
    private final Heroes heroes;
    /** The actors. */
    private final Actors actors;
    /** The fight. */
    private final Fights fights;
    /** The object of the hero of each player. */
    private final long[] ids;
    /** The stick of each player for the next step. */
    private final List<ActionFrame> frames = new ArrayList<>();
    /** The actions held by each player in the previous step. */
    private final boolean[][] held;
    /** The actions held by each player in the next step. */
    private final boolean[][] hold;
    /** The events seen. */
    private final List<Seen> events = new ArrayList<>();
    /** The kind of the dummy. */
    private final ActorKind dummy;
    /** The kind of the eater. */
    private final ActorKind eater;
    /** The maps of the level. */
    private final LevelMaps maps;

    /**
     * Load the stage and put a hero of each player on it.
     * 
     * @param places The middle and the feet of each hero, pixels, y upwards.
     */
    FightStage(double... places)
    {
        this(Map.of(), Map.of(), places);
    }

    /**
     * Load the stage with more objects in its set and put a hero of each player on it.
     * 
     * @param enemies More objects of the set, by their index, after the dummy (0) and the eater (1).
     * @param roles The kinds of the roles of the stage.
     * @param places The middle and the feet of each hero, pixels, y upwards.
     */
    FightStage(Map<Integer, ActorKind> enemies, Map<String, ActorKind> roles, double... places)
    {
        super();

        final Resources resources = DataExamples.resources();
        final StageFile file = StageFile.load(resources, new ResourceKey(STAGE + "stage.json"));
        final Level level = LevelReader.load(resources, file.level(), null, null);
        maps = LevelMaps.create(level, new SheetGroup(new ImageCache(resources, new RecordingBackend())), resources);
        final TileMap map = maps.getMap("ground");
        final TileMarks marks = maps.getMarks("ground") == null ? new TileMarks(map) : maps.getMarks("ground");
        final int players = places.length / 2;
        simulation = new Simulation(SEED, Actions.createPlayers(players));
        final CollisionSystem collision = simulation.getCollision();
        collision.setShapeQuery(map);
        collision.setPlatformQuery(map::queryPlatforms);
        collision.setSlopeQuery(map::querySlopes);
        collision.setSideQuery(map::querySides);
        collision.setMarkQuery(marks);
        heroes = Heroes.load(simulation, resources);
        final ActorCatalog catalog = new ActorCatalog();
        dummy = ActorKind.load(resources, DUMMY, catalog.getFactory(DUMMY_TYPE));
        eater = ActorKind.load(resources, EATER, catalog.getFactory(EATER_TYPE));
        final Map<Integer, ActorKind> set = new HashMap<>(enemies);
        set.put(Integer.valueOf(0), dummy);
        set.put(Integer.valueOf(1), eater);
        actors = new Actors(simulation, new ActorSet(set, roles), null);
        fights = Fights.load(simulation, resources, heroes, actors);
        ids = new long[players];
        held = new boolean[players][Actions.LIST.size()];
        hold = new boolean[players][Actions.LIST.size()];
        for (int player = 0; player < players; player++)
        {
            ids[player] = heroes.create(player,
                                        Scale.toMeters(places[player * 2]),
                                        Scale.toMeters(places[player * 2 + 1]),
                                        false);
            frames.add(new ActionFrame(Actions.LIST));
        }
        simulation.getEvents()
                  .addListener(event -> events.add(new Seen(event.getKind(),
                                                            event.getPlayer(),
                                                            event.getSource(),
                                                            event.getTarget(),
                                                            event.getValue())));
        simulation.getWorld().flush();
    }

    /**
     * Create the training dummy of the placement file of the stage.
     * 
     * @return The object, alive after one step.
     */
    long addDummy()
    {
        final ResourceKey key = new ResourceKey(STAGE + "dummy-placement.json");
        final Placed placed = PlacementFile.load(DataExamples.resources(), key).records().get(0);
        return actors.create(dummy, placed, placed.getX(), placed.getTop(), 0, false);
    }

    /**
     * Create a plant that eats.
     * 
     * @param x The left, pixels.
     * @param top The top, pixels.
     * @return The object, alive after one step.
     */
    long addEater(double x, double top)
    {
        return actors.create(eater, Placed.at(EATER_TYPE, Scale.toMeters(x), Scale.toMeters(top), 0),
                             Scale.toMeters(x), Scale.toMeters(top), 0, false);
    }

    /**
     * Create an actor of a type file of the resources, its kind loaded with the factory of its type.
     * 
     * @param type The type file.
     * @param placed The record, its type the type of the factory.
     * @return The object, alive after one step.
     */
    long addActor(String type, Placed placed)
    {
        final ActorKind kind = ActorKind.load(DataExamples.resources(),
                                              new ResourceKey(type),
                                              new ActorCatalog().getFactory(placed.getType()));
        return actors.create(kind, placed, placed.getX(), placed.getTop(), 0, false);
    }

    /**
     * Put the hero of the first player at a place, still: he falls from there in the next steps.
     * 
     * @param x His middle, pixels.
     * @param feet His feet, pixels, y upwards.
     * @return This stage.
     */
    FightStage drop(double x, double feet)
    {
        final Transformable transformable = place(0);
        final double y = Scale.toMeters(feet) + transformable.getHeight() / 2.0;
        transformable.setPosition(Scale.toMeters(x), y);
        transformable.setPreviousPosition(Scale.toMeters(x), y);
        return this;
    }

    /**
     * Hold an action of the first player in the next steps.
     * 
     * @param action The action.
     * @param down {@code true} to hold, {@code false} to release.
     * @return This stage.
     */
    FightStage hold(Action action, boolean down)
    {
        return hold(0, action, down);
    }

    /**
     * Hold an action of a player in the next steps.
     * 
     * @param player The player.
     * @param action The action.
     * @param down {@code true} to hold, {@code false} to release.
     * @return This stage.
     */
    FightStage hold(int player, Action action, boolean down)
    {
        hold[player][action.id()] = down;
        return this;
    }

    /**
     * Release every action of every player.
     * 
     * @return This stage.
     */
    FightStage release()
    {
        for (final boolean[] actions : hold)
        {
            Arrays.fill(actions, false);
        }
        return this;
    }

    /**
     * Run steps with the actions held.
     * 
     * @param steps The steps.
     * @return This stage.
     */
    FightStage step(int steps)
    {
        for (int s = 0; s < steps; s++)
        {
            for (int player = 0; player < frames.size(); player++)
            {
                final ActionFrame frame = frames.get(player);
                frame.clear();
                for (final Action action : Actions.LIST)
                {
                    final int i = action.id();
                    final boolean down = hold[player][i];
                    frame.setDigital(action, down, down && !held[player][i], !down && held[player][i]);
                    held[player][i] = down;
                }
            }
            simulation.step(Scale.STEP_SECONDS, frames);
        }
        return this;
    }

    /**
     * Get the play.
     * 
     * @return The play.
     */
    Simulation simulation()
    {
        return simulation;
    }

    /**
     * Get the actors.
     * 
     * @return The actors.
     */
    Actors actors()
    {
        return actors;
    }

    /**
     * Get the heroes.
     * 
     * @return The heroes.
     */
    Heroes heroes()
    {
        return heroes;
    }

    /**
     * Get the fight.
     * 
     * @return The fight.
     */
    Fights fights()
    {
        return fights;
    }

    /**
     * Get the hero of the first player.
     * 
     * @return The hero.
     */
    Hero hero()
    {
        return hero(0);
    }

    /**
     * Get the hero of a player.
     * 
     * @param player The player.
     * @return The hero.
     */
    Hero hero(int player)
    {
        return heroes.get(ids[player]);
    }

    /**
     * Get the fight of the first player.
     * 
     * @return The fight.
     */
    Fighter fighter()
    {
        return fights.get(0);
    }

    /**
     * Get the position of the hero of a player.
     * 
     * @param player The player.
     * @return The position.
     */
    Transformable place(int player)
    {
        return simulation.getTransformables().get(ids[player]);
    }

    /**
     * Get the middle of the hero of the first player.
     * 
     * @return The middle, pixels.
     */
    double x()
    {
        return Scale.toPixels(place(0).getX());
    }

    /**
     * Get the feet of the hero of the first player.
     * 
     * @return The feet, pixels, y upwards.
     */
    double feet()
    {
        final Transformable transformable = place(0);
        return Scale.toPixels(transformable.getY() - transformable.getHeight() / 2.0);
    }

    /**
     * Get the events seen, then forget them.
     * 
     * @return The events, in the order of posting.
     */
    List<Seen> takeEvents()
    {
        final List<Seen> taken = new ArrayList<>(events);
        events.clear();
        return taken;
    }

    /**
     * Count the sound events of an effect seen, then forget every event.
     * 
     * @param effect The effect.
     * @return The number.
     */
    int countSounds(int effect)
    {
        return (int) takeEvents().stream()
                                 .filter(e -> e.kind() == EventKind.SOUND && e.value() == effect)
                                 .count();
    }

    /**
     * An event seen.
     * 
     * @param kind The kind.
     * @param player The player.
     * @param source The source.
     * @param target The target.
     * @param value The value.
     */
    record Seen(EventKind kind, int player, long source, long target, int value)
    {
        // Data only.
    }

    /**
     * Release the maps.
     */
    void close()
    {
        maps.close();
    }
}
