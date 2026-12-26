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
package com.b3dgs.lionheart.actor.shooter;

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
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.ShotParams;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 21: walks towards the hero, stops at a distance, shoots three times, and jumps over obstacles
 * (docs/reference/specs/objects-swamp-tower.md, "Type 21: jumping shooter").
 * 
 * <p>
 * Parameter 1: the walking speed, in hundredths; 2: the hit points; 3: the distance at which it stops to shoot,
 * pixels; 4: the speed of the shots, in hundredths; 5: the pause after three shots, steps; 6: the pause between two
 * shots, steps. Values of the type file: {@code shotEnemy} the object of the set of a shot, {@code shotSound} its
 * effect. Parts: {@code move} 0 to the right, 1 to the left; {@code turn} 0 turns to the left, 1 to the right;
 * {@code jump} 0 to 3 to the right (crouched, up, hovering, falling), 4 to 7 to the left.
 */
public final class JumpingShooter implements ActorBehaviour
{
    /** Phase: on the ground. */
    public static final int GROUND = 0;
    /** Phase: crouched before a jump. */
    public static final int CROUCHED = 1;
    /** Phase: rising. */
    public static final int RISING = 2;
    /** Phase: hovering. */
    public static final int HOVERING = 3;
    /** Phase: falling. */
    public static final int FALLING = 4;
    /** Steps crouched before a jump from the ground. */
    public static final int CROUCH = 30;
    /** Steps crouched before a jump just after a landing. */
    public static final int CROUCH_AGAIN = 10;
    /** Rise of a jump with no landing found, 2.5 pixels ({@code 163,840}). */
    public static final int RISE_FAR = 163_840;
    /** Speed forward in the air, 150 hundredths ({@code 98,400}). */
    public static final int AIR_SPEED = 150 * Shot.HUNDREDTHS;
    /** Gravity per step ({@code 8192}). */
    public static final int GRAVITY = 8192;
    /** Fastest fall, 6 pixels per step ({@code -393,216}). */
    public static final int FALL_MAX = -393_216;
    /** Rise under which it hovers ({@code 98,304}). */
    public static final int RISE_HOVER = 98_304;
    /** Rise under which it falls ({@code -65,536}). */
    public static final int RISE_FALL = -65_536;
    /** Stored y speed of each of the three shots, upwards. */
    static final int[] SHOT_RISE =
    {
        32_768, 16_384, 0
    };
    /** Line of each of the three shots under the position, pixels. */
    static final int[] SHOT_LINE =
    {
        16, 24, 32
    };
    /** Decision on the ground: it walks. */
    private static final int WALKS = 0;
    /** Decision on the ground: it jumps. */
    private static final int JUMPS = 1;
    /** Decision on the ground: it stands. */
    private static final int STANDS = 2;
    /** Effect of a jump. */
    private static final int SOUND_JUMP = 14;
    /** Effect of a landing. */
    private static final int SOUND_LAND = 2;
    /** Part of the pose pushed by a hit facing right. */
    private static final int PUSHED_RIGHT = 3;
    /** Part of the pose pushed by a hit facing left. */
    private static final int PUSHED_LEFT = 7;
    /** First part of the jump to the left. */
    private static final int JUMP_LEFT = 4;
    /** Start of the search of the ground above the feet, 16 pixels. */
    private static final double GROUND_START = Scale.toMeters(16.0);
    /** Cells of the search of the ground. */
    private static final int GROUND_CELLS = 3;
    /** Start of the search of a landing above the feet, 64 pixels. */
    private static final double LANDING_START = Scale.toMeters(64.0);
    /** Cells of the search of a landing. */
    private static final int LANDING_CELLS = 8;
    /** Highest crouch at which a landing is looked for. */
    private static final int REACH = 5;
    /** Distance looked ahead per step of crouch, pixels. */
    private static final int AHEAD = 16;
    /** Numerator of the time of a jump: {@code crouch * 1600 / 150}. */
    private static final int TIME = 1600;
    /** Denominator of the time of a jump. */
    private static final int TIME_SPEED = 150;
    /** Rise per step of time, 16.16 ({@code 4096}). */
    private static final int RISE_PER_TIME = 4096;
    /** Height of the aim over the feet of the hero, pixels ({@code heroY + 30 < y}). */
    private static final int HIGH = 30;
    /** Height under which the hero is not looked for when crouched, pixels ({@code heroY - 50}). */
    private static final int HERO_HEAD = 50;
    /** Place of a shot to the right, pixels. */
    private static final int SHOT_RIGHT = 24;
    /** Place of a shot to the left, pixels. */
    private static final int SHOT_LEFT = 8;
    /** Recoil of a shot, pixels. */
    private static final int RECOIL = 2;
    /** Number of shots of a salvo. */
    private static final int SALVO = 3;
    /** Parameter of the distance at which it stops. */
    private static final int PARAM_DISTANCE = 3;
    /** Parameter of the speed of the shots. */
    private static final int PARAM_SHOT_SPEED = 4;
    /** Parameter of the pause after three shots. */
    private static final int PARAM_PAUSE = 5;
    /** Parameter of the pause between two shots. */
    private static final int PARAM_BETWEEN = 6;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** {@code true} when it faces right. */
    private boolean right = true;
    /** Phase, {@link #GROUND} to {@link #FALLING}. */
    private int phase;
    /** Steps crouched left. */
    private int crouchLeft;
    /** Upward speed, 16.16. */
    private int lift;
    /** Count of the shots: below 0 before a shot, above 0 the pause after a salvo. */
    private int shoot;
    /** Number of the next shot of the salvo. */
    private int which;
    /** {@code true} just after it left the ground. */
    private boolean justLeft;
    /** Walking speed, 16.16 pixels per step. */
    private int walk;

