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

import com.b3dgs.lionengine.ecs.Query;
import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.Slope;
import com.b3dgs.lionengine.physics.TileShapes;
import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionengine.traits.CollisionRole;
import com.b3dgs.lionengine.traits.CollisionSystem;
import com.b3dgs.lionengine.traits.GroundContact;
import com.b3dgs.lionengine.traits.GroundProbe;
import com.b3dgs.lionengine.traits.HangState;
import com.b3dgs.lionengine.traits.Hanger;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;

/**
 * The ground under the feet of a hero (docs/reference/specs/collisions.md, "Ground"): the map, the walkable objects,
 * the invented ground of the ride and the line that holds a protected hero. {@link HeroContacts} decides what he does
 * on it.
 */
final class HeroGround
{
    /**
     * Distance between the two feet, m (collisions.md, "Constants and tables": {@code heroX + 12} and {@code heroX +
     * 19}).
     */
    static final double FEET_DISTANCE = Scale.toMeters(7.0);
    /** Highest step he walks up, m (collisions.md, "Ground", "For one foot": 15 pixels). */
    private static final double STEP_UP = Scale.toMeters(15.0);
    /**
     * Lowest ground found under a foot, and the difference of the feet that keeps only the higher one, m
     * (collisions.md, "Ground": 16).
     */
    private static final double FOOT_DROP = Scale.toMeters(16.0);
    /**
     * Gradient from which a slope is 45 degrees: a choice of the remake, halfway between the rises of 30 and 45 degrees
     * (collisions.md, "Height of the ground").
     */
    private static final double GRADIENT_45 = 0.75;
    /**
     * Gradient from which a slope is 60 degrees: a choice of the remake, halfway between the rises of 45 and 60 degrees
     * (collisions.md, "Height of the ground").
     */
    private static final double GRADIENT_60 = 1.5;
    /** Distance of a slope to the line found, m: a tolerance of the remake. */
    private static final double SLOPE_NEAR = Scale.toMeters(1.0);
    /**
     * Margin of the old feet over the old top of an object, m (collisions.md, "Ground" and "Objects": one
     * pixel).
     */
    private static final double OBJECT_MARGIN = Scale.toMeters(1.0);
    /** Distance under which two heights are the same, m: a tolerance of the remake. */
    private static final double EPSILON = 1.0E-6;
    /** Slopes read around a point. */
    private static final int SLOPE_COUNT = 8;
    /** The system before the collision, for the ground of the ride and of the protected heroes. */
    private final HeroSystem control;
    /** Positions of the objects. */
    private final TraitStorage<Transformable> transformables;
    /** Boxes of the objects. */
    private final TraitStorage<Collidable> collidables;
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
    /** Ground found by {@link #find(Hero, double, double)}, m, {@link Double#NaN} for none. */
    private double line;
    /** Feet with ground found by {@link #find(Hero, double, double)}, {@link GroundContact} values. */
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
     * Create the search of the ground.
     * 
     * @param simulation The play.
     * @param control The system before the collision.
     */
    HeroGround(Simulation simulation, HeroSystem control)
    {
        super();

        this.control = control;
        transformables = simulation.getTransformables();
        collidables = simulation.getCollidables();
        collision = simulation.getCollision();
        probe = new GroundProbe(collision);
        for (int i = 0; i < slopes.length; i++)
        {
            slopes[i] = new Slope();
        }
    }

    /**
     * Forget the ground of the ride of the previous step: a step without a search has none.
     */
    void clearInvented()
    {
        invented = false;
    }

