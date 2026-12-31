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

import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.CollisionLayers;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;

/**
 * The heroes of a play: registers the trait {@link Hero} and the systems of the moves in the world of the play, and
 * creates the hero of each player. The tiles and the marks of a stage are given to {@code Simulation.getCollision()}
 * by whoever loads it; the line of its water by {@link #setWaterLine(double)}, the ground of a ride by
 * {@link #setRideGround(double)}.
 */
public final class Heroes
{
    /** Width of the body, m (collisions.md, "Constants and tables": {@code heroX + 12} to {@code heroX + 19}). */
    public static final double WIDTH = Scale.toMeters(8.0);
    /** Height of the body, m (collisions.md, "Constants and tables": the head at {@code oldHeroY - 48}). */
    public static final double HEIGHT = Scale.toMeters(48.0);
    /**
     * Pivot of the pictures right of the middle of the body, m (hero.md, "The 2 pixels of question A18": 2, the
     * {@code heroToPivot} 18 of {@code hero/frames.json} less the middle at + 16).
     */
    public static final double PIVOT_X = Scale.toMeters(2.0);
    /** Layers the hero meets. */
    public static final int MASK = CollisionLayers.PLATFORM
                                   | CollisionLayers.ENEMY
                                   | CollisionLayers.PICKUP
                                   | CollisionLayers.SHOT
                                   | CollisionLayers.DEVICE;
    /**
     * Height of the ground of the ride over the bottom of the map, m (hero.md, "Ride, world 5": {@code fakeGround} =
     * map height x 16 - 80).
     */
    public static final double RIDE_GROUND = Scale.toMeters(80.0);
    /** Feet under the line of the lava from which it hurts, m (hero.md, "4. Water and lava": 20 pixels). */
    public static final double LAVA_DEPTH = Scale.toMeters(20.0);
    /** Pixels added to the counter of the ride by step (copper.md, "Parallax of the ride": +3 per frame). */
    public static final int RIDE_COUNTER = 3;

    /** The play. */
    private final Simulation simulation;
    /** The storage of the heroes. */
    private final TraitStorage<Hero> storage;
    /** The moves before the collision. */
    private final HeroSystem control;
    /** The names of the poses. */
    private final PoseNames poses;

    /**
     * Register the heroes in a play.
     * 
     * @param simulation The play, its tiles given or not yet.
     * @param moves The moves file.
     * @param poses The names of the poses.
     */
    public Heroes(Simulation simulation, MovesFile moves, PoseNames poses)
    {
        super();

        this.simulation = simulation;
        this.poses = poses;
        storage = simulation.getWorld().register(Hero.TYPE);
        final Moves tables = new Moves(moves);
        control = new HeroSystem(simulation, tables, storage);
        simulation.getWorld().addSystem(control, Slots.HERO);
        simulation.getWorld().addSystem(HeroContacts.create(simulation, tables, storage, control), HeroContacts.SLOT);
    }

    /**
     * Register the heroes in a play with the files of the game, {@link MovesFile#FILE} and {@link PoseNames#PICTURES}.
     * 
     * @param simulation The play.
     * @param resources The resources of the game.
     * @return The heroes.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is refused.
     */
    public static Heroes load(Simulation simulation, Resources resources)
    {
        return new Heroes(simulation, MovesFile.load(resources, MovesFile.FILE), PoseNames.load(resources));
    }

    /**
     * Create the hero of a player, standing, looking to the right, and give him to the play
     * ({@code Simulation.setHero}). The object exists from the end of the step, or at once outside a step.
     * 
     * @param player The index of the player.
     * @param x The middle of his body, m.
     * @param feet His feet, m, y upwards.
     * @param assistedJump {@code true} for the assisted jump (requirement P4).
     * @return The object of the hero.
     */
    public long create(int player, double x, double feet, boolean assistedJump)
    {
        final World world = simulation.getWorld();
        final long id = world.create();
        final Transformable transformable = simulation.getTransformables().add(id);
        transformable.setSize(WIDTH, HEIGHT);
        transformable.setPosition(x, feet + HEIGHT / 2.0);
        simulation.getMovables().add(id);
        final Collidable collidable = simulation.getCollidables().add(id);
        collidable.setSize(WIDTH, HEIGHT);
        collidable.setLayer(CollisionLayers.HERO);
        collidable.setMask(MASK);
        control.getRopes().create(id);
        final Hero hero = storage.add(id);
        hero.player = player;
        hero.assist.enabled = assistedJump;
        simulation.setHero(player, id);
        return id;
    }

    /**
     * Get the hero of an object.
     * 
     * @param object The object of the hero.
     * @return The hero.
     * @throws IllegalArgumentException If the object has no hero.
     */
    public Hero get(long object)
    {
        if (!storage.has(object))
        {
            throw new IllegalArgumentException("Not a hero: " + object);
        }
        return storage.get(object);
    }

    /**
     * Get the name of the pose shown by a hero, the animation of his picture.
     * 
     * @param hero The hero.
     * @return The name of the pose.
     */
    public String getPose(Hero hero)
    {
        return poses.getPose(hero.getPicture());
    }

    /**
     * Tell whether a hero takes the pose of the victory (hero.md, "6. Victory": {@code happy} not 0).
     *
     * @param hero The hero.
     * @return {@code true} while he takes it.
     */
    public static boolean isHappy(Hero hero)
    {
        return hero.counters.happy;
    }

    /**
     * Start or end the pose of the victory of a hero (hero.md, "6. Victory"): while it lasts the stick and fire are
     * read as released and he shows the picture 108 to the right (hero.md, "20. End").
     *
     * @param hero The hero.
     * @param happy {@code true} to take the pose, {@code false} to give the control back.
     */
    public static void setHappy(Hero hero, boolean happy)
    {
        hero.counters.happy = happy;
    }

