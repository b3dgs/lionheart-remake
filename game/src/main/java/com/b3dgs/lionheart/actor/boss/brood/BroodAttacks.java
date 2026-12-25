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

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.BossPart;

/**
 * The three attacks of boss 1 and the moves they give it (docs/reference/specs/bosses.md, "Boss 1", "Death of boss 1"):
 * the trunk, the eggs and the stay on the ground, each a list of steps, up to its death.
 */
final class BroodAttacks
{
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
    /** Egg right of the boss, pixels (bosses.md, "Start of the fight of boss 1"). */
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
    /** Can be hit. */
    private boolean hittable;
    /** Move of this step, y, to know if it arrived. */
    private boolean movedY;
    /** The trunk. */
    private final BroodTrunk trunkPart;
    /** The pose. */
    private final BroodPose pose;
    /** The platform and the hit box. */
    private final BroodBoxes boxes;
    /** The death. */
    private final BroodDeath deathPart;

    /**
     * Create the attacks.
     * 
     * @param trunkPart The trunk.
     * @param pose The pose.
     * @param boxes The platform and the hit box.
     */
    BroodAttacks(BroodTrunk trunkPart, BroodPose pose, BroodBoxes boxes)
    {
        super();

        this.trunkPart = trunkPart;
        this.pose = pose;
        this.boxes = boxes;
        deathPart = new BroodDeath();
    }

    /**
     * Put the boss at its place, before its first step.
     * 
     * @param startX The left of the hit box, pixels.
     * @param startY Its top, pixels downwards.
     */
    void place(int startX, int startY)
    {
        x = startX;
        y = startY;
    }

    /**
     * Move towards the goal (point 2): x 1 pixel towards the hero less the distance, y by the speed towards its goal.
     * 
     * @param heroX The {@code heroX} of the hero, pixels.
     */
    void move(int heroX)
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
     * @param hitPoints The hit points of the boss.
     */
    void run(Actors actors, long id, Actor actor, int heroX, int startY, int hitPoints)
    {
        switch (attack)
        {
            case BroodBoss.TRUNK -> trunkAttack(actors, actor, heroX);
            case BroodBoss.EGGS -> eggsAttack(actors, actor, heroX, startY);
            default -> groundAttack(actors, id, actor, heroX, startY, hitPoints);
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
    void go(int nextAttack, int nextStep)
    {
        attack = nextAttack;
        step = nextStep;
    }

    /**
     * The attack {@link BroodBoss#TRUNK}.
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param heroX The {@code heroX} of the hero.
     */
    private void trunkAttack(Actors actors, Actor actor, int heroX)
    {
        if (step == BroodBoss.ENTER)
        {
            pose.want(BroodBoss.POSE_TRUNK);
            hittable = false;
            goal(TRUNK_Y, SLOW, TRUNK_DISTANCE);
            step = BroodBoss.MOVE;
        }
        else if (step == BroodBoss.MOVE)
        {
            if (arrived(heroX, false))
            {
                trunkPart.start();
                step = BroodBoss.WAIT_STEP;
            }
        }
        else if (step == BroodBoss.WAIT_STEP)
        {
            if (trunkPart.step(actors, actor, x, y))
            {
                goal(HIGH_Y, FAST, distance);
                step = BroodBoss.TRUNK_UP;
            }
        }
        else if (arrived(heroX, false))
        {
            go(BroodBoss.EGGS, BroodBoss.ENTER);
        }
    }

    /**
     * The attack {@link BroodBoss#EGGS}.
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
            case BroodBoss.ENTER -> enter(EGGS_Y, EGGS_DISTANCE);
            case BroodBoss.MOVE -> wait(heroX);
            case BroodBoss.WAIT_STEP -> startDive();
            case BroodBoss.DIVE -> dive(actors, actor, startY);
            default ->
            {
                final boolean back = x >= heroX;
                x += BACK_X;
                goIf(back, BroodBoss.GROUND);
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
        pose.want(BroodBoss.POSE_FLYING);
        hittable = true;
        goal(goalY, MEDIUM, goalDistance);
        step = BroodBoss.MOVE;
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
            go(nextAttack, BroodBoss.ENTER);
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
            step = BroodBoss.DIVE;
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
            delay = BroodBoss.WAIT_STEPS;
            step = BroodBoss.WAIT_STEP;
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
                Brood.create(actors, BossPart.get(actors).getKind(actor, BroodBoss.EGG), (double) x + EGG_X, y, false);
                BroodColours.get(actors).setPlace(BroodColours.EGG, x + EGG_X, y);
            }
        }
        if (startY <= HIGH_Y)
        {
            step = BroodBoss.BACK;
        }
    }

    /**
     * The attack {@link BroodBoss#GROUND}.
     * 
     * @param actors The actors of the play.
     * @param id The boss.
     * @param actor Its trait.
     * @param heroX The {@code heroX} of the hero.
     * @param startY The y at the start of the step.
     * @param hitPoints The hit points of the boss.
     */
    private void groundAttack(Actors actors, long id, Actor actor, int heroX, int startY, int hitPoints)
    {
        switch (step)
        {
            case BroodBoss.ENTER ->
            {
                enter(GROUND_Y, GROUND_DISTANCE);
                boxes.setHurts(true);
            }
            case BroodBoss.MOVE -> wait(heroX);
            case BroodBoss.WAIT_STEP -> waitFall();
            case BroodBoss.FALL -> fall(actors, id, startY);
            default -> groundEnd(actors, actor, heroX, hitPoints);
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
            step = BroodBoss.FALL;
        }
    }

    /**
     * The end of the attack {@link BroodBoss#GROUND}: lying, the lift, up to the trunk, the death.
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param heroX The {@code heroX} of the hero.
     * @param hitPoints The hit points of the boss.
     */
    private void groundEnd(Actors actors, Actor actor, int heroX, int hitPoints)
    {
        switch (step)
        {
            case BroodBoss.LIE -> lie(actors, actor);
            case BroodBoss.LIFT -> lift(actors, heroX, hitPoints);
            case BroodBoss.UP -> goIf(arrived(heroX, false), BroodBoss.TRUNK);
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
            actors.soundAlways(id, BroodBoss.SOUND_LAND);
            pose.want(BroodBoss.POSE_LYING);
            hittable = false;
            boxes.setOpen(true);
            delay = LYING;
            step = BroodBoss.LIE;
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
            final ActorKind kind = BossPart.get(actors).getKind(actor, BroodBoss.FLUTTERER);
            Brood.create(actors, kind, (double) x + FLUTTERER_X, y, false);
            BroodColours.get(actors).setPlace(BroodColours.FLUTTERER, x + FLUTTERER_X, y);
        }
        delay--;
        if (delay == LYING_END)
        {
            pose.want(BroodBoss.POSE_FLYING);
            hittable = true;
            boxes.setHurts(false);
            goal(LIFT_Y, LIFT_SPEED, EGGS_DISTANCE);
            boxes.startLift();
            step = BroodBoss.LIFT;
        }
    }

    /**
     * The lift: the death when the hit points are 0 or less; else up to 944, then an egg attack, or on to the trunk.
     * 
     * @param actors The actors of the play.
     * @param heroX The {@code heroX} of the hero.
     * @param hitPoints The hit points of the boss.
     */
    private void lift(Actors actors, int heroX, int hitPoints)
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
            go(BroodBoss.EGGS, BroodBoss.ENTER);
        }
        else
        {
            goal(HIGH_Y, FAST, 0);
            step = BroodBoss.UP;
        }
    }

