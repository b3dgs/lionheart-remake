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
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.core.Marks;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.HeroFight;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.input.Actions;

/**
 * The rules of the fight (docs/reference/specs/hero-fight.md, "Each frame" and "Events"), called by the moves of the
 * hero: the stroke counter before his moves, then the damage of the ground, the contacts with the enemies, the test
 * of the zone of the last step and the advance of the stroke after them.
 */
final class FightRules implements HeroFight
{
    /** Counter of the guard: the index of a ground stroke is the counter minus it ("On the ground"). */
    static final int GUARD = 6;
    /** Counter after a stroke ("Advance of a stroke", point 1). */
    static final int OVER = -10000;
    /** Lowest ground type of a 60 degree slope ("On the ground"). */
    static final int STEEP = 6;
    /** Picture raising or lowering the sword ("Pictures of each index"). */
    static final int PICTURE_LOWER = 53;
    /** Picture on guard. */
    static final int PICTURE_GUARD = 54;
    /** Picture kneeling, raising or lowering the sword. */
    static final int PICTURE_KNEEL_LOWER = 51;
    /** Picture kneeling on guard. */
    static final int PICTURE_KNEEL_GUARD = 52;
    /** Index of a stroke with its sound ("Advance of a stroke", point 3). */
    static final int SOUND_INDEX = 6;
    /** Effect of a stroke. */
    static final int SOUND_STROKE = 6;
    /** Effect of a hit received ("What a hit does", point 3). */
    static final int SOUND_HURT = 1;
    /** Effect of the death ("Death"). */
    static final int SOUND_DEATH = 13;
    /** Steps of invincibility after a hit ("Damage and death": 135). */
    static final int PUSHED = 135;
    /** Hearts lost per hit, whatever the source ("Damage and death": 1). */
    static final int HEARTS_PER_HIT = 1;
    /** Rise of a hero thrown back by an enemy, m/s ("Sources of damage": 6). */
    static final double THROW_UP = Scale.toSpeed(6.0);
    /** Speed away from the enemy, m/s (2). */
    static final double THROW_AWAY = Scale.toSpeed(2.0);
    /** Speed away from the enemy while hanging, m/s (2.5). */
    static final double THROW_HANGING = Scale.toSpeed(2.5);
    /** Rise of the feet when thrown back, m ({@code heroY} - 1). */
    static final double THROW_LIFT = Scale.toMeters(1.0);
    /** Rise of a hero hurt by an enemy with {@code DAMAGING_ONLY}, m/s ("Sources of damage": 3). */
    static final double THROW_UP_ONLY = Scale.toSpeed(3.0);
    /** Rise of the feet when hurt by an enemy with {@code DAMAGING_ONLY}, m ({@code heroY} - 2). */
    static final double THROW_LIFT_ONLY = Scale.toMeters(2.0);
    /** Middle of the hero left of a blocking object, from its left, m ({@code heroX = x1 - 20}, the middle at + 16). */
    static final double BLOCK_LEFT = Scale.toMeters(4.0);
    /** Middle of the hero right of a blocking object, from its right, m ({@code heroX = x2 - 11}). */
    static final double BLOCK_RIGHT = Scale.toMeters(5.0);
    /** Feet of the hero under a blocking object hit by his head, from its bottom, m ({@code heroY = y2 + 57}). */
    static final double BLOCK_HEAD = Scale.toMeters(57.0);
    /** Fall of the hero under a blocking object hit by his head, m/s ({@code speedY = -$10000}). */
    static final double BLOCK_FALL = Scale.toSpeed(1.0);
    /** Error of the sums of the positions, pixels. */
    private static final double PIXEL_EPSILON = 1.0E-6;
    /** The play. */
    private final Simulation simulation;
    /** The tables of the strokes. */
    private final Strokes strokes;
    /** The fight of each player. */
    private final Fighter[] fighters;
    /** The actors, {@code null} for none. */
    private final Actors actors;
    /** The body of the heroes for the contacts. */
    private final HeroBodies body;
    /** Factor of the strength of the difficulty. */
    private double factor = 1.0;
    /** No life is lost at a death: the cheat mode (game-loop.md, "Cheat mode"). */
    private boolean livesKept;

