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
import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.Slope;
import com.b3dgs.lionengine.physics.TileShapes;
import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionengine.traits.CollisionRole;
import com.b3dgs.lionengine.traits.CollisionSystem;
import com.b3dgs.lionengine.traits.GroundContact;
import com.b3dgs.lionengine.traits.GroundProbe;
import com.b3dgs.lionengine.traits.Movable;
import com.b3dgs.lionengine.traits.MoverSide;
import com.b3dgs.lionengine.traits.SolidContactListener;
import com.b3dgs.lionengine.traits.TileContactListener;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;

/**
 * The hero against the map and the objects, after the collision of the engine, at {@link #SLOT}: steps 13 to 15 and
 * 19 of docs/reference/specs/hero.md, "Each frame", and docs/reference/specs/collisions.md, "Each frame". The engine
 * stops him at the walls, the ceilings and the floors and carries him on the objects; this system reads where he is,
 * catches the ropes and the ledges, decides whether he stands, lands or falls, and chooses his picture.
 */
final class HeroContacts implements GameSystem, TileContactListener, SolidContactListener
{
    /** Slot of the system: just after the collision of the engine, before the fight. */
    public static final int SLOT = Slots.HERO_CONTACTS;
    /** First ground type of the 60 degree slopes (hero.md, "Speeds by ground type"). */
    static final int STEEP = 6;
    /** First ground type of the 45 degree slopes. */
    static final int SLOPE_45 = 4;

    /** Speed after a head crash, m/s, downwards (hero.md, "13. Walls, ceiling, rope"). */
    private static final double CEILING_SPEED = Scale.toSpeed(1.0);
    /** Upward speed on damaging or deadly ground, m/s (hero.md, "14. Ground"). */
    private static final double HAZARD_SPEED = Scale.toSpeed(6.0);
    /** Lift on damaging or deadly ground, m. */
    private static final double HAZARD_LIFT = Scale.toMeters(1.0);
    /** Distance of the ground that hurts, m (requirement B11: 4 pixels at most). */
    private static final double HAZARD_REACH = Scale.toMeters(4.0);
    /** Distance between the two feet, m (collisions.md: {@code heroX + 12} and {@code heroX + 19}). */
    private static final double FEET_DISTANCE = Scale.toMeters(7.0);
    /** Highest step he walks up, m (collisions.md, "For one foot": 15 pixels). */
    private static final double STEP_UP = Scale.toMeters(15.0);
    /** Lowest ground found under a foot, and the difference of the feet that keeps only the higher one, m. */
    private static final double FOOT_DROP = Scale.toMeters(16.0);
    /** Most whole speed counted for the swing of a catch (hero.md, "Catches a rope or ledge"). */
    private static final int SWING_MAX = 3;
    /** Gradient from which a slope is 45 degrees. */
    private static final double GRADIENT_45 = 0.75;
    /** Gradient from which a slope is 60 degrees. */
    private static final double GRADIENT_60 = 1.5;
    /** Distance of a slope to the line found, m. */
    private static final double SLOPE_NEAR = Scale.toMeters(1.0);
    /** Margin of the old feet over the old top of an object, m (collisions.md, {@code ScanEnemies}: one pixel). */
    private static final double OBJECT_MARGIN = Scale.toMeters(1.0);
    /** Distance under which two heights are the same, m. */
    private static final double EPSILON = 1.0E-6;
    /** Slopes read around a point. */
    private static final int SLOPE_COUNT = 8;

