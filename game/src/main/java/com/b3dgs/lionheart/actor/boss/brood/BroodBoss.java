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
package com.b3dgs.lionheart.actor.boss.brood;

import java.util.Arrays;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.boss.BossBody;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.BossRandom;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 45: the boss of the swamp, a flying creature that lays eggs (docs/reference/specs/bosses.md, "Boss 1", "Body of
 * boss 1", "Objects of boss 1", "Death of boss 1"). Its body is a picture of tiles ({@link BossBody}); the object
 * carries the hit box of 16 x 10 at its place. It runs three attacks in a loop, each a list of steps:
 * <ol>
 * <li>{@link #TRUNK}: it rises to y 920, puts out a trunk of five segments that hurt, then flies up to 760;</li>
 * <li>{@link #EGGS}: right of the hero at y 940, it dives to the left in 90 steps laying four eggs, then comes back to
 * the hero;</li>
 * <li>{@link #GROUND}: it falls on the ground left of the hero, lies there 356 steps sending two flutterers, the hero
 * may stand on its back, then lifts to 944 and flies again.</li>
 * </ol>
 * Its hit points are those of its type file (59), or those kept from the last try when they are 0 or more. A hit, seen
 * only while no earthquake runs, takes the strength of the stroke and starts an earthquake of {@value #EARTHQUAKE}
 * steps. It dies at the step 5 of its ground attack when its hit points are 0 or less, or at once with
 * {@code dieAtEndOfAttack} false (requirement P12).
 * 
 * <p>
 * Values of its type file: the enemies of its objects ({@code eggEnemy}, {@code fluttererEnemy}, {@code platformEnemy},
 * {@code hitBoxEnemy}, {@code trunkEnemy}, {@code explosionEnemy}), the pictures of its poses in the bank of the body
 * ({@code poseFlying}, {@code poseTrunk}: two each, the wings; {@code poseLying}: one), and the two flags of P12.
 * </p>
 */
public final class BroodBoss implements ActorBehaviour, BossBody
{
    /** Attack 0: the trunk. */
    public static final int TRUNK = 0;
    /** Attack 1: the eggs. */
    public static final int EGGS = 1;
    /** Attack 2: on the ground. */
    public static final int GROUND = 2;
    /** Step 0 of each attack: its goal. */
    public static final int ENTER = 0;
    /** Step 1 of each attack: the move to its goal. */
    public static final int MOVE = 1;
    /** Step 2: the trunk, or the wait before a dive or a fall. */
    public static final int WAIT_STEP = 2;
    /** Step 3 of the trunk: up to 760. */
    public static final int TRUNK_UP = 3;
    /** Step 3 of the eggs: the dive. */
    public static final int DIVE = 3;
    /** Step 4 of the eggs: back to the hero. */
    public static final int BACK = 4;
    /** Step 3 of the ground: the fall. */
    public static final int FALL = 3;
    /** Step 4 of the ground: lying. */
    public static final int LIE = 4;
    /** Step 5 of the ground: the lift. */
    public static final int LIFT = 5;
    /** Step 6 of the ground: up to 760. */
    public static final int UP = 6;
    /** Step 7 of the ground: the death. */
    public static final int DEATH = 7;
    /** Pose flying. */
    public static final int POSE_FLYING = 0;
    /** Pose with the trunk. */
    public static final int POSE_TRUNK = 1;
    /** Pose lying. */
    public static final int POSE_LYING = 2;
    /** Earthquake of a hit or of a change from or to lying, steps. */
    public static final int EARTHQUAKE = 16;
    /** Effect of a hit. */
    public static final int SOUND_HIT = 21;
    /** Effect of the landing and of the explosions. */
    public static final int SOUND_LAND = Actors.SOUND_EXPLOSION;
    /** Effect of a new segment of the trunk. */
    public static final int SOUND_SEGMENT = 8;
    /** Length of the pose of the end of the stage, steps ({@code happyRequest}). */
    public static final int HAPPY = 200;
    /** Segments of the trunk. */
    public static final int SEGMENTS = 5;
    /** Hit points when its type file gives none (15193-15196). */
    public static final int HIT_POINTS = 59;
    /** Name of the value of the type file: dies only at the end of its ground attack (P12). */
    public static final String DIE_AT_END = "dieAtEndOfAttack";
    /** Name of the value of the type file: the colours of the original below 20 hit points (P12). */
    public static final String WRONG_COLOURS = "wrongFlashColours";
    /** Name of the value of the type file: the enemy of the eggs. */
    public static final String EGG = "eggEnemy";
    /** Name of the value of the type file: the enemy of the flutterers. */
    public static final String FLUTTERER = "fluttererEnemy";
    /** Name of the value of the type file: the enemy of the platform. */
    public static final String PLATFORM = "platformEnemy";
    /** Name of the value of the type file: the enemy of the hit box. */
    public static final String HIT_BOX = "hitBoxEnemy";
    /** Name of the value of the type file: the enemy of the segments of the trunk. */
    public static final String TRUNK_PART = "trunkEnemy";
    /** Name of the value of the type file: the enemy of the explosions of the death. */
    public static final String EXPLOSION = "explosionEnemy";
    /** Name of the value of the type file: the two pictures of the pose flying. */
    public static final String PICTURES_FLYING = "poseFlying";
    /** Name of the value of the type file: the two pictures of the pose with the trunk. */
    public static final String PICTURES_TRUNK = "poseTrunk";
    /** Name of the value of the type file: the picture of the pose lying. */
    public static final String PICTURES_LYING = "poseLying";

    /** Heights of the attacks, pixels from the top of the map. */
    private static final int TRUNK_Y = 920;
    /** Height above the hero. */
    private static final int HIGH_Y = 760;
    /** Height of the dive. */
    private static final int EGGS_Y = 940;
    /** Height before the fall. */
    private static final int GROUND_Y = 942;
    /** Height of the landing, at the start of a step. */
    private static final int LANDED_Y = 1032;
    /** Height of the lift. */
    private static final int LIFT_Y = 944;
    /** Height the dead boss sinks to. */
    private static final int DEATH_Y = 2000;
    /** Distance to the hero of the trunk. */
    private static final int TRUNK_DISTANCE = 30;
    /** Distance to the hero of the eggs: right of him. */
    private static final int EGGS_DISTANCE = -50;
    /** Distance to the hero before the fall. */
    private static final int GROUND_DISTANCE = -70;
    /** Distance in x that counts as arrived. */
    private static final int NEAR = 10;
    /** Wait before a dive or a fall, steps + 1. */
    private static final int WAIT_STEPS = 20;
    /** Speed of the dive at its start, 1/16 pixel per step. */
    private static final int FLIGHT_SPEED = 64;
    /** Loss of speed of the dive, per step. */
    private static final int FLIGHT_LOSS = 2;
    /** Shift of the speed of the dive into pixels. */
    private static final int FLIGHT_SHIFT = 4;
    /** Move left of the dive, pixels per step. */
    private static final int DIVE_X = 5;
    /** Move right after the dive and in the fall, pixels per step. */
    private static final int BACK_X = 2;
    /** Move down of the fall, pixels per step. */
    private static final int FALL_Y = 5;
    /** Delay before the first egg. */
    private static final int FIRST_EGG = 10;
    /** Delay between two eggs, steps - 1. */
    private static final int NEXT_EGG = 15;
    /** Eggs of a dive. */
    private static final int EGG_COUNT = 4;
    /** Egg right of the boss, pixels. */
    private static final int EGG_X = 120;
    /** Flutterer left of the boss, pixels. */
    private static final int FLUTTERER_X = -30;
    /** Delay on the ground. */
    private static final int LYING = 256;
    /** Delay of the second flutterer. */
    private static final int SECOND_FLUTTERER = 128;
    /** Delay at the end of the stay on the ground. */
    private static final int LYING_END = -100;
    /** Speeds of the attacks. */
    private static final int SLOW = 1;
    /** Speed of the eggs and the fall. */
    private static final int MEDIUM = 2;
    /** Speed of the lift. */
    private static final int LIFT_SPEED = 3;
    /** Speed up to the trunk. */
    private static final int FAST = 4;
    /** Hits that close the platform after the lift. */
    private static final int LIFT_HITS = 2;
    /** Delay of the death. */
    private static final int DEATH_DELAY = 20140;
    /** Delay below which the explosions are rare. */
    private static final int DEATH_FAST = 20000;
    /** Period of the first explosions. */
    private static final int DEATH_FAST_PERIOD = 4;
    /** Period of the later explosions. */
    private static final int DEATH_SLOW_PERIOD = 32;
    /** Explosions left of the boss, pixels. */
    private static final int EXPLOSION_X = -70;
    /** Explosions above the boss, pixels. */
    private static final int EXPLOSION_Y = -20;
    /** Mask of the horizontal shift of an explosion. */
    private static final int EXPLOSION_SHIFT_X = 255;
    /** Limit of the horizontal shift of an explosion. */
    private static final int EXPLOSION_LIMIT = 200;
    /** Mask of the horizontal shift of an explosion past its limit. */
    private static final int EXPLOSION_SHIFT_SMALL = 127;
    /** Mask of the vertical shift of an explosion. */
    private static final int EXPLOSION_SHIFT_Y = 63;
    /** Horizontal sway: -32 to 31. */
    private static final int SWAY_X = 64;
    /** Vertical sway: -16 to 15. */
    private static final int SWAY_Y = 32;
    /** Shift of the sway into the drawn shift. */
    private static final int SWAY_SHIFT = 2;
    /** Steps of a picture of the wings. */
    private static final int WING_STEPS = 2;
    /** Segments right of the boss, pixels. */
    private static final int SEGMENT_X = 47;
    /** First segment under the boss, pixels. */
    private static final int SEGMENT_Y = 80;
    /** Space between two segments, pixels. */
    private static final int SEGMENT_SPACE = 12;
    /** Period of the creation and removal of the segments. */
    private static final int SEGMENT_PERIOD = 4;
    /** Delay of the trunk once hit, or once 10,000 steps waited. */
    private static final int TRUNK_LEAVE = -10000;
    /** Flash of the trunk hit. */
    private static final int TRUNK_FLASH = 30;
    /** Swing of each segment: the sine is shifted right by it. */
    private static final int[] SEGMENT_SHIFTS =
    {
        6, 6, 5, 4, 3
    };
    /** Angle step of the swing, per step. */
    private static final int SWING_STEP = 8;
    /** Start angle of a segment, times its index, subtracted. */
    private static final int SWING_START = 4;
    /** Circle of the angle. */
    private static final int CIRCLE = 512;
    /** Amplitude of the sine, a signed byte. */
    private static final int SINE = 127;

    /**
     * Get the swing of a segment: sine(angle) &gt;&gt; shift, the sine a signed byte on a circle of 512.
     * 
     * @param angle The angle.
     * @param shift The shift of the segment.
     * @return The swing, pixels to the right.
     */
    static int swing(int angle, int shift)
    {
        final int sine = (int) (SINE * Math.sin(2.0 * Math.PI * Math.floorMod(angle, CIRCLE) / CIRCLE));
        return sine >> shift;
    }

    /** Horizontal place, pixels. */
    private int x;
    /** Vertical place, pixels downwards. */
    private int y;
    /** Hit points, they may go below 0. */
    private int hitPoints;
    /** Attack. */
    private int attack;
    /** Step of the attack. */
    private int step;
    /** Goal of the move in y. */
    private int destY;
    /** Speed of the move in y, 0 stops the move. */
    private int speed;
    /** Distance to the hero in x. */
    private int distance;
    /** Delay of the attacks. */
    private int delay;
    /** Speed of the dive, 1/16 pixel per step. */
    private int flight;
    /** Eggs left in the dive. */
    private int eggsLeft;
    /** Hits before the platform closes after the lift. */
    private int hits;
    /** Flag 0: the hero stood on it during the lift. */
    private boolean stood;
    /** Flag 1: the earthquake comes from a hit, flash. */
    private boolean flash;
    /** Flag 2: a trunk segment was hit. */
    private boolean trunkHit;
    /** Pose wanted. */
    private int wantedPose = POSE_TRUNK;
    /** Pose shown. */
    private int shown = POSE_TRUNK;
    /** Steps of the wings. */
    private int wings;
    /** Earthquake counter. */
    private int quake;
    /** Can be hit. */
    private boolean hittable;
    /** The hit box hurts. */
    private boolean hurts;
    /** The platform can be stood on. */
    private boolean open;
    /** Horizontal sway. */
    private int swayX;
    /** Vertical sway. */
    private int swayY;
    /** Goal of the horizontal sway. */
    private int swayGoalX;
    /** Goal of the vertical sway. */
    private int swayGoalY;
    /** Segments of the trunk, by index from the top. */
    private final long[] segmentIds = new long[SEGMENTS];
    /** Angle of the swing of each segment. */
    private final int[] angles = new int[SEGMENTS];
    /** Segments created. */
    private int created;
    /** Segments alive, from the top. */
    private int alive;
    /** Flash counter of the trunk. */
    private int trunkFlash;
    /** The platform. */
    private long platformId = World.NO_OBJECT;
    /** The hit box under it. */
    private long hitBox = World.NO_OBJECT;
    /** Its objects are created. */
    private boolean ready;
    /** The steps spent in the current step of the attack. */
    private int stepSteps;
    /** Move of this step, y, to know if it arrived. */
    private boolean movedY;
    /** Its colours (P12). */
    private boolean wrongColours;
    /** It dies at step 5 of the ground attack only (P12). */
    private boolean dieAtEnd;
    /** The colours of the play. */
    private BroodColours colourSet;
    /** The pictures of the body of each pose, by picture of the wings. */
    private final int[][] pictures = new int[POSE_LYING + 1][];

    /**
     * Create the behaviour.
     */
    public BroodBoss()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        final BossPart part = BossPart.get(actors);
        final int[] place = Brood.place(actors, id);
        x = place[0];
        y = place[1];
        final int fileHits = actor.getKind().getFile().hits();
        final int own = fileHits > 0 ? fileHits : HIT_POINTS;
        hitPoints = part.getKept() >= 0 ? part.getKept() : own;
        actor.setHitPoints(Actor.CANNOT_BE_HIT);
        dieAtEnd = actor.getKind().getBoolean(DIE_AT_END, true);
        wrongColours = actor.getKind().getBoolean(WRONG_COLOURS, true);
        actor.setBits(0);
        actor.getAnimation().start(Chunks.MOVE, 1);
        part.setBoss(id);
        Arrays.fill(segmentIds, World.NO_OBJECT);
        colourSet = BroodColours.get(actors);
        pictures[POSE_FLYING] = actor.getKind().getInts(PICTURES_FLYING);
        pictures[POSE_TRUNK] = actor.getKind().getInts(PICTURES_TRUNK);
        pictures[POSE_LYING] = actor.getKind().getInts(PICTURES_LYING);
    }

    /**
     * Create the platform and the hit box at the first step.
     * 
     * @param actors The actors of the play.
     * @param id The boss.
     * @param actor Its trait.
     */
    private void prepare(Actors actors, long id, Actor actor)
    {
        final BossPart part = BossPart.get(actors);
        platformId = createBox(actors, id, part.getKind(actor, PLATFORM));
        hitBox = createBox(actors, id, part.getKind(actor, HIT_BOX));
        ready = true;
    }

    /**
     * Create a box that follows the boss, at its offset.
     * 
     * @param actors The actors of the play.
     * @param id The boss.
     * @param kind The kind of the box, its value {@code offset} its place from the boss.
     * @return The box, {@link World#NO_OBJECT} without kind.
     */
    private long createBox(Actors actors, long id, ActorKind kind)
    {
        if (kind == null)
        {
            return World.NO_OBJECT;
        }
        final int[] offset = kind.getInts("offset");
        final int dx = offset.length == 2 ? offset[0] : 0;
        final int dy = offset.length == 2 ? offset[1] : 0;
        final long box = Brood.create(actors, kind, (double) x + dx, (double) y + dy, false);
        if (box != World.NO_OBJECT && actors.get(box).getBehaviour() instanceof final FollowingBox following)
        {
            following.follow(actors, box, id);
        }
        return box;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!ready)
        {
            prepare(actors, id, actor);
        }
        if (quake > 0)
        {
            quake--;
        }
        final int startX = x;
        final int startY = y;
        final int heroX = Brood.heroX(actors, id, x);
        move(heroX);
        final int before = getPhase();
        attack(actors, id, actor, heroX, startY);
        final int after = getPhase();
        stepSteps = before == after ? stepSteps + 1 : 0;
        final boolean lying = attack == GROUND && step == LIE;
        if (!lying && !isDying())
        {
            hitTest(actors, id, actor);
        }
        if (!lying)
        {
            sway(actors);
        }
        changePose(actors);
        wings++;
        actor.setBits(hittable ? Actor.CHECKING | Actor.HITABLE : 0);
        actor.setMotion(Scale.toMeters((double) x - startX), -Scale.toMeters((double) y - startY));
        actor.setOffset(Scale.toMeters(getShiftX()), -Scale.toMeters(getShiftY()));
        driveChain(actors);
    }

    /**
     * Move towards the goal (point 2): x 1 pixel towards the hero less the distance, y by the speed towards its goal.
     * 
     * @param heroX The {@code heroX} of the hero, pixels.
     */
    private void move(int heroX)
    {
        movedY = false;
        if (speed != 0)
        {
            final int destX = heroX - distance;
            x += Integer.signum(destX - x);
            if (y != destY)
            {
                y += Integer.signum(destY - y) * speed;
                movedY = true;
            }
        }
    }

    /**
     * Tell if the boss arrived: no move in y in this step, and near the hero in x when asked.
     * 
     * @param heroX The {@code heroX} of the hero.
     * @param near {@code true} to want x at most {@value #NEAR} from its goal.
     * @return {@code true} if arrived.
     */
    private boolean arrived(int heroX, boolean near)
    {
        return !movedY && (!near || Math.abs(heroX - distance - x) <= NEAR);
    }

    /**
     * Run the step of the attack (point 3).
     * 
     * @param actors The actors of the play.
     * @param id The boss.
     * @param actor Its trait.
     * @param heroX The {@code heroX} of the hero.
     * @param startY The y at the start of the step.
     */
    private void attack(Actors actors, long id, Actor actor, int heroX, int startY)
    {
        switch (attack)
        {
            case TRUNK -> trunkAttack(actors, actor, heroX);
            case EGGS -> eggsAttack(actors, actor, heroX, startY);
            default -> groundAttack(actors, id, actor, heroX, startY);
        }
    }

    /**
     * Set the goal of a move.
     * 
     * @param goalY The goal in y.
     * @param goalSpeed The speed in y, 0 stops the move.
     * @param goalDistance The distance to the hero in x.
     */
    private void goal(int goalY, int goalSpeed, int goalDistance)
    {
        destY = goalY;
        speed = goalSpeed;
        distance = goalDistance;
    }

    /**
     * Go to the step of an attack.
     * 
     * @param nextAttack The attack.
     * @param nextStep The step.
     */
    private void go(int nextAttack, int nextStep)
    {
        attack = nextAttack;
        step = nextStep;
    }

    /**
     * The attack {@link #TRUNK}.
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param heroX The {@code heroX} of the hero.
     */
    private void trunkAttack(Actors actors, Actor actor, int heroX)
    {
        if (step == ENTER)
        {
            wantedPose = POSE_TRUNK;
            hittable = false;
            goal(TRUNK_Y, SLOW, TRUNK_DISTANCE);
            step = MOVE;
        }
        else if (step == MOVE)
        {
            if (arrived(heroX, false))
            {
                delay = WAIT_STEPS;
                created = 0;
                alive = 0;
                step = WAIT_STEP;
            }
        }
        else if (step == WAIT_STEP)
        {
            if (trunk(actors, actor))
            {
                goal(HIGH_Y, FAST, distance);
                step = TRUNK_UP;
            }
        }
        else if (arrived(heroX, false))
        {
            go(EGGS, ENTER);
        }
    }

    /**
     * The trunk routine (15828-15921): creates a segment every 4 steps, waits 10,000 steps or a hit, then removes one
     * every 4 steps from the lowest.
     * 
     * @param actors The actors of the play.
     * @param actor The trait of the boss.
     * @return {@code true} once no segment is left.
     */
    private boolean trunk(Actors actors, Actor actor)
    {
        takeTrunkHits(actors);
        if (trunkHit && trunkFlash == 0)
        {
            trunkFlash = TRUNK_FLASH;
            delay = TRUNK_LEAVE;
        }
        trunkHit = false;
        trunkFlash = Math.max(0, trunkFlash - 1);
        delay--;
        if (delay >= 0)
        {
            if (delay % SEGMENT_PERIOD == 0 && created < SEGMENTS)
            {
                createSegment(actors, actor);
            }
        }
        else if (delay <= TRUNK_LEAVE && delay % SEGMENT_PERIOD == 0)
        {
            removeSegment(actors);
        }
        return created > 0 && alive == 0 && delay < 0;
    }

    /**
     * Remove the lowest segment of the trunk.
     * 
     * @param actors The actors of the play.
     */
    private void removeSegment(Actors actors)
    {
        if (alive > 0)
        {
            alive--;
            if (actors.exists(segmentIds[alive]))
            {
                actors.erase(segmentIds[alive]);
            }
            segmentIds[alive] = World.NO_OBJECT;
        }
    }

    /**
     * Create the next segment of the trunk, with the effect {@value #SOUND_SEGMENT}.
     * 
     * @param actors The actors of the play.
     * @param actor The trait of the boss.
     */
    private void createSegment(Actors actors, Actor actor)
    {
        final int k = created;
        final int segmentX = x + SEGMENT_X;
        final int segmentY = y + SEGMENT_Y + SEGMENT_SPACE * k;
        final ActorKind kind = BossPart.get(actors).getKind(actor, TRUNK_PART);
        final long segment = Brood.create(actors, kind, segmentX, segmentY, false);
        created++;
        angles[k] = -SWING_START * k;
        if (segment != World.NO_OBJECT)
        {
            final Actor part = actors.get(segment);
            part.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
            part.getAnimation().start(Chunks.STAR);
            segmentIds[k] = segment;
            alive = k + 1;
            actors.sound(segment, SOUND_SEGMENT);
        }
        if (created == SEGMENTS)
        {
            BroodColours.get(actors).setPlace(BroodColours.TRUNK, segmentX, segmentY);
        }
    }

    /**
     * See the hits of the segments: flag 2, the effect of a hit, no damage to the boss.
     * 
     * @param actors The actors of the play.
     */
    private void takeTrunkHits(Actors actors)
    {
        for (int k = 0; k < alive; k++)
        {
            if (actors.exists(segmentIds[k]) && actors.get(segmentIds[k]).getContacts().isGotHit())
            {
                actors.sound(segmentIds[k], HitCheck.SOUND_HIT);
                trunkHit = true;
            }
        }
    }

    /**
     * The attack {@link #EGGS}.
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param heroX The {@code heroX} of the hero.
     * @param startY The y at the start of the step.
     */
    private void eggsAttack(Actors actors, Actor actor, int heroX, int startY)
    {
        switch (step)
        {
            case ENTER ->
            {
                wantedPose = POSE_FLYING;
                hittable = true;
                goal(EGGS_Y, MEDIUM, EGGS_DISTANCE);
                step = MOVE;
            }
            case MOVE -> wait(heroX);
            case WAIT_STEP ->
            {
                delay--;
                if (delay < 0)
                {
                    speed = 0;
                    flight = FLIGHT_SPEED;
                    delay = FIRST_EGG;
                    eggsLeft = EGG_COUNT;
                    step = DIVE;
                }
            }
            case DIVE -> dive(actors, actor, startY);
            default ->
            {
                final boolean back = x >= heroX;
                x += BACK_X;
                if (back)
                {
                    go(GROUND, ENTER);
                }
            }
        }
    }

    /**
     * Wait to be arrived near the hero, then start the delay (step 1 of the attacks 1 and 2).
     * 
     * @param heroX The {@code heroX} of the hero.
     */
    private void wait(int heroX)
    {
        if (arrived(heroX, true))
        {
            delay = WAIT_STEPS;
            step = WAIT_STEP;
        }
    }

    /**
     * The dive: x - 5, the speed lowered by 2, y by the speed / 16, an egg on the steps 11, 27, 43 and 59; it ends in
     * the step that begins at y 760 or above.
     * 
     * @param actors The actors of the play.
     * @param actor The trait of the boss.
     * @param startY The y at the start of the step.
     */
    private void dive(Actors actors, Actor actor, int startY)
    {
        x -= DIVE_X;
        flight -= FLIGHT_LOSS;
        y += flight >> FLIGHT_SHIFT;
        if (eggsLeft > 0)
        {
            delay--;
            if (delay < 0)
            {
                eggsLeft--;
                delay = NEXT_EGG;
                Brood.create(actors, BossPart.get(actors).getKind(actor, EGG), (double) x + EGG_X, y, false);
                BroodColours.get(actors).setPlace(BroodColours.EGG, x + EGG_X, y);
            }
        }
        if (startY <= HIGH_Y)
        {
            step = BACK;
        }
    }

    /**
     * The attack {@link #GROUND}.
     * 
     * @param actors The actors of the play.
     * @param id The boss.
     * @param actor Its trait.
     * @param heroX The {@code heroX} of the hero.
     * @param startY The y at the start of the step.
     */
    private void groundAttack(Actors actors, long id, Actor actor, int heroX, int startY)
    {
        switch (step)
        {
            case ENTER ->
            {
                wantedPose = POSE_FLYING;
                hittable = true;
                hurts = true;
                goal(GROUND_Y, MEDIUM, GROUND_DISTANCE);
                step = MOVE;
            }
            case MOVE -> wait(heroX);
            case WAIT_STEP ->
            {
                delay--;
                if (delay < 0)
                {
                    speed = 0;
                    step = FALL;
                }
            }
            case FALL -> fall(actors, id, startY);
            default -> groundEnd(actors, actor, heroX);
        }
    }

    /**
     * The end of the attack {@link #GROUND}: lying, the lift, up to the trunk, the death.
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param heroX The {@code heroX} of the hero.
     */
    private void groundEnd(Actors actors, Actor actor, int heroX)
    {
        switch (step)
        {
            case LIE -> lie(actors, actor);
            case LIFT -> lift(actors, heroX);
            case UP ->
            {
                if (arrived(heroX, false))
                {
                    go(TRUNK, ENTER);
                }
            }
            default -> die(actors, actor);
        }
    }

    /**
     * The fall: x + 2, y + 5; the landing in the step that begins at y 1032.
     * 
     * @param actors The actors of the play.
     * @param id The boss.
     * @param startY The y at the start of the step.
     */
    private void fall(Actors actors, long id, int startY)
    {
        x += BACK_X;
        y += FALL_Y;
        if (startY >= LANDED_Y)
        {
            actors.soundAlways(id, SOUND_LAND);
            wantedPose = POSE_LYING;
            hittable = false;
            open = true;
            delay = LYING;
            step = LIE;
        }
    }

    /**
     * Lying on the ground: a flutterer at the delays 256 and 128, the lift after 356 steps.
     * 
     * @param actors The actors of the play.
     * @param actor The trait of the boss.
     */
    private void lie(Actors actors, Actor actor)
    {
        if (delay == LYING || delay == SECOND_FLUTTERER)
        {
            Brood.create(actors, BossPart.get(actors).getKind(actor, FLUTTERER), (double) x + FLUTTERER_X, y, false);
            BroodColours.get(actors).setPlace(BroodColours.FLUTTERER, x + FLUTTERER_X, y);
        }
        delay--;
        if (delay == LYING_END)
        {
            wantedPose = POSE_FLYING;
            hittable = true;
            hurts = false;
            goal(LIFT_Y, LIFT_SPEED, EGGS_DISTANCE);
            stood = false;
            hits = LIFT_HITS;
            step = LIFT;
        }
    }

    /**
     * The lift: the death when the hit points are 0 or less; else up to 944, then an egg attack, or on to the trunk.
     * 
     * @param actors The actors of the play.
     * @param heroX The {@code heroX} of the hero.
     */
    private void lift(Actors actors, int heroX)
    {
        if (hitPoints <= 0)
        {
            startDeath(actors);
            return;
        }
        final boolean standing = platformId != World.NO_OBJECT
                                 && actors.exists(platformId)
                                 && actors.get(platformId).getContacts().isStoodOn();
        if (standing)
        {
            stood = true;
        }
        if (arrived(heroX, false))
        {
            speed = 0;
            if (!standing)
            {
                leave(actors);
            }
        }
    }

    /**
     * Leave the ground once lifted and the hero off: the platform closes; an egg attack if he stood on it, else one by
     * chance, else up to the trunk.
     * 
     * @param actors The actors of the play.
     */
    private void leave(Actors actors)
    {
        open = false;
        if (stood || actors.getRandom().nextBoolean())
        {
            go(EGGS, ENTER);
        }
        else
        {
            goal(HIGH_Y, FAST, 0);
            step = UP;
        }
    }

    /**
     * Start the death: no platform, no hit, sinking to y 2000, the victory ({@code happyRequest} 200).
     * 
     * @param actors The actors of the play.
     */
    private void startDeath(Actors actors)
    {
        open = false;
        hurts = false;
        hittable = false;
        goal(DEATH_Y, SLOW, TRUNK_DISTANCE);
        delay = DEATH_DELAY;
        for (int k = 0; k < SEGMENTS; k++)
        {
            if (segmentIds[k] != World.NO_OBJECT && actors.exists(segmentIds[k]))
            {
                actors.erase(segmentIds[k]);
            }
            segmentIds[k] = World.NO_OBJECT;
        }
        alive = 0;
        BossPart.get(actors).win(HAPPY);
        go(GROUND, DEATH);
    }

    /**
     * The death: it sinks, an explosion every 4 steps for 139 steps, then every 32 steps.
     * 
     * @param actors The actors of the play.
     * @param actor The trait of the boss.
     */
    private void die(Actors actors, Actor actor)
    {
        delay--;
        final boolean fast = delay > DEATH_FAST && delay % DEATH_FAST_PERIOD == 0;
        final boolean slow = delay <= DEATH_FAST && delay % DEATH_SLOW_PERIOD == 0;
        if (fast || slow)
        {
            final BossRandom random = BossRandom.get(actors);
            final int first = random.next();
            final boolean big = (first & 1) != 0;
            int shiftX = first & EXPLOSION_SHIFT_X;
            if (shiftX >= EXPLOSION_LIMIT)
            {
                shiftX &= EXPLOSION_SHIFT_SMALL;
            }
            final int shiftY = random.next() & EXPLOSION_SHIFT_Y;
            final int explosionX = x + EXPLOSION_X + shiftX;
            final int explosionY = y + EXPLOSION_Y + shiftY;
            final long explosion = Brood.create(actors,
                                                BossPart.get(actors).getKind(actor, EXPLOSION),
                                                explosionX,
                                                explosionY,
                                                true);
            if (explosion != World.NO_OBJECT)
            {
                RisingExplosion.setSize(actors.get(explosion), big);
                actors.sound(explosion, SOUND_LAND);
            }
            BroodColours.get(actors).setPlace(BroodColours.EXPLOSION, explosionX, explosionY);
        }
    }

    /**
     * The hit test (point 4), only while no earthquake runs.
     * 
     * @param actors The actors of the play.
     * @param id The boss.
     * @param actor Its trait.
     */
    private void hitTest(Actors actors, long id, Actor actor)
    {
        if (quake != 0)
        {
            return;
        }
        flash = false;
        if (hittable && actor.getContacts().isGotHit())
        {
            actors.soundAlways(id, SOUND_HIT);
            quake = EARTHQUAKE;
            BossPart.get(actors).shake();
            flash = true;
            hitPoints -= actor.getContacts().getStrength();
            BossPart.get(actors).keep(hitPoints);
            hits--;
            if (hits <= 0)
            {
                open = false;
            }
            if (hitPoints <= 0 && !dieAtEnd)
            {
                startDeath(actors);
            }
        }
    }

    /**
     * The sway (point 5): each axis 1 unit per step towards a random goal, a new goal once reached.
     * 
     * @param actors The actors of the play.
     */
    private void sway(Actors actors)
    {
        while (swayX == swayGoalX)
        {
            swayGoalX = actors.getRandom().nextInt(SWAY_X) - SWAY_X / 2;
        }
        while (swayY == swayGoalY)
        {
            swayGoalY = actors.getRandom().nextInt(SWAY_Y) - SWAY_Y / 2;
        }
        swayX += Integer.signum(swayGoalX - swayX);
        swayY += Integer.signum(swayGoalY - swayY);
    }

    /**
     * Show the pose wanted: an earthquake when lying comes or goes.
     * 
     * @param actors The actors of the play.
     */
    private void changePose(Actors actors)
    {
        if (wantedPose != shown)
        {
            if (wantedPose == POSE_LYING || shown == POSE_LYING)
            {
                quake = EARTHQUAKE;
                BossPart.get(actors).shake();
            }
            shown = wantedPose;
        }
    }

    /**
     * Give the move and the shift to the chain (point 6): the boxes follow by themselves, the segments are placed with
     * their swing, and get the bits of the boss part.
     * 
     * @param actors The actors of the play.
     */
    private void driveChain(Actors actors)
    {
        if (platformId != World.NO_OBJECT && actors.exists(platformId))
        {
            actors.get(platformId).setBits(open ? Actor.WALKABLE : 0);
        }
        if (hitBox != World.NO_OBJECT && actors.exists(hitBox))
        {
            actors.get(hitBox).setBits(hurts ? Actor.CHECKING | Actor.DAMAGING : 0);
        }
        final BossPart part = BossPart.get(actors);
        for (int k = 0; k < alive; k++)
        {
            final long segment = segmentIds[k];
            if (segment != World.NO_OBJECT && actors.exists(segment))
            {
                angles[k] += SWING_STEP;
                final int segmentX = x + SEGMENT_X + swing(angles[k], SEGMENT_SHIFTS[k]) + getShiftX();
                final int segmentY = y + SEGMENT_Y + SEGMENT_SPACE * k + getShiftY();
                actors.getTransformable(segment).setPosition(Scale.toMeters(segmentX), part.toMetersY(segmentY));
                actors.get(segment).setFlashSteps(trunkFlash);
            }
        }
    }

    /**
     * Start an attack with hit points, for the tests of the attacks.
     * 
     * @param nextAttack The attack: {@link #TRUNK}, {@link #EGGS} or {@link #GROUND}.
     * @param points The hit points.
     */
    void begin(int nextAttack, int points)
    {
        go(nextAttack, ENTER);
        hitPoints = points;
    }

    /**
     * Tell if the boss is dying.
     * 
     * @return {@code true} from its death on.
     */
    public boolean isDying()
    {
        return attack == GROUND && step == DEATH;
    }

    /**
     * Get the attack.
     * 
     * @return {@link #TRUNK}, {@link #EGGS} or {@link #GROUND}.
     */
    public int getAttack()
    {
        return attack;
    }

    /**
     * Get the step of the attack.
     * 
     * @return The step, from 0, {@link #DEATH} in the death.
     */
    public int getStep()
    {
        return step;
    }

    /**
     * Get the phase: attack x 8 + step (15312-15315).
     * 
     * @return The phase.
     */
    public int getPhase()
    {
        return attack * (DEATH + 1) + step;
    }

    /**
     * Get the steps spent in the step of the attack.
     * 
     * @return The steps, 0 in the step it changed.
     */
    public int getStepSteps()
    {
        return stepSteps;
    }

    /**
     * Get the hit points.
     * 
     * @return The hit points, below 0 possible.
     */
    public int getHitPoints()
    {
        return hitPoints;
    }

    /**
     * Get the place.
     * 
     * @return The left of the hit box, pixels.
     */
    public int getX()
    {
        return x;
    }

    /**
     * Get the place.
     * 
     * @return The top of the hit box, pixels downwards.
     */
    public int getY()
    {
        return y;
    }

    /**
     * Get the pose shown.
     * 
     * @return {@link #POSE_FLYING}, {@link #POSE_TRUNK} or {@link #POSE_LYING}.
     */
    public int getShownPose()
    {
        return shown;
    }

    /**
     * Get the earthquake counter.
     * 
     * @return The steps left, 0 for none.
     */
    public int getEarthquake()
    {
        return quake;
    }

    /**
     * Tell if the platform can be stood on.
     * 
     * @return {@code true} if open.
     */
    public boolean isOpen()
    {
        return open;
    }

    /**
     * Tell if the hit box hurts.
     * 
     * @return {@code true} if it hurts.
     */
    public boolean isHurting()
    {
        return hurts;
    }

    /**
     * Tell if the boss can be hit.
     * 
     * @return {@code true} if it can.
     */
    public boolean isHittable()
    {
        return hittable;
    }

    /**
     * Get the segments of the trunk alive.
     * 
     * @return The count.
     */
    public int getSegments()
    {
        return alive;
    }

    /**
     * Get the platform.
     * 
     * @return The object, {@link World#NO_OBJECT} for none.
     */
    public long getPlatform()
    {
        return platformId;
    }

    @Override
    public int getPicture()
    {
        final int[] current = pictures[shown];
        if (current == null || current.length == 0)
        {
            return NO_PICTURE;
        }
        return current[getWings() % current.length];
    }

    /**
     * Get the picture of the wings shown: they change each second step, except lying.
     * 
     * @return 0 or 1.
     */
    public int getWings()
    {
        return shown == POSE_LYING ? 0 : wings / WING_STEPS % WING_STEPS;
    }

    @Override
    public int getShiftX()
    {
        return swayX >> SWAY_SHIFT;
    }

    @Override
    public int getShiftY()
    {
        return swayY >> SWAY_SHIFT;
    }

    /**
     * Tell if the flash palette is shown: the earthquake of a hit, its odd steps.
     * 
     * @return {@code true} if shown.
     */
    public boolean isFlashing()
    {
        return flash && (quake & 1) != 0;
    }

    @Override
    public void getColours(int[] colours)
    {
        if (isFlashing())
        {
            colourSet.getFlash(colours);
        }
        else
        {
            colourSet.get(hitPoints, wrongColours, colours);
        }
    }
}
