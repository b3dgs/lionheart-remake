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
package com.b3dgs.lionheart.fight;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.hero.Hero;

/**
 * The strokes the heroes give (docs/reference/specs/hero-fight.md, "Which stroke routine runs" to "Landing", "A stroke
 * hits" and "The downward stroke bounces"): the routine of his state, the advance of the stroke and the test of its
 * zone against the actors.
 */
final class StrokeRoutines
{
    /**
     * Counter of the guard: the index of a ground stroke is the counter minus it (hero-fight.md, "On the ground": 6).
     */
    static final int GUARD = 6;
    /** Counter after a stroke (hero-fight.md, "Advance of a stroke", point 1: -10000). */
    static final int OVER = -10000;
    /** Lowest ground type of a 60 degree slope (hero-fight.md, "On the ground": 6). */
    private static final int STEEP = 6;
    /** Picture raising or lowering the sword (hero-fight.md, "On the ground": 53). */
    static final int PICTURE_LOWER = 53;
    /** Picture on guard (hero-fight.md, "On the ground": 54). */
    static final int PICTURE_GUARD = 54;
    /** Picture kneeling, raising or lowering the sword (hero-fight.md, "Kneeling": 51). */
    private static final int PICTURE_KNEEL_LOWER = 51;
    /** Picture kneeling on guard (hero-fight.md, "Kneeling": 52). */
    static final int PICTURE_KNEEL_GUARD = 52;
    /** Index of a stroke with its sound (hero-fight.md, "Advance of a stroke", point 3: 6). */
    private static final int SOUND_INDEX = 6;
    /** Effect of a stroke (hero-fight.md, "Advance of a stroke", point 3: 6). */
    static final int SOUND_STROKE = 6;
    /** The play. */
    private final Simulation simulation;
    /** The tables of the strokes. */
    private final Strokes strokes;
    /** The actors, {@code null} for none. */
    private final Actors actors;
    /** Factor of the strength of the difficulty. */
    private double factor = 1.0;

    /**
     * Create the strokes given.
     * 
     * @param simulation The play.
     * @param strokes The tables of the strokes.
     * @param actors The actors, {@code null} for none.
     */
    StrokeRoutines(Simulation simulation, Strokes strokes, Actors actors)
    {
        super();

        this.simulation = simulation;
        this.strokes = strokes;
        this.actors = actors;
    }

    /**
     * Set the factor of the strength of the strokes.
     * 
     * @param factor The factor of the difficulty, 1 for the original rule, 0.5 in Lionhard.
     */
    void setFactor(double factor)
    {
        this.factor = factor;
    }

    /**
     * The test of the zone of the last step ("A stroke hits"): every enemy that can be hit and meets it is struck, the
     * downward stroke bounces; the zone is then deleted.
     * 
     * @param hero The hero.
     * @param fighter His fight.
     * @param id His object.
     */
    void test(Hero hero, Fighter fighter, long id)
    {
        if (fighter.pending && actors != null)
        {
            final int way = hero.isRight() == (fighter.type != Strokes.SPIN) ? Actor.RIGHT : Actor.LEFT;
            final World world = simulation.getWorld();
            for (int i = 0; i < actors.getCount(); i++)
            {
                final long enemy = actors.getOrdered(i);
                if (world.isAlive(enemy)
                    && actors.get(enemy).isShown()
                    && HeroBodies.meets(actors,
                                        fighter.zoneLeft,
                                        fighter.zoneRight,
                                        fighter.zoneBottom,
                                        fighter.zoneTop,
                                        enemy)
                    && actors.get(enemy).strike(fighter.strength, way, id))
                {
                    simulation.getEvents().hit(id, enemy, fighter.strength);
                    bounce(hero, fighter);
                }
            }
        }
        fighter.pending = false;
    }

