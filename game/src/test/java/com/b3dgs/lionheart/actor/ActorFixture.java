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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.camera.Camera;
import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.graphics.Animation;
import com.b3dgs.lionengine.graphics.AnimationLoop;
import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.ShapeQuery;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;
import com.b3dgs.lionheart.core.CollisionLayers;
import com.b3dgs.lionheart.core.Event;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.input.Actions;

/**
 * A play for the tests of the actors: players, their heroes (a plain box of the size of the hero, 8 by 48 pixels, its
 * position at its middle, 24 pixels over his feet, as {@code hero.Heroes} makes them), their views of 20 by 13 meters, a grid of tiles and the events of the steps.
 */
public final class ActorFixture
{
    /** Seed of the plays. */
    public static final long SEED = 7L;
    /** Width of a view, pixels. */
    public static final int WIDTH = 320;
    /** Height of a view, pixels. */
    public static final int HEIGHT = 208;
    /** Width of a view, meters. */
    public static final double VIEW_WIDTH = Scale.toMeters(WIDTH);
    /** Height of a view, meters. */
    public static final double VIEW_HEIGHT = Scale.toMeters(HEIGHT);

    /** Width of a hero, meters. */
    private static final double HERO_WIDTH = Scale.toMeters(8.0);
    /** Height of a hero, meters. */
    private static final double HERO_HEIGHT = Scale.toMeters(48.0);
    /** The catalog of the types. */
    private static final ActorCatalog CATALOG = new ActorCatalog();

    /** The play. */
    private final Simulation simulation;
    /** The actors. */
    private final Actors actors;
    /** The tiles. */
    private final Grid cells = new Grid();
    /** The heroes by player. */
    private final long[] heroes;
    /** The positions of the heroes by player. */
    private final Transformable[] places;
    /** The events seen, as {@code KIND value player}. */
    private final List<String> events = new ArrayList<>();
    /** The solid boxes of the ground. */
    private final List<Box> solids = new ArrayList<>();

    /**
     * Create a play.
     * 
     * @param players The number of players.
     * @param set The kinds of the stage.
     */
    public ActorFixture(int players, ActorSet set)
    {
        simulation = new Simulation(SEED, Actions.createPlayers(players));
        heroes = new long[players];
        places = new Transformable[players];
        for (int player = 0; player < players; player++)
        {
            simulation.addCamera(new Camera(WIDTH, HEIGHT, VIEW_WIDTH));
            view(player, 0.0, 0.0);
            final long hero = simulation.getWorld().create();
            places[player] = simulation.getTransformables().add(hero);
            places[player].setSize(HERO_WIDTH, HERO_HEIGHT);
            places[player].setPosition(-100.0, -100.0);
            simulation.getMovables().add(hero);
            final Collidable box = simulation.getCollidables().add(hero);
            box.setSize(HERO_WIDTH, HERO_HEIGHT);
            box.setLayer(CollisionLayers.HERO);
            box.setMask(CollisionLayers.ENEMY
                        | CollisionLayers.PICKUP
                        | CollisionLayers.PLATFORM
                        | CollisionLayers.DEVICE);
            box.setTrigger(true);
            simulation.setHero(player, hero);
            heroes[player] = hero;
        }
        simulation.getCollision().setTiles((ShapeQuery) this::querySolids);
        actors = new Actors(simulation, set, cells);
        simulation.getEvents().addListener(event -> events.add(name(event)));
    }

    /**
     * Create a play of one player.
     * 
     * @param kinds The kinds by enemy index, the enemy index being the type.
     */
    public ActorFixture(ActorKind... kinds)
    {
        this(1, set(kinds));
    }

    /**
     * Make the kinds of a stage, the enemy index of each being its type.
     * 
     * @param kinds The kinds.
     * @return The set, the roles being the kinds of types 10, 11 and 16 if given.
     */
    public static ActorSet set(ActorKind... kinds)
    {
        final Map<Integer, ActorKind> enemies = new HashMap<>();
        final Map<String, ActorKind> roles = new HashMap<>();
        for (final ActorKind kind : kinds)
        {
            enemies.put(Integer.valueOf(kind.getType()), kind);
            switch (kind.getType())
            {
                case 10 -> roles.put(ActorSet.EXPLOSION_BIG, kind);
                case 11 -> roles.put(ActorSet.EXPLOSION_SMALL, kind);
                case 15 -> roles.put(ActorSet.PART, kind);
                case 16 -> roles.put(ActorSet.PART_DESTROYED, kind);
                default -> roles.putIfAbsent("none", kind);
            }
        }
        roles.remove("none");
        return new ActorSet(enemies, roles);
    }

    /**
     * Make a kind of 16 by 16 pixels, its box its picture.
     * 
     * @param type The type.
     * @param values The values of the type file, JSON, {@code null} for none.
     * @param animations The animations, each {@code "name frames steps loop"} ({@code once}, {@code loop},
     *            {@code pingpong}).
     * @return The kind.
     */
    public static ActorKind kind(int type, String values, String... animations)
    {
        return kind(type, 16, 16, 0, values, animations);
    }

