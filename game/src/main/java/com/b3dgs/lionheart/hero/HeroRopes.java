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
import com.b3dgs.lionengine.traits.HangKind;
import com.b3dgs.lionengine.traits.HangState;
import com.b3dgs.lionengine.traits.HangSystem;
import com.b3dgs.lionengine.traits.Hanger;
import com.b3dgs.lionengine.traits.Jumpable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;

/**
 * The ropes and ledges of a hero (docs/reference/specs/hero.md, "13. Walls, ceiling, rope", "Down", "Up", "Swing" and
 * "Climb"): he catches one with his hands, hangs, turns and swings, climbs up and down, and lets it go at its end.
 *
 * <p>
 * The {@link HangSystem} of the engine finds the line, holds him on it, times the climbs and lets go at the end; this
 * class tells it before the collision what the stick and the state of the hero ask ({@link #prepare}), and keeps what
 * is of the hero: his flags, his pictures and his swing. The box of a hanging hero is over the line, his feet on it, as
 * {@code heroY} in the original: his hands are at the bottom of his box while he hangs, {@value #HANDS_PIXELS} pixels
 * over it while he may catch a line.
 * </p>
 */
final class HeroRopes
{
    /** Distance from the hands to the feet of a hanging hero, m (hero.md, "Variables", {@code spec_flags}: 52). */
    static final double HANG_DEPTH = Scale.toMeters(52.0);
    /** First picture along a rope (hero.md, "Left and right": 23). */
    private static final int PICTURE_ROPE = 23;
    /** Last picture along a rope (hero.md, "19. Picture", case 4: 31). */
    private static final int ROPE_LAST = 31;
    /** Picture of the turn at a ledge (hero.md, "Left and right": 40). */
    private static final int PICTURE_LEDGE_TURN = 40;
    /** Hands above the feet, pixels (collisions.md, "Walls, ceiling, ropes": {@code heroY - 49}). */
    private static final double HANDS_PIXELS = 49.0;
    /** Hands above the feet, m. */
    private static final double HANDS = Scale.toMeters(HANDS_PIXELS);
    /** Every kind of line. */
    private static final int ALL_LINES = 0b11;
    /** Middle picture of the swing, position 0 (hero.md, "Swing": 35). */
    private static final int SWING = 35;
    /**
     * Highest position of the swing, and the most whole speed counted at a catch (hero.md, "Swing" and "13. Walls,
     * ceiling, rope": 3).
     */
    private static final int SWING_MAX = 3;
    /** First position of the swing for the pictures 23 to 31 (hero.md, "Left and right", {@code InitiateSwinging}). */
    private static final int[] SWING_START =
    {
        2, 3, 3, 3, 2, -2, -3, -3, -2
    };
    /** First picture of the climb (hero.md, "Climb": 39). */
    private static final int CLIMB = 39;
    /** Picture at a ledge (hero.md, "Swing": 39). */
    private static final int LEDGE = 39;
    /** Value of the counter of the pictures at a ledge, m (hero.md, "Swing": 15.0). */
    private static final double LEDGE_COUNT = Scale.toMeters(15.0);
    /** Distance under which two heights are the same, m: a tolerance of the remake. */
    private static final double EPSILON = 1.0E-6;
    /** Margin of the counters of the pictures, pixels: a tolerance of the remake. */
    private static final double EPSILON_PIXELS = 1.0E-6;
    /** Tables of the moves. */
    private final Moves moves;
    /** The hang of the heroes. */
    private final TraitStorage<Hanger> hangers;
    /** The ground under the heroes, as the engine asks it for a climb down. */
    private final TraitStorage<Jumpable> jumpables;
    /** The lines of the engine. */
    private final HangSystem lines;

    /**
     * Create the ropes and ledges, and add their system to the world of the play.
     * 
     * @param moves The tables of the moves.
     * @param simulation The play.
     */
    HeroRopes(Moves moves, Simulation simulation)
    {
        super();

        this.moves = moves;
        final World world = simulation.getWorld();
        hangers = world.register(Hanger.TYPE);
        jumpables = simulation.getJumpables();
        lines = new HangSystem(world, new HangKind[]
        {
            HangKind.surface(Marks.CLIMBING, true, true), HangKind.surface(Marks.ROPE, true, true)
        });
        final HeroLines cells = new HeroLines(simulation.getCollision());
        lines.setTiles(cells);
        lines.setMarkQuery(cells);
        world.addSystem(lines, Slots.HERO_HANG);
    }

