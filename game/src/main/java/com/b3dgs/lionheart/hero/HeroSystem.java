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

import java.util.HashMap;
import java.util.Map;

import com.b3dgs.lionengine.ecs.GameSystem;
import com.b3dgs.lionengine.ecs.Query;
import com.b3dgs.lionengine.ecs.TraitReader;
import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionengine.traits.Movable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.input.Actions;

/**
 * The moves of the heroes before the engine moves them, at {@code Slots.HERO}: steps 2 to 12 of
 * docs/reference/specs/hero.md, "Each frame" (the stick, the push, the speeds), then the velocity of the object. Up is
 * {@link HeroJumps}, left and right {@link HeroRun}, the ropes and ledges {@link HeroRopes}, the death
 * {@link HeroDeath}. The map and the objects stop
 * him in the collision of the engine; {@link HeroContacts} reads the result. Up and the jump button both jump
 * (requirement P5). The attacks are the fight's.
 */
final class HeroSystem implements GameSystem
{
    /** Steps from the wish of a picture to its display: at once in the remake (requirement P6). */
    static final int PICTURE_DELAY = 0;
    /** Steps of the original: a picture wanted in a step is seen 2 steps later (hero.md, "Change of picture"). */
    static final int ORIGINAL_PICTURE_DELAY = 2;
    /** Feet under the line of the water from which he drowns, m (hero.md, "4. Water and lava": 64). */
    static final double DROWN_DEPTH = Scale.toMeters(64.0);
    /** Picture of the fall (hero.md, "12. Movement": 14). */
    static final int PICTURE_FALL = 14;
    /** Picture of a landing (hero.md, "15. Stands, falls or lands": 15). */
    static final int PICTURE_LAND = 15;
    /** Picture of the push in the air (hero.md, "9. Pushed": 103). */
    static final int PICTURE_HIT = 103;
    /** Effect of the water (hero.md, "4. Water and lava": sound 13). */
    static final int SOUND_WATER = 13;
    /** Effect of the hero who sinks, never asked by the original (requirement S6; audio.md, "Which instrument"). */
    static final int SOUND_SINK = 9;
    /**
     * Step of the drowning, of 50, at which {@link #SOUND_SINK} is asked: once the lock of 20 steps of
     * {@link #SOUND_WATER}, of a higher priority, is over (docs/remake/sound.md, "The three effects").
     */
    static final int SINK_STEP = 25;
    /**
     * Least distance from the middle of a hero to a side of the map, m: the column of the border and the half of
     * his body.
     */
    private static final double BORDER = 1.25;
    /** Push counter from which he has no control (hero.md, "9. Pushed"). */
    private static final int PUSH_CONTROL = 125;

    /** No fight: he never strikes, nothing stops him. */
    private static final HeroFight NO_FIGHT = new HeroFight()
    {
        @Override
        public boolean count(Hero hero)
        {
            return false;
        }

        @Override
        public void block(Hero hero, Transformable transformable)
        {
            // Nothing blocks without a fight.
        }

        @Override
        public void strike(Hero hero, Transformable transformable)
        {
            // Nothing without a fight.
        }
    };