    /**
     * Start the death: no platform, no hit, sinking to y 2000, the victory ({@code happyRequest} 200).
     * 
     * @param actors The actors of the play.
     */
    void startDeath(Actors actors)
    {
        boxes.setOpen(false);
        boxes.setHurts(false);
        hittable = false;
        goal(DEATH_Y, SLOW, TRUNK_DISTANCE);
        deathPart.start();
        trunkPart.clear(actors);
        BossPart.get(actors).win(BroodBoss.HAPPY);
        go(BroodBoss.GROUND, BroodBoss.DEATH);
    }

    /**
     * Get the attack.
     * 
     * @return {@link BroodBoss#TRUNK}, {@link BroodBoss#EGGS} or {@link BroodBoss#GROUND}.
     */
    int getAttack()
    {
        return attack;
    }

    /**
     * Get the step of the attack.
     * 
     * @return The step, from 0, {@link BroodBoss#DEATH} in the death.
     */
    int getStep()
    {
        return step;
    }

    /**
     * Get the place.
     * 
     * @return The left of the hit box, pixels.
     */
    int getX()
    {
        return x;
    }

    /**
     * Get the place.
     * 
     * @return The top of the hit box, pixels downwards.
     */
    int getY()
    {
        return y;
    }

    /**
     * Tell if the boss can be hit.
     * 
     * @return {@code true} if it can.
     */
    boolean isHittable()
    {
        return hittable;
    }

    /**
     * Tell if the boss is dying.
     * 
     * @return {@code true} from its death on.
     */
    boolean isDying()
    {
        return attack == BroodBoss.GROUND && step == BroodBoss.DEATH;
    }
}
