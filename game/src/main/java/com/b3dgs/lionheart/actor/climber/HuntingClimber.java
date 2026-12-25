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
package com.b3dgs.lionheart.actor.climber;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 28: the big spider, a boss of its stage (docs/reference/specs/objects-swamp-tower.md, "Type 28: big spider").
 * It walks to the hero, then jumps or spits a poison ball, in turn, by the place of the hero and its counters: it does
 * not use the random numbers. Only its head hurts and can be hit, when it is open or biting.
 * 
 * <p>
 * Parameter 1: the steps between two attacks; 2: the hit points; 3: the area, how far it goes to the left of its
 * start. Values of the type file: {@code headEnemy}, {@code ballEnemy} and {@code spiderEnemy}, the objects of the set
 * of its head and ball (type 25) and of the small spider it makes. Its jump is the part 0 of {@code jump} (71 steps),
 * the landing the part 1. The damage is kept by the object: the sharing of the points with the other spider of the
 * stage is not written (docs/game.md, "Open points", "Points of the big spider").
 */
public final class HuntingClimber implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of the head. */
    public static final String HEAD_ENEMY = "headEnemy";
    /** Name of the value of the type file: the object of the set of the poison ball. */
    public static final String BALL_ENEMY = "ballEnemy";
    /** Name of the value of the type file: the object of the set of the small spider. */
    public static final String SPIDER_ENEMY = "spiderEnemy";
    /** Mode: walks. */
    public static final int WALK = 0;
    /** Mode: spits. */
    public static final int POISON = 1;
    /** Mode: jumps. */
    public static final int JUMP = 2;
    /** Mode: dead, still rising. */
    public static final int DYING = -1;
    /** Mode: dead. */
    public static final int DEAD = -2;
    /** Head closed. */
    public static final int CLOSED = 1;
    /** Head open. */
    public static final int OPEN = 0;
    /** Head biting. */
    public static final int BITING = 2;
    /** Steps of the poison before the ball. */
    public static final int POISON_STEPS = 50;
    /** Steps of the walk when the hero waits outside the area. */
    public static final int RETRY = 20;
    /** Timer value at which the small spider comes. */
    public static final int SPIDER_TIMER = 30;
    /** Flash of the head after a hit, steps. */
    public static final int FLASH = 15;
    /** Speed of the jump at its start, 1/16 pixel per step. */
    public static final int JUMP_SPEED = 96;
    /** Speed of the rise at its death. */
    public static final int DEATH_SPEED = 64;
    /** Effect of a hit. */
    public static final int SOUND_HIT = 7;
    /** Effect of a poison or a jump. */
    public static final int SOUND_ATTACK = 27;
    /** Effect of the burst of the ball. */
    public static final int SOUND_BURST = 12;
    /** Name of the animation of the jump. */
    private static final String JUMP_CHUNK = "jump";
    /** Name of the animation of the bite. */
    private static final String ATTACK_CHUNK = "atck";
    /** Name of the animation of the dead. */
    private static final String DEAD_CHUNK = "dead";
    /** Parameter of the steps between two attacks. */
    private static final int PARAM_STEPS = 1;
    /** Parameter of the hit points. */
    private static final int PARAM_HIT_POINTS = 2;
    /** Parameter of the area. */
    private static final int PARAM_AREA = 3;
    /** Distance under which the hero is on its right: it turns to the right. */
    private static final int NEAR = 40;
    /** Distance over which the hero is far: it turns to the left. */
    private static final int FAR = 110;
    /** Distance of the jump. */
    private static final int JUMP_RANGE = 90;
    /** Distance of the hero outside the area, pixels. */
    private static final int OUTSIDE = 50;
    /** Steps of the poison until the fourth is a jump. */
    private static final int MAX_POISONS = 4;
    /** Steps of the jump until the third is a poison. */
    private static final int MAX_JUMPS = 3;
    /** Half a pixel, 16.16. */
    private static final int HALF_PIXEL = 0x8000;
    /** One pixel, 16.16. */
    private static final int PIXEL = 0x10000;
    /** The small spider comes at (x + 16, y). */
    private static final int SPIDER_X = 16;
    /** Parameters of the small spider: speed, hunt at once, no walk, hit points. */
    private static final int[] SPIDER_PARAMS =
    {
        16, 0, 0, 10
    };
    /** Pixels in 16 for the height of the jump, 1/16. */
    private static final int HEIGHT_SHIFT = 4;
    /** The mode. */
    private int mode;
    /** The countdown of the mode. */
    private int timer;
    /** The direction, -1 left, 0 not chosen, 1 right. */
    private int dir;
    /** Vertical speed of the jump, 1/16 pixel, up. */
    private int vy;
    /** Height of the jump, 1/16 pixel. */
    private int height;
    /** Steps of a forced walk. */
    private int panic;
    /** Jumps in a row. */
    private int jumps;
    /** Poisons in a row. */
    private int poisons;
    /** {@code true} when a hit stopped the move of the jump. */
    private boolean stopped;
    /** The x of its start, pixels. */
    private int startX;
    /** The small spider was made in this walk. */
    private boolean created;
    /** The head. */
    private final SpiderHead head = new SpiderHead();
    /** The poison ball. */
    private final SpiderBall ball = new SpiderBall();

    /**
     * Create the behaviour.
     */
    public HuntingClimber()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.BLOCKING);
        actor.setHitPoints(actor.getRecord().getParam(PARAM_HIT_POINTS));
        timer = actor.getRecord().getParam(PARAM_STEPS);
        startX = ActorUnits.x(actors.getTransformable(id).getX());
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        head.create(actors, id, actor);
        final Transformable transformable = actors.getTransformable(id);
        if (mode >= WALK)
        {
            checkHit(actors, id, actor);
        }
        int speedX = 0;
        switch (mode)
        {
            case WALK -> speedX = walk(actors, id, actor, transformable);
            case POISON -> poison(actors, id, actor);
            case JUMP -> speedX = jump(actors, actor);
            case DYING -> dying(actor);
            default ->
            {
                // Dead: it falls and waits
            }
        }
        move(actor, speedX);
        head.follow(actors, actor, transformable);
    }

    /**
     * Fall while dying, then lie dead.
     * 
     * @param actor Its trait.
     */
    private void dying(Actor actor)
    {
        if (vy < 0)
        {
            actor.getAnimation().start(DEAD_CHUNK);
            mode = DEAD;
        }
    }

    /**
     * Take a hit on the head (step 1).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void checkHit(Actors actors, long id, Actor actor)
    {
        final int strength = head.takeHit(actors);
        if (strength != SpiderHead.NO_HIT)
        {
            actors.sound(id, SOUND_HIT);
            stopped = true;
            actor.hit(strength);
            if (actor.isDead())
            {
                die(actors, actor);
            }
        }
    }

    /**
     * Die: the head explodes, the body falls harmless.
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void die(Actors actors, Actor actor)
    {
        head.explode(actors);
        actor.setBits(0);
        mode = DYING;
        vy = DEATH_SPEED;
        ball.remove(actors);
    }

    /**
     * The vertical move of the jump, in all modes (step 3): offset y = the offset of the frame shown
     * (objects.md, "GetOffset": the taller pictures of the jump, the poison and the death, object 2, are 24 to
     * 25 pixels higher) - (h &gt;&gt; 4).
     * 
     * @param actor Its trait.
     * @param speedX The horizontal speed, 16.16 pixels, to the right.
     */
    private void move(Actor actor, int speedX)
    {
        final int v = vy - 4;
        height += v;
        if (height > 0)
        {
            vy = v;
        }
        else
        {
            height = 0;
            vy = -v >> 1;
        }
        actor.setMotion(ActorUnits.right(speedX), 0.0);
        final ActorAnimation animation = actor.getAnimation();
        actor.setOffset(animation.getFrameOffsetX(),
                        animation.getFrameOffsetY() + Scale.toMeters(height >> HEIGHT_SHIFT));
    }

    /**
     * The walk (mode 0).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param transformable The position.
     * @return The horizontal speed, 16.16 pixels, to the right.
     */
    private int walk(Actors actors, long id, Actor actor, Transformable transformable)
    {
        final long hero = actors.findHero(id);
        final int x = ActorUnits.x(transformable.getX());
        final int heroX = hero == World.NO_OBJECT ? x : ActorUnits.heroX(actors, hero);
        if (panic != 0)
        {
            panic--;
        }
        else
        {
            turn(actor, x, heroX);
        }
        int speedX = 0;
        if (dir != 0)
        {
            actor.getAnimation().advance();
            speedX = dir * HALF_PIXEL;
        }
        if (panic == 0)
        {
            countWalk(actors, id, actor, transformable, heroX, x);
        }
        return speedX;
    }

    /**
     * Choose the direction of the walk (points 2 and 3): to the hero, back into the area.
     * 
     * @param actor Its trait.
     * @param x The x of the spider.
     * @param heroX The x of the hero.
     */
    private void turn(Actor actor, int x, int heroX)
    {
        final int before = dir;
        final int d = x - heroX;
        if (d <= NEAR)
        {
            dir = 1;
        }
        else if (d >= FAR)
        {
            dir = -1;
        }
        final int e = startX - x;
        final int area = actor.getRecord().getParam(PARAM_AREA);
        if (e < 0)
        {
            dir = -1;
            panic = area >> 1;
        }
        else if (e >= area)
        {
            dir = 1;
            panic = e;
        }
        if (dir != before)
        {
            actor.getAnimation().start(Chunks.MOVE, dir < 0 ? 0 : 1);
        }
    }

    /**
     * Count the timer of the walk: the small spider at 30, the choice of an attack below 0.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param transformable The position.
     * @param heroX The x of the hero.
     * @param x The x of the spider.
     */
    private void countWalk(Actors actors, long id, Actor actor, Transformable transformable, int heroX, int x)
    {
        timer--;
        if (timer == SPIDER_TIMER)
        {
            final ActorKind kind = ActorUnits.getKind(actors, actor, SPIDER_ENEMY);
            if (kind != null)
            {
                ActorUnits.create(actors,
                             kind,
                             transformable.getX() + Scale.toMeters(SPIDER_X),
                             transformable.getY(),
                             0,
                             SPIDER_PARAMS);
                created = true;
            }
        }
        if (timer < 0)
        {
            choose(actors, id, actor, heroX, x);
        }
    }

    /**
     * Choose the next attack.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param heroX The x of the hero.
     * @param x The x of the spider.
     */
    private void choose(Actors actors, long id, Actor actor, int heroX, int x)
    {
        final int steps = actor.getRecord().getParam(PARAM_STEPS);
        timer = steps;
        final int d = x - heroX;
        if (d < 0)
        {
            return;
        }
        if (d < JUMP_RANGE)
        {
            if (startX - actor.getRecord().getParam(PARAM_AREA) - heroX > OUTSIDE)
            {
                timer = RETRY;
            }
            else
            {
                startJump(actors, id, actor);
            }
        }
        else
        {
            startPoison(actors, id, actor);
        }
    }

    /**
     * Start a poison, or a jump after three of them.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void startPoison(Actors actors, long id, Actor actor)
    {
        poisons++;
        if (poisons == MAX_POISONS)
        {
            startJump(actors, id, actor);
            return;
        }
        jumps = 0;
        mode = POISON;
        timer = POISON_STEPS;
        actor.getAnimation().start(ATTACK_CHUNK);
        head.set(actors, OPEN);
        head.setTable(SpiderHead.POISON_TABLE);
        actors.sound(id, SOUND_ATTACK);
    }

    /**
     * Start a jump, or a poison after two of them.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void startJump(Actors actors, long id, Actor actor)
    {
        jumps++;
        if (jumps == MAX_JUMPS)
        {
            startPoison(actors, id, actor);
            return;
        }
        poisons = 0;
        mode = JUMP;
        timer = 0;
        stopped = false;
        actor.getAnimation().start(JUMP_CHUNK, 0);
        head.set(actors, OPEN);
        head.setTable(SpiderHead.JUMP_TABLE);
        actors.sound(id, SOUND_ATTACK);
    }

    /**
     * End an attack: the walk goes on.
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void endAttack(Actors actors, Actor actor)
    {
        actor.getAnimation().start(Chunks.MOVE, 1);
        dir = 1;
        mode = WALK;
        timer = actor.getRecord().getParam(PARAM_STEPS);
        head.set(actors, CLOSED);
        head.setTable(SpiderHead.WALK_TABLE);
    }

    /**
     * The poison (mode 1).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void poison(Actors actors, long id, Actor actor)
    {
        timer--;
        if (timer > 0)
        {
            return;
        }
        if (timer == 0)
        {
            head.set(actors, BITING);
            ball.create(actors, id, actor);
        }
        else if (ball.move(actors, id))
        {
            endAttack(actors, actor);
        }
    }

    /**
     * The jump (mode 2).
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @return The horizontal speed.
     */
    private int jump(Actors actors, Actor actor)
    {
        int speedX = 0;
        if (timer == 0)
        {
            if (actor.getAnimation().advance() == ActorAnimation.END)
            {
                timer = -1;
                vy = JUMP_SPEED;
                stopped = false;
            }
        }
        else if (timer < 0)
        {
            if (vy == 0 && height == 0)
            {
                actor.getAnimation().start(JUMP_CHUNK, 1);
                head.setTable(SpiderHead.LANDING_TABLE);
                timer = 1;
            }
            if (!stopped)
            {
                speedX = -PIXEL;
            }
        }
        else if (actor.getAnimation().advance() == ActorAnimation.END)
        {
            endAttack(actors, actor);
        }
        return speedX;
    }

    /**
     * Get the mode.
     * 
     * @return The mode.
     */
    public int getMode()
    {
        return mode;
    }

    /**
     * Get the countdown of the mode.
     * 
     * @return The steps.
     */
    public int getTimer()
    {
        return timer;
    }

    /**
     * Get the state of the head.
     * 
     * @return {@link #CLOSED}, {@link #OPEN} or {@link #BITING}.
     */
    public int getHead()
    {
        return head.getState();
    }

    /**
     * Get the head.
     * 
     * @return The head, {@link World#NO_OBJECT} before the first step.
     */
    public long getHeadId()
    {
        return head.getId();
    }

    /**
     * Get the height of the jump.
     * 
     * @return The height, 1/16 pixel.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Get the vertical speed of the jump.
     * 
     * @return The speed, 1/16 pixel per step, up.
     */
    public int getVy()
    {
        return vy;
    }

    /**
     * Get the direction.
     * 
     * @return -1 left, 0 not chosen, 1 right.
     */
    public int getDir()
    {
        return dir;
    }

    /**
     * Tell if the small spider was made.
     * 
     * @return {@code true} if it came.
     */
    public boolean isSpiderCreated()
    {
        return created;
    }

    /**
     * Get the ball.
     * 
     * @return The ball, {@link World#NO_OBJECT} without.
     */
    public long getBall()
    {
        return ball.getId();
    }

    /**
     * Get the current value of the head table, pixels under the top of the body.
     * 
     * @return The value.
     */
    public int getTableValue()
    {
        return head.getTableValue();
    }
}