    /** The play. */
    private final Simulation simulation;
    /** Tables of the moves. */
    private final Moves moves;
    /** Heroes of the query. */
    private final TraitReader<Hero> heroes;
    /** Positions of the heroes of the query. */
    private final TraitReader<Transformable> transformables;
    /** Velocities of the heroes of the query. */
    private final TraitReader<Movable> movables;
    /** Objects with a hero. */
    private final Query query;
    /** Boxes of the heroes. */
    private final TraitStorage<Collidable> collidables;
    /** Line of the water, m, negative infinity for none. */
    private double water = Double.NEGATIVE_INFINITY;
    /** Line of the lava that holds the protected heroes, m, negative infinity for none. */
    private double lava = Double.NEGATIVE_INFINITY;
    /** Line of the ground of the ride ({@code fakeGround}), m, {@link Double#NaN} for none. */
    private double rideGround = Double.NaN;
    /** Counter of the ride ({@code fakeX} of the layers), pixels. */
    private int rideCounter;
    /**
     * The heroes have no ground ({@code noGround}): no ground and no wall of the map, the objects they stand on kept
     * (collisions.md, "Search on one column" 1 and "Objects").
     */
    private boolean noGround;
    /** Width of the map, m, infinite before it is known: no side stops him. */
    private double mapWidth = Double.POSITIVE_INFINITY;
    /** Left of the cage, the least x of the middle of the hero, m. */
    private double cageLeft = Double.NEGATIVE_INFINITY;
    /** Right of the cage, the greatest x of the middle of the hero, m. */
    private double cageRight = Double.POSITIVE_INFINITY;
    /** The greatest x of the middle of a hero by player, m: the end of the ground (docs/remake/coop.md, "Arrivals"). */
    private final Map<Integer, Double> stops = new HashMap<>();
    /** Most distance between the middles of two heroes, m, positive infinity for none. */
    private double span = Double.POSITIVE_INFINITY;
    /** More distance for a hero in the air, meters. */
    private double jumpRoom;
    /** {@code true} if the heroes stay near the dead ones too. */
    private boolean deadCount;
    /** The flight of the stage: {@link HeroFlight#NONE}, {@link HeroFlight#STAGE} or {@link HeroFlight#PART}. */
    private int flight = HeroFlight.NONE;
    /** The fight. */
    private HeroFight fight = NO_FIGHT;
    /** The ropes and ledges. */
    private final HeroRopes ropes;
    /** Up: the jumps and the climb. */
    private final HeroJumps jumps;
    /** The death and the drowning. */
    private final HeroDeath death;
    /** Left and right. */
    private final HeroRun run;

    /**
     * Create the system.
     * 
     * @param simulation The play.
     * @param moves The tables of the moves.
     * @param storage The storage of the heroes.
     */
    HeroSystem(Simulation simulation, Moves moves, TraitStorage<Hero> storage)
    {
        super();

        this.simulation = simulation;
        this.moves = moves;
        query = simulation.getWorld().createQuery(simulation.getTransformables(), simulation.getMovables(), storage);
        heroes = storage.createReader(query);
        transformables = simulation.getTransformables().createReader(query);
        movables = simulation.getMovables().createReader(query);
        collidables = simulation.getCollidables();
        ropes = new HeroRopes(moves, simulation);
        jumps = new HeroJumps(moves);
        death = new HeroDeath(moves);
        run = new HeroRun(moves, ropes);
    }

    /**
     * Get the feet of a hero.
     * 
     * @param transformable The position of the hero.
     * @return The bottom of his box, m.
     */
    static double feet(Transformable transformable)
    {
        return transformable.getY() - transformable.getHeight() / 2.0;
    }

    /**
     * Put the feet of a hero at a height.
     * 
     * @param transformable The position of the hero.
     * @param x The middle, m.
     * @param feet The bottom of his box, m.
     */
    static void place(Transformable transformable, double x, double feet)
    {
        transformable.setPosition(x, feet + transformable.getHeight() / 2.0);
    }

    /**
     * Set the line of the water of the stage.
     * 
     * @param line The line, m, y upwards, {@link Double#NEGATIVE_INFINITY} for none.
     */
    void setWaterLine(double line)
    {
        water = line;
    }

    /**
     * Set the line of the lava that holds the protected heroes ({@link Heroes#protect(double)}).
     * 
     * @param line The line, m, y upwards, {@link Double#NEGATIVE_INFINITY} for none.
     */
    void setLavaLine(double line)
    {
        lava = line;
    }