    /**
     * Create the rules.
     * 
     * @param simulation The play.
     * @param strokes The tables of the strokes.
     * @param fighters The fight of each player.
     * @param actors The actors, {@code null} for none.
     * @param body The body of the heroes for the contacts.
     */
    FightRules(Simulation simulation, Strokes strokes, Fighter[] fighters, Actors actors, HeroBodies body)
    {
        super();

        this.simulation = simulation;
        this.strokes = strokes;
        this.fighters = fighters;
        this.actors = actors;
        this.body = body;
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
     * Keep the lives at a death, or lose one again.
     * 
     * @param kept {@code true} in the cheat mode: no life is lost (game-loop.md, "Cheat mode").
     */
    void setLivesKept(boolean kept)
    {
        livesKept = kept;
    }

    /**
     * Start the death of a hero (hero-fight.md, "Death", {@code HeroDead}): a life lost, unless the cheat mode keeps
     * them, the sound 13 unless he is eaten or drowns. Nothing if he dies already or is protected (requirement P11).
     * 
     * @param hero The hero.
     * @param transformable His position.
     */
    void kill(Hero hero, Transformable transformable)
    {
        if (!hero.isProtected() && hero.die(transformable))
        {
            final Fighter fighter = fighters[hero.getPlayer()];
            if (!livesKept)
            {
                fighter.stock.setLives(fighter.stock.getLives() - 1);
                fighter.lifeLost = true;
            }
            if (!hero.isEaten())
            {
                simulation.getEvents().sound(SOUND_DEATH, transformable.getX(), transformable.getY());
            }
        }
    }

    @Override
    public boolean count(Hero hero)
    {
        final Fighter fighter = fighters[hero.getPlayer()];
        fighter.fire = !hero.getStick().isReleased() && simulation.getInput(hero.getPlayer()).isDown(Actions.ATTACK);
        boolean counts = true;
        if (fighter.fire && !hero.isClimbing())
        {
            fighter.counter++;
        }
        else
        {
            fighter.disabled = false;
            if (fighter.type != 0)
            {
                fighter.counter++;
            }
            else
            {
                counts = false;
                lower(fighter);
            }
        }
        final boolean keepsMoves = hero.isInAir() || hero.isRiding() || hero.isFlying();
        return counts && (fighter.flags & Fighter.FLAG_MOVE) == 0 && !keepsMoves;
    }

    /**
     * No fire and no stroke ("Stroke counter", point 2): the counter goes down to 0, then the flags are cleared.
     * 
     * @param fighter His fight.
     */
    private static void lower(Fighter fighter)
    {
        if (fighter.counter > 0)
        {
            fighter.counter--;
        }
        else
        {
            fighter.counter = 0;
            fighter.flags = 0;
        }
    }

    @Override
    public void block(Hero hero, Transformable transformable)
    {
        if (actors == null || hero.isDying())
        {
            return;
        }
        final long id = simulation.getHero(hero.getPlayer());
        final double middle = transformable.getX();
        // The whole pixel of the left, as the original compares it: any move to the left from heroX = x2 - 11 touches.
        final double left = Scale.toMeters(Math.floor(Scale.toPixels(body.getLeft(id)) + PIXEL_EPSILON));
        final double right = body.getRight(id);
        final double feet = body.getBottom(id);
        final double top = body.getTop(id);
        final double head = body.getOldHead(id);
        final World world = simulation.getWorld();
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long enemy = actors.getOrdered(i);
            if (world.isAlive(enemy)
                && isTouching(actors.get(enemy))
                && actors.get(enemy).has(Actor.BLOCKING)
                && meets(left, right, feet, top, enemy))
            {
                final boolean side = middle > actors.getCenterX(enemy);
                blockBy(hero, transformable, side, head <= actors.getBottom(enemy), enemy);
            }
        }
    }

    @Override
    public void strike(Hero hero, Transformable transformable)
    {
        final Fighter fighter = fighters[hero.getPlayer()];
        final long id = simulation.getHero(hero.getPlayer());
        fighter.trail = false;
        if (hero.hasLanded())
        {
            if (fighter.counter != 0)
            {
                fighter.counter = OVER;
            }
            fighter.type = 0;
        }
        ground(hero, transformable, id);
        if (!hero.isDying())
        {
            contacts(hero, transformable, fighter, id);
            test(hero, fighter, id);
            routine(hero, transformable, fighter);
        }
    }

    /**
     * The damaging and deadly ground found under him in this step ("Sources of damage", "Death"): the throw is done by
     * his moves; deadly ground kills whatever the invincibility, but not again in the last step of a death.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param id His object.
     */
    private void ground(Hero hero, Transformable transformable, long id)
    {
        final int hazard = hero.getHazard();
        if ((hazard & Marks.DEADLY) != 0)
        {
            if (!hero.isReallyDead())
            {
                kill(hero, transformable);
            }
        }
        else if ((hazard & Marks.DAMAGING) != 0)
        {
            hurt(hero, transformable, id, World.NO_OBJECT);
        }
        else if (isInLava(hero, transformable))
        {
            hero.stopClimb();
            hero.throwBack(transformable, hero.getSpeedX(), THROW_UP_ONLY, THROW_LIFT_ONLY);
            hurt(hero, transformable, id, World.NO_OBJECT);
        }
    }

