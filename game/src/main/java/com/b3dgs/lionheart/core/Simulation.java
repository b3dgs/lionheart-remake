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
package com.b3dgs.lionheart.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.camera.Camera;
import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.ecs.WorldConfig;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionengine.traits.CollisionSystem;
import com.b3dgs.lionengine.traits.Jumpable;
import com.b3dgs.lionengine.traits.Movable;
import com.b3dgs.lionengine.traits.MovementSystem;
import com.b3dgs.lionengine.traits.TransformCaptureSystem;
import com.b3dgs.lionengine.traits.Transformable;

/**
 * The one world of a play, with its players: the whole state of the game that changes in the step.
 * 
 * <p>
 * It owns the world of the engine, seeded, so that the same seed and the same inputs give the same game; the standard
 * traits every part shares (position, speed, box, ground) with their systems; the players, each with its own inputs
 * read as actions; the cameras of the views; the events of the step. There is no other global state: no global hero,
 * no static field that changes.
 * 
 * <p>
 * One {@link #step(double)}, at {@link Scale#RATE} per second:
 * <ol>
 * <li>the inputs of each player advance by one step;</li>
 * <li>each camera captures its position, the start of its interpolation;</li>
 * <li>the world runs its systems in the order of their slots ({@link Slots}), then applies the creations and
 * removals;</li>
 * <li>the events posted by the systems reach the listeners ({@link Events});</li>
 * <li>each camera moves: follow, bounds, shake.</li>
 * </ol>
 * 
 * <p>
 * The drawing reads the state between two steps and changes nothing: it draws each position between its value at the
 * start of the last step and its value at the end ({@link Scale#interpolate(double, double, double)}). Runtime thread
 * only.
 */
public final class Simulation
{
    /** Seed of a play that names none. */
    public static final long DEFAULT_SEED = WorldConfig.DEFAULT_RANDOM_SEED;
    /** The part of a step that gives the current state of a camera. */
    private static final double CURRENT = 1.0;

    /** The world of the engine. */
    private final World world;
    /** Positions of the objects, meters, center, y upwards. */
    private final TraitStorage<Transformable> transformables;
    /** Speeds of the objects, meters per second. */
    private final TraitStorage<Movable> movables;
    /** Boxes of the objects, meters. */
    private final TraitStorage<Collidable> collidables;
    /** Grounded state and jump of the objects. */
    private final TraitStorage<Jumpable> jumpables;
    /** The only collision system of the world, against the objects and, once a stage gives them, the tiles. */
    private final CollisionSystem collision;
    /** The players, by index. */
    private final List<Player> players;
    /** The cameras of the views. */
    private final List<Camera> cameras = new ArrayList<>();
    /** The area shown by each camera, sampled when it is asked ({@link #getView(int)}). */
    private final List<CameraView> views = new ArrayList<>();
    /** The camera of the window of the logic of each camera, the camera itself until one is set. */
    private final List<Camera> windows = new ArrayList<>();
    /** The area of the window of the logic of each camera, sampled when it is asked ({@link #getWindow(int)}). */
    private final List<CameraView> windowViews = new ArrayList<>();
    /** The object of the hero of each player, by index, {@link World#NO_OBJECT} for none. */
    private final long[] heroes;
    /** The stock of each player, by index. */
    private final List<Stock> stocks;
    /** The events of the step. */
    private final Events events = new Events();
    /** Number of steps run. */
    private long steps;

    /**
     * Create the world of a play.
     * 
     * @param seed The seed of the randomness of the world.
     * @param players The players, by index; their inputs advance in each step.
     * @throws IllegalArgumentException If there is no player.
     */
    public Simulation(long seed, List<Player> players)
    {
        super();

        if (players.isEmpty())
        {
            throw new IllegalArgumentException("A play needs a player");
        }
        this.players = List.copyOf(players);
        heroes = new long[players.size()];
        Arrays.fill(heroes, World.NO_OBJECT);
        stocks = Stream.generate(Stock::createNewGame).limit(players.size()).toList();
        world = new World(new WorldConfig(WorldConfig.DEFAULT_OBJECT_CAPACITY,
                                          WorldConfig.DEFAULT_TRAIT_CAPACITY,
                                          seed));
        transformables = world.register(Transformable.TYPE);
        movables = world.register(Movable.TYPE);
        collidables = world.register(Collidable.TYPE);
        jumpables = world.register(Jumpable.TYPE);
        collision = new CollisionSystem(world);
        world.addSystem(new TransformCaptureSystem(world));
        world.addSystem(new MovementSystem(world));
        world.addSystem(collision);
    }

