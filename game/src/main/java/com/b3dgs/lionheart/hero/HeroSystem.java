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

import com.b3dgs.lionengine.ecs.GameSystem;
import com.b3dgs.lionengine.ecs.Query;
import com.b3dgs.lionengine.ecs.TraitReader;
import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionengine.traits.Jumpable;
import com.b3dgs.lionengine.traits.Movable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.input.Actions;

/**
 * The moves of the heroes before the engine moves them, at {@code Slots.HERO}: steps 2 to 12 of
 * docs/reference/specs/hero.md, "Each frame" (the stick, the push, the speeds, the jump), then the velocity of the
 * object. The map and the objects stop him in the collision of the engine; {@link HeroContacts} reads the result.
 * Up and the jump button both jump (requirement P5). The attacks are the fight's (batch G07).
 */
final class HeroSystem implements GameSystem
{
    /** Steps from the wish of a picture to its display: at once in the remake (requirement P6). */
    public static final int PICTURE_DELAY = 0;
    /** Steps of the original: a picture wanted in a step is seen 2 steps later (hero.md, "Change of picture"). */
    public static final int ORIGINAL_PICTURE_DELAY = 2;
    /** Divisor of the speed of an object added to a jump from it: a quarter (hero.md, "Jump"). */
    private static final double PLATFORM_JUMP = 4.0;
    /** Value of the counter of the drowning that ends it (hero.md, "3. Eaten or drowned"). */
    public static final int DROWNED = 50;
    /** Steps of the death, {@code dead} at its start (hero-fight.md, "Damage and death": 75). */
    public static final int DEATH_STEPS = 75;
    /** Below this number of steps of the death left he is frozen (hero-fight.md, "Damage and death": 50). */
    public static final int DEATH_FREEZE = 50;
    /** Distance from the hands to the feet of a hanging hero, m (hero.md, "Variables", {@code spec_flags}). */
    public static final double HANG_DEPTH = Scale.toMeters(52.0);

    /** Feet under the line of the water from which he drowns, m (hero.md, "4. Water and lava"). */
    static final double DROWN_DEPTH = Scale.toMeters(64.0);
    /** Hands above the feet, m (collisions.md, "Walls, ceiling, ropes": {@code heroY - 49}). */
    static final double HANDS = Scale.toMeters(49.0);
    /** Drop at the start of a fall, m (hero.md, "Starts to fall"). */
    static final double FALL_START = Scale.toMeters(2.0);
    /** Picture of a jump (hero.md, "Up"). */
    static final int PICTURE_JUMP = 12;
    /** Picture of the rise. */
    static final int PICTURE_RISE = 13;
    /** Picture of the fall (hero.md, "12. Movement"). */
    static final int PICTURE_FALL = 14;
    /** Picture of a landing (hero.md, "Stands"). */
    static final int PICTURE_LAND = 15;
    /** Picture of the push in the air (hero.md, "9. Pushed"). */
    static final int PICTURE_HIT = 103;
    /** First picture along a rope (hero.md, "Left and right"). */
    static final int PICTURE_ROPE = 23;
    /** Picture of the turn at a ledge. */
    static final int PICTURE_LEDGE_TURN = 40;
    /** Picture of the first step of a slide, which keeps the direction (hero.md, "Left and right"). */
    static final int PICTURE_SLIDE = 16;
    /** Effect of the water (hero.md, "4. Water and lava": sound 13). */
    static final int SOUND_WATER = 13;