    /**
     * Tell whether a hero is in the lava (hero.md, "4. Water and lava"; hero-fight.md, "Sources of damage": lava of
     * 7_2): not hurt, his feet 20 pixels or more under the line of the lava ({@code heroY - 20
     * >= realWaterLine}). He is then thrown up at 3 pixels per step, his feet 2 pixels higher, in the air, and loses a
     * heart.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @return {@code true} if the lava hurts him.
     */
    private boolean isInLava(Hero hero, Transformable transformable)
    {
        if (actors == null || hero.getPushed() != 0 || hero.isDying() || hero.isProtected())
        {
            return false;
        }
        final WaterLine water = WaterLine.get(actors);
        final double line = water.getLine();
        final double feet = transformable.getY() - transformable.getHeight() / 2.0;
        return water.isLava() && !Double.isNaN(line) && feet <= line - Heroes.LAVA_DEPTH;
    }

    /**
     * A hit received ("What a hit does", {@code HeroDamaged}): a heart less, the climb stopped, then the death at 0 or
     * the sound 1 and the invincibility. Nothing while invincible, dying or protected (requirement P11),
     * nor in the last step of a death, which runs as a living one: it would take a second life.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param id His object.
     * @param source The object that hurts, {@link World#NO_OBJECT} for the ground.
     */
    private void hurt(Hero hero, Transformable transformable, long id, long source)
    {
        if (hero.getPushed() != 0 || hero.isDying() || hero.isReallyDead() || hero.isProtected())
        {
            return;
        }
        final Stock stock = fighters[hero.getPlayer()].stock;
        stock.setHitPoints(Math.max(0, stock.getHitPoints() - HEARTS_PER_HIT));
        hero.stopClimb();
        simulation.getEvents().hit(source, id, HEARTS_PER_HIT);
        if (stock.getHitPoints() == 0)
        {
            kill(hero, transformable);
        }
        else
        {
            simulation.getEvents().sound(SOUND_HURT, transformable.getX(), transformable.getY());
            hero.setPushed(PUSHED);
        }
    }

    /**
     * The contacts with the enemies that hurt (collisions.md, "Contacts with the objects", second pass): the first
     * enemy that hurts and touches his body, in the order of the list, while he is not invincible, throws him back
     * and takes a heart, and the zone of his stroke is then deleted. Every contact is tested with his body at the
     * start of the pass. The blocking objects, which never hurt, corrected him before his picture
     * ({@link #block(Hero, Transformable)}).
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     * @param id His object.
     */
    private void contacts(Hero hero, Transformable transformable, Fighter fighter, long id)
    {
        if (actors == null || hero.getPushed() != 0 || hero.isProtected())
        {
            return;
        }
        final double left = body.getLeft(id);
        final double right = body.getRight(id);
        final double feet = body.getBottom(id);
        final double top = body.getTop(id);
        final World world = simulation.getWorld();
        boolean hurt = false;
        for (int i = 0; i < actors.getCount() && !hurt; i++)
        {
            final long enemy = actors.getOrdered(i);
            if (world.isAlive(enemy) && isHurting(actors.get(enemy)) && meets(left, right, feet, top, enemy))
            {
                damage(hero, transformable, fighter, id, enemy);
                hurt = true;
            }
        }
    }

    /**
     * Tell whether an actor hurts at a contact: tested, with {@code DAMAGING}, without {@code BLOCKING}.
     * 
     * @param actor The actor.
     * @return {@code true} if it hurts.
     */
    private static boolean isHurting(Actor actor)
    {
        return isTouching(actor) && actor.has(Actor.DAMAGING) && !actor.has(Actor.BLOCKING);
    }

    /**
     * Throw him back from an enemy that hurts and take a heart; his stroke of this step is lost.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     * @param id His object.
     * @param enemy The enemy.
     */
    private void damage(Hero hero, Transformable transformable, Fighter fighter, long id, long enemy)
    {
        final boolean only = actors.get(enemy).has(Actor.DAMAGING_ONLY)
                             && (hero.isHanging() || fighter.stock.getHitPoints() > HEARTS_PER_HIT);
        throwBack(hero, transformable, transformable.getX() > actors.getCenterX(enemy), only);
        hurt(hero, transformable, id, enemy);
        fighter.pending = false;
    }