    /**
     * Get the line that holds a protected hero (requirement P11): the depth of the water where he would drown or the
     * one of the lava where it would hurt him.
     * 
     * @param hero The hero.
     * @return The line, m, y upwards, {@link Double#NEGATIVE_INFINITY} for none, always for a hero not protected.
     */
    double getSafeLine(Hero hero)
    {
        return hero.hurt.safe ? Math.max(water - DROWN_DEPTH, lava - Heroes.LAVA_DEPTH) : Double.NEGATIVE_INFINITY;
    }

    /**
     * Set the ride of the stage (hero.md, "Ride, world 5"): the line of its ground, under which there is nothing.
     * 
     * @param line The line, m, y upwards, {@link Double#NaN} for no ride.
     */
    void setRideGround(double line)
    {
        rideGround = line;
    }

    /**
     * Set whether the heroes have no ground ({@code noGround}, collisions.md, "TestBlocks" and "Search on one column"):
     * the map gives them neither ground nor wall; the objects they stand on, as the saddle of the dragon, still hold
     * them (collisions.md, "Objects": that search has no
     * test of it).
     * 
     * @param noGround {@code true} for no ground.
     */
    void setNoGround(boolean noGround)
    {
        this.noGround = noGround;
    }

    /**
     * Tell whether the heroes have no ground of the map ({@code noGround}).
     * 
     * @return {@code true} for no ground.
     */
    boolean isNoGround()
    {
        return noGround;
    }

    /**
     * Set the width of the map: its first and last columns stop the heroes as walls, where its cells are none.
     * 
     * @param width The width, m.
     */
    void setMapWidth(double width)
    {
        mapWidth = width;
    }

    /**
     * Set the cage of a boss part, whose limits stop the heroes as walls.
     * 
     * @param left The least x of the middle of the hero, m.
     * @param right The greatest x of the middle of the hero, m.
     */
    void setCage(double left, double right)
    {
        cageLeft = left;
        cageRight = right;
    }

    /**
     * Set how far the hero of a player may go to the right, as a wall.
     * 
     * @param player The index of the player.
     * @param right The greatest x of his middle, m, positive infinity for no limit.
     */
    void setStop(int player, double right)
    {
        stops.put(Integer.valueOf(player), Double.valueOf(right));
    }

    /**
     * Set the most distance between two heroes, whose limits stop them as walls.
     * 
     * @param span The distance between their middles, m, positive infinity for none.
     * @param jumpRoom More distance for a hero in the air, m.
     * @param deadCount {@code true} to stay near the dead ones too.
     */
    void setSpan(double span, double jumpRoom, boolean deadCount)
    {
        this.span = span;
        this.jumpRoom = jumpRoom;
        this.deadCount = deadCount;
    }

    /**
     * Tell if a hero is in the play: the simulation has him as the one of his player.
     * 
     * @param id The object of the hero.
     * @param hero The hero.
     * @return {@code true} if he is, {@code false} while he waits after a death.
     */
    boolean isIn(long id, Hero hero)
    {
        return simulation.getHero(hero.player) == id;
    }

    /**
     * Get the limit of the heroes on the left: the cage, or the side of the map without a cage.
     * 
     * @return The least x of the middle of a hero, m.
     */
    private double getLeft()
    {
        return Double.isInfinite(cageLeft) && !Double.isInfinite(mapWidth) ? BORDER : cageLeft;
    }

    /**
     * Get the limit of a hero on the right: the cage, or the side of the map without a cage, or his stop before it.
     * 
     * @param hero The hero.
     * @return The greatest x of his middle, m.
     */
    private double getRight(Hero hero)
    {
        final double stop = stops.getOrDefault(Integer.valueOf(hero.player), Double.POSITIVE_INFINITY).doubleValue();
        return Math.min(Double.isInfinite(cageRight) ? mapWidth - BORDER : cageRight, stop);
    }