    /**
     * The downward stroke bounces when it hits ("The downward stroke bounces"): the counter at 0, no stroke in the air
     * until fire is released, a fall turned into a rise as fast. The other strokes do not bounce.
     * 
     * @param hero The hero.
     * @param fighter His fight.
     */
    static void bounce(Hero hero, Fighter fighter)
    {
        if (fighter.type == Strokes.DOWNWARD)
        {
            fighter.counter = 0;
            fighter.disabled = true;
            if (hero.getSpeedY() < 0.0)
            {
                hero.setSpeed(hero.getSpeedX(), -hero.getSpeedY());
            }
        }
    }

    /**
     * The landing (hero-fight.md, "Landing"): a stroke counter that runs is over, no stroke runs.
     * 
     * @param fighter His fight.
     */
    static void land(Fighter fighter)
    {
        if (fighter.counter != 0)
        {
            fighter.counter = OVER;
        }
        fighter.type = 0;
    }

    /**
     * Run the stroke routine of his state ("Which stroke routine runs"): on the dragon, not in the air, the stroke 11;
     * on the mount, not in the air, the stroke 10.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     */
    void routine(Hero hero, Transformable transformable, Fighter fighter)
    {
        if (hero.isFlying() && !hero.isInAir())
        {
            mount(hero, transformable, fighter, Strokes.DRAGON);
        }
        else if (hero.isRiding() && !hero.isInAir())
        {
            mount(hero, transformable, fighter, Strokes.MOUNT);
        }
        else
        {
            unmounted(hero, transformable, fighter);
        }
    }

    /**
     * On the mount or the dragon, not in the air ("Which stroke routine runs"): the stroke 10 or 11 while the counter
     * is above 0 and the fight is not disabled, the bits of the flags cleared.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     * @param stroke The stroke: {@link Strokes#MOUNT} or {@link Strokes#DRAGON}.
     */
    private void mount(Hero hero, Transformable transformable, Fighter fighter, int stroke)
    {
        if (fighter.counter > 0 && !fighter.disabled)
        {
            advance(hero, transformable, fighter, stroke, fighter.counter);
            fighter.flags = 0;
        }
    }

    /**
     * Run the stroke routine of his state when he does not sit on the mount.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     */
    private void unmounted(Hero hero, Transformable transformable, Fighter fighter)
    {
        final int counter = fighter.counter;
        if (hero.isKneeling())
        {
            if (counter != 0)
            {
                kneeling(hero, transformable, fighter);
            }
        }
        else if (hero.isHanging())
        {
            hanging(hero, transformable, fighter);
        }
        else if (hero.isInAir())
        {
            if (counter > 0)
            {
                air(hero, transformable, fighter);
            }
        }
        else if (counter != 0 && !hero.isClimbing())
        {
            ground(hero, transformable, fighter);
        }
    }

    /**
     * Hanging ("Which stroke routine runs"): no stroke while climbing or moving along a rope; a stroke 8 at a ledge or
     * wobbling, else 9; after a stroke with fire held he may move.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     */
    private void hanging(Hero hero, Transformable transformable, Fighter fighter)
    {
        if (hero.isClimbing() || !hero.isAtLedge() && Double.compare(hero.getSpeedX(), 0.0) != 0)
        {
            return;
        }
        if (fighter.counter > 0)
        {
            final int number = hero.isAtLedge() || hero.isWobbling() ? Strokes.EDGE : Strokes.ROPE;
            advance(hero, transformable, fighter, number, fighter.counter);
        }
        else if (fighter.counter < 0)
        {
            fighter.flags |= Fighter.FLAG_MOVE;
        }
    }

