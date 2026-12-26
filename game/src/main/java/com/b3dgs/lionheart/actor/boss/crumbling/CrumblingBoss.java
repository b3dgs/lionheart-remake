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
package com.b3dgs.lionheart.actor.boss.crumbling;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;

/**
 * Type 108: the head of the boss of bones (docs/remake/desert.md, "Boss"; original/desert/BOSS.md,
 * "Numbers", "Each frame", "Boxes"): it carries the hit
 * points and the box of the skull, the only place that can be hit, and drives the parts it creates at its first step,
 * each an actor of type 25 that it places ({@link BoneParts}). Its place is the middle of its feet on the ground line,
 * the place of its record.
 *
 * <p>
 * Each step, as BOSS.md, "Each frame": the flash counter goes down; a stroke counts when the flash is over and it is
 * neither rising, assembling, fallen nor dying: the hit points less the strength, the flash of {@value #FLASH} steps,
 * at 0 or less the death, at the next third the fall, else in a stand or a walk the hurt; then the move of its mode.
 * Its moves never use a random number. Its hit points are {@value #SWORD_HITS} times the sword of the hero when the
 * type file gives them by sword, else {@code hits}, and are kept from one try to the next ({@link BossPart#keep(int)});
 * the third it is in follows them. Its death ends the stage after the pose of the end ({@link BossPart#win(int)}).
 *
 * <p>
 * Values of the type file: {@value BoneParts#PARTS} the first and the last enemy of its parts, {@value BoneParts#BOXES}
 * the parts that are boxes without picture, {@value BoneParts#HURTING} the parts that hurt, {@value BoneParts#RISING}
 * those shown in the rise, {@value #SHOT_ENEMY} the thrown bone, {@value #SWORD_HITS} the hit points by level of the
 * sword, {@value #WALK_ENDS} the ends of its walk (pixels of the map), {@value #HAPPY} the pose of the end.
 */