    /** Push counter from which he has no control (hero.md, "9. Pushed"). */
    private static final int PUSH_CONTROL = 125;
    /** Steps of the death left from which the second picture shows (hero-fight.md, "Dying by a hit": 66 to 60). */
    private static final int DEATH_SECOND = 66;
    /** Steps of the death left from which the third picture shows (59 to 50). */
    private static final int DEATH_THIRD = 59;
    /** Pictures of the frozen death by the steps left modulo 10 (49 to 1). */
    private static final int[] DEATH_FROZEN =
    {
        105, 105, 106, 106, 107, 107, 106, 106, 105, 105
    };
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
    /** First picture of the drowning. */
    private static final int DROWN_FIRST = 103;
    /** Counter of the drowning from which the second picture shows. */
    private static final int DROWN_SECOND = 10;
    /** Counter of the drowning from which the third picture shows. */
    private static final int DROWN_THIRD = 20;
    /** Last picture along a rope. */
    private static final int ROPE_LAST = 31;
    /** First position of the swing for the pictures 23 to 31 (hero.md, {@code InitiateSwinging}). */
    private static final int[] SWING_START =
    {
        2, 3, 3, 3, 2, -2, -3, -3, -2
    };
    /** A boost this small is gone, m/s. */
    private static final double EPSILON = 1.0E-9;
    /** Steps of the assisted jump after a walk off an edge and before a landing, the windows of the engine. */
    static final int ASSIST_STEPS = (int) Scale.toSteps(Jumpable.DEFAULT_COYOTE_TIME);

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
    /** The flight of the stage: {@link HeroFlight#NONE}, {@link HeroFlight#STAGE} or {@link HeroFlight#PART}. */
    private int flight = HeroFlight.NONE;
    /** The fight. */
    private HeroFight fight = NO_FIGHT;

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
     * them ({@code ScanEnemies} has no test of it).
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
     * Speed of rest of the speed entry of a hero.
     * 
     * @param hero The hero.
     * @return The speed, m/s.
     */
    double rest(Hero hero)
    {
        return hero.entryHang ? moves.hangRest[hero.entry + 1] : moves.rest[hero.entry + 1];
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
            step(hero, transformables.get(i), movables.get(i));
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
                simulation.getEvents().sound(SOUND_WATER, transformable.getX(), hero.step.startFeet);
            }
            hero.hurt.eaten = 1;
        }
        if (hero.hurt.eaten > 0)
        {
            drown(hero);
            movable.setVelocity(0.0, 0.0);
        }
        else if (hero.hurt.dead > 0)
        {
            dying(hero, movable);
        }
        else
        {
            control(hero, movable);
        }
    }

    /**
     * A step of the death (hero-fight.md, "Dying by a hit"): the stick released, the stroke counter still counted, 25
     * steps of flight with the speeds of the hit, the air brake and the gravity, through the ground and the walls (his
     * box is a trigger: the collision does not stop him), then frozen. He looks right. When the steps are over the
     * stage must restart.
     * 
     * @param hero The hero.
     * @param movable His velocity.
     */
    private void dying(Hero hero, Movable movable)
    {
        hero.hurt.dead--;
        hero.stick.reset();
        hero.stick.released = true;
        hero.hurt.freeze = hero.hurt.dead < DEATH_FREEZE;
        hero.hurt.reallyDead = hero.hurt.dead == 0;
        fight.count(hero);
        hero.right = true;
        if (hero.hurt.freeze)
        {
            movable.setVelocity(0.0, 0.0);
        }
        else
        {
            final double brake = moves.accelerations.frictionAir;
            if (hero.speedX > 0.0)
            {
                hero.speedX = Math.max(0.0, hero.speedX - brake);
            }
            else
            {
                hero.speedX = Math.min(0.0, hero.speedX + brake);
            }
            movable.setVelocity(hero.speedX, hero.speedY);
            hero.speedY = Math.max(-moves.accelerations.fastestFall, hero.speedY - moves.accelerations.gravity);
        }
        if (hero.hurt.dead > 0)
        {
            hero.picture = getDeathPicture(hero.hurt.dead);
        }
    }

    /**
     * Get the picture of the death (hero-fight.md, "Dying by a hit").
     * 
     * @param dead The steps of the death left, after the decrease, 1 to 74.
     * @return The picture.
     */
    static int getDeathPicture(int dead)
    {
        final int picture;
        if (dead > DEATH_SECOND)
        {
            picture = PICTURE_HIT;
        }
        else if (dead > DEATH_THIRD)
        {
            picture = PICTURE_HIT + 1;
        }
        else if (dead >= DEATH_FREEZE)
        {
            picture = PICTURE_HIT + 2;
        }
        else
        {
            picture = DEATH_FROZEN[dead % DEATH_FROZEN.length];
        }
        return picture;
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
        push(hero);
        HeroFlight.readOrders(hero, !hero.counters.happy && input.isDown(Actions.ATTACK));
        if (fight.count(hero))
        {
            stop(hero);
            move(hero, movable);
            return;
        }
        if (!hero.climb)
        {
            horizontal(hero);
        }
        down(hero);
        if (hero.step.letGo)
        {
            movable.setVelocity(0.0, 0.0);
        }
        else
        {
            up(hero);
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
        hero.speedX = rest(hero);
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
     * Drown (hero.md, "3. Eaten or drowned"): three pictures, then the end.
     * 
     * @param hero The hero.
     */
    private static void drown(Hero hero)
    {
        hero.right = true;
        if (hero.hurt.eaten < DROWN_SECOND)
        {
            hero.picture = DROWN_FIRST;
        }
        else if (hero.hurt.eaten < DROWN_THIRD)
        {
            hero.picture = DROWN_FIRST + 1;
        }
        else
        {
            hero.picture = DROWN_FIRST + 2;
        }
        hero.hurt.pushed = 0;
        hero.hurt.eaten = Math.min(DROWNED, hero.hurt.eaten + 1);
        hero.hurt.reallyDead |= hero.hurt.eaten >= DROWNED;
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
     * Left and right (hero.md, "Left and right").
     * 
     * @param hero The hero.
     */
    private void horizontal(Hero hero)
    {
        final int index = hero.entry + 1;
        final double min = hero.entryHang ? moves.hangMin[index] : moves.min[index];
        final double max = hero.entryHang ? moves.hangMax[index] : moves.max[index];
        double v = hero.speedX;
        boolean limited = false;
        if (hero.stick.left)
        {
            final double a = acceleration(hero, hero.right);
            if (v >= min)
            {
                v -= a;
                limited = v <= min;
                v = Math.max(v, min);
            }
        }
        else if (hero.stick.right)
        {
            final double a = acceleration(hero, !hero.right);
            if (v <= max)
            {
                v += a;
                limited = v >= max;
                v = Math.min(v, max);
            }
        }
        if (!limited)
        {
            v = friction(hero, v);
        }
        hero.speedX = v;
        direction(hero, v);
    }

    /**
     * The gain of a step, doubled when he looks the other way, and the turn while hanging.
     * 
     * @param hero The hero.
     * @param away {@code true} if he looks away from the stick.
     * @return The gain, m/s.
     */
    private double acceleration(Hero hero, boolean away)
    {
        final double a;
        if (hero.air)
        {
            a = moves.accelerations.air;
        }
        else if (hero.kneel || hero.ledge)
        {
            a = moves.accelerations.slow;
        }
        else
        {
            a = moves.accelerations.ground;
        }
        if (away && hero.hang)
        {
            turnHanging(hero);
        }
        return away ? a * moves.accelerations.turn : a;
    }

    /**
     * Turn round while hanging: the first picture along the rope, or the turn at a ledge.
     * 
     * @param hero The hero.
     */
    private void turnHanging(Hero hero)
    {
        hero.picture = PICTURE_ROPE;
        if (hero.ledge)
        {
            hero.picture = PICTURE_LEDGE_TURN;
            hero.counters.swingFrame = 0;
            hero.counters.swingLock = moves.pictures.ledge;
        }
    }

    /**
     * Move a speed towards the speed of rest by the friction.
     * 
     * @param hero The hero.
     * @param v The speed, m/s.
     * @return The new speed, m/s.
     */
    private double friction(Hero hero, double v)
    {
        final boolean side = hero.stick.left || hero.stick.right;
        double f;
        if (hero.air)
        {
            f = moves.accelerations.frictionAir;
        }
        else
        {
            f = side ? moves.accelerations.frictionSide : moves.accelerations.frictionReleased;
        }
        if (side && hero.ground < HeroContacts.SLOPE_45)
        {
            f /= moves.accelerations.frictionSideDivisor;
        }
        final double rest = rest(hero);
        if (v > rest)
        {
            return Math.max(rest, v - f);
        }
        return Math.min(rest, v + f);
    }

    /**
     * The direction follows the speed (hero.md, "Left and right", point 5).
     * 
     * @param hero The hero.
     * @param v The new speed.
     */
    private static void direction(Hero hero, double v)
    {
        if (hero.hurt.pushedFlag || hero.picture == PICTURE_SLIDE)
        {
            return;
        }
        if (Double.compare(v, 0.0) == 0)
        {
            if (hero.hang)
            {
                initiateSwinging(hero);
            }
        }
        else
        {
            hero.right = v > 0.0;
        }
    }

    /**
     * Start the swing from the picture along the rope (hero.md, {@code InitiateSwinging}).
     * 
     * @param hero The hero.
     */
    private static void initiateSwinging(Hero hero)
    {
        if (hero.picture >= PICTURE_ROPE && hero.picture <= ROPE_LAST)
        {
            hero.counters.swingLock = 0;
            hero.counters.swingFrame = SWING_START[hero.picture - PICTURE_ROPE];
            hero.counters.swingPower = hero.counters.swingFrame;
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
            hero.climb = true;
            hero.right = true;
            hero.speedX = 0.0;
            hero.jumpPower = 0.0;
            hero.counters.climbCount = moves.pictures.climbDown;
        }
        else if (hero.hang && !hero.climb)
        {
            letGo(hero);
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
     * Let go of a rope (hero.md, "Down", then "Starts to fall"): no move and no test of the map in this step; the
     * hero drops after the collision ({@link HeroContacts}).
     * 
     * @param hero The hero.
     */
    private static void letGo(Hero hero)
    {
        hero.step.letGo = true;
    }

    /**
     * Up (hero.md, "Up"): climb, boost or jump.
     * 
     * @param hero The hero.
     */
    private void up(Hero hero)
    {
        hero.assist.coyote = Math.max(0, hero.assist.coyote - 1);
        hero.assist.buffer = Math.max(0, hero.assist.buffer - 1);
        if (!hero.stick.up)
        {
            released(hero);
        }
        else if (hero.hang)
        {
            climbUp(hero);
        }
        else if (hero.air)
        {
            inAir(hero);
        }
        else if (hero.jumpPower < 0.0 && !hero.climb)
        {
            jump(hero);
        }
    }

    /**
     * Up is released: the next jump is allowed. A jump asked in the air with the assisted jump is made at the landing.
     * 
     * @param hero The hero.
     */
    private void released(Hero hero)
    {
        hero.jumpPower = Hero.JUMP_ALLOWED;
        if (hero.air && !hero.hurt.pushedFlag)
        {
            hero.picture = PICTURE_RISE;
        }
        if (!hero.air && !hero.climb && !hero.hang && hero.assist.buffer > 0)
        {
            jump(hero);
        }
    }

    /**
     * Up while hanging: he climbs up, from a horizontal rope or a ledge, if up was released.
     * 
     * @param hero The hero.
     */
    private void climbUp(Hero hero)
    {
        if (!hero.climb && hero.jumpPower < 0.0 && Double.compare(rest(hero), 0.0) == 0)
        {
            hero.counters.climbRight = hero.right;
            hero.climb = true;
            hero.right = true;
            hero.speedX = 0.0;
            hero.jumpPower = 0.0;
            hero.counters.climbCount = -1;
        }
    }

    /**
     * Up in the air: the boost, or with the assisted jump, a late jump or a jump asked before the landing.
     * 
     * @param hero The hero.
     */
    private void inAir(Hero hero)
    {
        if (hero.assist.enabled && hero.jumpPower < 0.0)
        {
            if (hero.assist.coyote > 0)
            {
                jump(hero);
                return;
            }
            hero.assist.buffer = ASSIST_STEPS;
        }
        boost(hero);
    }

    /**
     * The boost of a jump (hero.md, "Boost").
     * 
     * @param hero The hero.
     */
    private void boost(Hero hero)
    {
        if (hero.jumpPower > 0.0)
        {
            hero.jumpPower -= moves.jump.boostLoss;
            if (hero.jumpPower <= EPSILON)
            {
                hero.jumpPower = 0.0;
            }
            else
            {
                hero.speedY += hero.jumpPower;
            }
            if (hero.jumpPower <= moves.jump.boostPicture + EPSILON)
            {
                rise(hero);
            }
        }
    }

    /**
     * Show the rise, unless pushed.
     * 
     * @param hero The hero.
     */
    private static void rise(Hero hero)
    {
        if (!hero.hurt.pushedFlag)
        {
            hero.picture = PICTURE_RISE;
        }
    }

    /**
     * Jump (hero.md, "Jump"): from an object with a quarter of its speed, from a 60 degree slope down the slope.
     * 
     * @param hero The hero.
     */
    void jump(Hero hero)
    {
        hero.air = true;
        hero.wobble = false;
        hero.onRope = false;
        hero.ledge = false;
        hero.speedY = moves.jump.speed;
        hero.picture = PICTURE_JUMP;
        hero.jumpPower = hero.counters.flying ? moves.jump.boostFlying : moves.jump.boost;
        hero.assist.coyote = 0;
        hero.assist.buffer = 0;
        if (hero.ground < 0)
        {
            hero.speedX += hero.step.platformX / PLATFORM_JUMP;
            hero.speedY += hero.step.platformY / PLATFORM_JUMP;
        }
        else if (hero.ground >= HeroContacts.STEEP)
        {
            hero.jumpPower = moves.jump.boostSteep;
            hero.speedX = rest(hero) < 0.0 ? -moves.jump.speedSteep : moves.jump.speedSteep;
        }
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