    /**
     * Get the rise of a jump to a ground at a height (point 4 of "Crouched").
     * 
     * @param height The height to climb, pixels, upwards.
     * @param crouch The crouch left, 1 to 5.
     * @return The rise, 16.16.
     */
    static int getRise(int height, int crouch)
    {
        final int time = crouch * TIME / TIME_SPEED;
        final int quotient = height / time;
        final int remainder = height % time;
        final int fraction = remainder >= 0 ? (int) ((long) remainder * ActorUnits.ONE / time) : 0;
        return quotient * ActorUnits.ONE + fraction + time * RISE_PER_TIME;
    }

    /**
     * Create the behaviour.
     */
    public JumpingShooter()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        actor.setBits(Actor.HITABLE | Actor.CHECKING | Actor.DAMAGING);
        actor.setHitPoints(placed.getParam(2));
        walk = placed.getParam(1) * Shot.HUNDREDTHS;
        actor.getAnimation().start(Chunks.MOVE, 0);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!hits.check(actors, id, actor, right ? PUSHED_RIGHT : PUSHED_LEFT))
        {
            run(actors, id, actor);
        }
        actor.setFrameOffset(0.0);
    }

    /**
     * Run the rule of its phase, once its animation advanced.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void run(Actors actors, long id, Actor actor)
    {
        final ActorAnimation animation = actor.getAnimation();
        final int code = animation.advance();
        if (animation.is(Chunks.TURN))
        {
            if (code == ActorAnimation.END)
            {
                animation.start(Chunks.MOVE, right ? 0 : 1);
            }
        }
        else if (phase == GROUND)
        {
            ground(actors, id, actor);
        }
        else if (phase == CROUCHED)
        {
            crouched(actors, id, actor);
        }
        else
        {
            air(actors, id, actor);
        }
    }

    /**
     * On the ground (objects-swamp-tower.md, "Type 21: jumping shooter").
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void ground(Actors actors, long id, Actor actor)
    {
        if (!findGround(actors, id, actor, GROUND_START, GROUND_CELLS))
        {
            startJump(actor);
            return;
        }
        if (!actor.getAnimation().is(Chunks.MOVE))
        {
            actor.getAnimation().start(Chunks.MOVE, right ? 0 : 1);
        }
        onGround(actors, id, actor);
    }

    /**
     * Rules 2 to 6 of the ground, on the ground found.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void onGround(Actors actors, long id, Actor actor)
    {
        final Transformable transformable = actors.getTransformable(id);
        final ActorGround ground = actors.getGround();
        transformable.setPosition(transformable.getX(), ground.getHeight() + actor.getKind().getFile().baseLine());
        if (ground.isHurting())
        {
            actors.explode(id);
        }
        else if (ground.getValue() != ActorGround.FLAT)
        {
            startJump(actor);
        }
        else
        {
            phase = GROUND;
            act(actors, id, actor, transformable);
        }
    }

    /**
     * Walk to the hero, jump if he is high, or stand and shoot, then turn to him (rules 3 to 6).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param transformable Its position.
     */
    private void act(Actors actors, long id, Actor actor, Transformable transformable)
    {
        final long hero = actors.findHero(id);
        final int centre = ActorUnits.x(actors.getCenterX(id));
        final int heroMiddle = hero == World.NO_OBJECT ? centre
                                                       : ActorUnits.heroX(actors, hero) + ActorUnits.HERO_MIDDLE;
        final int distance = Math.abs(heroMiddle - centre);
        final int decision = decide(actors, actor, hero, distance, ActorUnits.y(transformable.getY()));
        if (decision == JUMPS)
        {
            startJump(actor);
        }
        else
        {
            walkOrStand(actors, id, actor, transformable, decision, heroMiddle - centre);
        }
    }

    /**
     * Walk or stand, then turn to the hero when it is behind.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param transformable Its position.
     * @param decision The decision, {@link #WALKS} or else stand.
     * @param offset The middle of the hero minus its middle, pixels.
     */
    private void walkOrStand(Actors actors, long id, Actor actor, Transformable transformable, int decision, int offset)
    {
        if (decision == WALKS)
        {
            actor.setMotion(ActorUnits.down(right ? -walk : walk), 0.0);
        }
        else
        {
            stand(actors, id, actor, transformable);
        }
        if (right && offset < 0 || !right && offset > 0)
        {
            actor.getAnimation().start(Chunks.TURN, right ? 0 : 1);
            right = !right;
            actor.setMotion(0.0, 0.0);
        }
    }

    /**
     * Decide to walk, jump or stand, and count the shots (rule 3).
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param hero The hero, {@link World#NO_OBJECT} for none.
     * @param distance The distance of the hero to its middle, pixels.
     * @param y Its top, whole pixels, downwards.
     * @return {@link #WALKS}, {@link #JUMPS} or {@link #STANDS}.
     */
    private int decide(Actors actors, Actor actor, long hero, int distance, int y)
    {
        int decision = STANDS;
        if (shoot >= 0 && hero != World.NO_OBJECT)
        {
            if (distance > actor.getRecord().getParam(PARAM_DISTANCE))
            {
                decision = WALKS;
            }
            else if (ActorUnits.heroY(actors, hero) + HIGH < y)
            {
                decision = JUMPS;
            }
            else if (shoot == 0)
            {
                shoot = -1;
                which = 0;
            }
            else
            {
                shoot--;
            }
        }
        return decision;
    }

    /**
     * Stand, and shoot when the count reaches 0 (rules 4 and 5).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param transformable Its position.
     */
    private void stand(Actors actors, long id, Actor actor, Transformable transformable)
    {
        actor.getAnimation().start(Chunks.MOVE, right ? 0 : 1);
        if (shoot < 0)
        {
            shoot++;
            if (shoot == 0)
            {
                fire(actors, id, actor, transformable);
            }
        }
        actor.setMotion(0.0, 0.0);
    }

    /**
     * Fire the next shot of the salvo, with its recoil.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param transformable Its position.
     */
    private void fire(Actors actors, long id, Actor actor, Transformable transformable)
    {
        final Placed placed = actor.getRecord();
        final int index = which;
        shoot = index < SALVO - 1 ? -placed.getParam(PARAM_BETWEEN) : placed.getParam(PARAM_PAUSE);
        which++;
        final ActorKind kind = ActorUnits.getKind(actors, actor, TimedShooter.SHOT_ENEMY);
        if (kind == null)
        {
            return;
        }
        final int speed = placed.getParam(PARAM_SHOT_SPEED) * -Shot.HUNDREDTHS;
        final double x = transformable.getX() + Scale.toMeters(right ? SHOT_RIGHT : SHOT_LEFT);
        final double top = transformable.getY() - Scale.toMeters(SHOT_LINE[index]);
        final int[] params = ShotParams.of(right ? speed : ~speed, SHOT_RISE[index], 0, 0);
        ActorUnits.create(actors, kind, x, top, Placed.FORE_ENEMY | ShotParams.DESTRUCTIBLE, params);
        final double recoil = Scale.toMeters(right ? -RECOIL : RECOIL);
        transformable.setPosition(transformable.getX() + recoil, transformable.getY());
        final int sound = actor.getKind().getInt(TimedShooter.SHOT_SOUND, -1);
        if (sound >= 0)
        {
            actors.sound(id, sound);
        }
    }

    /**
     * Start a jump: it crouches (objects-swamp-tower.md, "Type 21: jumping shooter").
     * 
     * @param actor Its trait.
     */
    private void startJump(Actor actor)
    {
        justLeft = true;
        actor.getAnimation().start(Chunks.JUMP, right ? 0 : JUMP_LEFT);
        crouchLeft = phase == GROUND ? CROUCH : CROUCH_AGAIN;
        phase = CROUCHED;
        actor.setMotion(0.0, 0.0);
    }

    /**
     * Crouched, aiming at a landing (objects-swamp-tower.md, "Type 21: jumping shooter").
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void crouched(Actors actors, long id, Actor actor)
    {
        actor.setMotion(0.0, 0.0);
        crouchLeft--;
        if (crouchLeft <= 0)
        {
            lift = RISE_FAR;
        }
        else if (crouchLeft > REACH || !aim(actors, id, actor))
        {
            return;
        }
        phase = RISING;
        actor.getAnimation().nextPart();
        actors.sound(id, SOUND_JUMP);
    }

    /**
     * Aim at a landing ahead (points 2 to 4 of "Crouched").
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} if a landing is found.
     */
    private boolean aim(Actors actors, long id, Actor actor)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT || ActorUnits.heroY(actors, hero) - HERO_HEAD > ActorUnits.y(actors.getTop(id)))
        {
            return false;
        }
        final ActorGround ground = actors.getGround();
        final double feet = getFeet(actors, id, actor);
        final double x = actors.getCenterX(id) + Scale.toMeters((right ? AHEAD : -AHEAD) * (double) crouchLeft);
        final boolean found = ground.find(x, feet + LANDING_START, LANDING_CELLS)
                              && ground.getSlope() < ActorGround.SLOPE_60;
        if (found)
        {
            lift = getRise(ActorUnits.y(feet) - ActorUnits.y(ground.getHeight()), crouchLeft);
        }
        return found;
    }

    /**
     * In the air (objects-swamp-tower.md, "Type 21: jumping shooter").
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void air(Actors actors, long id, Actor actor)
    {
        final int next = Math.max(FALL_MAX, lift - GRAVITY);
        if (phase == RISING && next <= RISE_HOVER)
        {
            phase = HOVERING;
            actor.getAnimation().nextPart();
        }
        if (phase <= HOVERING && next <= RISE_FALL)
        {
            phase = FALLING;
            actor.getAnimation().nextPart();
        }
        lift = next;
        if (justLeft)
        {
            justLeft = false;
        }
        else if (findGround(actors, id, actor, GROUND_START, GROUND_CELLS)
                 && ActorUnits.y(getFeet(actors, id, actor)) > ActorUnits.y(actors.getGround().getHeight()))
        {
            actors.sound(id, SOUND_LAND);
            actor.getAnimation().start(Chunks.MOVE, right ? 0 : 1);
            onGround(actors, id, actor);
            return;
        }
        actor.setMotion(ActorUnits.down(right ? -AIR_SPEED : AIR_SPEED), ActorUnits.right(lift));
    }

    /**
     * Get the height of the feet.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return The height, meters.
     */
    private static double getFeet(Actors actors, long id, Actor actor)
    {
        return actors.getTransformable(id).getY() - actor.getKind().getFile().baseLine();
    }

    /**
     * Search the ground under the middle, from above the feet.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param start The start above the feet, meters.
     * @param cells The cells of the search.
     * @return {@code true} if found.
     */
    private static boolean findGround(Actors actors, long id, Actor actor, double start, int cells)
    {
        return actors.getGround().find(actors.getCenterX(id), getFeet(actors, id, actor) + start, cells);
    }

    /**
     * Get the phase.
     * 
     * @return {@link #GROUND} to {@link #FALLING}.
     */
    int getPhase()
    {
        return phase;
    }

    /**
     * Tell if it faces right.
     * 
     * @return {@code true} if it faces right.
     */
    boolean isRight()
    {
        return right;
    }

    /**
     * Get the count of the shots.
     * 
     * @return Below 0 before a shot, above 0 the pause after a salvo.
     */
    int getShoot()
    {
        return shoot;
    }
}
