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
import com.b3dgs.lionengine.traits.CollisionSystem;
import com.b3dgs.lionengine.traits.GroundContact;
import com.b3dgs.lionengine.traits.Hanger;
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
 * catches the ropes and the ledges ({@link HeroRopes}), decides whether he stands, lands or falls on the ground found
 * ({@link HeroGround}), and chooses his picture.
 */
final class HeroContacts implements GameSystem, TileContactListener, SolidContactListener
{
    /** Slot of the system: just after the collision of the engine, before the fight. */
    public static final int SLOT = Slots.HERO_CONTACTS;
    /** First ground type of the 60 degree slopes (hero.md, "Speeds by ground type": 6). */
    static final int STEEP = 6;
    /** First ground type of the 45 degree slopes (hero.md, "Speeds by ground type": 4). */
    static final int SLOPE_45 = 4;
    /** Speed after a head crash, m/s, downwards (hero.md, "13. Walls, ceiling, rope": -1). */
    private static final double CEILING_SPEED = Scale.toSpeed(1.0);
    /** Upward speed on damaging or deadly ground, m/s (hero.md, "14. Ground": 6). */
    private static final double HAZARD_SPEED = Scale.toSpeed(6.0);
    /** Lift on damaging or deadly ground, m (hero.md, "14. Ground": {@code heroY} - 1). */
    private static final double HAZARD_LIFT = Scale.toMeters(1.0);
    /** Distance of the ground that hurts, m: 4 pixels at most (docs/requirements.md, B11). */
    private static final double HAZARD_REACH = Scale.toMeters(4.0);
    /** Drop at the start of a fall, m (hero.md, "15. Stands, falls or lands", "Starts to fall": 2). */
    private static final double FALL_START = Scale.toMeters(2.0);
    /** Distance under which two heights are the same, m: a tolerance of the remake. */
    private static final double EPSILON = 1.0E-6;
    /** Tables of the moves. */
    private final Moves moves;
    /** The system before the collision, which holds the fight. */
    private final HeroSystem control;
    /** The ropes and ledges. */
    private final HeroRopes ropes;
    /** The pictures. */
    private final HeroPoses poses;
    /** The ground under the feet. */
    private final HeroGround ground;
    /** Heroes. */
    private final TraitStorage<Hero> heroes;
    /** Positions of the objects. */
    private final TraitStorage<Transformable> transformables;
    /** Velocities of the objects. */
    private final TraitStorage<Movable> movables;
    /** The objects with a hero. */
    private final Query query;
    /** The collision of the play. */
    private final CollisionSystem collision;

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
        ropes = control.getRopes();
        poses = new HeroPoses(moves, simulation.getRandom(), ropes);
        ground = new HeroGround(simulation, control);
        transformables = simulation.getTransformables();
        movables = simulation.getMovables();
        query = control.getQuery();
        collision = simulation.getCollision();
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
                ropes.carry(object, hero);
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
            if (control.isIn(id, heroes.get(id)))
            {
                final Hero hero = heroes.get(id);
                final Transformable transformable = transformables.get(id);
                step(id, hero, transformable);
                HeroRide.sit(hero, HeroSystem.feet(transformable), control.getRideLine());
            }
        }
    }

    /**
     * Tell whether no ground holds a hero: eaten, dying, or flying by the mouse of the cheat mode.
     * 
     * @param hero The hero.
     * @return {@code true} if no ground holds him.
     */
    static boolean isLoose(Hero hero)
    {
        return hero.hurt.eaten > 0 || hero.hurt.dead > 0 || hero.cheatFlight;
    }

    /**
     * Run the step of a hero after the collision; as for a dying hero, no ground holds him while he flies by the
     * mouse of the cheat mode.
     * 
     * @param id The object of the hero.
     * @param hero The hero.
     * @param transformable His position.
     */
    private void step(long id, Hero hero, Transformable transformable)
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
            crash(hero, transformable);
            ground.clearInvented();
            if (ropes.isHeld(id, hero))
            {
                hangs(hero, transformable, ropes.getHanger(id));
            }
            else if (!ropes.catchLine(id, hero, transformable))
            {
                stand(hero, transformable);
            }
            hero.counters.riding = ground.isInvented() && hero.step.platform == World.NO_OBJECT;
            hero.counters.mounted = hero.counters.riding && control.getFlight() == HeroFlight.NONE;
            control.getFight().block(hero, transformable);
            poses.update(hero, transformable, ropes.getHanger(id), control.getFlight());
        }
        control.getFight().strike(hero, transformable);
        HeroPoses.show(hero);
    }

    /**
     * Stop a hero at a ceiling, at a wall and at the limits of the cage of a boss part and of the distance
     * between the heroes, which hold him as walls.
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    private void crash(Hero hero, Transformable transformable)
    {
        if (hero.step.ceiling && hero.speedY > 0.0)
        {
            hero.speedY = -CEILING_SPEED;
            hero.jumpPower = 0.0;
        }
        if (control.cage(hero, transformable) || hero.step.wall)
        {
            hero.speedX = 0.0;
        }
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
     * Hang on (hero.md, "15. Stands, falls or lands"): the engine put him on the line, whose slope gives his ground
     * type.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param hanger His hang.
     */
    private void hangs(Hero hero, Transformable transformable, Hanger hanger)
    {
        ground.findOnLine(transformable.getX(), hanger);
        balance(hero);
        hero.speedY = 0.0;
        hero.ground = ground.getType();
        hero.entry = hero.ground;
        hero.entryHang = true;
        hero.assist.coyote = 0;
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
        ground.find(hero, x, bottom);
        boolean thrown = false;
        if (object)
        {
            readPlatform(hero);
            onObject(hero, x, bottom);
        }
        else if (!Double.isNaN(ground.getLine()))
        {
            onRope(hero);
            balance(hero);
            thrown = hazard(hero, transformable, hero.air ? bottom : hero.step.startFeet);
        }
        final int type = object ? MovesFile.OBJECT : ground.getType();
        if (thrown)
        {
            HeroSystem.falls(moves, hero);
        }
        else if (isBlocked(hero, object, type))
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
     * @param type The ground type found.
     * @return {@code true} if blocked.
     */
    private boolean isBlocked(Hero hero, boolean object, int type)
    {
        final boolean steep = type >= STEEP && hero.step.oldGround < STEEP;
        return steep && !hero.air && !object && ground.getLine() > hero.step.startFeet + EPSILON;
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
        final double line = ground.getLine();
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
        final double line = ground.getLine();
        final boolean through = (ground.isInvented() || ground.isHeld()) && bottom <= line + EPSILON;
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
     * Start to fall (hero.md, "15. Stands, falls or lands", "Starts to fall"): 2 pixels lower, 52 more from a rope.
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
        double y = hero.step.startFeet - FALL_START;
        if (hero.hang)
        {
            y -= HeroRopes.release(hero);
        }
        HeroSystem.place(transformable, transformable.getX(), y);
        hero.assist.coyote = hero.assist.enabled ? HeroJumps.ASSIST_STEPS : 0;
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
     * Balance on an object (collisions.md, "Ground", "Objects" and "Balance").
     * 
     * @param hero The hero.
     * @param x The middle of the body, m.
     * @param bottom The feet, m.
     */
    private void onObject(Hero hero, double x, double bottom)
    {
        hero.onRope = false;
        if (ground.findOnObject(hero, x, bottom))
        {
            balance(hero);
        }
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
            hero.onRope = (ground.getMarks() & Marks.ROPE) != 0;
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
        if (ground.getFeet() == GroundContact.BOTH)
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
        hero.right = ground.getFeet() == GroundContact.LEFT;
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
        final double line = ground.getLine();
        if (!hero.hurt.safe && Math.abs(line - bottom) <= HAZARD_REACH)
        {
            hero.step.hazard = ground.getMarks() & (Marks.DEADLY | Marks.DAMAGING);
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
}