    /**
     * Give a new hero his hands: two, as far from each other as his feet, one enough to hold a line.
     * 
     * @param id The object of the hero.
     */
    void create(long id)
    {
        jumpables.add(id);
        final Hanger hanger = hangers.add(id);
        hanger.setGrip(HeroGround.FEET_DISTANCE);
        hanger.setEndMargin(HeroGround.FEET_DISTANCE / 2.0);
        hanger.setCatchDistance(2.0 * EPSILON);
        hanger.setDelay(0.0);
        hanger.setKinds(0);
    }

    /**
     * Tell the engine, at the end of the moves before the collision, what the hero does in this step: let go, climb up
     * or down, hang on, or catch a line.
     * 
     * @param id The object of the hero.
     * @param hero The hero.
     * @param loose {@code true} if no line can hold him: dying, drowning, or without ground.
     */
    void prepare(long id, Hero hero, boolean loose)
    {
        final Hanger hanger = hangers.get(id);
        final boolean stopped = hero.hang && !hero.climb && hanger.getState() == HangState.CLIMBING;
        if (loose || stopped || isOff(hero, hanger))
        {
            lines.cancel(id);
        }
        hanger.setHands(0.0, getHands(hero, stopped) - Heroes.HEIGHT);
        final boolean open = !loose && (stopped || hero.climb || canCatch(hero));
        hanger.setKinds(open ? ALL_LINES : 0);
        startClimb(id, hero, hanger);
        jumpables.get(id).setGrounded(false);
    }

    /**
     * Get the height of the hands over the feet of the box.
     * 
     * @param hero The hero.
     * @param stopped {@code true} if he catches again the line he was climbing.
     * @return The height, m: 0 on a line, where the box is over it; a little more to catch one, so that hands just on
     *         the line are over it.
     */
    private static double getHands(Hero hero, boolean stopped)
    {
        final double hands = hero.hang || hero.climb ? 0.0 : HANDS + EPSILON;
        return stopped ? EPSILON : hands;
    }

    /**
     * Tell whether a hero is no longer on the line held: let go, thrown off, killed, started again or moved elsewhere.
     * 
     * @param hero The hero.
     * @param hanger His hang.
     * @return {@code true} if he is off it.
     */
    private boolean isOff(Hero hero, Hanger hanger)
    {
        final boolean on = (hero.hang || hero.climb) && !hero.step.letGo;
        final double distance = Math.abs(hanger.getLineY() - hero.step.startFeet);
        return !on || distance > moves.tolerance[Math.max(0, hero.ground) + 1] + EPSILON;
    }

    /**
     * Start in the engine the climb the hero started in this step, if any; a climb down it refuses is not started. The
     * engine asks that he stands: the ground of the hero is his own ({@link HeroGround}), so the flag of the engine is
     * set for this question only; it would change how the collision follows the slopes.
     * 
     * @param id The object of the hero.
     * @param hero The hero, climbing.
     * @param hanger His hang.
     */
    private void startClimb(long id, Hero hero, Hanger hanger)
    {
        if (hero.climb && hanger.isHanging())
        {
            hanger.setClimbDuration((moves.pictures.climbUp + 1) * Scale.STEP_SECONDS);
            lines.climb(id);
        }
        else if (hero.climb && hanger.getState() == HangState.FREE)
        {
            hanger.setClimbDuration(moves.pictures.climbDown * Scale.STEP_SECONDS);
            jumpables.get(id).setGrounded(true);
            hero.climb = lines.descend(id);
        }
    }

    /**
     * Get the hang of a hero.
     * 
     * @param id The object of the hero.
     * @return His hang.
     */
    Hanger getHanger(long id)
    {
        return hangers.get(id);
    }

    /**
     * Tell whether a hanging hero is still on his line after the move of the step, the end of a climb up included.
     * 
     * @param id The object of the hero.
     * @param hero The hero.
     * @return {@code true} if the line holds him.
     */
    boolean isHeld(long id, Hero hero)
    {
        return hero.hang && (hero.climb || hangers.get(id).isHanging());
    }

    /**
     * Let the line go because an object carries the hero: the object wins (collisions.md, "Ground").
     * 
     * @param id The object of the hero.
     * @param hero The hero.
     */
    void carry(long id, Hero hero)
    {
        if (hero.hang && !hero.climb)
        {
            lines.cancel(id);
        }
    }