    /** Tables of the moves. */
    private final Moves moves;
    /** The system before the collision, which holds the fight. */
    private final HeroSystem control;
    /** The pictures. */
    private final HeroPoses poses;
    /** Heroes. */
    private final TraitStorage<Hero> heroes;
    /** Positions of the objects. */
    private final TraitStorage<Transformable> transformables;
    /** Velocities of the objects. */
    private final TraitStorage<Movable> movables;
    /** Boxes of the objects. */
    private final TraitStorage<Collidable> collidables;
    /** The objects with a hero. */
    private final Query query;
    /** The collision of the play. */
    private final CollisionSystem collision;
    /** Ground under the feet. */
    private final GroundProbe probe;
    /** Result of the probe. */
    private final GroundContact contact = new GroundContact();
    /** Area of the search of a slope. */
    private final Box area = new Box();
    /** Slopes found. */
    private final Slope[] slopes = new Slope[SLOPE_COUNT];
    /** Ground found by {@link #ground(Hero, double, double)}, m, {@link Double#NaN} for none. */
    private double line;
    /** Feet with ground found by {@link #ground(Hero, double, double)}, {@link GroundContact} values. */
    private int feet;
    /** Marks of the ground found. */
    private int marks;
    /** Ground type found: the greater of the feet, the right one if equal (collisions.md, "Both feet"). */
    private int type;
    /** The line found is the ground of the ride (collisions.md, "Invented ground"). */
    private boolean invented;
    /** The line found is the one that holds a protected hero in the water or the lava (requirement P11). */
    private boolean held;

    /**
     * Create the system, without listening to the contacts of the collision: {@link #create} does both.
     * 
     * @param simulation The play.
     * @param moves The tables of the moves.
     * @param heroes The storage of the heroes.
     * @param control The system before the collision.
     */
    private HeroContacts(Simulation simulation, Moves moves, TraitStorage<Hero> heroes, HeroSystem control)
    {
        super();

        this.moves = moves;
        this.heroes = heroes;
        this.control = control;
        poses = new HeroPoses(moves, simulation.getRandom());
        transformables = simulation.getTransformables();
        movables = simulation.getMovables();
        collidables = simulation.getCollidables();
        query = control.getQuery();
        collision = simulation.getCollision();
        probe = new GroundProbe(collision);
        for (int i = 0; i < slopes.length; i++)
        {
            slopes[i] = new Slope();
        }
    }

    /**
     * Create the system and listen to the contacts of the collision.
     * 
     * @param simulation The play.
     * @param moves The tables of the moves.
     * @param heroes The storage of the heroes.
     * @param control The system before the collision.
     * @return The system, listening to the collision of the play.
     */
    static HeroContacts create(Simulation simulation, Moves moves, TraitStorage<Hero> heroes, HeroSystem control)
    {
        final HeroContacts contacts = new HeroContacts(simulation, moves, heroes, control);
        contacts.collision.addTileContactListener(contacts);
        contacts.collision.addSolidContactListener(contacts);
        return contacts;
    }

    /**
     * Tell whether a ground type goes up in the direction of a speed.
     * 
     * @param ground The ground type.
     * @param speed The speed, positive to the right.
     * @return {@code true} if he moves up the slope.
     */
    static boolean goesUp(int ground, double speed)
    {
        return ground % 2 == 0 ? speed < 0.0 : speed > 0.0;
    }

    @Override
    public void onTileContact(long object, MoverSide side, Box shape)
    {
        if (heroes.has(object))
        {
            final Hero hero = heroes.get(object);
            final boolean map = !control.isNoGround();
            hero.step.ceiling |= map && side == MoverSide.CEILING;
            hero.step.wall |= map && (side == MoverSide.LEFT || side == MoverSide.RIGHT);
            hero.step.floor |= map && side == MoverSide.FLOOR;
        }
    }

    @Override
    public void onSolidContact(long object, long solid, MoverSide side)
    {
        if (heroes.has(object))
        {
            final Hero hero = heroes.get(object);
            if (side == MoverSide.FLOOR)
            {
                hero.step.platform = solid;
            }
            else
            {
                hero.step.wall |= side == MoverSide.LEFT || side == MoverSide.RIGHT;
                hero.step.ceiling |= side == MoverSide.CEILING;
            }
        }
    }

    @Override
    public void update(double stepSeconds)
    {
        for (int i = 0; i < query.getCount(); i++)
        {
            final long id = query.getId(i);
            step(heroes.get(id), transformables.get(id));
        }
    }