    /**
     * Put a hero out of the cage, or of the map without a cage, on its limit, and a hero too far from another one where
     * he may be: the distance is the one to the place of the other at the start of the step, so that the order of the
     * heroes changes nothing, and he is never moved behind his own place at the start of the step.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @return {@code true} if he was out of it.
     */
    boolean cage(Hero hero, Transformable transformable)
    {
        double left = getLeft();
        double right = getRight(hero);
        if (!Double.isInfinite(span))
        {
            final double start = transformable.getPreviousX();
            for (int i = 0; i < query.getCount(); i++)
            {
                final Hero near = heroes.get(i);
                if (near != hero && isIn(query.getId(i), near) && (deadCount || near.isLiving()))
                {
                    final double other = transformables.get(i).getPreviousX();
                    final double room = hero.air ? span + jumpRoom : span;
                    final double back = Math.min(start, other - room);
                    final double front = Math.max(start, other + room);
                    left = Math.max(left, back);
                    right = Math.min(right, front);
                }
            }
        }
        final double x = Math.clamp(transformable.getX(), left, Math.max(left, right));
        final boolean out = Double.compare(x, transformable.getX()) != 0;
        if (out)
        {
            transformable.setPosition(x, transformable.getY());
        }
        return out;
    }

    /**
     * Set the flight of the stage (hero.md, "Flight, world 6").
     * 
     * @param flight {@link HeroFlight#NONE}, {@link HeroFlight#STAGE} or {@link HeroFlight#PART}.
     */
    void setFlight(int flight)
    {
        this.flight = flight;
    }

    /**
     * Get the flight of the stage.
     * 
     * @return {@link HeroFlight#NONE}, {@link HeroFlight#STAGE} or {@link HeroFlight#PART}.
     */
    int getFlight()
    {
        return flight;
    }

    /**
     * Get the line where the mount of the ride is, none in a stage of the flight, whose invented ground has no mount.
     * 
     * @return The line, m, y upwards, {@link Double#NaN} for no mount.
     */
    double getRideLine()
    {
        return flight == HeroFlight.NONE ? rideGround : Double.NaN;
    }

    /**
     * Get the line of the ground of the ride.
     * 
     * @return The line, m, y upwards, {@link Double#NaN} for no ride.
     */
    double getRideGround()
    {
        return rideGround;
    }

    /**
     * Get the query of the heroes.
     * 
     * @return The query.
     */
    Query getQuery()
    {
        return query;
    }

    /**
     * Get the ropes and ledges.
     * 
     * @return The ropes.
     */
    HeroRopes getRopes()
    {
        return ropes;
    }

    /**
     * Start a fall: hero.md, "Falls". The speed entry becomes flat, the gravity acts.
     * 
     * @param moves The tables of the moves.
     * @param hero The hero.
     */
    static void falls(Moves moves, Hero hero)
    {
        hero.entry = 0;
        hero.entryHang = false;
        hero.ground = 0;
        hero.speedY = Math.max(-moves.accelerations.fastestFall, hero.speedY - moves.accelerations.gravity);
    }

    @Override
    public void update(double stepSeconds)
    {
        final boolean ride = !Double.isNaN(rideGround);
        if (ride)
        {
            rideCounter += Heroes.RIDE_COUNTER;
        }
        for (int i = 0; i < query.getCount(); i++)
        {
            final Hero hero = heroes.get(i);
            if (ride)
            {
                hero.counters.mount = HeroRide.getMount(rideCounter);
            }
            final long id = query.getId(i);
            if (collidables.has(id))
            {
                collidables.get(id).setTrigger(hero.hurt.dead > 0);
            }
            if (!isIn(id, hero))
            {
                movables.get(i).setVelocity(0.0, 0.0);
                ropes.prepare(id, hero, true);
                continue;
            }
            step(hero, transformables.get(i), movables.get(i));
            if (noGround)
            {
                hero.climb = false;
            }
            ropes.prepare(id, hero, noGround || HeroContacts.isLoose(hero));
        }
    }