    /**
     * Add the camera of a view: captured at the start of each step and moved at its end.
     * 
     * @param camera The camera.
     */
    public void addCamera(Camera camera)
    {
        cameras.add(camera);
        views.add(new CameraView());
        windows.add(camera);
        windowViews.add(new CameraView());
    }

    /**
     * Set the object of the hero of a player, created by the hero package: the actors find the heroes through it.
     * 
     * @param player The index of the player.
     * @param object The object of his hero, {@link World#NO_OBJECT} when he has none.
     * @throws IndexOutOfBoundsException If there is no player of this index.
     */
    public void setHero(int player, long object)
    {
        heroes[player] = object;
    }

    /**
     * Get the object of the hero of a player.
     * 
     * @param player The index of the player.
     * @return The object of his hero, {@link World#NO_OBJECT} when he has none.
     * @throws IndexOutOfBoundsException If there is no player of this index.
     */
    public long getHero(int player)
    {
        return heroes[player];
    }

    /**
     * Get the stock of a player: hearts, hit points, lives, crystals, sword, amulet. Created with the values of a new
     * game in the normal difficulty; the stage sets those of the difficulty or of a save.
     * 
     * @param player The index of the player.
     * @return His stock, the same object for the whole play.
     * @throws IndexOutOfBoundsException If there is no player of this index.
     */
    public Stock getStock(int player)
    {
        return stocks.get(player);
    }

    /**
     * Get the player whose hero is an object.
     * 
     * @param object The object.
     * @return The index of the player, {@link Event#NONE} when the object is the hero of no player.
     */
    public int getPlayerOf(long object)
    {
        if (object != World.NO_OBJECT)
        {
            for (int i = 0; i < heroes.length; i++)
            {
                if (heroes[i] == object)
                {
                    return i;
                }
            }
        }
        return Event.NONE;
    }

    /**
     * Get the number of cameras: one per view of a player.
     * 
     * @return The number of cameras.
     */
    public int getCameraCount()
    {
        return cameras.size();
    }

    /**
     * Get a camera, in the order of {@link #addCamera(Camera)}: the actors are created near its window of the logic
     * ({@link #getWindow(int)}).
     * 
     * @param index The index of the camera, from 0 to {@link #getCameraCount()} excluded.
     * @return The camera.
     * @throws IndexOutOfBoundsException If there is no camera of this index.
     */
    public Camera getCamera(int index)
    {
        return cameras.get(index);
    }

    /**
     * Get what a camera shows in its current state, without the part of a step of the drawing.
     * 
     * @param index The index of the camera, from 0 to {@link #getCameraCount()} excluded.
     * @return The view, read at once: the same object is sampled again by the next call for this camera.
     * @throws IndexOutOfBoundsException If there is no camera of this index.
     */
    public CameraView getView(int index)
    {
        final CameraView view = views.get(index);
        view.sample(cameras.get(index), CURRENT);
        return view;
    }

    /**
     * Set the window of the logic of a camera: the area the actors are created, removed and heard around, the same in
     * every view (docs/remake/views.md, "Decisions", 1). The play moves it; the simulation only reads it.
     * 
     * @param index The index of the camera, from 0 to {@link #getCameraCount()} excluded.
     * @param window The camera of the window.
     * @throws IndexOutOfBoundsException If there is no camera of this index.
     */
    public void setWindow(int index, Camera window)
    {
        windows.set(index, window);
    }

    /**
     * Get what the window of the logic of a camera covers in its current state ({@link #setWindow(int, Camera)}), the
     * view of the camera until one is set: the actors are created, removed and heard around it, and the shots leave
     * it.
     * 
     * @param index The index of the camera, from 0 to {@link #getCameraCount()} excluded.
     * @return The window, read at once: the same object is sampled again by the next call for this camera.
     * @throws IndexOutOfBoundsException If there is no camera of this index.
     */
    public CameraView getWindow(int index)
    {
        final CameraView window = windowViews.get(index);
        window.sample(windows.get(index), CURRENT);
        return window;
    }