    /**
     * Tell whether no ground holds a hero: eaten, dying, or flying by the mouse of the cheat mode.
     * 
     * @param hero The hero.
     * @return {@code true} if no ground holds him.
     */
    private static boolean isLoose(Hero hero)
    {
        return hero.hurt.eaten > 0 || hero.hurt.dead > 0 || hero.cheatFlight;
    }

    /**
     * Run the step of a hero after the collision; as for a dying hero, no ground holds him while he flies by the
     * mouse of the cheat mode.
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    private void step(Hero hero, Transformable transformable)
    {
        if (isLoose(hero))
        {
            keepOverRide(transformable);
            HeroPoses.show(hero);
            return;
        }
        if (hero.step.letGo)
        {
            letGo(hero, transformable);
        }
        else
        {
            if (hero.step.ceiling && hero.speedY > 0.0)
            {
                hero.speedY = -CEILING_SPEED;
                hero.jumpPower = 0.0;
            }
            if (hero.step.wall)
            {
                hero.speedX = 0.0;
            }
            invented = false;
            if (!catchLine(hero, transformable))
            {
                stand(hero, transformable);
            }
            hero.counters.riding = invented && hero.step.platform == World.NO_OBJECT;
            hero.counters.mounted = hero.counters.riding && control.getFlight() == HeroFlight.NONE;
            control.getFight().block(hero, transformable);
            poses.update(hero, transformable, control.getFlight());
        }
        control.getFight().strike(hero, transformable);
        HeroPoses.show(hero);
    }

    /**
     * Keep a dying hero over the ground of the ride (hero.md, "17. Store": in world 5 he does not go below
     * {@code fakeGround}; hero-fight.md, "Dying by a hit").
     * 
     * @param transformable His position.
     */
    private void keepOverRide(Transformable transformable)
    {
        final double ride = control.getRideGround();
        if (!Double.isNaN(ride) && HeroSystem.feet(transformable) < ride)
        {
            HeroSystem.place(transformable, transformable.getX(), ride);
        }
    }

    /**
     * He let go of a rope in this step (hero.md, "Down"): he starts to fall at once, without a test of the map.
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    private void letGo(Hero hero, Transformable transformable)
    {
        startFall(hero, transformable);
        hero.assist.coyote = 0;
    }

    /**
     * Catch a rope or a ledge with the hands (collisions.md, "Walls, ceiling, ropes"; hero.md, "Catches a rope or
     * ledge"): in the air or from an object, not rising, down released, the hands crossed its line in this step.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @return {@code true} if caught.
     */
    private boolean catchLine(Hero hero, Transformable transformable)
    {
        boolean caught = false;
        if (canCatch(hero))
        {
            caught = findLine(hero, transformable);
        }
        return caught;
    }

    /**
     * Tell whether he may catch a line: in the air or from an object, not hanging, not rising, down released.
     * 
     * @param hero The hero.
     * @return {@code true} if he may catch.
     */
    private static boolean canCatch(Hero hero)
    {
        final boolean free = hero.air || hero.step.oldGround < 0;
        return free && !hero.hang && !hero.stick.down && hero.step.storedSpeedY <= 0.0;
    }

    /**
     * Find a rope or a ledge whose line the hands crossed in this step, and hang from it.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @return {@code true} if caught.
     */
    private boolean findLine(Hero hero, Transformable transformable)
    {
        final double start = hero.step.startFeet + HeroSystem.HANDS;
        final double end = HeroSystem.feet(transformable) + HeroSystem.HANDS;
        boolean found = false;
        if (end <= start)
        {
            probe.probe(transformable.getX(), start + EPSILON, 0.0, EPSILON, start - end + 2.0 * EPSILON, contact);
            found = contact.isFound(GroundContact.LEFT)
                    && (contact.getMarks(GroundContact.LEFT) & (Marks.ROPE | Marks.CLIMBING)) != 0;
            if (found)
            {
                grab(hero, transformable, contact.getHeight(GroundContact.LEFT), contact.getMarks(GroundContact.LEFT));
            }
        }
        return found;
    }

