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
package com.b3dgs.lionheart.actor.gunner;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 76: a guard of the ship that keeps its area, and the helmsman, the boss of the airship (docs/reference/specs/
 * objects-castle-flight.md, "76 Killer"). It follows the moves of the hero, without any random choice: it stands,
 * walks, attacks with a stroke of 20 steps, jumps over him in a somersault, and steps back when hurt. Its contact
 * hurts. Its pictures take the offset of their frame ({@code GetOffset}), its boxes are those of its pictures: the
 * ones of the stroke are longer.
 *
 * <p>
 * Parameter 1: the hit points; 2: the width of its area from the x of its record. Bit 0 of the flags of its record:
 * the helmsman, who waits at the wheel, in a pose of his own ({@code warn}), until his first hit, keeps his damage
 * over the deaths of the hero ({@link BossPart#keep(int)}) and wins the airship at his death
 * ({@link BossPart#win(int)}, 150 steps). Values of the type file: {@code hitSound}, {@code attackSound},
 * {@code landSound} the effects of a hit, a stroke and a landing.
 */
public final class AreaGuard implements ActorBehaviour
{
    /** Name of the value of the type file: the effect of a hit. */
    public static final String HIT_SOUND = "hitSound";
    /** Name of the value of the type file: the effect of the stroke. */
    public static final String ATTACK_SOUND = "attackSound";
    /** Name of the value of the type file: the effect of a landing. */
    public static final String LAND_SOUND = "landSound";
    /** Mode: stands. */
    public static final int STAND = 0;
    /** Mode: walks. */
    public static final int WALK = 1;
    /** Mode: somersault. */
    public static final int SOMERSAULT = 2;
    /** Mode: hurt. */
    public static final int HURT = 3;
    /** Mode: attacks. */
    public static final int ATTACK = 4;
    /** Mode: turns. */
    public static final int TURN = 5;
    /** Mode: the helmsman at the wheel. */
    public static final int WHEEL = 6;
    /** Bit of the flags of the record: the helmsman. */
    public static final int HELMSMAN = 1;
    /** Steps of the pose of the end after the death of the helmsman ({@code happyRequest} = 150). */
    public static final int VICTORY_POSE = 150;
    /** Mode counter at the start. */
    static final int START = 50;
    /** Steps without hits after a hit. */
    static final int FLASH = 9;
    /** Jump after a hit, 8.8. */
    static final int JUMP_HURT = 512;
    /** Jump of a somersault, 8.8. */
    static final int JUMP_SOMERSAULT = 1024;
    /** Loss of the jump by step, 8.8. */
    static final int JUMP_LOSS = 32;
    /** Counter of a decision to stand, walk or attack. */
    static final int DECIDED = 10;
    /** Counter after a turn and after a landing of the somersault (2). */
    static final int AFTER_TURN = 20;
    /** Counter after a landing of the somersault. */
    static final int AFTER_LANDING = 2;
    /** Steps of a turn. */
    static final int TURN_STEPS = 15;
    /** Steps of the stroke. */
    static final int STROKE = 20;
    /** Steps standing still of the hero that make it walk. */
    static final int STILL = 20;
    /** The hero lower than this under it is ignored, pixels ({@code heroY > y + 75}). */
    static final int LOWER = 75;
    /** Width of the area of the hero left of its own, pixels. */
    static final int AREA_LEFT = 48;
    /** Width of the area of the hero right of its own, pixels. */
    static final int AREA_RIGHT = 80;
    /** Distance of an attack, pixels. */
    static final int NEAR = 56;
    /** Distance under which it stands when the hero goes away, pixels. */
    static final int FAR = 108;
    /** Speed of the walk and of the somersault after a hurt or a stroke, 16.16: 1 pixel. */
    static final int SLOW = ActorUnits.ONE;
    /** Speed of the somersault of a decision, 16.16: 2 pixels. */
    static final int FAST = 2 * ActorUnits.ONE;
    /** Speed of the step back when hurt, 16.16: 0.5 pixel. */
    static final int BACK = ActorUnits.ONE / 2;
    /** Shift of the height from 8.8 to pixels. */
    private static final int HEIGHT_SHIFT = 8;
    /** Part of the animations to the right. */
    private static final int RIGHT = 0;
    /** Part of the animations to the left. */
    private static final int LEFT = 1;
    /** Chunk of the somersault. */
    private static final String SALT = "salt";
    /** Chunk when hurt. */
    private static final String GEHI = "gehi";
    /** Parameter of the hit points. */
    private static final int PARAM_HITS = 1;
    /** Parameter of the width of the area. */
    private static final int PARAM_WIDTH = 2;

    /** The mode. */
    private int mode = STAND;
    /** The mode before a turn. */
    private int before = STAND;
    /** The mode counter. */
    private int counter = START;
    /** The direction, 1 to the right, -1 to the left. */
    private int dir = 1;
    /** The jump, 8.8 by step. */
    private int jump;
    /** The height, 8.8, negative upwards. */
    private int height;
    /** The speed of the somersault, 16.16. */
    private int somersaultSteps;
    /** The x of the hero at the last decision, pixels. */
    private int lastHeroX = Integer.MIN_VALUE;
    /** Steps of the hero standing still. */
    private int stillSteps;
    /** {@code true} for the helmsman. */
    private boolean helmsmanId;
    /** The x of its record, pixels. */
    private int leftLimit;
    /** The width of its area, pixels. */
    private int width;
    /** The height drawn at the previous step, pixels. */
    private int drawn;
    /** The hit points, alive at 0 ({@code eHitPoints}), copied to the trait while not below 0. */
    private int life;

    /**
     * Create the behaviour.
     */
    public AreaGuard()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        helmsmanId = (placed.getFlags() & HELMSMAN) != 0;
        leftLimit = ActorUnits.x(placed.getX());
        width = placed.getParam(PARAM_WIDTH);
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        int hits = placed.getParam(PARAM_HITS);
        if (helmsmanId)
        {
            final int kept = BossPart.get(actors).getKept();
            if (kept >= 0)
            {
                hits = kept;
            }
            BossPart.get(actors).setBoss(id);
            mode = WHEEL;
        }
        life = hits;
        actor.setHitPoints(hits);
        final long hero = actors.findHero(id);
        if (hero != World.NO_OBJECT && ActorUnits.heroX(actors, hero) < leftLimit)
        {
            dir = -1;
        }
        if (helmsmanId)
        {
            actor.getAnimation().start(Chunks.WARN);
        }
        else
        {
            show(actor, Chunks.STAR);
        }
        actor.setFrameOffset(0.0);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!hit(actors, id, actor))
        {
            if (mode != WHEEL)
            {
                actor.getAnimation().advance();
                act(actors, id, actor);
            }
            jump(actor);
            actor.setFrameOffset(0.0);
        }
    }

    /**
     * Take a hit (objects-castle-flight.md, "76 Killer", "Hit").
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} if it died.
     */
    private boolean hit(Actors actors, long id, Actor actor)
    {
        boolean died = false;
        if (actor.getFlashSteps() > 0)
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
        }
        else if (actor.getContacts().isGotHit() && mode != HURT && mode != SOMERSAULT)
        {
            died = damage(actors, id, actor);
        }
        return died;
    }

    /**
     * Lose the strength of the hit: the helmsman keeps his hit points and wins the airship at his death.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} if it died.
     */
    private boolean damage(Actors actors, long id, Actor actor)
    {
        ActorUnits.sound(actors, id, actor, HIT_SOUND);
        life -= actor.getContacts().getStrength();
        actor.setHitPoints(Math.max(0, life));
        final boolean died = life < 0;
        if (helmsmanId)
        {
            BossPart.get(actors).keep(life);
        }
        if (died && helmsmanId)
        {
            BossPart.get(actors).win(VICTORY_POSE);
        }
        if (died)
        {
            actors.explode(id);
        }
        else
        {
            hurt(actors, id, actor);
        }
        return died;
    }

    /**
     * Hurt: no contact, 9 steps without hits, turned to the hero, a small jump unless in the air.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void hurt(Actors actors, long id, Actor actor)
    {
        actor.clear(Actor.DAMAGING);
        actor.setFlashSteps(FLASH);
        mode = HURT;
        final long hero = actors.findHero(id);
        if (hero != World.NO_OBJECT)
        {
            dir = ActorUnits.heroX(actors, hero) < x(actors, id) ? -1 : 1;
        }
        if (jump == 0 && height == 0)
        {
            jump = JUMP_HURT;
        }
        show(actor, GEHI);
    }

    /**
     * Run the mode of the step.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void act(Actors actors, long id, Actor actor)
    {
        switch (mode)
        {
            case STAND -> stand(actors, id, actor);
            case WALK -> walk(actors, id, actor);
            case SOMERSAULT -> somersault(actors, id, actor);
            case HURT -> back(actors, id, actor);
            case ATTACK -> attack(actors, id, actor);
            default -> turning(actor);
        }
    }

    /**
     * Stand: the counter, then a decision in every step; looking away from the hero, a turn.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void stand(Actors actors, long id, Actor actor)
    {
        counter--;
        if (counter < 0)
        {
            counter = 0;
            decide(actors, id, actor);
            if (mode == STAND && isLookingAway(actors, id))
            {
                turn(actor, STAND);
            }
        }
    }

    /**
     * Walk 1 pixel forward; at the end of the area a turn, else a decision once the counter is below 0.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void walk(Actors actors, long id, Actor actor)
    {
        if (move(actors, id, actor, SLOW))
        {
            turn(actor, WALK);
        }
        else
        {
            counter--;
            if (counter < 0)
            {
                decide(actors, id, actor);
            }
        }
    }

    /**
     * Somersault forward until it lands: then a sound, and it stands.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void somersault(Actors actors, long id, Actor actor)
    {
        move(actors, id, actor, somersaultSteps);
        if (jump == 0 && height == 0)
        {
            ActorUnits.sound(actors, id, actor, LAND_SOUND);
            mode = STAND;
            counter = AFTER_LANDING;
            show(actor, Chunks.STAR);
        }
    }

    /**
     * Hurt: half a pixel backward until it lands, then its contact hurts again and it somersaults.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void back(Actors actors, long id, Actor actor)
    {
        move(actors, id, actor, -BACK);
        if (jump == 0 && height == 0)
        {
            actor.set(Actor.DAMAGING);
            startSomersault(actor, SLOW);
        }
    }

    /**
     * Attack: the counter, then the stroke of 20 steps, then a somersault.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void attack(Actors actors, long id, Actor actor)
    {
        counter--;
        if (counter == -1)
        {
            ActorUnits.sound(actors, id, actor, ATTACK_SOUND);
            show(actor, Chunks.ATCK);
        }
        else if (counter < -STROKE)
        {
            startSomersault(actor, SLOW);
        }
    }

    /**
     * Turn for 15 steps without moving, then back to the mode before; a stroke starts at once.
     *
     * @param actor Its trait.
     */
    private void turning(Actor actor)
    {
        counter--;
        if (counter <= 0)
        {
            mode = before;
            counter = AFTER_TURN;
            if (mode == ATTACK)
            {
                counter = -1;
                show(actor, Chunks.ATCK);
            }
            else
            {
                show(actor, mode == WALK ? Chunks.MOVE : Chunks.STAR);
            }
        }
    }

    /**
     * Decide by the moves of the hero (objects-castle-flight.md, "76 Killer", "Decision").
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void decide(Actors actors, long id, Actor actor)
    {
        final long hero = actors.findHero(id);
        if (hero != World.NO_OBJECT && isWatched(actors, id, hero))
        {
            decide(actors, id, actor, ActorUnits.heroX(actors, hero));
        }
    }

    /**
     * Tell whether the hero is in the watched area: not lower than 75 pixels under it, from 48 pixels left of its
     * area to 80 pixels right of it.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param hero The hero.
     * @return {@code true} if it decides by his moves.
     */
    private boolean isWatched(Actors actors, long id, long hero)
    {
        final int heroX = ActorUnits.heroX(actors, hero);
        return ActorUnits.heroY(actors, hero) <= ActorUnits.y(actors.getTransformable(id).getY()) + LOWER
               && heroX > leftLimit - AREA_LEFT
               && heroX <= leftLimit + width + AREA_RIGHT;
    }

    /**
     * Decide by the moves of the hero in the watched area.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param heroX The x of the hero, pixels.
     */
    private void decide(Actors actors, long id, Actor actor, int heroX)
    {
        final int x = x(actors, id);
        final int dist = Math.abs(heroX - x);
        if (dist < NEAR)
        {
            choose(actors, id, actor, ATTACK);
        }
        else if (heroX == lastHeroX)
        {
            stillSteps++;
            if (stillSteps == STILL)
            {
                choose(actors, id, actor, WALK);
            }
        }
        else
        {
            final boolean nearer = lastHeroX == Integer.MIN_VALUE || dist < Math.abs(lastHeroX - x);
            stillSteps = 0;
            lastHeroX = heroX;
            choose(actors, id, actor, getChoice(x, dist, nearer));
        }
    }

    /**
     * Get the choice when the hero moved.
     *
     * @param x The x, pixels.
     * @param dist The distance to the hero, pixels.
     * @param nearer {@code true} if the hero comes nearer.
     * @return The mode chosen.
     */
    private int getChoice(int x, int dist, boolean nearer)
    {
        final int choice;
        if (nearer)
        {
            final int limit = dir > 0 ? leftLimit + width - x : x - leftLimit;
            choice = limit < width >> 1 ? STAND : WALK;
        }
        else
        {
            choice = dist < FAR ? STAND : SOMERSAULT;
        }
        return choice;
    }

    /**
     * Apply a choice.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param choice The mode chosen.
     */
    private void choose(Actors actors, long id, Actor actor, int choice)
    {
        if (choice == ATTACK)
        {
            if (isLookingAway(actors, id))
            {
                turn(actor, ATTACK);
            }
            else
            {
                mode = ATTACK;
                counter = DECIDED;
                show(actor, Chunks.STAR);
            }
        }
        else if (choice == SOMERSAULT)
        {
            if (isLookingAway(actors, id))
            {
                mode = STAND;
                turn(actor, STAND);
            }
            else
            {
                jump = JUMP_SOMERSAULT;
                startSomersault(actor, FAST);
            }
        }
        else if (mode != choice)
        {
            mode = choice;
            counter = DECIDED;
            show(actor, choice == WALK ? Chunks.MOVE : Chunks.STAR);
        }
    }

    /**
     * Start a somersault forward.
     *
     * @param actor Its trait.
     * @param speed The speed, 16.16.
     */
    private void startSomersault(Actor actor, int speed)
    {
        mode = SOMERSAULT;
        somersaultSteps = speed;
        jump = JUMP_SOMERSAULT;
        show(actor, SALT);
    }

    /**
     * Turn: the direction changes at once, 15 steps without moving.
     *
     * @param actor Its trait.
     * @param after The mode after the turn.
     */
    private void turn(Actor actor, int after)
    {
        before = after;
        mode = TURN;
        counter = TURN_STEPS;
        dir = -dir;
        show(actor, Chunks.TURN);
    }

    /**
     * Tell whether it looks away from the hero.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return {@code true} if the hero is behind it.
     */
    private boolean isLookingAway(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        return hero != World.NO_OBJECT && (ActorUnits.heroX(actors, hero) - x(actors, id)) * dir < 0;
    }

    /**
     * Move forward in its area (objects-castle-flight.md, "76 Killer", "Modes"): stopped at its limits; in a jump no
     * horizontal move at a limit.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param speed The speed forward, 16.16.
     * @return {@code true} if a limit stopped it.
     */
    private boolean move(Actors actors, long id, Actor actor, int speed)
    {
        final Transformable transformable = actors.getTransformable(id);
        final double next = transformable.getX() + ActorUnits.right(speed * dir);
        boolean stopped = false;
        double target = next;
        if (ActorUnits.x(next) <= leftLimit)
        {
            target = Scale.toMeters(leftLimit);
            stopped = true;
        }
        else if (ActorUnits.x(next) > leftLimit + width)
        {
            target = Scale.toMeters((double) leftLimit + width);
            stopped = true;
        }
        actor.setMotion(target - transformable.getX(), actor.getMotionY());
        return stopped && dir * speed > 0;
    }

    /**
     * Jump at the end of every step (objects-castle-flight.md, "76 Killer", "Modes"): the height grows by the jump,
     * which loses 32, until it lands.
     *
     * @param actor Its trait.
     */
    private void jump(Actor actor)
    {
        height -= jump;
        if (height < 0)
        {
            jump -= JUMP_LOSS;
        }
        else
        {
            height = 0;
            jump = 0;
        }
        final int now = height >> HEIGHT_SHIFT;
        actor.setMotion(actor.getMotionX(), -Scale.toMeters((double) now - drawn));
        drawn = now;
    }

    /**
     * Show a chunk turned to its direction.
     *
     * @param actor Its trait.
     * @param chunk The chunk.
     */
    private void show(Actor actor, String chunk)
    {
        actor.getAnimation().start(chunk, dir > 0 ? RIGHT : LEFT);
    }

    /**
     * Get the x of the object, pixels.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return The x.
     */
    private static int x(Actors actors, long id)
    {
        return ActorUnits.x(actors.getTransformable(id).getX());
    }

    /**
     * Get the mode.
     *
     * @return The mode.
     */
    int getMode()
    {
        return mode;
    }

    /**
     * Get the height of the jump.
     *
     * @return The height, 8.8, negative upwards.
     */
    int getHeight()
    {
        return height;
    }

    /**
     * Get the hit points.
     *
     * @return The hit points, alive at 0, below 0 once killed.
     */
    int getLife()
    {
        return life;
    }

    /**
     * Tell whether it is the helmsman.
     *
     * @return {@code true} for the boss of the airship.
     */
    boolean isHelmsman()
    {
        return helmsmanId;
    }
}