    /**
     * Make a kind, its box its picture.
     * 
     * @param type The type.
     * @param width The width of its picture, pixels.
     * @param height The height of its picture, pixels.
     * @param baseLine The distance from its top to its feet, pixels.
     * @param values The values of the type file, JSON, {@code null} for none.
     * @param animations The animations, each {@code "name frames steps loop"}.
     * @return The kind.
     */
    public static ActorKind kind(int type, int width, int height, int baseLine, String values, String... animations)
    {
        final ResourceKey key = new ResourceKey("test/" + type + "-type.json");
        final JsonValue read = values != null ? new JsonReader().read(values, key.path()) : null;
        final ActorTypeFile file = new ActorTypeFile(type,
                                                     new ResourceKey("test/" + type + ".json"),
                                                     Actor.CANNOT_BE_HIT,
                                                     new ActorBox(0.0,
                                                                  0.0,
                                                                  Scale.toMeters(width),
                                                                  Scale.toMeters(height)),
                                                     Scale.toMeters(baseLine),
                                                     read);
        final Map<String, Animation> map = new LinkedHashMap<>();
        for (final String animation : animations)
        {
            final String[] parts = animation.split(" ");
            final int count = Integer.parseInt(parts[1]);
            final int[] frames = new int[count];
            final double[] durations = new double[count];
            for (int i = 0; i < count; i++)
            {
                frames[i] = i;
                durations[i] = Integer.parseInt(parts[2]) * Scale.STEP_SECONDS;
            }
            final AnimationLoop loop = switch (parts[3])
            {
                case "loop" -> AnimationLoop.LOOP;
                case "pingpong" -> AnimationLoop.PING_PONG;
                default -> AnimationLoop.ONCE;
            };
            map.put(parts[0], new Animation(frames, durations, loop));
        }
        final ActorSheet sheet = new ActorSheet(file.sheet(), Scale.toMeters(width), Scale.toMeters(height), map);
        return new ActorKind(key, file, sheet, CATALOG.getFactory(type));
    }

    /**
     * Make a record of the level.
     * 
     * @param number The number of the record.
     * @param type The type, also its enemy index.
     * @param x The left of its area, meters.
     * @param top The top of its area, meters.
     * @param flags The flags.
     * @param attached The record attached.
     * @param params The parameters.
     * @return The record, its area of 1 by 1 meter, no delay.
     */
    public static Placed placed(int number, int type, double x, double top, int flags, int attached, int... params)
    {
        return new Placed(number, type, type, new PlacedArea(x, top - 1.0, 1.0, 1.0), attached, 0, flags, params);
    }

    /**
     * Make a placement from records.
     * 
     * @param records The records.
     * @return The placement.
     */
    public static PlacementFile placement(Placed... records)
    {
        return new PlacementFile(0.0, 0.0, VIEW_WIDTH, VIEW_HEIGHT, List.of(records));
    }

    /**
     * Name an event.
     * 
     * @param event The event.
     * @return Its kind, value and player.
     */
    private static String name(Event event)
    {
        return event.getKind() + " " + event.getValue() + " " + event.getPlayer();
    }

    /**
     * Find the solid boxes in an area.
     * 
     * @param area The area.
     * @param results The boxes found.
     * @return The number found, even beyond the buffer.
     */
    private int querySolids(Box area, Box[] results)
    {
        int found = 0;
        for (final Box solid : solids)
        {
            if (solid.getMinX() < area.getMaxX()
                && solid.getMaxX() > area.getMinX()
                && solid.getMinY() < area.getMaxY()
                && solid.getMaxY() > area.getMinY())
            {
                if (found < results.length)
                {
                    results[found].set(solid);
                }
                found++;
            }
        }
        return found;
    }

    /**
     * Add a solid box: the ground.
     * 
     * @param left The left, meters.
     * @param bottom The bottom, meters.
     * @param width The width, meters.
     * @param height The height, meters.
     */
    public void solid(double left, double bottom, double width, double height)
    {
        solids.add(new Box(left + width / 2.0, bottom + height / 2.0, width, height));
    }

    /**
     * Place the view of a player.
     * 
     * @param player The player.
     * @param left The left of the view, meters.
     * @param bottom The bottom of the view, meters.
     */
    public void view(int player, double left, double bottom)
    {
        final Camera camera = simulation.getCamera(player);
        camera.setPosition(0.0, 0.0);
        final CameraView view = simulation.getView(player);
        camera.setPosition(left - view.getLeft(), bottom - view.getBottom());
    }

