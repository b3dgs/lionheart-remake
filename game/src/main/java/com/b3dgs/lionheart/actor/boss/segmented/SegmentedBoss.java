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
package com.b3dgs.lionheart.actor.boss.segmented;

import java.util.Arrays;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.part.PassivePart;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 58: the boss of a head and twelve parts that take its moves (docs/reference/specs/bosses.md, "Boss 4", "Death
 * of boss 4", "The hero dies"). It rises from under the ground, stands, walks, jumps six times, and is hurt only on its
 * head; the hands and feet hurt the hero, the other parts only show. Its hit points are kept from one try to the next
 * ({@link BossPart#keep(int)}); its death ends the stage after the pose of the end ({@link BossPart#win(int)}). It is
 * cut at its ground line, the line of its feet, the base line of its type file under its place (124 pixels, as deep
 * as its rise): the head shows as it comes out of the ground, from its first steps, and the parts at step 124 find it
 * at its place. Its flash is drawn for the steps it lasts.
 *
 * <p>
 * Each part is an object of the set ({@value #PARTS}: the first and the last enemy index), a passive part of type 25
 * driven by the head ({@link PassivePart#DRIVEN}): it plays the animation of the same name as the head, which holds its
 * path, and takes the move and the height of the head. Values of the type file: {@value #PARTS}, {@value #HURTING} the
 * first parts that hurt, {@value #HIT_SOUND} and {@value #JUMP_SOUND} the effects of a hit and a jump, {@value #HAPPY}
 * the pose of the end, and {@code hits} the hit points (400).
 */
public final class SegmentedBoss implements ActorBehaviour
{
    /** Name of the value of the type file: the first and the last enemy index of the parts. */
    public static final String PARTS = "parts";
    /** Name of the value of the type file: the number of the first parts that hurt. */
    public static final String HURTING = "hurtingParts";
    /** Name of the value of the type file: the effect of a hit (46). */
    public static final String HIT_SOUND = "hitSound";
    /** Name of the value of the type file: the effect of a jump (22). */
    public static final String JUMP_SOUND = "jumpSound";
    /** Name of the value of the type file: the pose of the end of the stage, steps (200). */
    public static final String HAPPY = "happy";
    /** Mode stand. */
    public static final int STAND = 0;
    /** Mode walk. */
    public static final int WALK = 1;
    /** Mode jump. */
    public static final int JUMP = 2;
    /** Mode hurt. */
    public static final int HURT = 3;
    /** Mode rise. */
    public static final int RISE = 4;
    /** Mode die. */
    public static final int DIE = 5;
    /** Animation of the rise, 30 pictures. */
    static final String CHUNK_RISE = "die";
    /** Animation of the stand, 20 pictures in a loop. */
    static final String CHUNK_STAND = "star";
    /** Animation of the walk, 30 pictures in a loop. */
    static final String CHUNK_WALK = "move";
    /** Animation of the jump, 60 pictures, one each 2 steps. */
    static final String CHUNK_JUMP = "jump";
    /** Animation of the hurt, 20 pictures. */
    static final String CHUNK_HURT = "gehi";
    /** Animation of the death, 150 pictures, one each 2 steps. */
    static final String CHUNK_DEATH = "atck";
    /** Hit points when none are kept and the type file gives none. */
    static final int HIT_POINTS = 400;
    /** One pixel in the unit of the height. */
    static final int SIXTEENTH = 16;
    /** Depth of the start under its place, pixels. */
    static final int RISE_DEPTH = 124;
    /** Step of the rise at which the parts are created and the animation starts. */
    static final int RISE_PARTS = 124;
    /** Step of the rise at which it stands. */
    static final int RISE_END = 153;
    /** Delay of the first stand. */
    static final int FIRST_STAND = 100;
    /** Steps of a loop of the stand. */
    static final int STAND_LOOP = 20;
    /** Steps of a loop of the walk. */
    static final int WALK_LOOP = 30;
    /** Delay of the walk. */
    static final int WALK_DELAY = 200;
    /** Move of the walk, pixels per step to the right. */
    static final int WALK_SPEED = 2;
    /** Delay of the stand after the walk. */
    static final int AFTER_WALK = 350;
    /** Delay of the stand after the walk with the hero far left of it, and of a stand after a far jump. */
    static final int SHORT_STAND = 1;
    /** Distance of the hero left of it that shortens the stand after the walk, pixels. */
    static final int HERO_LEFT = 40;
    /** Steps of the jump. */
    static final int JUMP_LENGTH = 120;
    /** Step of the jump at which it leaves the ground. */
    static final int JUMP_START = 30;
    /** Vertical speed of the jump, 1/16 pixel per step. */
    static final int JUMP_SPEED = 104;
    /** Gravity of the jump, 1/16 pixel per step. */
    static final int JUMP_GRAVITY = 3;
    /** Jumps of a series. */
    static final int JUMPS = 6;
    /** Delay of the stand after a near jump, and after the series. */
    static final int AFTER_JUMP = 150;
    /** Distance under which a jump is near, pixels ({@code |boss x + 16 - hero x| < 56}). */
    static final int NEAR = 56;
    /** Middle of the boss for the distance of a jump, pixels. */
    static final int NEAR_MIDDLE = 16;
    /** Steps of the hurt. */
    static final int HURT_LENGTH = 20;
    /** Delay a hit takes from the stand. */
    static final int HIT_DELAY = 15;
    /** Steps of flash after a hit. */
    static final int FLASH = 21;
    /** Parts that flash with the head. */
    static final int FLASHED_PARTS = 4;
    /** Steps of the death: 150 pictures, one each 2 steps. */
    static final int DEATH_LENGTH = 300;
    /** Pose of the end when the type file gives none, steps. */
    static final int HAPPY_STEPS = 200;
    /** Steps by picture of the animations at half rate. */
    private static final int HALF = 2;

    /** The parts, in the order of their enemy index. */
    private long[] partIds = new long[0];
    /** The mode. */
    private int mode;
    /** Steps since the mode started. */
    private int modeSteps;
    /** The delay of the mode. */
    private int delay;
    /** Jumps left. */
    private int jumpsLeft;
    /** Height, 1/16 pixel, upwards. */
    private int height;
    /** Vertical speed of the jump, 1/16 pixel per step, upwards. */
    private int speed;
    /** Next attack after the stand: {@code false} walk, {@code true} jump (flag 0). */
    private boolean jumpNext;
    /** Its x, whole pixels. */
    private int x;
    /** Its x at the start, whole pixels: the x of its record. */
    private int startX;
    /** Its hit points. */
    private int hitPoints;
    /** The flash counter. */
    private int flashSteps;
    /** The animation the parts start at the next placing, {@code null} for none. */
    private String animateParts;

    /**
     * Create the behaviour.
     */
    public SegmentedBoss()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
        final BossPart part = BossPart.get(actors);
        final int hits = actor.getKind().getFile().hits();
        final int kept = part.getKept();
        if (kept >= 0)
        {
            hitPoints = kept;
        }
        else
        {
            hitPoints = Math.max(hits, 0) > 0 ? hits : HIT_POINTS;
        }
        actor.setHitPoints(Math.max(1, hitPoints));
        part.setBoss(id);
        final Transformable transformable = actors.getTransformable(id);
        x = (int) Math.round(Scale.toPixels(transformable.getX()));
        startX = x;
        actor.setClip(transformable.getY() - actor.getKind().getFile().baseLine());
        actor.getAnimation().start(CHUNK_RISE);
        mode = RISE;
        modeSteps = 0;
        delay = WALK_DELAY;
        height = -RISE_DEPTH * SIXTEENTH;
        actor.setOffset(0.0, Scale.toMeters(height / (double) SIXTEENTH));
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final int lastX = x;
        if (mode == DIE)
        {
            die(actors, id, actor);
        }
        else
        {
            hit(actors, id, actor);
            if (mode != DIE)
            {
                modeSteps++;
                switch (mode)
                {
                    case RISE -> rise(actors, id, actor);
                    case STAND -> stand(actor);
                    case WALK -> walk(actors, id, actor);
                    case JUMP -> jump(actors, id, actor);
                    default -> hurt(actor);
                }
            }
        }
        if (actors.exists(id))
        {
            place(actors, actor, x - lastX);
        }
    }

    /**
     * Take a hit on the head: the effect, the flash of the head and of the first parts, the hit points kept; at 0 or
     * less the death, else in a stand the delay shortened and the hurt (point 1).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void hit(Actors actors, long id, Actor actor)
    {
        if (flashSteps != 0)
        {
            flashSteps--;
            actor.setFlashSteps(flashSteps);
        }
        else if (actor.getContacts().isGotHit())
        {
            takeHit(actors, id, actor);
        }
    }

    /**
     * Take the hit of this step.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void takeHit(Actors actors, long id, Actor actor)
    {
        final int sound = actor.getKind().getInt(HIT_SOUND, -1);
        if (sound >= 0)
        {
            actors.soundAlways(id, sound);
        }
        flashSteps = FLASH;
        actor.setFlashSteps(FLASH);
        for (int i = 0; i < partIds.length && i < FLASHED_PARTS; i++)
        {
            if (actors.exists(partIds[i]))
            {
                actors.get(partIds[i]).setFlashSteps(FLASH);
            }
        }
        hitPoints -= actor.getContacts().getStrength();
        BossPart.get(actors).keep(hitPoints);
        actor.setHitPoints(Math.max(0, hitPoints));
        if (hitPoints <= 0)
        {
            startDeath(actors, id, actor);
        }
        else if (mode == STAND)
        {
            delay -= HIT_DELAY;
            if (delay > 0)
            {
                setMode(actor, HURT, CHUNK_HURT);
            }
        }
    }

    /**
     * Mode rise: up one pixel per step; the parts and the animation at step 124, the stand at step 153.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void rise(Actors actors, long id, Actor actor)
    {
        if (modeSteps <= RISE_PARTS)
        {
            height = Math.min(0, height + SIXTEENTH);
        }
        if (modeSteps == RISE_PARTS)
        {
            actor.getAnimation().start(CHUNK_RISE);
            createParts(actors, id, actor);
        }
        else if (modeSteps > RISE_PARTS)
        {
            actor.getAnimation().advance();
        }
        if (modeSteps == RISE_END)
        {
            delay = FIRST_STAND;
            setMode(actor, STAND, CHUNK_STAND);
        }
    }

    /**
     * Mode stand: the delay goes down; at the end of a loop with no delay left, the walk or the jump.
     *
     * @param actor Its trait.
     */
    private void stand(Actor actor)
    {
        actor.getAnimation().advance();
        delay--;
        if (delay < 0 && modeSteps % STAND_LOOP == 0)
        {
            if (jumpNext)
            {
                jumpsLeft = jumpsLeft == 0 ? JUMPS : jumpsLeft;
                setMode(actor, JUMP, CHUNK_JUMP);
            }
            else
            {
                delay = WALK_DELAY;
                setMode(actor, WALK, CHUNK_WALK);
            }
        }
    }

    /**
     * Mode walk: 2 pixels to the right each step; at the end of a loop with no delay left, the stand before the jumps.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void walk(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        x += WALK_SPEED;
        delay--;
        if (delay < 0 && modeSteps % WALK_LOOP == 0)
        {
            jumpNext = true;
            final int heroX = getHeroX(actors, id);
            delay = heroX != Integer.MIN_VALUE && heroX <= x - HERO_LEFT ? SHORT_STAND : AFTER_WALK;
            setMode(actor, STAND, CHUNK_STAND);
        }
    }

    /**
     * Mode jump: the flight from step 30, one pixel to the left in each step that starts in the air; the stand at step
     * 120, and after the sixth jump the place of the record.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void jump(Actors actors, long id, Actor actor)
    {
        if (modeSteps % HALF == 0)
        {
            actor.getAnimation().advance();
        }
        if (height > 0)
        {
            x--;
        }
        if (modeSteps == JUMP_START)
        {
            speed = JUMP_SPEED;
            final int sound = actor.getKind().getInt(JUMP_SOUND, -1);
            if (sound >= 0)
            {
                actors.soundAlways(id, sound);
            }
        }
        if (modeSteps >= JUMP_START && speed != 0)
        {
            fly();
        }
        if (modeSteps == JUMP_LENGTH)
        {
            land(actors, id, actor);
        }
    }

    /**
     * Fly: the height by the speed, then the gravity; the flight ends when the height goes under the ground.
     */
    private void fly()
    {
        height += speed;
        speed -= JUMP_GRAVITY;
        if (height < 0)
        {
            height = 0;
            speed = 0;
        }
    }

    /**
     * End a jump: the stand, short when the hero is far; after the sixth jump, the place of the record.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void land(Actors actors, long id, Actor actor)
    {
        jumpsLeft--;
        if (jumpsLeft <= 0)
        {
            jumpsLeft = 0;
            jumpNext = false;
            x = startX;
            delay = AFTER_JUMP;
        }
        else
        {
            final int heroX = getHeroX(actors, id);
            final boolean near = heroX != Integer.MIN_VALUE && Math.abs(x + NEAR_MIDDLE - heroX) < NEAR;
            delay = near ? AFTER_JUMP : SHORT_STAND;
        }
        setMode(actor, STAND, CHUNK_STAND);
    }

    /**
     * Mode hurt: 20 steps, then the stand with the rest of its delay.
     *
     * @param actor Its trait.
     */
    private void hurt(Actor actor)
    {
        actor.getAnimation().advance();
        if (modeSteps == HURT_LENGTH)
        {
            setMode(actor, STAND, CHUNK_STAND);
        }
    }

    /**
     * Start the death: no hit points kept, a big explosion on the head, nothing hurts any more.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void startDeath(Actors actors, long id, Actor actor)
    {
        BossPart.get(actors).keep(BossPart.NONE);
        actors.burst(id);
        actor.clear(Actor.DAMAGING | Actor.HITABLE);
        for (final long part : partIds)
        {
            if (actors.exists(part))
            {
                actors.get(part).clear(Actor.CHECKING | Actor.DAMAGING);
            }
        }
        setMode(actor, DIE, CHUNK_DEATH);
    }

    /**
     * Mode die: the animation of the death without any move, then the parts explode, the head is erased and the fight
     * is won.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void die(Actors actors, long id, Actor actor)
    {
        modeSteps++;
        if (modeSteps % HALF == 0)
        {
            actor.getAnimation().advance();
        }
        if (modeSteps >= DEATH_LENGTH)
        {
            for (final long part : partIds)
            {
                if (actors.exists(part))
                {
                    actors.explode(part);
                }
            }
            partIds = new long[0];
            actors.erase(id);
            BossPart.get(actors).win(actor.getKind().getInt(HAPPY, HAPPY_STEPS));
        }
    }

    /**
     * Change the mode, and the animation of the head and of the parts.
     *
     * @param actor Its trait.
     * @param next The mode.
     * @param chunk The animation.
     */
    private void setMode(Actor actor, int next, String chunk)
    {
        mode = next;
        modeSteps = 0;
        actor.getAnimation().start(chunk);
        animateParts = chunk;
    }

    /**
     * Create the parts at the place of the head, those of the first enemies hurting.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void createParts(Actors actors, long id, Actor actor)
    {
        final int[] range = actor.getKind().getInts(PARTS);
        if (range.length != 2 || range[1] < range[0])
        {
            return;
        }
        final int hurting = actor.getKind().getInt(HURTING, 0);
        final Transformable transformable = actors.getTransformable(id);
        final long[] created = new long[range[1] - range[0] + 1];
        int count = 0;
        for (int enemy = range[0]; enemy <= range[1]; enemy++)
        {
            final ActorKind kind = actors.getSet().getEnemy(enemy);
            if (kind != null)
            {
                final Placed placed = new Placed(Placed.NO_RECORD,
                                                 enemy,
                                                 kind.getType(),
                                                 new PlacedArea(transformable.getX(), transformable.getY(), 0.0, 0.0),
                                                 Placed.NO_RECORD,
                                                 0,
                                                 Placed.LARGE_WINDOW,
                                                 new int[0]);
                final long part = actors.create(kind,
                                                placed,
                                                transformable.getX(),
                                                transformable.getY(),
                                                Actors.CREATED_DELAY,
                                                false);
                final Actor added = actors.get(part);
                added.set(Actor.CHAIN | (count < hurting ? Actor.CHECKING | Actor.DAMAGING : 0));
                added.getAnimation().start(CHUNK_RISE);
                if (added.getBehaviour() instanceof final PassivePart passive)
                {
                    passive.setMarks(PassivePart.DRIVEN);
                }
                created[count] = part;
                count++;
            }
        }
        partIds = Arrays.copyOf(created, count);
        long previous = id;
        for (final long part : partIds)
        {
            actors.get(previous).setChainNext(part);
            previous = part;
        }
        actors.get(previous).setChainNext(World.NO_OBJECT);
    }

    /**
     * Give the move and the height to the head and its parts (point 3).
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param moveX The move of this step, pixels to the right.
     */
    private void place(Actors actors, Actor actor, int moveX)
    {
        final double motionX = Scale.toMeters(moveX);
        final double lift = Scale.toMeters(height / (double) SIXTEENTH);
        final ActorAnimation animation = actor.getAnimation();
        actor.setMotion(motionX, 0.0);
        actor.setOffset(animation.getFrameOffsetX(), animation.getFrameOffsetY() + lift);
        final boolean half = mode == JUMP || mode == DIE;
        for (final long part : partIds)
        {
            if (actors.exists(part) && actors.get(part).getBehaviour() instanceof final PassivePart passive)
            {
                if (animateParts != null)
                {
                    actors.get(part).getAnimation().start(animateParts);
                    passive.setMarks(PassivePart.DRIVEN | (half ? PassivePart.HALF_RATE : 0));
                }
                passive.setSpeed(motionX, 0.0);
                passive.setPartOffset(0.0, lift);
            }
        }
        animateParts = null;
    }

    /**
     * Get {@code heroX} of the hero the boss looks at: his middle less 16 pixels.
     *
     * @param actors The actors of the play.
     * @param id The boss.
     * @return The whole pixel, {@link Integer#MIN_VALUE} without a hero.
     */
    private static int getHeroX(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return Integer.MIN_VALUE;
        }
        return (int) Math.floor(Scale.toPixels(actors.getSimulation().getTransformables().get(hero).getX()))
               - NEAR_MIDDLE;
    }

    /**
     * Get the mode.
     *
     * @return {@link #RISE}, {@link #STAND}, {@link #WALK}, {@link #JUMP}, {@link #HURT} or {@link #DIE}.
     */
    public int getMode()
    {
        return mode;
    }

    /**
     * Get the steps since the mode started.
     *
     * @return The steps.
     */
    public int getModeSteps()
    {
        return modeSteps;
    }

    /**
     * Get the delay of the mode.
     *
     * @return The delay.
     */
    public int getDelay()
    {
        return delay;
    }

    /**
     * Get the jumps left.
     *
     * @return The jumps, 0 to 6.
     */
    public int getJumps()
    {
        return jumpsLeft;
    }

    /**
     * Get the height.
     *
     * @return The height, 1/16 pixel, upwards.
     */
    public int getHeight()
    {
        return height;
    }

    /**
     * Get its x.
     *
     * @return The x, whole pixels.
     */
    public int getX()
    {
        return x;
    }

    /**
     * Get its hit points.
     *
     * @return The hit points, 0 or less once dead.
     */
    public int getHitPoints()
    {
        return hitPoints;
    }

    /**
     * Get the parts.
     *
     * @return The parts, in the order of their enemy index.
     */
    public long[] getParts()
    {
        return partIds.clone();
    }
}
