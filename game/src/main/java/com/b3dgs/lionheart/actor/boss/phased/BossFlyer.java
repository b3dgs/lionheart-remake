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
package com.b3dgs.lionheart.actor.boss.phased;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;

/**
 * Type 78: the flyer of the first phase of the last fight, created by the boss at 208, 28 (docs/reference/specs/
 * bosses.md, "Boss 7: before the demon", "Flyer"). Its hit points are those of its type file (120). It arrives in the
 * back, waits, slides from place to place, comes to the front, stands, screams, attacks the hero in a straight line,
 * goes back, and again. In the front it hurts and can be hit; its damage throws the hero upwards only
 * ({@link Actor#DAMAGING_ONLY}). A hit: effect 7, then the flash of 9 steps and the fall of the hurt, or the death by
 * an explosion, which ends the rise of the lava.
 * 
 * <p>
 * Its animations: {@code move} in the back (the little pictures, objects 12 and 13, as the slide), {@code slid} the
 * slide, {@code jump} the come (it grows), its second part the way back, {@code star} standing in the front (the big
 * pictures, objects 16 and 17), {@code warn} the scream, {@code atck} the attack, {@code gehi} the hurt; the first part
 * faces right, the second left (docs/game.md, "World 7, 7-2 and boss 7"). The owner's playtest of
 * 2026-12-20 saw it big in the back: the little pictures are those of the back, the big ones those of the front. It is
 * drawn with the sway table, up and down by 2 pixels in 32 steps ({@link #getSway()}), in all its modes (bosses.md,
 * "Constants and tables").
 */
public final class BossFlyer implements ActorBehaviour
{
    /** Mode 0: arrives, down to the line of the back. */
    static final int ARRIVE = 0;
    /** Mode 1: slides to its place. */
    static final int SLIDE = 1;
    /** Mode 2: waits in the back. */
    static final int WAIT = 2;
    /** Mode 3: comes to the front. */
    static final int COME = 3;
    /** Mode 4: stands in the front. */
    static final int STAND = 4;
    /** Mode 5: attacks. */
    static final int ATTACK = 5;
    /** Mode 6: goes back. */
    static final int BACK = 6;
    /** Mode 7: hurt. */
    static final int HURT = 7;
    /** Animation in the back: the little pictures. */
    static final String BACK_PICTURE = Chunks.MOVE;
    /** Animation standing in the front: the big pictures. */
    static final String FRONT_PICTURE = Chunks.STAR;
    /** Line of the back, pixels from the top of the map. */
    static final int BACK_LINE = 278;
    /** Middle of the places of the slides, pixels. */
    static final int MIDDLE = 208;
    /** Distance between two places of the slides, pixels. */
    static final int PLACE = 90;
    /**
     * Places of the slides, read in a circle from the first (bosses.md, "Boss 7: before the demon"): the owner's
     * recording of 7_2 slides it to -1 then 0 after the arrival (video frames about 458 and 556), then -1, 0, 1 (about
     * 860, 952, 1040) and 0, 1, -1 (about 1310, 1390, 1515).
     */
    private static final int[] PLACES =
    {
        -1, 0, -1, 0, 1, 0, 1, -1, 1
    };
    /** Speed of the arrival and of the way back, pixels per step. */
    static final int FLY_SPEED = 4;
    /** Speed of a slide, pixels per step. */
    static final int SLIDE_SPEED = 6;
    /** Wait in the back, steps. */
    static final int WAIT_STEPS = 76;
    /** Come to the front, steps. */
    static final int COME_STEPS = 20;
    /** Stand, steps. */
    static final int STAND_STEPS = 71;
    /** Step of the stand when it screams. */
    static final int SCREAM_STEP = 30;
    /** Effect of the scream. */
    static final int SOUND_SCREAM = 64;
    /** Height of the aim over the feet of the hero, pixels. */
    static final int AIM_HEIGHT = 55;
    /** Speed of the attack, 1/16 pixel: 4 pixels. */
    static final int ATTACK_SPEED = 64;
    /** Steps of the attack added to the distance / 4. */
    static final int ATTACK_EXTRA = 6;
    /** Wait before the way back, steps. */
    static final int BACK_DELAY = 40;
    /** Fall of the hurt, pixels per step. */
    static final double HURT_SPEED = 0.5;
    /** Steps of the hurt. */
    static final int HURT_STEPS = 50;
    /** Flash after a hit, steps. */
    static final int FLASH = 9;
    /** Slides from the arrival. */
    static final int FIRST_SLIDES = 2;
    /** Slides after each way back. */
    static final int SLIDES = 3;
    /** Chunk of the hurt. */
    static final String GEHI = "gehi";
    /** Part of the animation facing left. */
    private static final int LEFT = 1;
    /** Part of the way back of the come. */
    private static final int GO_BACK = 1;

