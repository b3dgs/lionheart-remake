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
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.BossRandom;
import com.b3dgs.lionheart.actor.part.PassivePart;
import com.b3dgs.lionheart.core.Event;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 89, {@code DracheHead}: the head of the metal dragon of 6_e on its neck (docs/reference/specs/
 * objects-castle-flight.md, "89 DracheHead, the metal dragon"). It has no hit points: the lantern of type 101 carries
 * those of the boss. Its contact hurts; the hero can strike it only during its attack, which sends it back.
 * 
 * <p>
 * At the start the 15 points of the neck are at (record x + 44, record y + 22); in its first step it creates its 6
 * neck parts (its value {@value #NECK_ENEMY}, type 25 with {@link PassivePart#NECK}). Each step:
 * <ol>
 * <li>once the boss has 0 hit points ({@link BossPart#getKept()}) the head and its parts explode;</li>
 * <li>the flash counter loses 1 in the first step of a frame;</li>
 * <li>the state gives the ideal point: watch ({@code specialHeroY} - 30, {@code h = |iy - record y| >> 1},
 * {@code record x + h - 20}, remembered), attack (the hero, 30 lines above his feet; it can be hit; it leaves at a hit,
 * past x {@value #ATTACK_END} or within {@value #ATTACK_NEAR} pixels of {@code heroX}, for a pause of {@value #PAUSE}
 * steps), beam (the remembered point; the mouth opens {@value #BEAM_OPEN} steps, then the beam of type 98, its value
 * {@value #BEAM_ENEMY}, and {@value #BEAM_WAIT} steps more; then its counter is 50 + random 0 to 127);</li>
 * <li>the wander adds {@code value >> 2} on each axis, each value going by 1 towards a random target from -64 to
 * 63;</li>
 * <li>x moves by 1 pixel towards the ideal point, 3 in the attack, y by 1.5 without passing it;</li>
 * <li>the point 0 of the neck is (x, y); once per frame, after both steps, the points 1 to 11 become the mean of their
 * neighbours; the parts stand at the points 11, 9, 7, 5, 3, 1; the head is drawn and tested at (x - 36, y - 22) plus
 * the offset of its picture.</li>
 * </ol>
 * The beam is tested first and stops an attack for its 89 steps; the attack then goes on with the picture of the
 * watch. In the watch the heading goes by 1 towards 48 when the hero is right of it, else {@code 4 x ((h - 60) >> 3)}
 * or 0 for {@code h < 60}; the picture is {@code heading >> 2}.
 */
public final class NeckHead implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a neck part. */
    public static final String NECK_ENEMY = "neckEnemy";
    /** Name of the value of the type file: the object of the set of the beam. */
    public static final String BEAM_ENEMY = "beamEnemy";
    /** State: it watches. */
    public static final int WATCH = 0;
    /** State: it attacks. */
    public static final int ATTACK = 1;
    /** State: it shoots its beam. */
    public static final int BEAM = 2;
    /** Points of the neck. */
    static final int POINTS = 15;
    /** Last point of the neck that moves. */
    static final int LAST_MOVING = 11;
    /** Points of the neck parts. */
    static final int[] PART_POINTS =
    {
        11, 9, 7, 5, 3, 1
    };
    /** Start of the neck from the record, pixels. */
    static final int NECK_X = 44;
    /** Start of the neck from the record, pixels. */
    static final int NECK_Y = 22;
    /** Place of the picture from the point 0, pixels. */
    static final int HEAD_X = 36;
    /** Place of the picture from the point 0, pixels. */
    static final int HEAD_Y = 22;
    /** Counter of the beam at the start. */
    static final int BEAM_FIRST = 100;
    /** Least counter of the beam after one. */
    static final int BEAM_NEXT = 50;
    /** Steps of the open mouth before the beam. */
    static final int BEAM_OPEN = 24;
    /** Effect of the beam, never asked by the original (requirement S6; audio.md, "Which instrument"). */
    static final int SOUND_BEAM = 23;
    /** Steps after the beam. */
    static final int BEAM_WAIT = 65;
    /** Steps of the beam state. */
    static final int BEAM_STEPS = BEAM_OPEN + BEAM_WAIT;
    /** Pause after an attack, steps. */
    static final int PAUSE = 150;
    /** Flash after a hit in the attack. */
    static final int FLASH = 20;
    /** Column past which the attack ends. */
    static final int ATTACK_END = 600;
    /** Distance to {@code heroX} that ends the attack, pixels. */
    static final int ATTACK_NEAR = 20;
    /** Height of the aim over the feet of the hero, pixels. */
    static final int AIM_HEIGHT = 30;
    /** Columns of the watch before the record, pixels ({@code + h - 20}). */
    static final int WATCH_X = 20;
    /** Heading when the hero is right of it. */
    static final int HEADING_RIGHT = 48;
    /** Least {@code h} of a heading. */
    static final int HEADING_LEAST = 60;
    /** Speed of x, pixels by step. */
    static final int SPEED_X = 1;
    /** Speed of x in the attack, pixels by step. */
    static final int SPEED_ATTACK = 3;
    /** Speed of y, 16.16: 1.5 pixels by step. */
    static final int SPEED_Y = 0x18000;
    /** Range of a target of the wander. */
    private static final int WANDER_RANGE = 128;
    /** Half the range of a target of the wander. */
    private static final int WANDER_HALF = 64;
    /** Range of the random part of the counter of the beam. */
    private static final int BEAM_RANGE = 128;
    /** Shift of the wander ({@code value >> 2}). */
    private static final int WANDER_SHIFT = 2;
    /** Shift of a heading into a picture. */
    private static final int PICTURE_SHIFT = 2;
    /** Shift of {@code h - 60} into a heading ({@code >> 3}). */
    private static final int HEADING_SHIFT = 3;
    /** Factor of a heading ({@code 4 x}). */
    private static final int HEADING_FACTOR = 4;
    /** Bits of the fraction of a 16.16 value. */
    private static final int FRACTION = 16;
    /** Mask of a word, for the logical shift of a mean. */
    private static final int WORD = 0xFFFF;

    /** Points of the neck, x, pixels. */
    private final int[] neckX = new int[POINTS];
    /** Points of the neck, y, pixels from the top of the map. */
    private final int[] neckY = new int[POINTS];
    /** The neck parts, empty before the first step. */
    private long[] parts = new long[0];
    /** Record x, pixels. */
    private int recordX;
    /** Record y, pixels from the top of the map. */
    private int recordY;
    /** x, pixels. */
    private int x;
    /** y, 16.16 pixels from the top of the map. */
    private int y;
    /** Wander of x and y. */
    private final int[] wander = new int[2];
    /** Targets of the wander of x and y. */
    private final int[] target = new int[2];
    /** Heading, 0 to 48. */
    private int heading;
    /** Pause of the attack, steps. */
    private int pauseSteps;
    /** Counter of the beam. */
    private int beamCounter = BEAM_FIRST;
    /** Steps of the beam since its start, -1 for none. */
    private int beamPhase = -1;
    /** {@code true} during an attack. */
    private boolean attacking;
    /** The remembered point of the watch, x. */
    private int rememberedX;
    /** The remembered point of the watch, y. */
    private int rememberedY;
    /** The height the head watches ({@code specialHeroY}), refreshed once per frame. */
    private int specialHeroY;
    /** {@code true} once its parts are created. */
    private boolean started;

    /**
     * Create the behaviour.
     */
    public NeckHead()
    {
        super();
    }

    /**
     * Get the mean of two points, rounded down by a logical shift of the word.
     *
     * @param a The first value.
     * @param b The second value.
     * @return The mean.
     */
    static int mean(int a, int b)
    {
        return (short) ((a + b & WORD) >>> 1);
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING);
        final Placed placed = actor.getRecord();
        recordX = (int) Math.round(Scale.toPixels(placed.getX()));
        recordY = (int) Math.round(BossPart.get(actors).toPixelsY(placed.getTop()));
        x = recordX;
        y = recordY << FRACTION;
        for (int i = 0; i < POINTS; i++)
        {
            neckX[i] = recordX + NECK_X;
            neckY[i] = recordY + NECK_Y;
        }
        rememberedX = recordX;
        rememberedY = recordY;
        beamCounter = BEAM_FIRST;
        beamPhase = -1;
        attacking = false;
        started = false;
        actor.getAnimation().start(Chunks.MOVE);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!started)
        {
            started = true;
            createParts(actors, actor);
            place(actors, id, actor, true);
        }
        if (BossPart.get(actors).getKept() == 0)
        {
            explodeAll(actors, id);
            return;
        }
        final boolean first = (actors.getSteps() & 1L) == 1L;
        if (actor.getFlashSteps() != 0 && first)
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
        }
        final int[] hero = getHero(actors, id);
        if (first)
        {
            specialHeroY = hero[1];
        }
        final int[] ideal = decide(actors, id, actor, hero[0], hero[1]);
        wander(actors, ideal);
        move(ideal);
        neckX[0] = x;
        neckY[0] = y >> FRACTION;
        if (!first)
        {
            for (int i = 1; i <= LAST_MOVING; i++)
            {
                neckX[i] = mean(neckX[i - 1], neckX[i + 1]);
                neckY[i] = mean(neckY[i - 1], neckY[i + 1]);
            }
        }
        place(actors, id, actor, false);
        DragonFight.get(actors).setHead(neckX[0], neckY[0]);
    }

    /**
     * Explode the head and its neck parts.
     *
     * @param actors The actors of the play.
     * @param id The object.
     */
    private void explodeAll(Actors actors, long id)
    {
        for (final long part : parts)
        {
            if (actors.exists(part))
            {
                actors.explode(part);
            }
        }
        actors.explode(id);
    }

    /**
     * Tell if the hero it looks at stands on the ground of the map.
     * 
     * @param actors The actors of the play.
     * @param id The head.
     * @return {@code true} if he does.
     */
    private static boolean isHeroGrounded(Actors actors, long id)
    {
        return DragonFight.get(actors).isGrounded(actors.findPlayer(actors.findHero(id)));
    }

    /**
     * Get the place of the hero: {@code heroX} and his feet, the point 0 and {@code specialHeroY} without hero.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return {@code heroX} and the line of his feet, pixels from the top of the map.
     */
    private int[] getHero(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return new int[]
            {
                x, specialHeroY
            };
        }
        return new int[]
        {
            ActorUnits.heroX(actors, hero),
            (int) Math.floor(BossPart.get(actors).toPixelsY(ActorUnits.feet(actors, hero)))
        };
    }

    /**
     * Create the neck parts at their points.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void createParts(Actors actors, Actor actor)
    {
        final int enemy = actor.getKind().getInt(NECK_ENEMY, -1);
        final ActorKind kind = enemy < 0 ? null : actors.getSet().getEnemy(enemy);
        if (kind == null)
        {
            return;
        }
        parts = new long[PART_POINTS.length];
        for (int i = 0; i < PART_POINTS.length; i++)
        {
            final double left = Scale.toMeters(neckX[PART_POINTS[i]]);
            final double top = BossPart.get(actors).toMetersY(neckY[PART_POINTS[i]]);
            parts[i] = actors.create(kind, Placed.at(kind.getType(), left, top, 0), left, top);
            if (actors.get(parts[i]).getBehaviour() instanceof final PassivePart part)
            {
                part.setMarks(PassivePart.NECK);
                actors.get(parts[i]).getAnimation().start(Chunks.MOVE);
            }
        }
    }

    /**
     * Decide the state and its ideal point.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param heroX {@code heroX}, pixels.
     * @param heroY The feet of the hero, pixels from the top of the map.
     * @return The ideal point, x and y, pixels.
     */
    private int[] decide(Actors actors, long id, Actor actor, int heroX, int heroY)
    {
        final int[] ideal;
        if (beamPhase >= 0)
        {
            ideal = stepBeam(actors, id, actor);
        }
        else if (heading == 0 && beamCounter <= 1)
        {
            beamCounter = 0;
            beamPhase = 0;
            actor.clear(Actor.HITABLE);
            actor.getAnimation().start(Chunks.ATCK, 1);
            ideal = new int[]
            {
                rememberedX, rememberedY
            };
        }
        else
        {
            if (heading == 0)
            {
                beamCounter--;
            }
            ideal = decideState(actors, id, actor, heroX, heroY);
        }
        return ideal;
    }

    /**
     * Decide the attack or the watch, outside the beam.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param heroX {@code heroX}, pixels.
     * @param heroY The feet of the hero, pixels from the top of the map.
     * @return The ideal point, x and y, pixels.
     */
    private int[] decideState(Actors actors, long id, Actor actor, int heroX, int heroY)
    {
        if (pauseSteps > 0)
        {
            pauseSteps--;
        }
        if (attacking)
        {
            leaveAttack(actors, id, actor, heroX);
        }
        else if (pauseSteps == 0 && isHeroGrounded(actors, id))
        {
            attacking = true;
            actor.set(Actor.HITABLE);
            actor.getAnimation().start(Chunks.ATCK);
        }
        if (attacking)
        {
            return new int[]
            {
                heroX, heroY - AIM_HEIGHT
            };
        }
        return watch(actor, heroX);
    }

    /**
     * A step of the beam: the remembered point, the beam after the open mouth, the end after 89 steps.
     *
     * @param actors The actors of the play.
     * @param id The head.
     * @param actor Its trait.
     * @return The ideal point.
     */
    private int[] stepBeam(Actors actors, long id, Actor actor)
    {
        beamPhase++;
        actor.getAnimation().advance();
        if (beamPhase == BEAM_OPEN)
        {
            final int enemy = actor.getKind().getInt(BEAM_ENEMY, -1);
            final ActorKind kind = enemy < 0 ? null : actors.getSet().getEnemy(enemy);
            if (kind != null)
            {
                ActorUnits.newSound(actors, Event.NONE, id, SOUND_BEAM);
                final double left = Scale.toMeters(x);
                final double top = BossPart.get(actors).toMetersY(y >> FRACTION);
                actors.create(kind, Placed.at(kind.getType(), left, top, 0), left, top);
            }
        }
        else if (beamPhase >= BEAM_STEPS)
        {
            beamPhase = -1;
            beamCounter = BEAM_NEXT + (BossRandom.get(actors).next() & BEAM_RANGE - 1);
            if (attacking)
            {
                actor.set(Actor.HITABLE);
            }
            showHeading(actor);
        }
        return new int[]
        {
            rememberedX, rememberedY
        };
    }

    /**
     * End the attack at a hit, past x 600 or near the hero: a pause, no more hit.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param heroX {@code heroX}, pixels.
     */
    private void leaveAttack(Actors actors, long id, Actor actor, int heroX)
    {
        final boolean hit = actor.getContacts().isGotHit();
        if (hit)
        {
            actors.sound(id, HitCheck.SOUND_HIT);
            actor.setFlashSteps(FLASH);
        }
        if (hit || x > ATTACK_END || Math.abs(heroX - x) <= ATTACK_NEAR)
        {
            attacking = false;
            pauseSteps = PAUSE;
            actor.clear(Actor.HITABLE);
            showHeading(actor);
        }
    }

    /**
     * Watch: the ideal point from {@code specialHeroY}, remembered, and the heading.
     *
     * @param actor Its trait.
     * @param heroX {@code heroX}, pixels.
     * @return The ideal point.
     */
    private int[] watch(Actor actor, int heroX)
    {
        final int iy = specialHeroY - AIM_HEIGHT;
        final int h = (Math.abs(iy - recordY) & WORD) >>> 1;
        rememberedX = recordX + h - WATCH_X;
        rememberedY = iy;
        final int wanted;
        if (heroX > x)
        {
            wanted = HEADING_RIGHT;
        }
        else if (h < HEADING_LEAST)
        {
            wanted = 0;
        }
        else
        {
            wanted = HEADING_FACTOR * (h - HEADING_LEAST >> HEADING_SHIFT);
        }
        heading += Integer.signum(wanted - heading);
        showHeading(actor);
        return new int[]
        {
            rememberedX, rememberedY
        };
    }

    /**
     * Show the picture of the heading.
     *
     * @param actor Its trait.
     */
    private void showHeading(Actor actor)
    {
        final ActorAnimation animation = actor.getAnimation();
        final int part = heading >> PICTURE_SHIFT;
        if (!Chunks.MOVE.equals(animation.getChunk()) || animation.getPart() != part)
        {
            animation.start(Chunks.MOVE, part);
        }
    }

    /**
     * Wander: each value goes by 1 towards its target, a new random target once reached.
     *
     * @param actors The actors of the play.
     * @param ideal The ideal point, completed.
     */
    private void wander(Actors actors, int[] ideal)
    {
        for (int axis = 0; axis < 2; axis++)
        {
            if (wander[axis] == target[axis])
            {
                target[axis] = (BossRandom.get(actors).next() & WANDER_RANGE - 1) - WANDER_HALF;
            }
            else
            {
                wander[axis] += Integer.signum(target[axis] - wander[axis]);
            }
            ideal[axis] += wander[axis] >> WANDER_SHIFT;
        }
    }

    /**
     * Move towards the ideal point: x by 1, 3 in the attack, passing it if it must; y by 1.5 without passing it.
     *
     * @param ideal The ideal point.
     */
    private void move(int[] ideal)
    {
        final int speed = attacking && beamPhase < 0 ? SPEED_ATTACK : SPEED_X;
        if (x < ideal[0])
        {
            x += speed;
        }
        else if (x > ideal[0])
        {
            x -= speed;
        }
        final int wanted = ideal[1] << FRACTION;
        if (y < wanted)
        {
            y = Math.min(wanted, y + SPEED_Y);
        }
        else if (y > wanted)
        {
            y = Math.max(wanted, y - SPEED_Y);
        }
    }

    /**
     * Place the head at (x - 36, y - 22) plus the offset of its picture, and its parts at their points.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param jump {@code true} to place it without a move drawn in between.
     */
    private void place(Actors actors, long id, Actor actor, boolean jump)
    {
        final BossPart part = BossPart.get(actors);
        final double left = Scale.toMeters((double) x - HEAD_X);
        final double top = part.toMetersY((double) (y >> FRACTION) - HEAD_Y);
        final Transformable transformable = actors.getTransformable(id);
        if (jump)
        {
            transformable.setPosition(left, top);
            transformable.setPreviousPosition(left, top);
        }
        else
        {
            actor.setMotion(left - transformable.getX(), top - transformable.getY());
        }
        final ActorAnimation animation = actor.getAnimation();
        actor.setOffset(animation.getFrameOffsetX(), animation.getFrameOffsetY());
        for (int i = 0; i < parts.length; i++)
        {
            if (actors.exists(parts[i]) && actors.get(parts[i]).getBehaviour() instanceof final PassivePart neck)
            {
                neck.setPlace(Scale.toMeters(neckX[PART_POINTS[i]]), part.toMetersY(neckY[PART_POINTS[i]]));
            }
        }
    }

    /**
     * Get the state.
     *
     * @return {@link #WATCH}, {@link #ATTACK} or {@link #BEAM}.
     */
    int getState()
    {
        if (beamPhase >= 0)
        {
            return BEAM;
        }
        return attacking ? ATTACK : WATCH;
    }

    /**
     * Get the point 0 of the neck, x.
     *
     * @return The x, pixels.
     */
    int getX()
    {
        return x;
    }

    /**
     * Get a point of the neck.
     *
     * @param index The point, 0 to 14.
     * @return The x and the y, pixels.
     */
    int[] getPoint(int index)
    {
        return new int[]
        {
            neckX[index], neckY[index]
        };
    }

    /**
     * Get the heading.
     *
     * @return The heading, 0 to 48.
     */
    int getHeading()
    {
        return heading;
    }

    /**
     * Get the pause of the attack.
     *
     * @return The steps left.
     */
    int getPause()
    {
        return pauseSteps;
    }

    /**
     * Get the counter of the beam.
     *
     * @return The counter.
     */
    int getBeamCounter()
    {
        return beamCounter;
    }

    /**
     * Get its neck parts.
     *
     * @return The parts.
     */
    long[] getParts()
    {
        return parts.clone();
    }
}