    /**
     * Hang from the line caught: hands on it, both speeds 0, the swing started by the speed he had.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param y The line, m.
     * @param found The marks of the line.
     */
    private void grab(Hero hero, Transformable transformable, double y, int found)
    {
        HeroSystem.place(transformable, transformable.getX(), y);
        hero.speedX = 0.0;
        hero.speedY = 0.0;
        hero.hang = true;
        hero.air = false;
        hero.landed = 0;
        hero.counters.swingFrame = 0;
        hero.counters.swingLock = 0;
        hero.assist.coyote = 0;
        hero.ledge = (found & Marks.CLIMBING) != 0;
        hero.ground = slope(transformable.getX(), y);
        hero.entry = hero.ground;
        hero.entryHang = true;
        if (hero.ground == 0)
        {
            final int d = (int) Math.floor(Scale.toPixels(hero.step.storedSpeedX * Scale.STEP_SECONDS));
            if (d != 0)
            {
                hero.right = d > 0;
            }
            hero.counters.swingPower = Math.min(Math.abs(d) + 1, SWING_MAX);
        }
        else
        {
            hero.counters.swingPower = SWING_MAX;
        }
    }

    /**
     * Stand, land or fall (hero.md, "14. Ground" and "15. Stands, falls or lands").
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    private void stand(Hero hero, Transformable transformable)
    {
        final double x = transformable.getX();
        final double bottom = HeroSystem.feet(transformable);
        final boolean object = hero.step.platform != World.NO_OBJECT;
        ground(hero, x, bottom);
        boolean thrown = false;
        if (object)
        {
            type = MovesFile.OBJECT;
            readPlatform(hero);
            onObject(hero, x, bottom);
        }
        else if (!Double.isNaN(line))
        {
            onRope(hero);
            balance(hero);
            thrown = hazard(hero, transformable, hero.air ? bottom : hero.step.startFeet);
        }
        if (thrown)
        {
            HeroSystem.falls(moves, hero);
        }
        else if (isBlocked(hero, object))
        {
            HeroSystem.place(transformable, hero.step.startX, hero.step.startFeet);
            hero.speedX = 0.0;
            stands(hero, transformable, hero.step.startFeet, hero.step.oldGround);
        }
        else
        {
            decide(hero, transformable, object, type);
        }
    }

    /**
     * Tell whether a 60 degree slope blocks him (hero.md, "Blocked by a 60 degree slope"): on the ground, from a
     * gentler type, going up.
     * 
     * @param hero The hero.
     * @param object {@code true} if an object carries him.
     * @return {@code true} if blocked.
     */
    private boolean isBlocked(Hero hero, boolean object)
    {
        final boolean steep = type >= STEEP && hero.step.oldGround < STEEP;
        return steep && !hero.air && !object && line > hero.step.startFeet + EPSILON;
    }

    /**
     * The first case of step 15 that applies.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param object {@code true} if an object carries him.
     * @param type The ground type found.
     */
    private void decide(Hero hero, Transformable transformable, boolean object, int type)
    {
        final double bottom = HeroSystem.feet(transformable);
        final boolean found = !Double.isNaN(line);
        if (object)
        {
            stands(hero, transformable, bottom, type);
        }
        else if (hero.step.oldGround < 0 && !hero.air)
        {
            hero.speedX += hero.step.platformX / 2.0;
            hero.speedY += hero.step.platformY / 2.0;
            startFall(hero, transformable);
        }
        else if (hero.air)
        {
            land(hero, transformable, found, type);
        }
        else if (found && Math.abs(line - hero.step.startFeet) <= moves.tolerance[type + 1] + EPSILON)
        {
            stands(hero, transformable, line, type);
        }
        else
        {
            startFall(hero, transformable);
        }
    }