    /** The left, pixels. */
    private double x;
    /** The top, pixels from the top of the map. */
    private double y;
    /** The mode. */
    private int mode;
    /** Steps in the mode. */
    private int steps;
    /** Slides left. */
    private int slidesLeft;
    /** Next place read. */
    private int placeIndex;
    /** The x of the slide. */
    private int destination;
    /** Speed of the attack, 16.16, right and down positive. */
    private int[] speed = new int[2];
    /** Steps of the attack. */
    private int attackSteps;
    /** Wait before the way back. */
    private int delay;
    /** Its hit points. */
    private int hitPoints;
    /** Flash counter. */
    private int flashSteps;
    /** {@code true} when it faces right. */
    private boolean right;
    /** The counter of the sway, 0 to 31. */
    private int swayCounter;

    /**
     * Create the behaviour.
     */
    public BossFlyer()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(0);
        x = MapUnits.x(actors, id);
        y = MapUnits.y(actors, id);
        hitPoints = Math.max(1, actor.getKind().getFile().hits());
        actor.setHitPoints(hitPoints);
        placeIndex = 0;
        mode = ARRIVE;
        steps = 0;
        flashSteps = 0;
        right = true;
        swayCounter = 0;
        start(actor, BACK_PICTURE);
        MapUnits.moveTo(actors, id, actor, x, y);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (flashSteps > 0)
        {
            flashSteps--;
        }
        actor.setFlashSteps(flashSteps);
        if (hit(actors, id, actor))
        {
            return;
        }
        steps++;
        switch (mode)
        {
            case ARRIVE -> arrive(actor);
            case SLIDE -> slide(actor);
            case WAIT -> waitBack(actor);
            case COME -> come(actor);
            case STAND -> stand(actors, id, actor);
            case ATTACK -> attack();
            case BACK -> back(actors, id, actor);
            default -> hurt(actors, id, actor);
        }
        swayCounter = (swayCounter + 1) % MapUnits.SWAY_STEPS;
        MapUnits.moveTo(actors, id, actor, x, y);
        MapUnits.shift(actor, getSway());
    }

    /**
     * Take a hit: effect 7, the hit points less the strength; then the hurt, or the death.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} if it died.
     */
    private boolean hit(Actors actors, long id, Actor actor)
    {
        boolean dead = false;
        if (actor.getContacts().isGotHit() && actor.has(Actor.HITABLE))
        {
            actors.sound(id, HitCheck.SOUND_HIT);
            hitPoints -= actor.getContacts().getStrength();
            actor.setHitPoints(Math.max(1, hitPoints));
            dead = hitPoints <= 0;
            if (dead)
            {
                actors.explode(id);
            }
            else
            {
                flashSteps = FLASH;
                actor.setFlashSteps(flashSteps);
                enter(actor, HURT, GEHI);
                actor.setBits(0);
            }
        }
        return dead;
    }

    /**
     * Mode 0: down 4 pixels per step to the line of the back, then 2 slides to do. It comes facing right and
     * waits facing left (7_2 recording of the owner, 7.4 and 7.6 s).
     *
     * @param actor Its trait.
     */
    private void arrive(Actor actor)
    {
        y = Math.min(BACK_LINE, y + FLY_SPEED);
        if (y >= BACK_LINE)
        {
            slidesLeft = FIRST_SLIDES;
            right = false;
            enter(actor, WAIT, BACK_PICTURE);
        }
    }

    /**
     * Mode 2: waits 76 steps in the back, then slides while slides are left, else comes to the front.
     *
     * @param actor Its trait.
     */
    private void waitBack(Actor actor)
    {
        if (steps >= WAIT_STEPS)
        {
            if (slidesLeft > 0)
            {
                slidesLeft--;
                destination = MIDDLE + PLACE * PLACES[placeIndex];
                placeIndex = (placeIndex + 1) % PLACES.length;
                right = destination > x;
                enter(actor, SLIDE, Chunks.SLID);
            }
            else
            {
                actor.getAnimation().start(Chunks.JUMP);
                mode = COME;
                steps = 0;
            }
        }
    }

    /**
     * Mode 1: 6 pixels per step to its place, then exactly on it, and waits: at the sides it turns to the middle,
     * in the middle it keeps its way (7_2 recording of the owner, 9 to 32 s).
     *
     * @param actor Its trait.
     */
    private void slide(Actor actor)
    {
        if (Math.abs(destination - x) <= SLIDE_SPEED)
        {
            x = destination;
            right = destination < MIDDLE || destination == MIDDLE && right;
            enter(actor, WAIT, BACK_PICTURE);
        }
        else
        {
            x += Math.signum(destination - x) * SLIDE_SPEED;
        }
    }

    /**
     * Mode 3: comes to the front in 20 steps, then hurts and can be hit.
     *
     * @param actor Its trait.
     */
    private void come(Actor actor)
    {
        if (steps >= COME_STEPS)
        {
            actor.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.DAMAGING_ONLY | Actor.HITABLE);
            enter(actor, STAND, FRONT_PICTURE);
        }
    }

    /**
     * Mode 4: stands 71 steps, turns to the hero and screams at the step 30, then aims at him and attacks.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void stand(Actors actors, long id, Actor actor)
    {
        if (steps == SCREAM_STEP)
        {
            look(actors, id);
            start(actor, Chunks.WARN);
            actors.sound(id, SOUND_SCREAM);
        }
        else if (steps >= STAND_STEPS)
        {
            look(actors, id);
            final int heroX = MapUnits.lookX(actors, id);
            final int heroY = MapUnits.lookY(actors, id);
            final int dx = heroX == ActorUnits.NO_HERO ? 0 : heroX - (int) x;
            final int dy = heroY == ActorUnits.NO_HERO ? 0 : heroY - AIM_HEIGHT - (int) y;
            speed = ActorUnits.aim(dx, dy, ATTACK_SPEED);
            attackSteps = ActorUnits.distance(dx, dy) / FLY_SPEED + ATTACK_EXTRA;
            enter(actor, ATTACK, Chunks.ATCK);
        }
    }

    /**
     * Mode 5: a straight line for distance / 4 + 6 steps, then the way back after 40 steps.
     */
    private void attack()
    {
        x += speed[0] / (double) ActorUnits.ONE;
        y += speed[1] / (double) ActorUnits.ONE;
        if (steps >= attackSteps)
        {
            delay = BACK_DELAY;
            mode = BACK;
            steps = 0;
        }
    }

    /**
     * Mode 6: waits where it is, still hurting, then goes up to the line of the back without hurting; once there with
     * its animation ended, 3 slides to do.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void back(Actors actors, long id, Actor actor)
    {
        if (delay > 0)
        {
            delay--;
            if (delay == 0)
            {
                actor.setBits(0);
                leave(actors, id, actor);
            }
            return;
        }
        y = Math.max(BACK_LINE, y - FLY_SPEED);
        if (y <= BACK_LINE && actor.getAnimation().isEnded())
        {
            slidesLeft = SLIDES;
            enter(actor, WAIT, BACK_PICTURE);
        }
    }

    /**
     * Mode 7: down 0.5 pixel per step for 50 steps without hurting, then the way back without the wait.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void hurt(Actors actors, long id, Actor actor)
    {
        y += HURT_SPEED;
        if (steps >= HURT_STEPS)
        {
            delay = 0;
            mode = BACK;
            steps = 0;
            leave(actors, id, actor);
        }
    }

    /**
     * Start the way back, turned to the hero once it is in the back (7_2 recording of the owner, 15 and 25 s).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void leave(Actors actors, long id, Actor actor)
    {
        look(actors, id);
        actor.getAnimation().start(Chunks.JUMP, GO_BACK);
    }

    /**
     * Turn to the hero.
     *
     * @param actors The actors of the play.
     * @param id The object.
     */
    private void look(Actors actors, long id)
    {
        final int heroX = MapUnits.lookX(actors, id);
        if (heroX != ActorUnits.NO_HERO)
        {
            right = heroX > x;
        }
    }

    /**
     * Enter a mode with a chunk.
     *
     * @param actor Its trait.
     * @param next The mode.
     * @param chunk The chunk.
     */
    private void enter(Actor actor, int next, String chunk)
    {
        mode = next;
        steps = 0;
        start(actor, chunk);
    }

    /**
     * Start a chunk the way it faces.
     *
     * @param actor Its trait.
     * @param chunk The chunk.
     */
    private void start(Actor actor, String chunk)
    {
        actor.getAnimation().start(chunk, right ? 0 : LEFT);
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
     * Get the hit points.
     *
     * @return The hit points.
     */
    int getHitPoints()
    {
        return hitPoints;
    }

    /**
     * Get the left.
     *
     * @return The left, pixels.
     */
    double getX()
    {
        return x;
    }

    /**
     * Get the top.
     *
     * @return The top, pixels from the top of the map.
     */
    double getY()
    {
        return y;
    }

    /**
     * Get the sway of this step, added to the drawn y.
     *
     * @return The sway, pixels downwards, -2 to 2.
     */
    public int getSway()
    {
        return MapUnits.sway(swayCounter);
    }
}