    /**
     * Protect every hero to the end of the play (requirement P11), a restart included: no hit, no damaging nor deadly
     * ground, no drowning, no eater. The water and the lava hold him at the depth where they would drown or hurt him,
     * so that he always finds a ground for the pose of the victory. Called at each step for the line of the lava.
     * 
     * @param lava The line of the lava, m, y upwards, {@link Double#NEGATIVE_INFINITY} for none.
     */
    public void protect(double lava)
    {
        control.setLavaLine(lava);
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final long id = simulation.getHero(player);
            if (id != World.NO_OBJECT && storage.has(id))
            {
                storage.get(id).hurt.safe = true;
            }
        }
    }

    /**
     * Get the storage of the heroes.
     * 
     * @return The storage.
     */
    public TraitStorage<Hero> getStorage()
    {
        return storage;
    }

    /**
     * Set the line of the water of the stage: a hero whose feet are 64 pixels under it drowns (hero.md, "4. Water and
     * lava"). Shallower water has no effect on his moves.
     * 
     * @param line The line, m, y upwards, {@link Double#NEGATIVE_INFINITY} for none.
     */
    public void setWaterLine(double line)
    {
        control.setWaterLine(line);
    }

    /**
     * Set the ride of the stage (hero.md, "Ride, world 5"; collisions.md, "Invented ground"): wherever the map has no
     * ground above it, the ground is this line, flat; a hero on it sits on the mount. Each step moves the counter of
     * the ride by {@value #RIDE_COUNTER} pixels, which chooses the picture of the mount.
     * 
     * @param line The line, m, y upwards ({@link #RIDE_GROUND} over the bottom of the map), {@link Double#NaN} for no
     *            ride.
     */
    public void setRideGround(double line)
    {
        control.setRideGround(line);
    }

    /**
     * Get the invented ground of the ride or the flight ({@code fakeGround}), the lowest place of a start
     * (game-loop.md, "Start and restart", point 10).
     *
     * @return The line, m, y upwards, {@link Double#NaN} for none.
     */
    public double getRideGround()
    {
        return control.getRideGround();
    }

    /**
     * Set whether the heroes have no ground ({@code noGround}): during the retreat of the metal dragon they fall
     * through its deck (objects-castle-flight.md, "101 Laterne", 6; collisions.md, "TestBlocks": no ground and no solid
     * object, as a dead hero).
     * 
     * @param noGround {@code true} for no ground.
     */
    public void setNoGround(boolean noGround)
    {
        control.setNoGround(noGround);
    }

    /**
     * Set the width of the map: a hero never leaves it by a side, its first and last columns stop him as walls
     * (docs/requirements.md, "Collision from the tile", first line).
     * 
     * @param width The width, m.
     */
    public void setMapWidth(double width)
    {
        control.setMapWidth(width);
    }

    /**
     * Set the cage of a boss part (bosses.md, "Start of the fight of boss 1"): its limits stop the heroes as walls do,
     * so a hero who walks against one stands in his idle pose.
     * 
     * @param left The least x of the middle of the hero, m.
     * @param right The greatest x of the middle of the hero, m.
     */
    public void setCage(double left, double right)
    {
        control.setCage(left, right);
    }

    /**
     * Set how far the hero of a player may go to the right, as a wall.
     * 
     * @param player The index of the player.
     * @param right The greatest x of his middle, m, {@link Double#POSITIVE_INFINITY} for no limit.
     */
    public void setStop(int player, double right)
    {
        control.setStop(player, right);
    }

    /**
     * Set the most distance between two heroes, for those who share a view (docs/remake/versus.md, "View"): its limits
     * stop them as walls do.
     * 
     * @param span The distance between their middles, m, {@link Double#POSITIVE_INFINITY} for none.
     * @param jumpRoom More distance for a hero in the air, m: a jump does not stop at once at the limit.
     * @param deadCount {@code true} to stay near the dead ones too.
     */
    public void setSpan(double span, double jumpRoom, boolean deadCount)
    {
        control.setSpan(span, jumpRoom, deadCount);
    }

    /**
     * Set the flight of the stage (hero.md, "Flight, world 6"): none, the flight of a stage where the hero on the
     * ground flies, or the flight of a boss part where the saddle of the dragon decides it
     * ({@link HeroSteed#setFlying}).
     * 
     * @param flight {@code true} for a stage of the flight.
     * @param part {@code true} in its boss part.
     */
    public void setFlight(boolean flight, boolean part)
    {
        final int mode;
        if (!flight)
        {
            mode = HeroFlight.NONE;
        }
        else
        {
            mode = part ? HeroFlight.PART : HeroFlight.STAGE;
        }
        control.setFlight(mode);
    }

    /**
     * Get the vertical offset of a picture of the mount of the ride, for its drawing and the one of its rider (hero.md,
     * "Ride, world 5": 0, -1, -2, -3, -1, 1, 1, 0, -1, -2, -4, -1, 1, 1).
     * 
     * @param mount The picture of the mount, 0 to 13.
     * @return The offset, pixels, y downwards.
     */
    public static int getMountOffset(int mount)
    {
        return HeroRide.getOffset(mount);
    }

    /**
     * Set the fight of the heroes: the package {@code fight} gives it (docs/reference/specs/hero-fight.md).
     * 
     * @param fight The fight, {@code null} for none: he never strikes and nothing hurts him.
     */
    public void setFight(HeroFight fight)
    {
        control.setFight(fight);
    }
}