    /**
     * In the air: he lands on the ground found at his feet, else he falls. A rope stopped him in the engine: he goes
     * through it, at the place his speed gives.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param found {@code true} if a ground was found.
     * @param type The ground type found.
     */
    private void land(Hero hero, Transformable transformable, boolean found, int type)
    {
        final double bottom = HeroSystem.feet(transformable);
        final double reach = hero.step.floor ? moves.tolerance[type + 1] : 0.0;
        final boolean through = (invented || held) && bottom <= line + EPSILON;
        if (found && hero.speedY <= 0.0 && (Math.abs(line - bottom) <= reach + EPSILON || through))
        {
            stands(hero, transformable, line, type);
        }
        else
        {
            if (hero.step.floor)
            {
                HeroSystem.place(transformable,
                                 transformable.getX(),
                                 hero.step.startFeet + hero.speedY * Scale.STEP_SECONDS);
            }
            HeroSystem.falls(moves, hero);
        }
    }

    /**
     * Stand on the ground (hero.md, "Stands"), and land if he was in the air.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param y The line of the ground, m.
     * @param type The ground type.
     */
    private void stands(Hero hero, Transformable transformable, double y, int type)
    {
        hero.speedY = 0.0;
        HeroSystem.place(transformable, transformable.getX(), y);
        hero.ground = type;
        hero.entry = type;
        hero.entryHang = hero.hang && type >= 0;
        hero.assist.coyote = 0;
        if (hero.air)
        {
            hero.step.landing = true;
            hero.picture = HeroSystem.PICTURE_LAND;
            hero.landed = moves.pictures.landing;
            hero.counters.animCount = 0.0;
            hero.air = false;
            if (type >= SLOPE_45 && goesUp(type, hero.speedX))
            {
                hero.speedX = 0.0;
            }
        }
    }

    /**
     * Start to fall (hero.md, "Starts to fall"): 2 pixels lower, 52 more from a rope.
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    private void startFall(Hero hero, Transformable transformable)
    {
        hero.air = true;
        hero.picture = HeroSystem.PICTURE_FALL;
        hero.wobble = false;
        hero.onRope = false;
        double y = hero.step.startFeet - HeroSystem.FALL_START;
        if (hero.hang)
        {
            hero.hang = false;
            hero.ledge = false;
            hero.climb = false;
            y -= HeroSystem.HANG_DEPTH;
        }
        HeroSystem.place(transformable, transformable.getX(), y);
        hero.assist.coyote = hero.assist.enabled ? HeroSystem.ASSIST_STEPS : 0;
        HeroSystem.falls(moves, hero);
    }

    /**
     * Read the speed of the object that carries him.
     * 
     * @param hero The hero.
     */
    private void readPlatform(Hero hero)
    {
        if (movables.has(hero.step.platform))
        {
            final Movable movable = movables.get(hero.step.platform);
            hero.step.platformX = movable.getVelocityX();
            hero.step.platformY = movable.getVelocityY();
        }
        else
        {
            hero.step.platformX = 0.0;
            hero.step.platformY = 0.0;
        }
    }

    /**
     * Balance on an object (collisions.md, "Ground", "Objects" and "Balance"): each foot is searched among the
     * walkable objects at its column ({@code ScanEnemies}), so a foot beyond the side of the box has no ground and he
     * wobbles at its edge as at the edge of the map. The map does not count for a foot here, even with ground at the
     * same height beside the object; two objects side by side, one under each foot, are both feet. Taking the object
     * clears {@code FORCE_WACKELN} (rule 3 of the choice).
     * 
     * @param hero The hero.
     * @param x The middle of the body, m.
     * @param bottom The feet, m.
     */
    private void onObject(Hero hero, double x, double bottom)
    {
        hero.onRope = false;
        if (collidables.has(hero.step.platform) && transformables.has(hero.step.platform))
        {
            final boolean left = isFootOnObject(hero, x - FEET_DISTANCE / 2.0, bottom);
            final boolean right = isFootOnObject(hero, x + FEET_DISTANCE / 2.0, bottom);
            feet = chooseFeet(left, right, 0.0);
            if (feet != GroundContact.NONE)
            {
                balance(hero);
            }
        }
    }