    /**
     * In the air ("In the air"): the downward stroke falling with down and fire, else the jump stroke.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     */
    private void air(Hero hero, Transformable transformable, Fighter fighter)
    {
        if (hero.getStick().isDown() && hero.getSpeedY() < 0.0)
        {
            if (fighter.fire && fighter.disabled)
            {
                fighter.counter = 0;
            }
            else if (fighter.fire)
            {
                fighter.counter = Math.min(fighter.counter, GUARD);
                advance(hero, transformable, fighter, Strokes.DOWNWARD, fighter.counter);
                fighter.flags = 0;
            }
        }
        else if (fighter.disabled)
        {
            fighter.counter = 0;
        }
        else if (fighter.type == Strokes.JUMP || fighter.fire)
        {
            advance(hero, transformable, fighter, Strokes.JUMP, fighter.counter);
            fighter.flags = 0;
        }
    }

    /**
     * On the ground ("On the ground"): the stroke of a 60 degree slope, else the sword raised, the guard, the choice
     * of the stroke by the stick and its advance.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     */
    private void ground(Hero hero, Transformable transformable, Fighter fighter)
    {
        final int counter = fighter.counter;
        if (hero.getGround() >= STEEP)
        {
            if (counter > 0)
            {
                advance(hero, transformable, fighter, Strokes.SLIDE, counter);
            }
            else
            {
                fighter.flags |= Fighter.FLAG_MOVE;
            }
        }
        else
        {
            fighter.flags &= ~Fighter.FLAG_MOVE;
            if (counter < 0 || fighter.type == Strokes.SLIDE)
            {
                fighter.counter = GUARD;
                fighter.type = 0;
            }
            else if (counter <= GUARD)
            {
                raise(hero, fighter);
            }
            else
            {
                guard(hero, transformable, fighter);
            }
        }
    }

    /**
     * The sword raised or lowered on the ground ("On the ground", point 3): with fire and a side the stroke starts in
     * the next step.
     * 
     * @param hero The hero.
     * @param fighter His fight.
     */
    private static void raise(Hero hero, Fighter fighter)
    {
        hero.setPicture(PICTURE_LOWER);
        if ((hero.getStick().isLeft() || hero.getStick().isRight()) && fighter.fire)
        {
            fighter.counter = GUARD + 1;
        }
        else
        {
            fighter.type = 0;
        }
    }

    /**
     * On guard ("On the ground", points 4 to 7): down to kneel, else the choice of a stroke and its advance.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     */
    private void guard(Hero hero, Transformable transformable, Fighter fighter)
    {
        hero.setPicture(PICTURE_GUARD);
        if (fighter.type == 0 && hero.getStick().isDown())
        {
            hero.setKneeling(true);
            hero.setPicture(PICTURE_KNEEL_GUARD);
        }
        else
        {
            final boolean side = hero.getStick().isLeft() || hero.getStick().isRight();
            if (fighter.type == 0)
            {
                choose(hero, fighter, side);
            }
            if (!side && !hero.getStick().isUp() && !hero.getStick().isDown())
            {
                fighter.flags &= ~Fighter.FLAG_DIRECTION;
            }
            if (fighter.type == 0 || advance(hero, transformable, fighter, fighter.type, fighter.counter - GUARD))
            {
                fighter.counter = GUARD;
                fighter.type = 0;
            }
        }
    }

    /**
     * Choose a stroke on guard: up first, then the side he looks to (forward) or the other one (spin), once per press.
     * 
     * @param hero The hero.
     * @param fighter His fight.
     * @param side {@code true} if left or right is held.
     */
    private static void choose(Hero hero, Fighter fighter, boolean side)
    {
        if ((fighter.flags & Fighter.FLAG_DIRECTION) != 0)
        {
            return;
        }
        if (hero.getStick().isUp())
        {
            fighter.type = Strokes.UP;
        }
        else if (side)
        {
            fighter.type = hero.getStick().isRight() == hero.isRight() ? Strokes.FORWARD : Strokes.SPIN;
        }
        if (fighter.type != 0)
        {
            fighter.flags |= Fighter.FLAG_DIRECTION;
        }
    }

