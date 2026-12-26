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
package com.b3dgs.lionheart.actor.boss.weakpoint;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 101, {@code Laterne}: the lantern of the metal dragon, the life of the boss (docs/reference/specs/
 * objects-castle-flight.md, "101 Laterne"). Its hit points are those kept by the boss part ({@link BossPart#getKept()})
 * when they are set, else those of its type file, 4: the hits stay when the hero dies. It counts hits, whatever their
 * strength; its contact does not hurt. Each step:
 * <ol>
 * <li>when the feet of the hero are on the line {@value #HANG_LINE} and he hangs on a rope, it plays its animation
 * "warn" and cannot be hit; else the normal one;</li>
 * <li>its counter of the last explosions, if not 0, loses 1: above {@value #EXPLOSIONS_FAST} an explosion every
 * {@value #FAST} steps, then every {@value #SLOW}, its value {@value #EXPLOSION_ENEMY} at (x - 30, y + 10);</li>
 * <li>its counter of the retreat, if not 0, asks for {@code forceX} = -4 pixels by picture ({@value #RETREAT} in 16.16
 * by step) and loses 1; when it is then 0 or less it loses 1 again, and asks for {@code forceX} = 0 and the ground of
 * the heroes ({@link DragonFight});</li>
 * <li>its animation advances;</li>
 * <li>its flash counter, if not 0, loses 1 in the first step of a frame; while it is odd the 16 colours of the map are
 * those of its value {@value #FLASH_COLOURS}, else those of the stage
 * ({@link DragonFight#getFlashColours(Actors)}): the whole scenery blinks;</li>
 * <li>else a hit: the effect of its value {@value #HIT_SOUND}, an earthquake, a flash of {@value #FLASH}, 1 hit point
 * less, kept. Left with some: the retreat of {@value #RETREAT_STEPS} steps, without ground for the heroes. At 0: the
 * last explosions ({@value #EXPLOSIONS} steps), the victory with its pose of {@value #HAPPY} steps (its value
 * {@value #HAPPY_VALUE}), the head and the neck explode in the next step.</li>
 * </ol>
 * After a retreat the counter is -1, then -3, -5...: {@code forceX} and the ground are given back in every step until
 * the next hit (objects-castle-flight.md, "Edge cases").
 */
public final class WeakPoint implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a last explosion. */
    public static final String EXPLOSION_ENEMY = "explosionEnemy";
    /** Name of the value of the type file: the effect of a hit. */
    public static final String HIT_SOUND = "hitSound";
    /** Name of the value of the type file: the steps of the pose of the victory. */
    public static final String HAPPY_VALUE = "happy";
    /** Name of the value of the type file: the colours 0 to 15 of the map during the flash, 12-bit words. */
    public static final String FLASH_COLOURS = "flashColours";
    /** Line of the feet of a hero on the rope that guards it. */
    static final int HANG_LINE = 208;
    /** Counter of the last explosions. */
    static final int EXPLOSIONS = 20_140;
    /** Counter of the last explosions above which they are fast. */
    static final int EXPLOSIONS_FAST = 20_000;
    /** Steps between two fast explosions. */
    static final int FAST = 4;
    /** Steps between two slow explosions. */
    static final int SLOW = 32;
    /** Place of an explosion, pixels. */
    static final int EXPLOSION_X = -30;
    /** Place of an explosion, pixels. */
    static final int EXPLOSION_Y = 10;
    /** Steps of the retreat. */
    static final int RETREAT_STEPS = 106;
    /** Forced scrolling of the retreat, 16.16 pixels by step: -4 by picture of two steps. */
    static final int RETREAT = -2 << 16;
    /** Flash after a hit, counted in the first steps of the frames. */
    static final int FLASH = 20;
    /** Hit points without a value kept. */
    static final int HIT_POINTS = 4;
    /** Steps of the pose of the victory by default. */
    static final int HAPPY = 200;
    /** Error of a line computed from meters. */
    private static final double EPSILON = 1.0E-6;
    /** Effect of a hit by default. */
    private static final int SOUND = 25;

    /** Hit points left. */
    private int hitPoints;
    /** Counter of the last explosions. */
    private int explosionCount;
    /** Counter of the retreat. */
    private int retreatSteps;
    /** {@code true} while the hero on the rope guards it. */
    private boolean guarded;

    /**
     * Create the behaviour.
     */
    public WeakPoint()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.HITABLE);
        final BossPart part = BossPart.get(actors);
        final int kept = part.getKept();
        final int hits = actor.getKind().getFile().hits();
        if (kept >= 0)
        {
            hitPoints = kept;
        }
        else
        {
            hitPoints = hits > 0 ? hits : HIT_POINTS;
        }
        part.keep(hitPoints);
        actor.getAnimation().start(Chunks.MOVE);
        explosionCount = 0;
        retreatSteps = 0;
        guarded = false;
        DragonFight.get(actors).start(id, actor.getKind().getInts(FLASH_COLOURS));
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        guard(actors, id, actor);
        explode(actors, id);
        retreat(actors);
        actor.getAnimation().advance();
        if (actor.getFlashSteps() != 0)
        {
            if ((actors.getSteps() & 1L) == 1L)
            {
                actor.setFlashSteps(actor.getFlashSteps() - 1);
            }
        }
        else if (actor.getContacts().isGotHit())
        {
            hit(actors, id, actor);
        }
        if (actor.getFlashSteps() != 0 || guarded)
        {
            actor.clear(Actor.HITABLE);
        }
        else
        {
            actor.set(Actor.HITABLE);
        }
        DragonFight.get(actors).setFlash(actor.getFlashSteps());
    }

    /**
     * Take the animation "warn" while the hero on the rope guards it, else the normal one.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void guard(Actors actors, long id, Actor actor)
    {
        final long hero = actors.findHero(id);
        boolean now = false;
        if (hero != World.NO_OBJECT)
        {
            final double feet = ActorUnits.feet(actors, hero);
            final int line = (int) Math.floor(BossPart.get(actors).toPixelsY(feet) + EPSILON);
            now = DragonFight.get(actors).isOnRope(actors.findPlayer(hero)) && line == HANG_LINE;
        }
        if (now != guarded)
        {
            guarded = now;
            actor.getAnimation().start(guarded ? Chunks.WARN : Chunks.MOVE);
        }
    }

    /**
     * The last explosions: fast, then slow.
     *
     * @param actors The actors of the play.
     * @param id The object.
     */
    private void explode(Actors actors, long id)
    {
        if (explosionCount == 0)
        {
            return;
        }
        explosionCount--;
        final int rate = explosionCount > EXPLOSIONS_FAST ? FAST : SLOW;
        if (explosionCount % rate == 0)
        {
            final int enemy = actors.get(id).getKind().getInt(EXPLOSION_ENEMY, -1);
            final ActorKind kind = enemy < 0 ? null : actors.getSet().getEnemy(enemy);
            if (kind != null)
            {
                final double left = actors.getTransformable(id).getX() + Scale.toMeters(EXPLOSION_X);
                final double top = actors.getTransformable(id).getY() - Scale.toMeters(EXPLOSION_Y);
                actors.create(kind, Placed.at(kind.getType(), left, top, 0), left, top);
            }
        }
    }

    /**
     * The retreat: {@code forceX} -4 by picture, then 0 and the ground given back.
     *
     * @param actors The actors of the play.
     */
    private void retreat(Actors actors)
    {
        if (retreatSteps == 0)
        {
            return;
        }
        int forceX = RETREAT;
        boolean noGround = true;
        retreatSteps--;
        if (retreatSteps <= 0)
        {
            retreatSteps--;
            forceX = 0;
            noGround = false;
        }
        DragonFight.get(actors).setRetreat(forceX, noGround);
    }

    /**
     * A hit: the effect, an earthquake, the flash, one hit point less; the retreat, or the end.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void hit(Actors actors, long id, Actor actor)
    {
        final BossPart part = BossPart.get(actors);
        actors.sound(id, actor.getKind().getInt(HIT_SOUND, SOUND));
        part.shake();
        actor.setFlashSteps(FLASH);
        hitPoints--;
        part.keep(hitPoints);
        if (hitPoints != 0)
        {
            retreatSteps = RETREAT_STEPS;
            DragonFight.get(actors).setRetreat(RETREAT, true);
        }
        else
        {
            explosionCount = EXPLOSIONS;
            part.win(actor.getKind().getInt(HAPPY_VALUE, HAPPY));
        }
    }

    /**
     * Get the hit points left.
     *
     * @return The hit points.
     */
    int getHitPoints()
    {
        return hitPoints;
    }

    /**
     * Tell if the hero on the rope guards it.
     *
     * @return {@code true} if guarded.
     */
    public boolean isGuarded()
    {
        return guarded;
    }
}