    /**
     * Give a player a window of the logic apart from his view (docs/remake/views.md, "Decisions", 1): the actors are
     * created, removed and heard around it, and the shots leave it.
     * 
     * @param player The player.
     * @param left The left of the window, meters.
     * @param bottom The bottom of the window, meters.
     * @param width The width of the window, pixels.
     * @param height The height of the window, pixels.
     */
    public void window(int player, double left, double bottom, int width, int height)
    {
        final Camera camera = new Camera(width, height, Scale.toMeters(width));
        simulation.setWindow(player, camera);
        camera.setPosition(0.0, 0.0);
        final CameraView window = simulation.getWindow(player);
        camera.setPosition(left - window.getLeft(), bottom - window.getBottom());
    }

    /**
     * Stand the hero of a player on a line: his position is the middle of his box, 24 pixels over it.
     * 
     * @param player The player.
     * @param x The middle of his feet, meters.
     * @param feet His feet, meters: the first line of the ground under him ({@code heroY}).
     */
    public void hero(int player, double x, double feet)
    {
        final double y = feet + HERO_HEIGHT / 2.0;
        places[player].setPosition(x, y);
        places[player].setPreviousPosition(x, y);
    }

    /**
     * Get the place of the hero of a player: its position is the middle of his box.
     * 
     * @param player The player.
     * @return His place.
     */
    public Transformable getHeroPlace(int player)
    {
        return places[player];
    }

    /**
     * Run steps.
     * 
     * @param count The number of steps.
     */
    public void step(int count)
    {
        for (int i = 0; i < count; i++)
        {
            simulation.step(Scale.STEP_SECONDS);
        }
    }

    /**
     * Get the play.
     * 
     * @return The play.
     */
    public Simulation getSimulation()
    {
        return simulation;
    }

    /**
     * Get the actors.
     * 
     * @return The actors.
     */
    public Actors getActors()
    {
        return actors;
    }

    /**
     * Get the tiles.
     * 
     * @return The tiles.
     */
    public Grid getCells()
    {
        return cells;
    }

    /**
     * Get the events seen, then forget them.
     * 
     * @return The events, as {@code KIND value player}.
     */
    public List<String> takeEvents()
    {
        final List<String> taken = new ArrayList<>(events);
        events.clear();
        return taken;
    }

    /**
     * Count the events of a kind seen, then forget them all.
     * 
     * @param kind The kind.
     * @param value The value.
     * @return The number.
     */
    public int countEvents(EventKind kind, int value)
    {
        final String name = kind + " " + value + " ";
        return (int) takeEvents().stream().filter(event -> event.startsWith(name)).count();
    }

    /**
     * Create an actor of a kind at a place, by the code, alive after one step.
     * 
     * @param kind The kind.
     * @param x The left, meters.
     * @param top The top, meters.
     * @param params The parameters of its record.
     * @return The object.
     */
    public long create(ActorKind kind, double x, double top, int... params)
    {
        return actors.create(kind, Placed.at(kind.getType(), x, top, 0, params), x, top, 0, false);
    }

    /**
     * Count the actors alive of a type.
     * 
     * @param type The type.
     * @return The number.
     */
    public int count(int type)
    {
        int found = 0;
        final World world = simulation.getWorld();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (world.isAlive(id) && actors.get(id).getType() == type && !actors.get(id).isErased())
            {
                found++;
            }
        }
        return found;
    }

    /**
     * Get the behaviour of an actor.
     * 
     * @param <T> The type of the behaviour.
     * @param id The object.
     * @param type The class of the behaviour.
     * @return The behaviour.
     */
    public <T extends ActorBehaviour> T behaviour(long id, Class<T> type)
    {
        return type.cast(actors.get(id).getBehaviour());
    }

    /**
     * Tiles of a grid, by column and row, with the calls of the actors.
     */
    public static final class Grid implements Cells
    {
        /** The tiles by cell. */
        private final Map<Long, Integer> tiles = new HashMap<>();
        /** The cells cleared of their ground. */
        private final List<String> cleared = new ArrayList<>();

        /**
         * Create the grid.
         */
        Grid()
        {
            super();
        }

        @Override
        public int getTile(int column, int row)
        {
            return tiles.getOrDefault(Long.valueOf(cell(column, row)), Integer.valueOf(NO_TILE)).intValue();
        }

        @Override
        public void setTile(int column, int row, int tile, boolean keepMarks)
        {
            tiles.put(Long.valueOf(cell(column, row)), Integer.valueOf(tile));
        }

        @Override
        public void clearGround(int column, int row)
        {
            cleared.add(column + " " + row);
        }

        /**
         * Get the cells cleared of their ground.
         * 
         * @return The cells, as {@code column row}.
         */
        public List<String> getCleared()
        {
            return cleared;
        }

        /**
         * Name a cell.
         * 
         * @param column The column.
         * @param row The row.
         * @return The key.
         */
        private static long cell(int column, int row)
        {
            return (long) column << Integer.SIZE | row & 0xFFFF_FFFFL;
        }
    }
}