    /**
     * Correct him by a blocking object, which never hurts (collisions.md, "Contacts with the objects", second pass):
     * his head hit it from below, he is put under it, falling; else he is put at the side of his middle,
     * {@code heroX = x1 - 20} on the left, {@code heroX = x2 - 11} on the right, his speed x stopped. The fraction
     * {@code $F000} of the left is not kept: on the left the hero creeps by less than a pixel between two contacts,
     * on the same column, his picture the one of a hero without speed.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param right {@code true} if his middle is right of its center.
     * @param head {@code true} if his head was not above its bottom at the start of the step.
     * @param enemy The blocking object.
     */
    private void blockBy(Hero hero, Transformable transformable, boolean right, boolean head, long enemy)
    {
        if (head)
        {
            hero.blockHead(transformable, actors.getBottom(enemy) - BLOCK_HEAD, -BLOCK_FALL);
        }
        else
        {
            hero.setSpeed(0.0, hero.getSpeedY());
            final double x = right ? actors.getRight(enemy) + BLOCK_RIGHT : actors.getLeft(enemy) - BLOCK_LEFT;
            transformable.setPosition(x, transformable.getY());
        }
    }

    /**
     * Tell whether an actor is tested for the contacts: shown, with {@code CHECKING}.
     * 
     * @param actor The actor.
     * @return {@code true} if tested.
     */
    private static boolean isTouching(Actor actor)
    {
        return actor.isShown() && actor.has(Actor.CHECKING);
    }

    /**
     * Throw him back from an enemy ("Sources of damage"): up and away, on a rope away only, climbing up not at all. An
     * enemy with {@code DAMAGING_ONLY} lifts him less and keeps his speed x, and leaves him on a rope; with his last
     * heart it throws him back as any enemy (collisions.md, "Throw back").
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param right {@code true} to the right.
     * @param only {@code true} for the throw of {@code DAMAGING_ONLY}.
     */
    private static void throwBack(Hero hero, Transformable transformable, boolean right, boolean only)
    {
        final double way = right ? 1.0 : -1.0;
        if (hero.isHanging())
        {
            if (!only && !hero.isClimbing())
            {
                hero.setSpeed(THROW_HANGING * way, hero.getSpeedY());
            }
        }
        else if (only)
        {
            hero.stopClimb();
            hero.throwBack(transformable, hero.getSpeedX(), THROW_UP_ONLY, THROW_LIFT_ONLY);
        }
        else
        {
            hero.stopClimb();
            hero.throwBack(transformable, THROW_AWAY * way, THROW_UP, THROW_LIFT);
        }
    }

    /**
     * The test of the zone of the last step ("A stroke hits"): every enemy that can be hit and meets it is struck, the
     * downward stroke bounces; the zone is then deleted.
     * 
     * @param hero The hero.
     * @param fighter His fight.
     * @param id His object.
     */
    private void test(Hero hero, Fighter fighter, long id)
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
                    && meets(fighter.zoneLeft, fighter.zoneRight, fighter.zoneBottom, fighter.zoneTop, enemy)
                    && actors.get(enemy).strike(fighter.strength, way))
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
    private static void bounce(Hero hero, Fighter fighter)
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
     * Tell whether a box meets the one of an actor (hero-fight.md, "A stroke hits"): {@code x2 >= ex1}, {@code x1 <=
     * ex2}, {@code y2 > ey1}, {@code y1 < ey2}, y downwards.
     * 
     * @param left The left of the box, m.
     * @param right The right, m.
     * @param bottom The bottom, m, y upwards.
     * @param top The top, m.
     * @param enemy The actor.
     * @return {@code true} if they meet.
     */
    private boolean meets(double left, double right, double bottom, double top, long enemy)
    {
        return right >= actors.getLeft(enemy)
               && left <= actors.getRight(enemy)
               && bottom < actors.getTop(enemy)
               && top > actors.getBottom(enemy);
    }

    /**
     * Run the stroke routine of his state ("Which stroke routine runs"): on the dragon, not in the air, the stroke 11;
     * on the mount, not in the air, the stroke 10.
     * 
     * @param hero The hero.
     * @param transformable His position.
     * @param fighter His fight.
     */
    private void routine(Hero hero, Transformable transformable, Fighter fighter)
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
     * Advance a stroke ("Advance of a stroke", {@code DoFighting}): over at its length, the spin turning him round;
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
            simulation.getEvents().sound(SOUND_STROKE, transformable.getX(), transformable.getY());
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