    /**
     * Set the fight of the heroes.
     * 
     * @param fight The fight, {@code null} for none.
     */
    void setFight(HeroFight fight)
    {
        this.fight = fight != null ? fight : NO_FIGHT;
    }

    /**
     * Get the fight of the heroes.
     * 
     * @return The fight, one that does nothing if none was given.
     */
    HeroFight getFight()
    {
        return fight;
    }

    /**
     * Run a step of a hero; nothing but a still velocity while he flies by the mouse of the cheat mode
     * ({@link HeroSteed#isCheatFlight()}).
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param movable His velocity.
     */
    private void step(Hero hero, Transformable transformable, Movable movable)
    {
        hero.stick.readFire(simulation.getInput(hero.player).isDown(Actions.ATTACK));
        if (hero.cheatFlight)
        {
            movable.setVelocity(0.0, 0.0);
            return;
        }
        begin(hero, transformable);
        if (!hero.hurt.safe && hero.hurt.eaten == 0 && hero.step.startFeet <= water - DROWN_DEPTH)
        {
            if (hero.hurt.dead == 0)
            {
                simulation.getEvents()
                          .heroSound(hero.player, SOUND_WATER, transformable.getX(), hero.step.startFeet);
            }
            hero.hurt.eaten = 1;
            hero.hurt.sinking = true;
        }
        if (hero.hurt.eaten > 0)
        {
            if (hero.hurt.sinking && hero.hurt.eaten == SINK_STEP)
            {
                simulation.getEvents().newSound(hero.player, SOUND_SINK, transformable.getX(), hero.step.startFeet);
            }
            HeroDeath.drown(hero);
            movable.setVelocity(0.0, 0.0);
        }
        else if (hero.hurt.dead > 0)
        {
            death.die(hero, movable, fight);
        }
        else
        {
            control(hero, movable);
        }
    }

    /**
     * Move a hero by his stick (hero.md, steps 7 to 13).
     * 
     * @param hero The hero.
     * @param movable His velocity.
     */
    private void control(Hero hero, Movable movable)
    {
        final InputState input = simulation.getInput(hero.player);
        readInput(hero, input);
        if (hero.counters.halted && !hero.stick.left)
        {
            hero.speedX = 0.0;
        }
        push(hero);
        HeroFlight.readOrders(hero,
                              !hero.counters.happy
                                    && !hero.stick.isFireTaken()
                                    && input.isDown(Actions.ATTACK));
        if (fight.count(hero))
        {
            stop(hero);
            move(hero, movable);
            return;
        }
        if (!hero.climb)
        {
            run.horizontal(hero);
        }
        down(hero);
        if (hero.step.letGo)
        {
            movable.setVelocity(0.0, 0.0);
        }
        else
        {
            jumps.up(hero, run.rest(hero));
            move(hero, movable);
        }
    }

    /**
     * He stops for the fight (hero-fight.md, "Stroke counter", point 4): the resting speed of his ground or rope,
     * turned to its side if not 0, a jump allowed again; he stays on his knees if he was.
     * 
     * @param hero The hero.
     */
    private void stop(Hero hero)
    {
        hero.speedX = run.rest(hero);
        if (Double.compare(hero.speedX, 0.0) != 0)
        {
            hero.right = hero.speedX > 0.0;
        }
        hero.jumpPower = Hero.JUMP_ALLOWED;
    }

