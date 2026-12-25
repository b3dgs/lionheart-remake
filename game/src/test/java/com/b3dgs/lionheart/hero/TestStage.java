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
package com.b3dgs.lionheart.hero;

import java.util.List;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.tilemap.TileMarks;
import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionengine.traits.CollisionRole;
import com.b3dgs.lionengine.traits.CollisionSystem;
import com.b3dgs.lionengine.traits.Movable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.CollisionLayers;
import com.b3dgs.lionheart.core.DataExamples;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * A test stage of {@code worlds/test} played by one hero, headless: the level of the stage given to the collision of
 * the play, the hero created, and the stick of each step. Positions in pixels of the map, y upwards, for the numbers of
 * the specs.
 */
final class TestStage
{
    /** The stage of every move but the 45 degree slopes, tileset 1-1. */
    static final String MOVES = "moves";
    /** The stage of the 30 and 45 degree slopes, tileset 4-1. */
    static final String SLOPES = "slopes";
    /** Line of the floor of both stages, pixels. */
    static final double FLOOR = 48.0;
    /** Seed of the play. */
    private static final long SEED = 7L;

    /** The play. */
    private final Simulation simulation;
    /** The heroes. */
    private final Heroes heroes;
    /** The object of the hero. */
    private final long id;
    /** The hero. */
    private final Hero hero;
    /** The position of the hero. */
    private final Transformable transformable;
    /** The stick of the next step. */
    private final ActionFrame frame = new ActionFrame(Actions.LIST);
    /** The actions held in the previous step. */
    private final boolean[] held = new boolean[Actions.LIST.size()];
    /** The actions held in the next step. */
    private final boolean[] hold = new boolean[Actions.LIST.size()];
    /** The maps of the level. */
    private final LevelMaps maps;

    /**
     * Load a test stage and put the hero on it.
     * 
     * @param stage The name of the stage.
     * @param x The middle of the hero, pixels.
     * @param feet The feet of the hero, pixels, y upwards.
     * @param assisted {@code true} for the assisted jump.
     */
    TestStage(String stage, double x, double feet, boolean assisted)
    {
        super();

        final Resources resources = DataExamples.resources();
        final StageFile file = StageFile.load(resources,
                                              new ResourceKey("worlds/test/levels/" + stage + "/stage.json"));
        final Level level = new LevelLoader(resources).load(file.level());
        maps = LevelMaps.create(level, new SheetGroup(new ImageCache(resources, new RecordingBackend())), resources);
        final TileMap map = maps.getLayers().getMap("ground");
        final TileMarks marks = maps.getMarks("ground");
        simulation = new Simulation(SEED, Actions.createPlayers(1));
        final CollisionSystem collision = simulation.getCollision();
        collision.setTiles(map);
        collision.setMarkQuery(marks);
        heroes = Heroes.load(simulation, resources);
        id = heroes.create(0, Scale.toMeters(x), Scale.toMeters(feet), assisted);
        simulation.getWorld().flush();
        hero = heroes.get(id);
        transformable = simulation.getTransformables().get(id);
    }

    /**
     * Load a test stage and put the hero on it, without the assisted jump.
     * 
     * @param stage The name of the stage.
     * @param x The middle of the hero, pixels.
     * @param feet The feet of the hero, pixels, y upwards.
     */
    TestStage(String stage, double x, double feet)
    {
        this(stage, x, feet, false);
    }

    /**
     * Hold an action in the next steps.
     * 
     * @param action The action.
     * @param down {@code true} to hold, {@code false} to release.
     * @return This stage.
     */
    TestStage hold(Action action, boolean down)
    {
        hold[action.id()] = down;
        return this;
    }

    /**
     * Release every action.
     * 
     * @return This stage.
     */
    TestStage release()
    {
        for (int i = 0; i < hold.length; i++)
        {
            hold[i] = false;
        }
        return this;
    }

    /**
     * Run steps with the actions held.
     * 
     * @param steps The steps.
     * @return This stage.
     */
    TestStage step(int steps)
    {
        for (int s = 0; s < steps; s++)
        {
            frame.clear();
            for (final Action action : Actions.LIST)
            {
                final int i = action.id();
                frame.setDigital(action, hold[i], hold[i] && !held[i], !hold[i] && held[i]);
                held[i] = hold[i];
            }
            simulation.step(Scale.STEP_SECONDS, List.of(frame));
        }
        return this;
    }

    /**
     * Add a platform object: a plank the hero stands on, moved by its velocity.
     * 
     * @param x The middle, pixels.
     * @param top The top, pixels.
     * @param width The width, pixels.
     * @return The velocity of the platform.
     */
    Movable addPlatform(double x, double top, double width)
    {
        final World world = simulation.getWorld();
        final long platform = world.create();
        final double height = Scale.toMeters(TestStage.FLOOR / 3.0);
        final Transformable place = simulation.getTransformables().add(platform);
        place.setSize(Scale.toMeters(width), height);
        place.setPosition(Scale.toMeters(x), Scale.toMeters(top) - height / 2.0);
        final Movable movable = simulation.getMovables().add(platform);
        final Collidable collidable = simulation.getCollidables().add(platform);
        collidable.setSize(Scale.toMeters(width), height);
        collidable.setRole(CollisionRole.PLATFORM);
        collidable.setLayer(CollisionLayers.PLATFORM);
        collidable.setMask(CollisionLayers.HERO);
        world.flush();
        return movable;
    }

    /**
     * Get the hero.
     * 
     * @return The hero.
     */
    Hero hero()
    {
        return hero;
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
     * Get the play.
     * 
     * @return The play.
     */
    Simulation simulation()
    {
        return simulation;
    }

    /**
     * Get the middle of the hero.
     * 
     * @return The middle, pixels.
     */
    double x()
    {
        return Scale.toPixels(transformable.getX());
    }

    /**
     * Get the feet of the hero.
     * 
     * @return The feet, pixels, y upwards.
     */
    double feet()
    {
        return Scale.toPixels(HeroSystem.feet(transformable));
    }

    /**
     * Get the horizontal speed of the hero.
     * 
     * @return The speed, pixels per step.
     */
    double speedX()
    {
        return Scale.toPixels(hero.getSpeedX() * Scale.STEP_SECONDS);
    }

    /**
     * Get the vertical speed of the hero.
     * 
     * @return The speed, pixels per step, upwards.
     */
    double speedY()
    {
        return Scale.toPixels(hero.getSpeedY() * Scale.STEP_SECONDS);
    }

    /**
     * Put the hero elsewhere, as the game does at a restart.
     * 
     * @param x The middle of the body, pixels.
     * @param feet The feet, pixels, y upwards.
     */
    void put(double x, double feet)
    {
        HeroSystem.place(transformable, Scale.toMeters(x), Scale.toMeters(feet));
    }

    /**
     * Close the maps.
     */
    void close()
    {
        maps.getLayers().close();
    }
}