    /**
     * Tell whether a foot stands on a walkable object: the one that carries him, or another walkable object whose
     * column holds the foot, whose top is not under the feet and whose old top was not above his old feet
     * (collisions.md, "Objects", {@code ScanEnemies}).
     * 
     * @param hero The hero.
     * @param column The column of the foot, m.
     * @param bottom The feet, m.
     * @return {@code true} if the foot has an object under it.
     */
    private boolean isFootOnObject(Hero hero, double column, double bottom)
    {
        boolean found = isOnObject(column, hero.step.platform);
        final Query objects = collision.getQuery();
        for (int i = 0; i < objects.getCount() && !found; i++)
        {
            final long id = objects.getId(i);
            if (id != hero.step.platform && isWalkable(id) && isOnObject(column, id))
            {
                final Collidable box = collidables.get(id);
                final Transformable place = transformables.get(id);
                final double top = place.getY() + box.getOffsetY() + box.getHeight() / 2.0;
                final double oldTop = place.getPreviousY() + box.getOffsetY() + box.getHeight() / 2.0;
                found = top >= bottom - EPSILON && hero.step.startFeet + OBJECT_MARGIN >= oldTop - EPSILON;
            }
        }
        return found;
    }

    /**
     * Tell whether an object is a walkable object for the heroes: a platform box, not a trigger, on a layer of the
     * heroes.
     * 
     * @param id The object.
     * @return {@code true} if a hero can stand on it.
     */
    private boolean isWalkable(long id)
    {
        if (!collidables.has(id) || !transformables.has(id))
        {
            return false;
        }
        final Collidable box = collidables.get(id);
        return box.getRole() == CollisionRole.PLATFORM && !box.isTrigger() && (box.getLayer() & Heroes.MASK) != 0;
    }

    /**
     * Tell whether a column of a foot is over the box of an object, its sides included (collisions.md:
     * {@code x1 <= column <= x2}).
     * 
     * @param column The column of the foot, m.
     * @param id The object.
     * @return {@code true} if over it.
     */
    private boolean isOnObject(double column, long id)
    {
        final Collidable box = collidables.get(id);
        final double middle = transformables.get(id).getX() + box.getOffsetX();
        return Math.abs(column - middle) <= box.getWidth() / 2.0 + EPSILON;
    }

    /**
     * Find the ground under both feet (collisions.md, "Ground"): in the air or from an object the ropes are not a
     * ground, hanging from a rope only the ropes are. Sets {@link #line}, {@link #feet}, {@link #marks} and
     * {@link #type}.
     * 
     * @param hero The hero.
     * @param x The middle of the body, m.
     * @param bottom The feet, m.
     */
    private void ground(Hero hero, double x, double bottom)
    {
        probe.probe(x, bottom, FEET_DISTANCE, STEP_UP, FOOT_DROP, contact);
        final boolean noRope = hero.air || hero.step.oldGround < 0;
        final boolean ropeOnly = hero.hang && !hero.ledge;
        final boolean left = accept(GroundContact.LEFT, noRope, ropeOnly);
        final boolean right = accept(GroundContact.RIGHT, noRope, ropeOnly);
        final double heightLeft = contact.getHeight(GroundContact.LEFT);
        final double heightRight = contact.getHeight(GroundContact.RIGHT);
        feet = chooseFeet(left, right, heightLeft - heightRight);
        combine(heightLeft, heightRight);
        final int typeLeft = left ? slope(x - FEET_DISTANCE / 2.0, heightLeft) : 0;
        final int typeRight = right ? slope(x + FEET_DISTANCE / 2.0, heightRight) : 0;
        type = switch (feet)
        {
            case GroundContact.LEFT -> typeLeft;
            case GroundContact.RIGHT -> typeRight;
            default -> Math.max(typeLeft, typeRight);
        };
        invent();
        hold(hero);
    }