    /**
     * Catch a rope or a ledge with the hands (collisions.md, "Walls, ceiling, ropes"; hero.md, "Catches a rope or
     * ledge"): in the air or from an object, not rising, down released, the hands crossed its line in this step. The
     * original compares the line under his hands at the end of the step with the height they had: moving up along a
     * slope faster than he falls, he misses it.
     * 
     * @param id The object of the hero.
     * @param hero The hero.
     * @param transformable His position, on the line if the engine caught it.
     * @return {@code true} if caught.
     */
    boolean catchLine(long id, Hero hero, Transformable transformable)
    {
        final Hanger hanger = hangers.get(id);
        boolean caught = !hero.hang && !hero.climb && hanger.isHanging();
        if (caught)
        {
            final double line = hanger.getLineY();
            if (line > hero.step.startFeet + HANDS + EPSILON)
            {
                caught = false;
                lines.cancel(id);
                HeroSystem.place(transformable,
                                 transformable.getX(),
                                 hero.step.startFeet + Math.min(0.0, hero.speedY) * Scale.STEP_SECONDS);
            }
            else
            {
                grab(hero, transformable, hanger);
            }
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
     * Hang from the line caught: hands on it, both speeds 0, the swing started by the speed he had.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param hanger His hang, on the line.
     */
    private static void grab(Hero hero, Transformable transformable, Hanger hanger)
    {
        HeroSystem.place(transformable, transformable.getX(), hanger.getLineY());
        hero.speedX = 0.0;
        hero.speedY = 0.0;
        hero.hang = true;
        hero.air = false;
        hero.landed = 0;
        hero.counters.swingFrame = 0;
        hero.counters.swingLock = 0;
        hero.assist.coyote = 0;
        hero.ledge = hanger.getKind() == 0;
        hero.ground = HeroGround.type(hanger.getLineGradient());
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
     * Let go of a rope (hero.md, "Down", then "Starts to fall"): no move and no test of the map in this step; the
     * hero drops after the collision ({@link HeroContacts}).
     * 
     * @param hero The hero.
     */
    static void letGo(Hero hero)
    {
        hero.step.letGo = true;
    }

    /**
     * Let the line go to start a fall, at the end of a rope as on down (hero.md, "15. Stands, falls or lands",
     * "Starts to fall").
     * 
     * @param hero The hero, hanging.
     * @return The drop to add to the one of the fall, from the hands to the feet, m.
     */
    static double release(Hero hero)
    {
        hero.hang = false;
        hero.ledge = false;
        hero.climb = false;
        return HANG_DEPTH;
    }

    /**
     * Down on a rope (hero.md, "Down"): he starts to climb down.
     * 
     * @param hero The hero, on a rope.
     */
    void climbDown(Hero hero)
    {
        hero.climb = true;
        hero.right = true;
        hero.speedX = 0.0;
        hero.jumpPower = 0.0;
        hero.counters.climbCount = moves.pictures.climbDown;
    }

    /**
     * Up while hanging: he climbs up, from a horizontal rope or a ledge, if up was released.
     * 
     * @param hero The hero.
     * @param rest The speed of rest of his speed entry, m/s.
     */
    static void climbUp(Hero hero, double rest)
    {
        if (!hero.climb && hero.jumpPower < 0.0 && Double.compare(rest, 0.0) == 0)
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
     * Turn round while hanging: the first picture along the rope, or the turn at a ledge.
     * 
     * @param hero The hero.
     */
    void turnHanging(Hero hero)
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
     * Start the swing from the picture along the rope (hero.md, "Left and right").
     * 
     * @param hero The hero.
     */
    static void initiateSwinging(Hero hero)
    {
        if (hero.picture >= PICTURE_ROPE && hero.picture <= ROPE_LAST)
        {
            hero.counters.swingLock = 0;
            hero.counters.swingFrame = SWING_START[hero.picture - PICTURE_ROPE];
            hero.counters.swingPower = hero.counters.swingFrame;
        }
    }

    /**
     * Hanging (hero.md, "19. Picture", case 4): along a horizontal rope, else the swing.
     * 
     * @param hero The hero.
     */
    void hang(Hero hero)
    {
        final boolean flat = Double.compare(moves.hangRest[hero.entry + 1], 0.0) == 0;
        if (flat && !hero.ledge && Double.compare(hero.speedX, 0.0) != 0)
        {
            hero.counters.animCount += Math.abs(hero.speedX) * Scale.STEP_SECONDS;
            if (hero.counters.animCount >= moves.pictures.hang - Scale.toMeters(EPSILON_PIXELS))
            {
                hero.counters.animCount = 0.0;
                hero.picture = nextAlong(hero.picture);
            }
        }
        else
        {
            swing(hero, flat);
        }
    }

    /**
     * Get the next picture along a rope.
     * 
     * @param picture The current picture.
     * @return The next picture, the first one after the last or from another pose.
     */
    private static int nextAlong(int picture)
    {
        final int next = picture + 1;
        if (next < PICTURE_ROPE || next > ROPE_LAST)
        {
            return PICTURE_ROPE;
        }
        return next;
    }

    /**
     * The swing (hero.md, "Left and right"): each position for 6 steps, fading on a horizontal rope.
     * 
     * @param hero The hero.
     * @param flat {@code true} on a horizontal rope.
     */
    private void swing(Hero hero, boolean flat)
    {
        hero.counters.swingLock--;
        if (hero.ledge || hero.wobble)
        {
            if (hero.counters.swingLock < 0)
            {
                hero.picture = LEDGE;
                hero.counters.animCount = LEDGE_COUNT;
            }
            return;
        }
        if (hero.counters.swingLock < 0)
        {
            hero.counters.swingLock = moves.pictures.swing;
            nextSwing(hero, flat);
        }
        hero.picture = SWING + hero.counters.swingFrame;
    }

    /**
     * The next position of the swing.
     * 
     * @param hero The hero.
     * @param flat {@code true} on a horizontal rope.
     */
    private static void nextSwing(Hero hero, boolean flat)
    {
        final int power = hero.counters.swingPower;
        if (power > 0)
        {
            if (hero.counters.swingFrame == power)
            {
                hero.counters.swingPower = -power;
                hero.counters.swingFrame--;
            }
            else
            {
                hero.counters.swingFrame++;
            }
        }
        else if (power < 0)
        {
            if (hero.counters.swingFrame == power)
            {
                hero.counters.swingPower = -power - (flat ? 1 : 0);
                hero.counters.swingFrame++;
            }
            else
            {
                hero.counters.swingFrame--;
            }
        }
        if (!flat && Math.abs(hero.counters.swingPower) != SWING_MAX)
        {
            hero.counters.swingPower = SWING_MAX;
        }
    }

    /**
     * The climb (hero.md, "Climb"): up from a rope or a ledge, down from a rope.
     * 
     * @param hero The hero.
     * @param hanger His hang, which times the climb.
     * @param poses The pictures, for the wobble at the end on a rope.
     */
    void climb(Hero hero, Hanger hanger, HeroPoses poses)
    {
        hero.right = true;
        final double left = hanger.getClimbLeft() / Scale.STEP_SECONDS;
        final int steps = (int) Math.round(left);
        hero.counters.climbCount = hero.hang ? moves.pictures.climbUp - steps : steps;
        if (hanger.getState() != HangState.CLIMBING)
        {
            if (hero.hang)
            {
                endUp(hero, poses);
            }
            else
            {
                endDown(hero);
            }
        }
        else if (hero.counters.climbCount % moves.pictures.climb == 0)
        {
            hero.picture = CLIMB + hero.counters.climbCount / moves.pictures.climb;
        }
    }

    /**
     * The end of the climb up: on the rope, wobbling, or at a ledge standing, looking left.
     * 
     * @param hero The hero.
     * @param poses The pictures.
     */
    private static void endUp(Hero hero, HeroPoses poses)
    {
        hero.climb = false;
        hero.hang = false;
        hero.entryHang = false;
        if (hero.ledge)
        {
            hero.ledge = false;
            hero.right = false;
            hero.picture = Hero.STAND;
        }
        else
        {
            hero.onRope = true;
            hero.wobble = true;
            hero.right = hero.counters.climbRight;
            poses.wobble(hero);
        }
    }

    /**
     * The end of the climb down: he hangs, looking left; the picture is kept in this step.
     * 
     * @param hero The hero.
     */
    private static void endDown(Hero hero)
    {
        hero.onRope = false;
        hero.climb = false;
        hero.wobble = false;
        hero.right = false;
        hero.hang = true;
        hero.entryHang = true;
        hero.counters.swingFrame = 0;
        hero.counters.swingLock = 0;
        hero.counters.swingPower = 2;
    }
}
