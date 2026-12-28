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
 * Type 45: the boss of the swamp, a flying creature that lays eggs (docs/reference/specs/bosses.md, "Boss 1", "Body
 * of boss 1", "Objects of boss 1", "Death of boss 1"). Its body is a picture of tiles ({@link BossBody}); the object
 * carries the hit box of 16 x 10 at its place, the knob under the horn that the hero strikes, and shows it blinking
 * (owner: it flickers in the original): the first part of its animation, the picture of object 2 of the set, every
 * second step in the flying pose and every step in the lying one (owner, 2026-12-28), and the second part, object 3,
 * an empty picture, in the steps between and in the whole trunk pose, where the hole between the left arms stays open
 * (owner's recording of 1_e: open in the front pose, frames 180 and 210; the knob in flight and in the death, frames
 * 616, 1424, 1480, 2470, all even). It runs three attacks in a loop, each a list of steps:
 * <ol>
 * <li>{@link #TRUNK}: it rises to y 920, puts out a trunk of five segments that hurt, then flies up to 760;</li>
 * <li>{@link #EGGS}: right of the hero at y 940, it dives to the left in 90 steps laying four eggs, then comes back to
 * the hero;</li>
 * <li>{@link #GROUND}: it falls on the ground left of the hero, lies there 356 steps sending two flutterers, the hero
 * may stand on its back, then lifts to 944 and flies again.</li>
 * </ol>
 * Its hit points are those of its type file (59), or those kept from the last try when they are 0 or more. Each hit
 * keeps the count left, a negative one too (bosses.md, "The hero dies"): a death of the hero between the fatal hit and
 * the death of the boss gives it its 59 points back, unless the count was exactly 0, with which it comes back and dies
 * at the end of its first ground attack. A hit, seen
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
     * Part of the animation shown by the object: the picture of object 2 of the set, the knob (the part 1, object 3,
     * has none, objects.tsv).
     */
    public static final int BODY_PIECE = 0;
    /** Part of the animation shown by the object without its knob: the picture of object 3 of the set, empty. */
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
    /** Hit points when its type file gives none (bosses.md, "Boss 1, fields of the object"). */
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
    /** Wait before a dive or a fall, steps + 1. */
    static final int WAIT_STEPS = 20;
    /** Hit points, they may go below 0. */
    private int hitPoints;
    /** Flag 1: the earthquake comes from a hit, flash. */
    private boolean flash;
    /** Earthquake counter. */
    private int quake;
    /** The knob is shown in this step of the flying pose. */
    private boolean knob;
    /** Its objects are created. */
    private boolean ready;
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
    /** The attacks and the moves. */
    private final BroodAttacks attacks = new BroodAttacks(trunkPart, pose, boxes);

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
        attacks.place(place[0], place[1]);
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
        blink(actor);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!ready)
        {
            boxes.create(actors, id, actor, attacks.getX(), attacks.getY());
            ready = true;
        }
        if (quake > 0)
        {
            quake--;
        }
        final int startX = attacks.getX();
        final int startY = attacks.getY();
        final int heroX = Brood.heroX(actors, id, startX);
        attacks.move(heroX);
        attacks.run(actors, id, actor, heroX, startY, hitPoints);
        final boolean lying = attacks.getAttack() == GROUND && attacks.getStep() == LIE;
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
        actor.setBits(attacks.isHittable() ? Actor.CHECKING | Actor.HITABLE : 0);
        actor.setMotion(Scale.toMeters((double) attacks.getX() - startX),
                        -Scale.toMeters((double) attacks.getY() - startY));
        actor.setOffset(Scale.toMeters(getShiftX()), -Scale.toMeters(getShiftY()));
        driveChain(actors);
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
        if (attacks.isHittable() && actor.getContacts().isGotHit())
        {
            actors.soundAlways(id, SOUND_HIT);
            quake = EARTHQUAKE;
            BossPart.get(actors).shake();
            flash = true;
            hitPoints -= actor.getContacts().getStrength();
            BossPart.get(actors).keep(hitPoints);
            boxes.hit();
            if (hitPoints <= 0 && !dieAtEnd)
            {
                attacks.startDeath(actors);
            }
        }
    }

    /**
     * Show the pose wanted: an earthquake when lying comes or goes, and the knob in its turn.
     * 
     * @param actors The actors of the play.
     * @param actor The actor of the boss.
     */
    private void changePose(Actors actors, Actor actor)
    {
        if (pose.change())
        {
            quake = EARTHQUAKE;
            BossPart.get(actors).shake();
        }
        blink(actor);
    }

    /**
     * Show the knob every second step in the flying pose, always in the lying one, never in the trunk pose.
     * 
     * @param actor The actor of the boss.
     */
    private void blink(Actor actor)
    {
        knob = !knob;
        final int shown = pose.getShown();
        final boolean drawn = shown == POSE_LYING || knob && shown == POSE_FLYING;
        actor.getAnimation().start(Chunks.MOVE, drawn ? BODY_PIECE : NO_PIECE);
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
        trunkPart.place(actors, attacks.getX(), attacks.getY(), getShiftX(), getShiftY());
    }

    /**
     * Start an attack with hit points, for the tests of the attacks.
     * 
     * @param nextAttack The attack: {@link #TRUNK}, {@link #EGGS} or {@link #GROUND}.
     * @param points The hit points.
     */
    void begin(int nextAttack, int points)
    {
        attacks.go(nextAttack, ENTER);
        hitPoints = points;
    }

    /**
     * Tell if the boss is dying.
     * 
     * @return {@code true} from its death on.
     */
    public boolean isDying()
    {
        return attacks.isDying();
    }

    /**
     * Get the attack.
     * 
     * @return {@link #TRUNK}, {@link #EGGS} or {@link #GROUND}.
     */
    public int getAttack()
    {
        return attacks.getAttack();
    }

    /**
     * Get the step of the attack.
     * 
     * @return The step, from 0, {@link #DEATH} in the death.
     */
    public int getStep()
    {
        return attacks.getStep();
    }

    /**
     * Get the phase: attack x 8 + step (bosses.md, "Boss 1, fields of the object").
     * 
     * @return The phase.
     */
    public int getPhase()
    {
        return getAttack() * (DEATH + 1) + getStep();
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
    int getX()
    {
        return attacks.getX();
    }

    /**
     * Get the place.
     * 
     * @return The top of the hit box, pixels downwards.
     */
    int getY()
    {
        return attacks.getY();
    }

    /**
     * Get the pose shown.
     * 
     * @return {@link #POSE_FLYING}, {@link #POSE_TRUNK} or {@link #POSE_LYING}.
     */
    int getShownPose()
    {
        return pose.getShown();
    }

    /**
     * Get the earthquake counter.
     * 
     * @return The steps left, 0 for none.
     */
    int getEarthquake()
    {
        return quake;
    }

    /**
     * Tell if the platform can be stood on.
     * 
     * @return {@code true} if open.
     */
    boolean isOpen()
    {
        return boxes.isOpen();
    }

    /**
     * Tell if the hit box hurts.
     * 
     * @return {@code true} if it hurts.
     */
    boolean isHurting()
    {
        return boxes.isHurting();
    }

    /**
     * Tell if the boss can be hit.
     * 
     * @return {@code true} if it can.
     */
    boolean isHittable()
    {
        return attacks.isHittable();
    }

    /**
     * Get the segments of the trunk alive.
     * 
     * @return The count.
     */
    int getSegments()
    {
        return trunkPart.getAlive();
    }

    /**
     * Get the platform.
     * 
     * @return The object, {@link World#NO_OBJECT} for none.
     */
    long getPlatform()
    {
        return boxes.getPlatform();
    }

    @Override
    public int getPicture()
    {
        return pose.getPicture();
    }

    /**
     * Get the horizontal move of the figure in this step, added to the drawn place of the boss and of its parts.
     * 
     * @return The move, pixels.
     */
    int getShiftX()
    {
        return sway.getShiftX();
    }

    /**
     * Get the vertical move of the figure in this step, added to the drawn place of the boss and of its parts.
     * 
     * @return The move, pixels downwards.
     */
    int getShiftY()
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