public final class CrumblingBoss implements ActorBehaviour
{
    /** Name of the value of the type file: the enemy of the thrown bone. */
    public static final String SHOT_ENEMY = "shotEnemy";
    /** Name of the value of the type file: the hit points by level of the sword of the hero. */
    public static final String SWORD_HITS = "swordHits";
    /** Name of the value of the type file: the middle of the feet at the two ends of its walk, pixels of the map. */
    public static final String WALK_ENDS = "walkEnds";
    /** Name of the value of the type file: the pose of the end of the stage, steps. */
    public static final String HAPPY = "happy";
    /** Mode rise: only the skull and the jaw, from under the ground. */
    public static final int RISE = 0;
    /** Mode assemble: the parts fly to their places. */
    public static final int ASSEMBLE = 1;
    /** Mode stand. */
    public static final int STAND = 2;
    /** Mode walk. */
    public static final int WALK = 3;
    /** Mode slam: the hand strikes the ground. */
    public static final int SLAM = 4;
    /** Mode spit: a bone is thrown. */
    public static final int SPIT = 5;
    /** Mode hurt. */
    public static final int HURT = 6;
    /** Mode fall: the parts drop in a heap. */
    public static final int FALL = 7;
    /** Mode die. */
    public static final int DIE = 8;
    /** The animation of each mode, by mode; the rise shows the first picture of the stand. */
    static final String[] CHUNKS =
    {
        BoneParts.STAND, "assemble", BoneParts.STAND, "walk", "slam", "spit", "hurt", "fall", "die"
    };
    /** Hit points when none are kept and the type file gives none. */
    static final int HIT_POINTS = 360;
    /** Hit points by level of the sword when the type file gives none. */
    static final int SWORD_HITS_DEFAULT = 0;
    /** Thirds of the hit points: it falls at each of them. */
    static final int THIRDS = 3;
    /** Steps of flash after a hit. */
    static final int FLASH = 21;
    /** Lines of the rise, one per step: the skull starts as far under its place. */
    static final int RISE_LINES = 140;
    /** Steps of the assemble. */
    static final int ASSEMBLE_LENGTH = 30;
    /** Steps of a loop of the stand. */
    static final int STAND_LOOP = 20;
    /** Steps of a loop of the walk. */
    static final int WALK_LOOP = 30;
    /** Steps of the walk between two choices. */
    static final int WALK_CHOICE = 15;
    /** Picture of the walk where the second foot comes down. */
    static final int SECOND_STEP = 15;
    /** Steps of the walk before a spit. */
    static final int SPIT_WALK = 30;
    /** Steps of the longest walk. */
    static final int WALK_MOST = 150;
    /** Distance of the hero that ends a walk with a slam, pixels. */
    static final int NEAR = 72;
    /** Steps of the slam. */
    static final int SLAM_LENGTH = 60;
    /** Step of the slam when the hand strikes the ground. */
    static final int SLAM_GROUND = 26;
    /** Steps of the spit. */
    static final int SPIT_LENGTH = 40;
    /** Step of the spit when the bone is thrown. */
    static final int SPIT_THROW = 14;
    /** Step of the spit when the second bone is thrown, after the second fall. */
    static final int SPIT_SECOND = 24;
    /** Steps of the hurt. */
    static final int HURT_LENGTH = 20;
    /** Steps of the fall. */
    static final int FALL_LENGTH = 150;
    /** Pictures of the fall: the last one stays. */
    static final int FALL_PICTURES = 50;
    /** Steps of the death. */
    static final int DEATH_LENGTH = 300;
    /** Steps of a picture of the death. */
    static final int DEATH_RATE = 2;
    /** Wait between two attacks in each third, steps. */
    static final int[] DELAYS =
    {
        60, 40, 24
    };
    /** Speed of the walk in each third, sixteenths of pixel per step. */
    static final int[] SPEEDS =
    {
        16, 24, 32
    };
    /** Sixteenths of a pixel. */
    static final double SIXTEENTH = 16.0;
    /** Ends of the walk when the type file gives none, pixels of the map. */
    static final int[] WALK_ENDS_DEFAULT =
    {
        128, 448
    };
    /** The bone leaves the mouth this far in front of the middle of the feet, pixels. */
    static final int MOUTH_X = 40;
    /** The bone leaves the mouth this far above the ground line, pixels. */
    static final int MOUTH_Y = 72;
    /** Distance of the hero for a forward speed of the bone of 1 pixel per step, pixels. */
    static final double SHOT_DISTANCE = 32.0;
    /** Slowest forward speed of the bone, pixels per step. */
    static final double SHOT_SLOWEST = 1.0;
    /** Quickest forward speed of the bone, pixels per step. */
    static final double SHOT_QUICKEST = 4.0;
    /** Effect of the rise, at its first step: the skull breaks the sand. */
    static final int SOUND_RISE = 22;
    /** Effect of the assemble, at its first step. */
    static final int SOUND_ASSEMBLE = 8;
    /** Effect of a foot that comes down, pictures 0 and 15 of the walk. */
    static final int SOUND_STEP = 2;
    /** Effect of the hand on the ground. */
    static final int SOUND_SLAM = 10;
    /** Effect of a bone thrown. */
    static final int SOUND_THROW = 24;
    /** Effect of a hit on the skull. */
    static final int SOUND_HIT = 46;
    /** Effect of the fall and of the death. */
    static final int SOUND_FALL = 21;
    /** Reach of its pictures around the middle of its feet, pixels: the arm raised in the slam, the bone thrown. */
    static final int REACH = 160;
    /** Pose of the end when the type file gives none, steps. */
    static final int HAPPY_STEPS = 200;

    /** The parts. */
    private final BoneParts parts = new BoneParts();
    /** The mode. */
    private int mode = RISE;
    /** The frame of the mode. */
    private int frame;
    /** The wait of the stand. */
    private int delay;
    /** The middle of its feet, pixels of the map. */
    private double x;
    /** Looks right. */
    private boolean right;
    /** Hit points. */
    private int hitPoints;
    /** Hit points at the start of the fight. */
    private int fullHitPoints;
    /** The flash counter. */
    private int flashSteps;
    /** The thirds it fell to pieces at. */
    private int phase;
    /** A slam made a bone due, a spit cleared it. */
    private boolean spitNext;
    /** Steps of the walk. */
    private int walked;
    /** The middle of the hero it looks at, pixels of the map. */
    private double heroX;
    /** The ends of the walk, pixels of the map. */
    private int[] ends = WALK_ENDS_DEFAULT;

    /**
     * Create the behaviour.
     */
    public CrumblingBoss()
    {
        super();
    }