    /**
     * The ground of the ride (collisions.md, "Invented ground"): its line, flat, both feet, without marks, when no
     * ground of the map is found or the one found is not above it. A hero who passed it in his fall lands on it
     * ({@link #land(Hero, Transformable, boolean, int)}).
     */
    private void invent()
    {
        final double ride = control.getRideGround();
        if (!Double.isNaN(ride) && (feet == GroundContact.NONE || line <= ride + EPSILON))
        {
            line = ride;
            feet = GroundContact.BOTH;
            marks = 0;
            type = 0;
            invented = true;
        }
    }

    /**
     * The line that holds a protected hero in the water or the lava (requirement P11): flat, both feet, without marks,
     * when no ground is found above it. The water has no bottom in most stages: without it he would fall for ever, and
     * the pose of the victory never start.
     * 
     * @param hero The hero.
     */
    private void hold(Hero hero)
    {
        final double safe = control.getSafeLine(hero);
        held = !hero.hang && Double.isFinite(safe) && (feet == GroundContact.NONE || line <= safe);
        if (held)
        {
            line = safe;
            feet = GroundContact.BOTH;
            marks = 0;
            type = 0;
        }
    }

    /**
     * Choose the feet that stand: a foot alone, or the higher one by a foot drop or more, else both.
     * 
     * @param left {@code true} if the left foot has a ground.
     * @param right {@code true} if the right foot has a ground.
     * @param difference The ground of the left foot less the one of the right foot, m.
     * @return The feet, {@link GroundContact#NONE} without ground.
     */
    private static int chooseFeet(boolean left, boolean right, double difference)
    {
        final int chosen;
        if (left && (!right || difference >= FOOT_DROP))
        {
            chosen = GroundContact.LEFT;
        }
        else if (right && (!left || -difference >= FOOT_DROP))
        {
            chosen = GroundContact.RIGHT;
        }
        else
        {
            chosen = left ? GroundContact.BOTH : GroundContact.NONE;
        }
        return chosen;
    }

    /**
     * Combine the feet into one line: the one foot, or the middle of both, and the marks of the feet.
     * 
     * @param heightLeft The ground of the left foot, m.
     * @param heightRight The ground of the right foot, m.
     */
    private void combine(double heightLeft, double heightRight)
    {
        line = switch (feet)
        {
            case GroundContact.LEFT -> heightLeft;
            case GroundContact.RIGHT -> heightRight;
            case GroundContact.BOTH -> (heightLeft + heightRight) / 2.0;
            default -> Double.NaN;
        };
        marks = switch (feet)
        {
            case GroundContact.LEFT -> contact.getMarks(GroundContact.LEFT);
            case GroundContact.RIGHT -> contact.getMarks(GroundContact.RIGHT);
            case GroundContact.BOTH -> contact.getMarks(GroundContact.LEFT) | contact.getMarks(GroundContact.RIGHT);
            default -> 0;
        };
    }

    /**
     * Tell whether the ground of a foot counts: never without ground ({@code noGround}, collisions.md, "Search on one
     * column" 1).
     * 
     * @param foot The foot.
     * @param noRope {@code true} if a rope is not a ground.
     * @param ropeOnly {@code true} if only a rope is a ground.
     * @return {@code true} if it counts.
     */
    private boolean accept(int foot, boolean noRope, boolean ropeOnly)
    {
        if (control.isNoGround() || !contact.isFound(foot))
        {
            return false;
        }
        final boolean rope = (contact.getMarks(foot) & Marks.ROPE) != 0;
        return rope ? !noRope : !ropeOnly;
    }

    /**
     * Stand on a rope (collisions.md, "The map is taken"): he wobbles on it.
     * 
     * @param hero The hero.
     */
    private void onRope(Hero hero)
    {
        if (!hero.hang)
        {
            hero.onRope = (marks & Marks.ROPE) != 0;
            hero.wobble |= hero.onRope;
        }
    }

