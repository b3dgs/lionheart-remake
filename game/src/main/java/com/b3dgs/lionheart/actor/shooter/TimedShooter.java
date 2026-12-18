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

import java.util.HashSet;
import java.util.Set;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 18: a shooting pod on a ceiling or a cannon under the airship (docs/reference/specs/objects-swamp-tower.md,
 * "Type 18: shooting pod and cannon"). It turns its mouth to the hero and shoots at a rhythm, always downwards. It does
 * not hurt. Killed, it explodes and stays as a stump until the stage starts again.
 * 
 * <p>
 * Parameter 1: the steps between two shots; 2: the speed of a shot, in hundredths; 3: the hit points. Values of the
 * type file: {@code shotEnemy} the object of the set of a shot, {@code shotSound} its effect, {@code shotX} and
 * {@code shotY} the place of a shot from the position for each of the 8 phases, pixels. Parts: {@code move} 0 (far
 * left) to 7 (far right), {@code dead} the stump.
 */
public final class TimedShooter implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a shot. */
    public static final String SHOT_ENEMY = "shotEnemy";
    /** Name of the value of the type file: the effect of a shot. */
    public static final String SHOT_SOUND = "shotSound";
    /** Name of the value of the type file: the place of a shot right of the position, by phase. */
    public static final String SHOT_X = "shotX";
    /** Name of the value of the type file: the place of a shot under the position, by phase. */
    public static final String SHOT_Y = "shotY";
    /** Animation of the stump. */
    public static final String DEAD = "dead";
    /** Horizontal speed of a shot by phase, hundredths of its speed (10217). */
    static final int[] SLOPE =
    {
        100, 67, 41, 15, -15, -41, -67, -100
    };
    /** Limits of the ratio of the distances, by index (point 4). */
    static final int[] RATIOS =
    {
        19, 41, 67, 100
    };
    /** Vertical stored speed of a shot, hundredths of its speed: always downwards. */
    private static final int DOWN = -100;
    /** Hundredths of a speed. */
    private static final int HUNDRED = 100;
    /** Height of the aim over the feet of the hero, pixels ({@code heroY - 30}). */
    private static final int AIM_HEIGHT = 30;
    /** Middle of the pod right of its position, pixels ({@code x + 20}). */
    private static final int AIM_X = 20;
    /** Side of a hero on the right. */
    private static final int SIDE_RIGHT = 4;
    /** Side of a hero on the left. */
    private static final int SIDE_LEFT = -3;
    /** Parameter of the hit points. */
    private static final int PARAM_HITS = 3;
    /** Largest quotient of a division ({@code divu}). */
    private static final long WORD = 0xFFFF;
    /** Widest box replaced by a small explosion, pixels. */
    private static final double SMALL_WIDTH = Scale.toMeters(16.0);
    /** Half of a small explosion, pixels. */
    private static final double SMALL_HALF = Scale.toMeters(8.0);
    /** Half of a big explosion, pixels. */
    private static final double BIG_HALF = Scale.toMeters(16.0);

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** Phase: the direction of the mouth, 0 to 7. */
    private int phase;
    /** Steps before the next shot. */
    private int counter;
    /** {@code true} once dead: the stump. */
    private boolean stump;

    /**
     * Get the ratio of the distances: the horizontal one by 100 over the vertical one, the low word of the product
     * when the quotient does not hold in a word (point 4).
     * 
     * @param dx The horizontal distance, 0 or more.
     * @param dy The vertical distance, 1 or more.
     * @return The ratio.
     */
    static long getRatio(int dx, int dy)
    {
        final long product = dx * (long) HUNDRED;
        final long quotient = product / dy;
        return quotient > WORD ? product & WORD : quotient;
    }

    /**
     * Get the phase of the mouth for a hero (points 3 to 5).
     * 
     * @param x The left of the pod, whole pixels.
     * @param y The top of the pod, whole pixels, y downwards.
     * @param heroX The {@code heroX} of the hero.
     * @param heroY The {@code heroY} of the hero.
     * @return The phase, 0 to 7.
     */
    static int getPhase(int x, int y, int heroX, int heroY)
    {
        final int dy = Math.max(1, Math.abs(heroY - AIM_HEIGHT - y));
        int dx = heroX + Units.HERO_MIDDLE - x - AIM_X;
        final int side;
        if (dx >= 0)
        {
            side = SIDE_RIGHT;
        }
        else
        {
            dx = -dx;
            side = SIDE_LEFT;
        }
        final long ratio = getRatio(dx, dy);
        int index = RATIOS.length - 1;
        for (int i = 0; i < RATIOS.length; i++)
        {
            if (ratio <= RATIOS[i])
            {
                index = i;
                break;
            }
        }
        return Math.abs(index + side);
    }

    /**
     * Forget the stumps of a play: the stage starts again (6593-6601).
     * 
     * @param actors The actors of the play.
     */
    public static void revive(Actors actors)
    {
        actors.getShared(Stumps.class, Stumps::new).records.clear();
    }

    /**
     * Create the behaviour.
     */
    public TimedShooter()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        actor.setBits(Actor.CHECKING | Actor.HITABLE);
        actor.setHitPoints(placed.getParam(PARAM_HITS));
        actor.getAnimation().start(Chunks.MOVE, 0);
        phase = 0;
        counter = 1;
        if (placed.getRecord() != Placed.NO_RECORD
            && actors.getShared(Stumps.class, Stumps::new).records.contains(Integer.valueOf(placed.getRecord())))
        {
            showStump(actor);
        }
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (stump)
        {
            actor.setMotion(0.0, 0.0);
        }
        else if (actor.isDead() && actor.getFlashSteps() == 1)
        {
            die(actors, id, actor);
        }
        else if (!hits.check(actors, id, actor, HitCheck.NO_PUSH))
        {
            aim(actors, id, actor);
        }
    }

    /**
     * Turn to the hero and count the steps to the next shot (points 3 to 6).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void aim(Actors actors, long id, Actor actor)
    {
        final long hero = Units.findHero(actors, id);
        final Transformable transformable = actors.getTransformable(id);
        if (hero != World.NO_OBJECT)
        {
            final int aimed = getPhase(Units.x(transformable.getX()),
                                       Units.y(transformable.getY()),
                                       Units.heroX(actors, hero),
                                       Units.heroY(actors, hero));
            if (aimed != phase)
            {
                phase = aimed;
                actor.getAnimation().start(Chunks.MOVE, phase);
            }
        }
        counter--;
        if (counter == 0)
        {
            counter = actor.getRecord().getParam(1);
            shoot(actors, id, actor, transformable);
        }
    }

    /**
     * Shoot downwards in the direction of the phase.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param transformable Its position.
     */
    private void shoot(Actors actors, long id, Actor actor, Transformable transformable)
    {
        final ActorKind kind = Units.getKind(actors, actor, SHOT_ENEMY);
        if (kind == null)
        {
            return;
        }
        final int speed = actor.getRecord().getParam(2);
        final int speedX = SLOPE[phase] * speed / HUNDRED * Units.HUNDREDTHS;
        final int speedY = DOWN * speed / HUNDRED * Units.HUNDREDTHS;
        final int[] placesX = actor.getKind().getInts(SHOT_X);
        final int[] placesY = actor.getKind().getInts(SHOT_Y);
        final double x = transformable.getX() + Scale.toMeters(phase < placesX.length ? placesX[phase] : 0);
        final double top = transformable.getY() - Scale.toMeters(phase < placesY.length ? placesY[phase] : 0);
        Units.createShot(actors,
                         kind,
                         Units.getShotRecord(kind, x, top, Shot.DESTRUCTIBLE, Shot.params(speedX, speedY, 0, 0)));
        final int sound = actor.getKind().getInt(SHOT_SOUND, -1);
        if (sound >= 0)
        {
            actors.sound(id, sound);
        }
    }

    /**
     * Die: an explosion at the middle of its box, the record marked dead, the stump shown (6944-6957).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void die(Actors actors, long id, Actor actor)
    {
        actor.setFlashSteps(0);
        actors.sound(id, Actors.SOUND_EXPLOSION);
        final double left = actors.getLeft(id);
        final double right = actors.getRight(id);
        final double middle = (actors.getTop(id) + actors.getBottom(id)) / 2.0;
        final boolean narrow = right - left <= SMALL_WIDTH;
        final ActorKind kind = actors.getSet().getRole(narrow ? ActorSet.EXPLOSION_SMALL : ActorSet.EXPLOSION_BIG);
        if (kind != null)
        {
            final double half = narrow ? SMALL_HALF : BIG_HALF;
            final double x = (left + right) / 2.0 - half;
            final double top = middle + half;
            actors.create(kind, Placed.at(kind.getType(), x, top), x, top);
        }
        final Placed placed = actor.getRecord();
        if (placed.getRecord() != Placed.NO_RECORD)
        {
            actors.getShared(Stumps.class, Stumps::new).records.add(Integer.valueOf(placed.getRecord()));
        }
        showStump(actor);
    }

    /**
     * Show the stump: no bits, nothing else runs ({@code DeadManagement}, 23909-23931).
     * 
     * @param actor Its trait.
     */
    private void showStump(Actor actor)
    {
        stump = true;
        actor.setBits(0);
        actor.getAnimation().start(DEAD);
    }

    /**
     * Get the phase.
     * 
     * @return The direction of the mouth, 0 to 7.
     */
    public int getPhase()
    {
        return phase;
    }

    /**
     * Tell if it is dead.
     * 
     * @return {@code true} once it shows its stump.
     */
    public boolean isStump()
    {
        return stump;
    }

    /**
     * The records of the pods dead in a play ({@code DEAD} of the record).
     */
    private static final class Stumps
    {
        /** The numbers of the records. */
        private final Set<Integer> records = new HashSet<>();

        /**
         * Create the set.
         */
        Stumps()
        {
            super();
        }
    }
}