    /**
     * Get the reach of its pictures around its record, so that it is created as soon as they may be seen: the same for
     * every record, whatever the kinds of the stage.
     *
     * @return The reach, meters.
     */
    public static double getReach()
    {
        return Scale.toMeters(REACH);
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHAIN | Actor.CHECKING | Actor.DAMAGING);
        final BossPart part = BossPart.get(actors);
        final ActorKind kind = actor.getKind();
        final int bySword = kind.getInt(SWORD_HITS, SWORD_HITS_DEFAULT);
        final int hits = kind.getFile().hits();
        if (bySword > 0)
        {
            fullHitPoints = bySword * Math.max(1, getSword(actors.getSimulation()));
        }
        else
        {
            fullHitPoints = hits > 0 ? hits : HIT_POINTS;
        }
        hitPoints = part.getKept() > 0 ? Math.min(part.getKept(), fullHitPoints) : fullHitPoints;
        while (phase < THIRDS - 1 && hitPoints <= getThird(phase))
        {
            phase++;
        }
        actor.setHitPoints(hitPoints);
        part.setBoss(id);
        final int[] read = kind.getInts(WALK_ENDS);
        ends = read.length == 2 ? read : WALK_ENDS_DEFAULT;
        x = Scale.toPixels(actors.getTransformable(id).getX());
        heroX = x;
        mode = RISE;
        frame = 0;
    }

    /**
     * Get the best sword of the heroes there.
     * 
     * @param simulation The play.
     * @return Its level.
     */
    private static int getSword(Simulation simulation)
    {
        int sword = 0;
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            if (simulation.getHero(player) != World.NO_OBJECT)
            {
                sword = Math.max(sword, simulation.getStock(player).getSword());
            }
        }
        return sword;
    }

    /**
     * Get the hit points at which it falls to pieces in a third.
     *
     * @param third The thirds it fell at.
     * @return The hit points.
     */
    private int getThird(int third)
    {
        return fullHitPoints * (THIRDS - 1 - third) / THIRDS;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!parts.isCreated())
        {
            parts.create(actors, id, actor);
            actors.soundAlways(id, SOUND_RISE);
        }
        final long hero = actors.findHero(id);
        if (hero != World.NO_OBJECT)
        {
            heroX = Scale.toPixels(actors.getTransformable(hero).getX());
        }
        flashSteps = Math.max(0, flashSteps - 1);
        if (actor.getContacts().isGotHit() && flashSteps == 0 && isOpen())
        {
            takeHit(actors, id, actor, actor.getContacts().getStrength());
        }
        final double lastX = x;
        move(actors, id, actor);
        if (mode == DIE && frame >= DEATH_LENGTH - 1)
        {
            parts.explode(actors, actor.getKind());
            actors.erase(id);
            BossPart.get(actors).win(actor.getKind().getInt(HAPPY, HAPPY_STEPS));
        }
        else
        {
            actor.setFlashSteps(flashSteps);
            actor.setMotion(Scale.toMeters(x - lastX), 0.0);
            parts.place(actors, id, actor, this);
        }
    }

    /**
     * Tell if a stroke counts: neither rising, assembling, fallen nor dying.
     *
     * @return {@code true} if it can be hit.
     */
    boolean isOpen()
    {
        return mode != RISE && mode != ASSEMBLE && mode != FALL && mode != DIE;
    }

    /**
     * Tell if it hurts the hero: neither fallen nor dying.
     *
     * @return {@code true} if its skull, its hands and its feet hurt.
     */
    boolean isHurting()
    {
        return mode != FALL && mode != DIE;
    }

    /**
     * Take a hit on the skull: the effect, the flash, the hit points kept; at 0 or less the death, at the next third
     * the fall, else in a stand or a walk the hurt; in a slam and a spit the move goes on.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param strength The strength of the stroke.
     */
    private void takeHit(Actors actors, long id, Actor actor, int strength)
    {
        actors.soundAlways(id, SOUND_HIT);
        hitPoints -= strength;
        flashSteps = FLASH;
        actor.setHitPoints(Math.max(0, hitPoints));
        if (hitPoints <= 0)
        {
            BossPart.get(actors).keep(BossPart.NONE);
            actors.soundAlways(id, SOUND_FALL);
            start(DIE);
        }
        else
        {
            BossPart.get(actors).keep(hitPoints);
            if (phase < THIRDS - 1 && hitPoints <= getThird(phase))
            {
                phase++;
                actors.soundAlways(id, SOUND_FALL);
                start(FALL);
            }
            else if (mode == STAND || mode == WALK)
            {
                start(HURT);
            }
        }
    }

    /**
     * Play the move of the mode (BOSS.md, "Each frame", 4).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void move(Actors actors, long id, Actor actor)
    {
        switch (mode)
        {
            case RISE -> next(RISE_LINES, ASSEMBLE, actors, id);
            case ASSEMBLE -> next(ASSEMBLE_LENGTH, STAND, actors, id);
            case STAND -> stand(actors, id);
            case WALK -> walk(actors, id);
            case SLAM -> slam(actors, id);
            case SPIT -> spit(actors, id, actor);
            case HURT -> next(HURT_LENGTH, STAND, actors, id);
            case FALL -> next(FALL_LENGTH, ASSEMBLE, actors, id);
            default -> frame = Math.min(frame + 1, DEATH_LENGTH - 1);
        }
    }

    /**
     * Go on with a mode of a length, then the next one: the stand after an assemble with the wait of its third.
     *
     * @param length The steps of the mode.
     * @param next The next mode.
     * @param actors The actors of the play.
     * @param id The object.
     */
    private void next(int length, int next, Actors actors, long id)
    {
        frame++;
        if (frame == length)
        {
            if (mode == ASSEMBLE)
            {
                delay = DELAYS[phase];
            }
            start(next);
            if (next == ASSEMBLE)
            {
                actors.soundAlways(id, SOUND_ASSEMBLE);
            }
        }
    }

    /**
     * Mode stand: the wait goes down; below 0 at the end of a loop it turns to the hero and walks, or slams at once
     * past the end of the walk on that side.
     *
     * @param actors The actors of the play.
     * @param id The object.
     */
    private void stand(Actors actors, long id)
    {
        frame = (frame + 1) % STAND_LOOP;
        delay--;
        if (delay < 0 && frame == 0)
        {
            right = heroX > x;
            walked = 0;
            if (isPastEnd())
            {
                spitNext = true;
                start(SLAM);
            }
            else
            {
                start(WALK);
                actors.soundAlways(id, SOUND_STEP);
            }
        }
    }

    /**
     * Mode walk: forward at the speed of its third, without turning; every {@value #WALK_CHOICE} steps the spit when a
     * bone is due after the first fall and {@value #SPIT_WALK} steps of walk, else the slam when the hero is
     * {@value #NEAR} pixels away or less, after {@value #WALK_MOST} steps, or past the end of the walk.
     *
     * @param actors The actors of the play.
     * @param id The object.
     */
    private void walk(Actors actors, long id)
    {
        x += (right ? 1 : -1) * SPEEDS[phase] / SIXTEENTH;
        frame = (frame + 1) % WALK_LOOP;
        walked++;
        final boolean choice = frame % WALK_CHOICE == 0;
        if (choice && spitNext && phase > 0 && walked >= SPIT_WALK)
        {
            spitNext = false;
            start(SPIT);
        }
        else if (choice && isSlamDue())
        {
            spitNext = true;
            start(SLAM);
        }
        else if (frame == 0 || frame == SECOND_STEP)
        {
            actors.soundAlways(id, SOUND_STEP);
        }
    }

    /**
     * Mode slam: the hand strikes the ground at step {@value #SLAM_GROUND}, an earthquake; then the stand.
     *
     * @param actors The actors of the play.
     * @param id The object.
     */
    private void slam(Actors actors, long id)
    {
        frame++;
        if (frame == SLAM_GROUND)
        {
            BossPart.get(actors).shake();
            actors.soundAlways(id, SOUND_SLAM);
        }
        if (frame == SLAM_LENGTH)
        {
            delay = DELAYS[phase];
            start(STAND);
        }
    }

    /**
     * Mode spit: a bone at step {@value #SPIT_THROW}, and after the second fall another one at step
     * {@value #SPIT_SECOND}; then the stand.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void spit(Actors actors, long id, Actor actor)
    {
        frame++;
        if (frame == SPIT_THROW || frame == SPIT_SECOND && phase == THIRDS - 1)
        {
            final int enemy = actor.getKind().getInt(SHOT_ENEMY, -1);
            final ActorKind kind = actors.getSet().getEnemy(enemy);
            if (kind != null)
            {
                throwBone(actors, id, enemy, kind);
            }
        }
        if (frame == SPIT_LENGTH)
        {
            delay = DELAYS[phase];
            start(STAND);
        }
    }

    /**
     * Throw a bone from the mouth toward the hero, forward at his distance over {@value #SHOT_DISTANCE}.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param enemy The enemy index of the bone.
     * @param kind The kind of the bone.
     */
    private void throwBone(Actors actors, long id, int enemy, ActorKind kind)
    {
        final double ground = actors.getTransformable(id).getY();
        final double middleX = x + (right ? MOUTH_X : -MOUTH_X);
        final double half = Scale.toPixels(kind.getSheet().cellWidth()) / 2.0;
        final double top = ground + Scale.toMeters(MOUTH_Y) + kind.getSheet().cellHeight() / 2.0;
        final double left = Scale.toMeters(middleX - half);
        final Placed placed = new Placed(Placed.NO_RECORD,
                                         enemy,
                                         kind.getType(),
                                         new PlacedArea(left, top, 0.0, 0.0),
                                         Placed.NO_RECORD,
                                         0,
                                         Placed.LARGE_WINDOW,
                                         new int[0]);
        final long bone = actors.create(kind, placed, left, top, Actors.CREATED_DELAY, false);
        final double speed = Math.clamp(Math.abs(heroX - x) / SHOT_DISTANCE, SHOT_SLOWEST, SHOT_QUICKEST);
        if (actors.get(bone).getBehaviour() instanceof final LobbedShot shot)
        {
            shot.launch(right ? speed : -speed, ground);
        }
        actors.soundAlways(id, SOUND_THROW);
    }

    /**
     * Tell if a walk ends with a slam: the hero {@value #NEAR} pixels away or less, after {@value #WALK_MOST} steps, or
     * past the end of the walk.
     *
     * @return {@code true} for a slam.
     */
    private boolean isSlamDue()
    {
        return Math.abs(heroX - x) <= NEAR || walked >= WALK_MOST || isPastEnd();
    }

    /**
     * Tell if it is past the end of the walk on the side it looks to.
     *
     * @return {@code true} past the end.
     */
    private boolean isPastEnd()
    {
        return right ? x > ends[1] : x < ends[0];
    }

    /**
     * Start a mode at its first frame.
     *
     * @param next The mode.
     */
    private void start(int next)
    {
        mode = next;
        frame = 0;
    }

    /**
     * Get the mode.
     *
     * @return {@link #RISE} to {@link #DIE}.
     */
    public int getMode()
    {
        return mode;
    }

    /**
     * Get the frame of the mode.
     *
     * @return The frame, from 0.
     */
    public int getFrame()
    {
        return frame;
    }

    /**
     * Get the wait of the stand.
     *
     * @return The steps.
     */
    public int getDelay()
    {
        return delay;
    }

    /**
     * Get the middle of its feet.
     *
     * @return The x, pixels of the map.
     */
    public double getX()
    {
        return x;
    }

    /**
     * Tell if it looks right.
     *
     * @return {@code true} to the right.
     */
    public boolean isRight()
    {
        return right;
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
     * Get its hit points at the start of the fight.
     *
     * @return The hit points.
     */
    public int getFullHitPoints()
    {
        return fullHitPoints;
    }

    /**
     * Get the thirds it fell to pieces at.
     *
     * @return 0 to 2.
     */
    int getPhase()
    {
        return phase;
    }

    /**
     * Get the flash counter.
     *
     * @return The steps of flash left.
     */
    public int getFlashSteps()
    {
        return flashSteps;
    }

    /**
     * Get the parts.
     *
     * @return The parts, in the order of their enemy index.
     */
    public long[] getParts()
    {
        return parts.getIds();
    }

    /**
     * Get the animation of the parts of this step.
     *
     * @return The name of the chunk.
     */
    String getChunk()
    {
        return CHUNKS[mode];
    }

    /**
     * Get the picture of the parts of this step: the frame, the last one of the fall once it is reached, one each
     * {@value #DEATH_RATE} steps in the death, the first one of the stand in the rise.
     *
     * @return The index in the animation.
     */
    int getPicture()
    {
        return switch (mode)
        {
            case RISE -> 0;
            case FALL -> Math.min(frame, FALL_PICTURES - 1);
            case DIE -> frame / DEATH_RATE;
            default -> frame;
        };
    }

    /**
     * Get how far the rising parts are under their place.
     *
     * @return The lines, pixels, 0 once risen.
     */
    int getSunk()
    {
        return mode == RISE ? RISE_LINES - frame : 0;
    }
}