    /**
     * Balance at an edge (collisions.md, "Balance"): with one foot on the ground and no speed he wobbles, looking at
     * the ground.
     * 
     * @param hero The hero.
     */
    private void balance(Hero hero)
    {
        final boolean still = Double.compare(hero.speedX, 0.0) == 0;
        if (feet == GroundContact.BOTH)
        {
            if (hero.wobble && !hero.onRope)
            {
                hero.wobble = false;
                hero.picture = !hero.hang && still ? Hero.STAND : hero.picture;
            }
        }
        else if (!hero.air && still && !hero.ledge)
        {
            edge(hero);
        }
    }

    /**
     * At an edge without speed: he looks at the ground and starts to wobble (hero.md, "Wobble").
     * 
     * @param hero The hero.
     */
    private void edge(Hero hero)
    {
        hero.right = feet == GroundContact.LEFT;
        if (!hero.wobble && !hero.onRope && !hero.hang)
        {
            hero.wobble = true;
            hero.counters.wackCount = moves.pictures.wobbleFirst;
            hero.counters.wackFrame = 0;
        }
    }

    /**
     * Damaging and deadly ground (hero.md, "14. Ground"), only within 4 pixels of the feet (requirement B11): he is
     * thrown up. The loss of energy or of the life is the fight's, which reads {@link Hero#getHazard()}. A protected
     * hero stands on it (requirement P11).
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param bottom The feet, m: where the engine put them in the air, at the start of the step on the ground.
     * @return {@code true} if thrown up.
     */
    private boolean hazard(Hero hero, Transformable transformable, double bottom)
    {
        boolean thrown = false;
        if (!hero.hurt.safe && Math.abs(line - bottom) <= HAZARD_REACH)
        {
            hero.step.hazard = marks & (Marks.DEADLY | Marks.DAMAGING);
            thrown = (hero.step.hazard & Marks.DEADLY) != 0 || hero.step.hazard != 0 && hero.hurt.pushed == 0;
        }
        if (thrown)
        {
            hero.speedY = HAZARD_SPEED;
            hero.jumpPower = 0.0;
            hero.air = true;
            HeroSystem.place(transformable, transformable.getX(), line + HAZARD_LIFT);
        }
        return thrown;
    }

    /**
     * Get the ground type of the slope at a point.
     * 
     * @param x The point, m.
     * @param y The line, m.
     * @return The ground type, 0 flat, 2 to 7 the slopes.
     */
    private int slope(double x, double y)
    {
        int found = 0;
        if (collision.getTiles() instanceof final TileShapes tiles)
        {
            area.set(x - EPSILON, y - SLOPE_NEAR, 2.0 * EPSILON, 2.0 * SLOPE_NEAR);
            final int count = Math.min(slopes.length, tiles.querySlopes(area, slopes));
            for (int i = 0; i < count && found == 0; i++)
            {
                found = typeAt(slopes[i], x, y);
            }
        }
        return found;
    }

    /**
     * Get the ground type of a slope if its surface is at a point.
     * 
     * @param slope The slope.
     * @param x The point, m.
     * @param y The line, m.
     * @return The ground type, 0 if not there or flat.
     */
    private static int typeAt(Slope slope, double x, double y)
    {
        if (slope.hasFloor(x) && Math.abs(slope.getSurfaceY(x) - y) <= SLOPE_NEAR)
        {
            return type(slope.getGradient());
        }
        return 0;
    }

    /**
     * Get the ground type of a gradient.
     * 
     * @param gradient The rise in cells for a cell, positive to the right.
     * @return The ground type: 0 flat, even down to the right, odd down to the left.
     */
    private static int type(double gradient)
    {
        final double steepness = Math.abs(gradient);
        final int down = gradient > 0.0 ? 1 : 0;
        final int found;
        if (steepness < EPSILON)
        {
            found = 0;
        }
        else if (steepness < GRADIENT_45)
        {
            found = 2 + down;
        }
        else
        {
            found = steepness < GRADIENT_60 ? SLOPE_45 + down : STEEP + down;
        }
        return found;
    }
}