    /**
     * Run one step with the inputs of the devices of each player.
     * 
     * @param stepSeconds The duration of the step, {@link Scale#STEP_SECONDS} in the game.
     */
    public void step(double stepSeconds)
    {
        for (int i = 0; i < players.size(); i++)
        {
            players.get(i).getState().advance();
        }
        run(stepSeconds);
    }

    /**
     * Run one step with recorded inputs: a replay, a playtest, a remote player.
     * 
     * @param stepSeconds The duration of the step, {@link Scale#STEP_SECONDS} in the game.
     * @param inputs The inputs of the step of each player, by index, over the actions of its bindings.
     * @throws IllegalArgumentException If there is not one input per player.
     */
    public void step(double stepSeconds, List<ActionFrame> inputs)
    {
        if (inputs.size() != players.size())
        {
            throw new IllegalArgumentException("One input per player: " + inputs.size() + " for " + players.size());
        }
        for (int i = 0; i < players.size(); i++)
        {
            players.get(i).getState().advance(inputs.get(i));
        }
        run(stepSeconds);
    }

    /**
     * Get the world of the engine: its objects, the traits of each part and the systems at their {@link Slots}.
     * 
     * @return The world.
     */
    public World getWorld()
    {
        return world;
    }

    /**
     * Get the positions of the objects.
     * 
     * @return The storage of the positions.
     */
    public TraitStorage<Transformable> getTransformables()
    {
        return transformables;
    }

    /**
     * Get the speeds of the objects.
     * 
     * @return The storage of the speeds.
     */
    public TraitStorage<Movable> getMovables()
    {
        return movables;
    }

    /**
     * Get the boxes of the objects.
     * 
     * @return The storage of the boxes.
     */
    public TraitStorage<Collidable> getCollidables()
    {
        return collidables;
    }

    /**
     * Get the grounded state and the jump of the objects.
     * 
     * @return The storage of the jumps.
     */
    public TraitStorage<Jumpable> getJumpables()
    {
        return jumpables;
    }

    /**
     * Get the only collision system of the world: the stage gives it its tiles, the hero and the actors listen to it.
     * 
     * @return The collision system.
     */
    public CollisionSystem getCollision()
    {
        return collision;
    }

    /**
     * Get the randomness of the world: the only one the logic draws from. The drawing uses its own.
     * 
     * @return The random source of the world.
     */
    public RandomSource getRandom()
    {
        return world.getRandomSource();
    }

    /**
     * Get the events of the step.
     * 
     * @return The events.
     */
    public Events getEvents()
    {
        return events;
    }

    /**
     * Get the number of players.
     * 
     * @return The number of players, at least one.
     */
    public int getPlayerCount()
    {
        return players.size();
    }

    /**
     * Get a player.
     * 
     * @param index The index of the player.
     * @return The player.
     * @throws IndexOutOfBoundsException If there is no player of this index.
     */
    public Player getPlayer(int index)
    {
        return players.get(index);
    }

    /**
     * Get the inputs of a player in this step, read as actions by the rules of the game.
     * 
     * @param index The index of the player.
     * @return The inputs of the player.
     * @throws IndexOutOfBoundsException If there is no player of this index.
     */
    public InputState getInput(int index)
    {
        return players.get(index).getState();
    }

    /**
     * Get the number of steps run.
     * 
     * @return The number of steps.
     */
    public long getStepCount()
    {
        return steps;
    }

    /**
     * Run the step once the inputs advanced.
     * 
     * @param stepSeconds The duration of the step.
     */
    private void run(double stepSeconds)
    {
        for (int i = 0; i < cameras.size(); i++)
        {
            cameras.get(i).capture();
        }
        world.update(stepSeconds);
        events.dispatch();
        for (int i = 0; i < cameras.size(); i++)
        {
            cameras.get(i).update(stepSeconds);
        }
        steps++;
    }
}