    /**
     * Find which feet stand on an object (collisions.md, "Ground", "Objects" and "Balance"): each foot is searched
     * among the walkable objects at its column (collisions.md, "Objects"), so a foot beyond the side of the box has no
     * ground and he wobbles at its edge as at the edge of the map. The map does not count for a foot here, even with
     * ground at the same height beside the object; two objects side by side, one under each foot, are both feet. Taking
     * the object clears {@code FORCE_WACKELN} (rule 3 of the choice).
     * 
     * @param hero The hero.
     * @param x The middle of the body, m.
     * @param bottom The feet, m.
     * @return {@code true} if a foot stands on an object.
     */
    boolean findOnObject(Hero hero, double x, double bottom)
    {
        boolean found = false;
        if (collidables.has(hero.step.platform) && transformables.has(hero.step.platform))
        {
            final boolean left = isFootOnObject(hero, x - FEET_DISTANCE / 2.0, bottom);
            final boolean right = isFootOnObject(hero, x + FEET_DISTANCE / 2.0, bottom);
            feet = chooseFeet(left, right, 0.0);
            found = feet != GroundContact.NONE;
        }
        return found;
    }

    /**
     * Tell whether a foot stands on a walkable object: the one that carries him, or another walkable object whose
     * column holds the foot, whose top is not under the feet and whose old top was not above his old feet
     * (collisions.md, "Objects").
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
     * Find which feet are under the line he hangs from, as those that stand on a ground (collisions.md, "Ground"), and
     * its ground type.
     * 
     * @param x The middle of the body, m.
     * @param hanger His hang, free at the end of a climb up: both feet, flat.
     */
    void findOnLine(double x, Hanger hanger)
    {
        final boolean free = hanger.getState() == HangState.FREE;
        final boolean left = free || x - FEET_DISTANCE / 2.0 >= hanger.getLineMinX() - EPSILON;
        final boolean right = free || x + FEET_DISTANCE / 2.0 <= hanger.getLineMaxX() + EPSILON;
        feet = chooseFeet(left, right, 0.0);
        type = type(hanger.getLineGradient());
    }

    /**
     * Find the ground under both feet (collisions.md, "Ground"): in the air or from an object the ropes are not a
     * ground, and a hanging hero has none but the line of {@link #findOnLine}. Sets the line, the feet, the marks and
     * the ground type.
     * 
     * @param hero The hero.
     * @param x The middle of the body, m.
     * @param bottom The feet, m.
     */
    void find(Hero hero, double x, double bottom)
    {
        probe.probe(x, bottom, FEET_DISTANCE, STEP_UP, FOOT_DROP, contact);
        final boolean noRope = hero.air || hero.step.oldGround < 0;
        final boolean left = !hero.hang && accept(GroundContact.LEFT, noRope);
        final boolean right = !hero.hang && accept(GroundContact.RIGHT, noRope);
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
     * ({@code HeroContacts}).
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
     * @return {@code true} if it counts.
     */
    private boolean accept(int foot, boolean noRope)
    {
        if (control.isNoGround() || !contact.isFound(foot))
        {
            return false;
        }
        final boolean rope = (contact.getMarks(foot) & Marks.ROPE) != 0;
        return !rope || !noRope;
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
    static int type(double gradient)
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
            found = steepness < GRADIENT_60 ? HeroContacts.SLOPE_45 + down : HeroContacts.STEEP + down;
        }
        return found;
    }

    /**
     * Get the ground found.
     * 
     * @return The line, m, {@link Double#NaN} for none.
     */
    double getLine()
    {
        return line;
    }

    /**
     * Get the feet with ground.
     * 
     * @return {@link GroundContact} values.
     */
    int getFeet()
    {
        return feet;
    }

    /**
     * Get the marks of the ground found.
     * 
     * @return The marks of {@code core.Marks}.
     */
    int getMarks()
    {
        return marks;
    }

    /**
     * Get the ground type found.
     * 
     * @return The type: the greater of the feet, the right one if equal.
     */
    int getType()
    {
        return type;
    }

    /**
     * Tell whether the line found is the ground of the ride (collisions.md, "Invented ground").
     * 
     * @return {@code true} on the ride.
     */
    boolean isInvented()
    {
        return invented;
    }

    /**
     * Tell whether the line found holds a protected hero in the water or the lava (requirement P11).
     * 
     * @return {@code true} if held.
     */
    boolean isHeld()
    {
        return held;
    }
}
