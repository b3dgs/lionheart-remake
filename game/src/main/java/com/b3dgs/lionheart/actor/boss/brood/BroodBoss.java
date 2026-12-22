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

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.boss.BossBody;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 45: the boss of the swamp, a flying creature that lays eggs (docs/reference/specs/bosses.md, "Boss 1", "Body of
 * boss 1", "Objects of boss 1", "Death of boss 1"). Its body is a picture of tiles ({@link BossBody}); the object
 * carries the hit box of 16 x 10 at its place and shows the first part of its animation, the picture of object 2 of
 * the set, a piece of the body that fills the gap under the horn of the flying pose; in the trunk pose it shows the
 * second part, object 3, an empty picture, so the hole between the left arms stays open (owner's recording of 1_e:
 * open in the front pose, frames 180 and 210; the piece under the horn in flight and in the death, frames 616, 1424,
 * 1480, 2470). It runs three attacks in a loop, each a list of steps:
 * <ol>
 * <li>{@link #TRUNK}: it rises to y 920, puts out a trunk of five segments that hurt, then flies up to 760;</li>
 * <li>{@link #EGGS}: right of the hero at y 940, it dives to the left in 90 steps laying four eggs, then comes back to
 * the hero;</li>
 * <li>{@link #GROUND}: it falls on the ground left of the hero, lies there 356 steps sending two flutterers, the hero
 * may stand on its back, then lifts to 944 and flies again.</li>
 * </ol>
 * Its hit points are those of its type file (59), or those kept from the last try when they are 0 or more: beaten, it
 * keeps 0, never the negative count that reads as none kept, and dies at the end of its next ground attack. A hit, seen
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
    /**
     * Part of the animation shown by the object: the picture of object 2 of the set, a piece of the body (the part 1,
     * object 3, has no piece, objects.tsv).
     */
    public static final int BODY_PIECE = 0;
    /** Part of the animation shown by the object in the trunk pose: the picture of object 3 of the set, empty. */
    public static final int NO_PIECE = 1;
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
    static final int WAIT_STEPS = 20;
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
    /** Flag 1: the earthquake comes from a hit, flash. */
    private boolean flash;
    /** Earthquake counter. */
    private int quake;
    /** Can be hit. */
    private boolean hittable;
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
    /** The trunk. */
    private final BroodTrunk trunkPart = new BroodTrunk();
    /** The sway. */
    private final BroodSway sway = new BroodSway();
    /** The pose. */
    private final BroodPose pose = new BroodPose();
    /** The platform and the hit box. */
    private final BroodBoxes boxes = new BroodBoxes();
    /** The death. */
    private final BroodDeath deathPart = new BroodDeath();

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
        part.setBoss(id);
        colourSet = BroodColours.get(actors);
        pose.load(actor.getKind());
        showPiece(actor);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!ready)
        {
            boxes.create(actors, id, actor, x, y);
            ready = true;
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
            sway.step(actors);
        }
        changePose(actors, actor);
        pose.advance();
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
            pose.want(POSE_TRUNK);
            hittable = false;
            goal(TRUNK_Y, SLOW, TRUNK_DISTANCE);
            step = MOVE;
        }
        else if (step == MOVE)
        {
            if (arrived(heroX, false))
            {
                trunkPart.start();
                step = WAIT_STEP;
            }
        }
        else if (step == WAIT_STEP)
        {
            if (trunkPart.step(actors, actor, x, y))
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
            case ENTER -> enter(EGGS_Y, EGGS_DISTANCE);
            case MOVE -> wait(heroX);
            case WAIT_STEP -> startDive();
            case DIVE -> dive(actors, actor, startY);
            default ->
            {
                final boolean back = x >= heroX;
                x += BACK_X;
                goIf(back, GROUND);
            }
        }
    }

    /**
     * Enter an attack of the flying boss: it can be hit, it moves to its goal.
     * 
     * @param goalY The goal in y.
     * @param goalDistance The distance to the hero in x.
     */
    private void enter(int goalY, int goalDistance)
    {
        pose.want(POSE_FLYING);
        hittable = true;
        goal(goalY, MEDIUM, goalDistance);
        step = MOVE;
    }

    /**
     * Go to the step 0 of an attack if a condition is met.
     * 
     * @param condition The condition.
     * @param nextAttack The attack.
     */
    private void goIf(boolean condition, int nextAttack)
    {
        if (condition)
        {
            go(nextAttack, ENTER);
        }
    }

    /**
     * Wait before the dive, then start it.
     */
    private void startDive()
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
                enter(GROUND_Y, GROUND_DISTANCE);
                boxes.setHurts(true);
            }
            case MOVE -> wait(heroX);
            case WAIT_STEP -> waitFall();
            case FALL -> fall(actors, id, startY);
            default -> groundEnd(actors, actor, heroX);
        }
    }

    /**
     * Wait before the fall, then start it.
     */
    private void waitFall()
    {
        delay--;
        if (delay < 0)
        {
            speed = 0;
            step = FALL;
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
            case UP -> goIf(arrived(heroX, false), TRUNK);
            default -> deathPart.step(actors, actor, x, y);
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
            pose.want(POSE_LYING);
            hittable = false;
            boxes.setOpen(true);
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
            pose.want(POSE_FLYING);
            hittable = true;
            boxes.setHurts(false);
            goal(LIFT_Y, LIFT_SPEED, EGGS_DISTANCE);
            boxes.startLift();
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
        final boolean standing = boxes.checkStanding(actors);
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
        boxes.setOpen(false);
        if (boxes.hasStood() || actors.getRandom().nextBoolean())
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
        boxes.setOpen(false);
        boxes.setHurts(false);
        hittable = false;
        goal(DEATH_Y, SLOW, TRUNK_DISTANCE);
        deathPart.start();
        trunkPart.clear(actors);
        BossPart.get(actors).win(HAPPY);
        go(GROUND, DEATH);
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
            BossPart.get(actors).keep(Math.max(0, hitPoints));
            boxes.hit();
            if (hitPoints <= 0 && !dieAtEnd)
            {
                startDeath(actors);
            }
        }
    }

    /**
     * Show the pose wanted: an earthquake when lying comes or goes.
     * 
     * @param actors The actors of the play.
     * @param actor The actor of the boss.
     */
    private void changePose(Actors actors, Actor actor)
    {
        final int before = pose.getShown();
        if (pose.change())
        {
            quake = EARTHQUAKE;
            BossPart.get(actors).shake();
        }
        if (pose.getShown() != before)
        {
            showPiece(actor);
        }
    }

    /**
     * Show the part of the animation of the pose shown: no piece in the trunk pose, the piece of the body otherwise.
     * 
     * @param actor The actor of the boss.
     */
    private void showPiece(Actor actor)
    {
        actor.getAnimation().start(Chunks.MOVE, pose.getShown() == POSE_TRUNK ? NO_PIECE : BODY_PIECE);
    }

    /**
     * Give the move and the shift to the chain (point 6): the boxes follow by themselves, the segments are placed with
     * their swing, and get the bits of the boss part.
     * 
     * @param actors The actors of the play.
     */
    private void driveChain(Actors actors)
    {
        boxes.drive(actors);
        trunkPart.place(actors, x, y, getShiftX(), getShiftY());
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
        return pose.getShown();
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
        return boxes.isOpen();
    }

    /**
     * Tell if the hit box hurts.
     * 
     * @return {@code true} if it hurts.
     */
    public boolean isHurting()
    {
        return boxes.isHurting();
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
        return trunkPart.getAlive();
    }

    /**
     * Get the platform.
     * 
     * @return The object, {@link World#NO_OBJECT} for none.
     */
    public long getPlatform()
    {
        return boxes.getPlatform();
    }

    @Override
    public int getPicture()
    {
        return pose.getPicture();
    }

    /**
     * Get the picture of the wings shown: they change each second step, except lying.
     * 
     * @return 0 or 1.
     */
    public int getWings()
    {
        return pose.getWings();
    }

    @Override
    public int getShiftX()
    {
        return sway.getShiftX();
    }

    @Override
    public int getShiftY()
    {
        return sway.getShiftY();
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
        else if (wrongColours)
        {
            colourSet.getWrong(hitPoints, colours);
        }
        else
        {
            colourSet.get(hitPoints, colours);
        }
    }
}