    /**
     * Save the start of the step (hero.md, "2. Objects") and clear the contacts of the previous one.
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    private static void begin(Hero hero, Transformable transformable)
    {
        hero.step.startX = transformable.getX();
        hero.step.startFeet = feet(transformable);
        hero.step.oldGround = hero.ground;
        hero.step.storedSpeedX = hero.speedX;
        hero.step.storedSpeedY = hero.speedY;
        hero.step.letGo = false;
        hero.step.ceiling = false;
        hero.step.wall = false;
        hero.step.floor = false;
        hero.step.hazard = 0;
        hero.step.landing = false;
        hero.step.platform = World.NO_OBJECT;
    }

    /**
     * Read the stick of the step (hero.md, "7. Joystick"): right wins over left, down over up; the jump button is up.
     * With 2 buttons ({@link HeroStick#isJumpWithUp()} off, menu.md "What the values change in the game", {@code sega})
     * the stick up alone no longer jumps, but hanging on a rope or a ledge both climb; in a flight the stick up stays
     * the move up. In the pose of the victory the stick and fire are read as released (hero.md, "6. Victory", point 3).
     * 
     * @param hero The hero.
     * @param input The input of his player.
     */
    private void readInput(Hero hero, InputState input)
    {
        hero.stick.right = input.isDown(Actions.RIGHT);
        hero.stick.left = input.isDown(Actions.LEFT) && !hero.stick.right;
        hero.stick.down = input.isDown(Actions.DOWN);
        final boolean stickUp = input.isDown(Actions.UP) && !hero.stick.down;
        final boolean upJumps = hero.stick.isJumpWithUp() || hero.hang || flight != HeroFlight.NONE;
        hero.stick.up = stickUp && upJumps || input.isDown(Actions.JUMP);
        hero.stick.released = false;
        if (hero.counters.happy)
        {
            hero.stick.reset();
            hero.stick.released = true;
        }
    }

    /**
     * Count the push (hero.md, "9. Pushed"): no control while the counter is 125 or more.
     * 
     * @param hero The hero.
     */
    private static void push(Hero hero)
    {
        if (hero.hurt.pushed > 0)
        {
            hero.hurt.pushedFlag = hero.hurt.pushed >= PUSH_CONTROL;
            if (hero.hurt.pushedFlag)
            {
                hero.stick.left = false;
                hero.stick.right = false;
                hero.stick.down = false;
                hero.stick.up = false;
                hero.stick.released = true;
                hero.picture = hero.air ? PICTURE_HIT : hero.picture;
            }
            hero.hurt.pushed--;
        }
    }

    /**
     * Down (hero.md, "Down"): climb down a rope, let go, or kneel; nothing on the mount ({@code riding}).
     * 
     * @param hero The hero.
     */
    private void down(Hero hero)
    {
        hero.kneel = false;
        if (isDownIgnored(hero))
        {
            return;
        }
        if (hero.onRope)
        {
            ropes.climbDown(hero);
        }
        else if (hero.hang && !hero.climb)
        {
            HeroRopes.letGo(hero);
        }
        else if (!hero.climb && hero.ground < HeroContacts.SLOPE_45)
        {
            hero.hang = false;
            hero.ledge = false;
            hero.kneel = true;
            hero.landed = 0;
            hero.speedX = 0.0;
        }
    }

    /**
     * Tell whether down does nothing: released, in the air, on the mount, or climbing down a rope already.
     * 
     * @param hero The hero.
     * @return {@code true} if down is ignored.
     */
    private static boolean isDownIgnored(Hero hero)
    {
        final boolean busy = hero.air || hero.counters.riding;
        return !hero.stick.down || busy || hero.onRope && hero.climb;
    }

    /**
     * The velocity of the step (hero.md, "12. Movement"). On the ground he is pressed against it by his tolerance, so
     * that the engine keeps him on the slopes and on the objects that carry him.
     * 
     * @param hero The hero.
     * @param movable His velocity.
     */
    private void move(Hero hero, Movable movable)
    {
        if (hero.speedY < 0.0 && !hero.hurt.pushedFlag)
        {
            hero.picture = PICTURE_FALL;
        }
        if (hero.air)
        {
            movable.setVelocity(hero.speedX, hero.speedY);
        }
        else
        {
            final int index = hero.ground < 0 ? 1 : hero.ground + 1;
            movable.setVelocity(hero.speedX, -moves.tolerance[index] / Scale.STEP_SECONDS);
        }
    }
}
