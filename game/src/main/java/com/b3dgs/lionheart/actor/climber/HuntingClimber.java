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
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.part.PassivePart;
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
    /** Head table of the walk, pixels under the top of the body. */
    static final int[] WALK_TABLE =
    {
        12
    };
    /** Head table of the poison. */
    static final int[] POISON_TABLE =
    {
        22
    };
    /** Head table of the jump. */
    static final int[] JUMP_TABLE = makeTable(12, 10, 43, 5, 12, 5, 22, 50, 17, 1);
    /** Head table of the landing. */
    static final int[] LANDING_TABLE =
    {
        43
    };
    /** Name of the animation of the jump. */
    private static final String JUMP_CHUNK = "jump";
    /** Name of the animation of the bite. */
    private static final String ATTACK_CHUNK = "atck";
    /** Name of the animation of the dead. */
    private static final String DEAD_CHUNK = "dead";
    /** Name of the animation of the burst of the ball. */
    private static final String DIE_CHUNK = "die";
    /** Parameter of the steps between two attacks. */
    private static final int PARAM_STEPS = 1;
    /** Parameter of the hit points. */
    private static final int PARAM_HIT_POINTS = 2;
    /** Parameter of the area. */
    private static final int PARAM_AREA = 3;
    /** Left of the head from the body, pixels. */
    private static final int HEAD_X = 20;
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
    /** The ball under the top of the body, pixels. */
    private static final int BALL_Y = 47 - 24;
    /** Speed of the ball to the left, 16.16 pixels, 1.5. */
    private static final int BALL_SPEED_X = 98_304;
    /** Speed of the ball upwards, 16.16 pixels, 3. */
    private static final int BALL_SPEED_Y = 196_608;
    /** Gravity of the ball, 16.16 pixels. */
    private static final int BALL_GRAVITY = 4096;
    /** Slowing of the ball by a hit, 16.16 pixels. */
    private static final int BALL_SLOW = 16_384;
    /** The ball bursts when this far under the spider, pixels. */
    private static final int BALL_DEPTH = 256;
    /** The ball bursts at the left of this x, pixels. */
    private static final int BALL_LEFT = 16;
    /** Scan of the ball: right of its x, pixels. */
    private static final int BALL_SCAN_X = 8;
    /** Scan of the ball: the line under its y, pixels. */
    private static final int BALL_SCAN_Y = 13;
    /** Cells of the scan of the ball. */
    private static final int BALL_CELLS = 2;
    /** Start of the scan of the ball over its line, pixels. */
    private static final int BALL_START = 16;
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
    /** State of the head. */
    private int head = -1;
    /** The head, {@link World#NO_OBJECT} until its creation. */
    private long headId = World.NO_OBJECT;
    /** {@code true} once the head is made, or cannot be. */
    private boolean headMade;
    /** The ball, {@link World#NO_OBJECT} without. */
    private long ball = World.NO_OBJECT;
    /** Position of the ball, 16.16 pixels, y downwards. */
    private int ballX;
    /** Position of the ball, 16.16 pixels, y downwards. */
    private int ballY;
    /** Speed of the ball to the left, 16.16 pixels. */
    private int ballSpeedX;
    /** Speed of the ball upwards, 16.16 pixels. */
    private int ballSpeedY;
    /** {@code true} when the ball bursts. */
    private boolean burst;
    /** The head table running. */
    private int[] table = WALK_TABLE;
    /** Index in the head table. */
    private int tableIndex;
    /** {@code true} when a hit stopped the move of the jump. */
    private boolean stopped;
    /** The x of its start, pixels. */
    private int startX;
    /** The small spider was made in this walk. */
    private boolean created;

    /**
     * Make a head table from pairs of a value and its number of steps.
     * 
     * @param pairs The value and the count, again and again.
     * @return The table.
     */
    private static int[] makeTable(int... pairs)
    {
        int length = 0;
        for (int i = 1; i < pairs.length; i += 2)
        {
            length += pairs[i];
        }
        final int[] values = new int[length];
        int index = 0;
        for (int i = 0; i < pairs.length; i += 2)
        {
            for (int count = 0; count < pairs[i + 1]; count++)
            {
                values[index] = pairs[i];
                index++;
            }
        }
        return values;
    }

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
        if (!headMade)
        {
            createHead(actors, id, actor);
        }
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
        moveHead(actors, actor, transformable);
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
     * Create the head, in its first step, closed.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void createHead(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, HEAD_ENEMY);
        if (kind == null)
        {
            headMade = true;
            return;
        }
        headMade = true;
        final Transformable transformable = actors.getTransformable(id);
        headId = ActorUnits.create(actors,
                              kind,
                              transformable.getX() - Scale.toMeters(HEAD_X),
                              transformable.getY(),
                              Placed.FORE_ENEMY);
        actors.get(headId).setBits(Actor.CHAIN | Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
        actor.setChainNext(headId);
        setHead(actors, CLOSED);
    }

    /**
     * Set the state of the head: its animation and its bits.
     * 
     * @param actors The actors of the play.
     * @param state {@link #CLOSED}, {@link #OPEN} or {@link #BITING}.
     */
    private void setHead(Actors actors, int state)
    {
        if (head == state)
        {
            return;
        }
        head = state;
        if (actors.exists(headId))
        {
            final Actor part = actors.get(headId);
            if (state == BITING)
            {
                part.getAnimation().start(ATTACK_CHUNK);
            }
            else
            {
                part.getAnimation().start(Chunks.MOVE, state);
            }
            if (state == CLOSED)
            {
                part.clear(Actor.DAMAGING | Actor.HITABLE);
            }
            else
            {
                part.set(Actor.DAMAGING | Actor.HITABLE);
            }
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
        if (!actors.exists(headId))
        {
            return;
        }
        final Actor part = actors.get(headId);
        if (head != CLOSED && part.getFlashSteps() == 0 && part.getContacts().isGotHit())
        {
            actors.sound(id, SOUND_HIT);
            stopped = true;
            part.setFlashSteps(FLASH);
            actor.hit(part.getContacts().getStrength());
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
        actors.explode(headId);
        actor.setBits(0);
        mode = DYING;
        vy = DEATH_SPEED;
        table = WALK_TABLE;
        tableIndex = 0;
        removeBall(actors);
    }

    /**
     * Remove the poison ball.
     * 
     * @param actors The actors of the play.
     */
    private void removeBall(Actors actors)
    {
        if (actors.exists(ball))
        {
            actors.erase(ball);
        }
        ball = World.NO_OBJECT;
    }

    /**
     * The vertical move of the jump, in all modes (step 3): offset y = the offset of the frame shown
     * ({@code GetOffset}, objects.md: the taller pictures of the jump, the poison and the death, object 2, are 24 to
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
     * Put the head at the new place of the body, under the next value of its table (step 4): x = the whole pixel of
     * the new x of the body + its offset x - 20, y = the new y + its offset y + the value of the table. The head takes
     * the whole place of the body and, as its offset, the offset of the body and the value of the table: the drawing,
     * which goes from the place of the last step to the new one between two steps but shows an offset at once, then
     * moves the head with the body (owner's playtest of 2026-12-21: the head was late by one step in a jump).
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param transformable The position of the body.
     */
    private void moveHead(Actors actors, Actor actor, Transformable transformable)
    {
        if (actors.exists(headId))
        {
            final double bodyX = transformable.getX() + actor.getMotionX() + actor.getOffsetX();
            final double bodyTop = transformable.getY() + actor.getMotionY() + actor.getOffsetY();
            final int x = ActorUnits.x(bodyX) - HEAD_X;
            final int down = ActorUnits.y(bodyTop) + table[tableIndex];
            final int shiftX = (int) Math.round(Scale.toPixels(actor.getOffsetX()));
            final int shiftUp = (int) Math.round(Scale.toPixels(actor.getOffsetY())) - table[tableIndex];
            final Transformable place = actors.getTransformable(headId);
            place.setPosition(Scale.toMeters(x - (double) shiftX), -Scale.toMeters(down + (double) shiftUp));
            final Actor part = actors.get(headId);
            if (part.getBehaviour() instanceof final PassivePart passive)
            {
                passive.setPartOffset(Scale.toMeters(shiftX), Scale.toMeters(shiftUp));
            }
            final ActorAnimation animation = part.getAnimation();
            part.setOffset(animation.getFrameOffsetX() + Scale.toMeters(shiftX),
                           animation.getFrameOffsetY() + Scale.toMeters(shiftUp));
            if (tableIndex + 1 < table.length)
            {
                tableIndex++;
            }
        }
    }

    /**
     * Set a head table from its start.
     * 
     * @param values The table.
     */
    private void setTable(int[] values)
    {
        table = values;
        tableIndex = 0;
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
        setHead(actors, OPEN);
        setTable(POISON_TABLE);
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
        setHead(actors, OPEN);
        setTable(JUMP_TABLE);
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
        setHead(actors, CLOSED);
        setTable(WALK_TABLE);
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
            setHead(actors, BITING);
            createBall(actors, id, actor);
        }
        else
        {
            moveBall(actors, id, actor);
        }
    }

    /**
     * Create the ball at the mouth.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void createBall(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, BALL_ENEMY);
        final Transformable transformable = actors.getTransformable(id);
        ballX = ActorUnits.x(transformable.getX()) * PIXEL;
        ballY = (ActorUnits.y(transformable.getY()) + BALL_Y) * PIXEL;
        ballSpeedX = BALL_SPEED_X;
        ballSpeedY = BALL_SPEED_Y;
        burst = false;
        if (kind != null)
        {
            ball = ActorUnits.create(actors,
                                kind,
                                transformable.getX(),
                                transformable.getY() - Scale.toMeters(BALL_Y),
                                Placed.FORE_ENEMY | Placed.LARGE_WINDOW);
            final Actor part = actors.get(ball);
            part.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
            part.getAnimation().start(Chunks.MOVE);
        }
    }

    /**
     * Move the ball, burst it, and end the attack when it is gone.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void moveBall(Actors actors, long id, Actor actor)
    {
        final boolean there = actors.exists(ball);
        if (there)
        {
            final Actor part = actors.get(ball);
            if (part.getContacts().isGotHit())
            {
                ballSpeedX -= BALL_SLOW;
            }
            if (!burst)
            {
                flyBall(actors, id, part);
            }
            else if (part.getAnimation().advance() == ActorAnimation.END)
            {
                removeBall(actors);
                endAttack(actors, actor);
            }
        }
        else
        {
            endAttack(actors, actor);
        }
    }

    /**
     * Fly the ball by its stored speeds, burst it on a wall, the ground or too low.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param part The trait of the ball.
     */
    private void flyBall(Actors actors, long id, Actor part)
    {
        part.getAnimation().advance();
        ballX -= ballSpeedX;
        ballY -= ballSpeedY;
        ballSpeedY -= BALL_GRAVITY;
        actors.getTransformable(ball)
              .setPosition(Scale.toMeters(ballX / (double) PIXEL), -Scale.toMeters(ballY / (double) PIXEL));
        if (ballSpeedY < 0)
        {
            final int x = Math.floorDiv(ballX, PIXEL);
            final int y = Math.floorDiv(ballY, PIXEL);
            final int spiderY = ActorUnits.y(actors.getTransformable(id).getY());
            if (y > spiderY + BALL_DEPTH || x < BALL_LEFT || isBallOnGround(actors, x, y))
            {
                burst = true;
                part.clear(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
                actors.sound(ball, SOUND_BURST);
                part.getAnimation().start(DIE_CHUNK);
            }
        }
    }

    /**
     * Tell if the ball touches the ground: a scan of 2 cells finds it at or above its line.
     * 
     * @param actors The actors of the play.
     * @param x The x of the ball, pixels.
     * @param y The y of the ball, pixels, downwards.
     * @return {@code true} on the ground.
     */
    private static boolean isBallOnGround(Actors actors, int x, int y)
    {
        final ActorGround ground = actors.getGround();
        final double line = -Scale.toMeters((double) y + BALL_SCAN_Y);
        return ground.find(Scale.toMeters((double) x + BALL_SCAN_X), line + Scale.toMeters(BALL_START), BALL_CELLS)
               && ground.getHeight() >= line;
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
                setTable(LANDING_TABLE);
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
        return head;
    }

    /**
     * Get the head.
     * 
     * @return The head, {@link World#NO_OBJECT} before the first step.
     */
    public long getHeadId()
    {
        return headId;
    }

    /**
     * Get the ball.
     * 
     * @return The ball, {@link World#NO_OBJECT} without.
     */
    public long getBall()
    {
        return ball;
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
     * Get the poisons in a row.
     * 
     * @return The count.
     */
    public int getPoisons()
    {
        return poisons;
    }

    /**
     * Get the jumps in a row.
     * 
     * @return The count.
     */
    public int getJumps()
    {
        return jumps;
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
     * Get the current value of the head table, pixels under the top of the body.
     * 
     * @return The value.
     */
    public int getTableValue()
    {
        return table[tableIndex];
    }
}