    /**
     * Kneeling ("Kneeling"): the sword raised, the guard, up to stand, left or right for the leg sweep.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     */
    private void kneeling(Hero hero, Transformable transformable, Fighter fighter)
    {
        final int counter = fighter.counter;
        fighter.flags &= ~Fighter.FLAG_MOVE;
        if (counter < 0)
        {
            // The original gives no picture here: one step of the pose without a sword between the sweep and the guard
            hero.setPicture(PICTURE_KNEEL_GUARD);
            fighter.counter = GUARD;
            fighter.type = 0;
        }
        else if (counter <= GUARD)
        {
            hero.setPicture(PICTURE_KNEEL_LOWER);
            fighter.type = 0;
        }
        else if (fighter.type == 0 && hero.getStick().isUp())
        {
            hero.setPicture(PICTURE_GUARD);
            hero.setKneeling(false);
        }
        else
        {
            hero.setPicture(PICTURE_KNEEL_GUARD);
            sweep(hero, transformable, fighter);
        }
    }

    /**
     * Kneeling on guard ("Kneeling", points 4 to 6): left or right turns him and starts the leg sweep, once per press.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     */
    private void sweep(Hero hero, Transformable transformable, Fighter fighter)
    {
        final boolean side = hero.getStick().isLeft() || hero.getStick().isRight();
        if (fighter.type == 0 && (fighter.flags & Fighter.FLAG_DIRECTION) == 0 && side)
        {
            hero.setRight(!hero.getStick().isLeft());
            fighter.type = Strokes.SWEEP;
            fighter.flags |= Fighter.FLAG_DIRECTION;
        }
        if (!side)
        {
            fighter.flags &= ~Fighter.FLAG_DIRECTION;
        }
        if (fighter.type != 0)
        {
            advance(hero, transformable, fighter, Strokes.SWEEP, fighter.counter - GUARD);
        }
        else
        {
            fighter.counter = GUARD;
        }
    }

    /**
     * Advance a stroke (hero-fight.md, "Advance of a stroke"): over at its length, the spin turning him round;
     * else its zone stored at his place of this step for the test of the next one, the sound at the index 6, its
     * picture and trail.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     * @param number The number of the stroke.
     * @param counter The index, of which the signed low byte counts.
     * @return {@code true} if the stroke is over.
     */
    boolean advance(Hero hero, Transformable transformable, Fighter fighter, int number, int counter)
    {
        final int index = (byte) counter;
        if (index >= strokes.get(number).length())
        {
            if (number == Strokes.SPIN)
            {
                hero.setRight(!hero.isRight());
            }
            fighter.type = 0;
            fighter.counter = OVER;
            return true;
        }
        fighter.type = number;
        if (strokes.hits(number, index))
        {
            fighter.strength = strokes.getStrength(number, fighter.getSword(), factor);
            final int facing = hero.isRight() || number >= Strokes.MOUNT ? Strokes.FACING_RIGHT : Strokes.FACING_LEFT;
            final double middle = transformable.getX();
            final double feet = transformable.getY() - transformable.getHeight() / 2.0;
            fighter.zoneLeft = middle + Strokes.getZoneLeft(number, facing);
            fighter.zoneRight = middle + Strokes.getZoneRight(number, facing);
            fighter.zoneTop = feet + Strokes.getZoneTop(number);
            fighter.zoneBottom = feet + Strokes.getZoneBottom(number);
            fighter.pending = true;
        }
        if (index == SOUND_INDEX && number != Strokes.DOWNWARD)
        {
            simulation.getEvents().heroSound(hero.getPlayer(),
                                             SOUND_STROKE,
                                             transformable.getX(),
                                             transformable.getY());
        }
        final int picture = strokes.getPicture(number, index);
        if (picture != Strokes.NO_PICTURE)
        {
            hero.setPicture(picture);
            fighter.trail = strokes.hasTrail(number, index);
            fighter.trailPicture = picture;
        }
        return false;
    }
}
