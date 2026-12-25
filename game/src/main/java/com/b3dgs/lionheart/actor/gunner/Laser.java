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
package com.b3dgs.lionheart.actor.gunner;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.boss.BossRandom;
import com.b3dgs.lionheart.core.OriginalRandom;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 71: the laser gun of the ship (docs/reference/specs/objects-castle-flight.md, "71 Laser"). Off for its pause,
 * it warns with two flashes for 31 steps, lowers one of them 8 pixels by step to the ground, then burns with a beam
 * for its burning time, and goes off again. Its contact hurts; 65 hit points, each hit followed by 15 steps without
 * hits, without sound; at 0 or less the gun and its parts explode. While it burns, dust
 * ({@link LaserDust}) flies from the place where the beam meets the ground, as with a fast processor (requirement P9).
 *
 * <p>
 * Parameter 1: the pause; 2: the burning time, steps. Values of the type file: {@code flashEnemy},
 * {@code beamEnemy} and {@code dustEnemy} the objects of the set of the flashes, of the beam and of the dust,
 * {@code warnSound} the effect of the warning.
 */
public final class Laser implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a flash. */
    public static final String FLASH_ENEMY = "flashEnemy";
    /** Name of the value of the type file: the object of the set of the beam. */
    public static final String BEAM_ENEMY = "beamEnemy";
    /** Name of the value of the type file: the object of the set of the dust. */
    public static final String DUST_ENEMY = "dustEnemy";
    /** Name of the value of the type file: the effect of the warning. */
    public static final String WARN_SOUND = "warnSound";
    /** Phase: off. */
    public static final int OFF = 0;
    /** Phase: the flashes warn. */
    public static final int WARN = 1;
    /** Phase: a flash goes down to the ground. */
    public static final int LOWER = 2;
    /** Phase: the beam burns. */
    public static final int BURN = 3;
    /** Steps without hits after a hit. */
    static final int FLASH = 15;
    /** Counter of the warning. */
    static final int WARNING = 30;
    /** Shift of the gun left of its column, pixels: x = (x rounded down to 16) - 3. */
    static final int SHIFT = 3;
    /** Line of the flashes under the gun, pixels ({@code y + 16}). */
    static final int FLASH_Y = 16;
    /** Line of the beam under the gun, pixels ({@code y + 24}). */
    static final int BEAM_Y = 24;
    /** Lines of the flash over the ground at the end of its fall ({@code ground - 10}). */
    static final int OVER_GROUND = 10;
    /** Fall of the flash by step, pixels. */
    static final int LOWER_STEP = 8;
    /** Lines of the beam drawn under the flash ({@code A.y + 8}). */
    static final int CUT = 8;
    /** Place of a dust right of and under the first flash, pixels ({@code A.x + 3}, {@code A.y + 3}). */
    static final int DUST_SHIFT = 3;
    /** Least steps between two dusts. */
    static final int DUST_MIN = 4;
    /** Lengths of the time between two dusts: 4 to 7 steps. */
    static final int DUST_RANGE = 4;
    /** Mask of a column of a tile. */
    private static final int COLUMN = ~15;
    /** Width of a tile minus one, pixels. */
    private static final int TILE_LAST = 15;
    /**
     * Cells of the search of the ground: down to the bottom of the map
     * (a choice of the remake: enough cells for any map).
     */
    private static final int GROUND_CELLS = 128;
    /** Parameter of the pause. */
    private static final int PARAM_PAUSE = 1;
    /** Parameter of the burning time. */
    private static final int PARAM_BURN = 2;

    /** The phase. */
    private int phase = OFF;
    /** Steps of the phase left. */
    private int counter;
    /** The first flash, the one that goes down. */
    private long flashA = World.NO_OBJECT;
    /** The second flash. */
    private long flashB = World.NO_OBJECT;
    /** The beam. */
    private long beam = World.NO_OBJECT;
    /** The line where the first flash stops, pixels, y downwards. */
    private int bottom;
    /** The random numbers of the dust, a decoration: apart from those of the play, which it never changes. */
    private final OriginalRandom random = BossRandom.create();
    /** Steps of burning left before the next dust. */
    private int dust;
    /** {@code true} after the first step. */
    private boolean placed;

    /**
     * Create the behaviour.
     */
    public Laser()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE);
        counter = actor.getRecord().getParam(PARAM_PAUSE);
        random.reseed(actor.getRecord().getRecord() << 1 | 1);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final Transformable transformable = actors.getTransformable(id);
        if (!placed)
        {
            placed = true;
            final int x = (ActorUnits.x(transformable.getX()) & COLUMN) - SHIFT;
            transformable.setPosition(Scale.toMeters(x), transformable.getY());
            transformable.setPreviousPosition(Scale.toMeters(x), transformable.getY());
        }
        if (hit(actors, id, actor))
        {
            return;
        }
        actor.getAnimation().advance();
        switch (phase)
        {
            case OFF -> off(actors, id, actor);
            case WARN -> warn(actors, id);
            case LOWER -> lower(actors, id, actor);
            default -> burn(actors, actor);
        }
    }

    /**
     * Take a hit (objects-castle-flight.md, "71 Laser"): 15 steps without hits, no sound; at 0 or less the gun and its
     * parts explode.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} if it exploded.
     */
    private boolean hit(Actors actors, long id, Actor actor)
    {
        boolean exploded = false;
        if (actor.getFlashSteps() > 0)
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
        }
        else if (actor.getContacts().isGotHit())
        {
            actor.setFlashSteps(FLASH);
            actor.hit(actor.getContacts().getStrength());
            if (actor.getHitPoints() <= 0)
            {
                explode(actors, flashA);
                explode(actors, flashB);
                explode(actors, beam);
                actors.explode(id);
                exploded = true;
            }
        }
        return exploded;
    }

    /**
     * Explode a part if it exists.
     *
     * @param actors The actors of the play.
     * @param part The part.
     */
    private static void explode(Actors actors, long part)
    {
        if (part != World.NO_OBJECT && actors.exists(part))
        {
            actors.explode(part);
        }
    }

    /**
     * Off: after the pause the two flashes appear under the gun and warn.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void off(Actors actors, long id, Actor actor)
    {
        counter--;
        if (counter < 0)
        {
            final ActorKind kind = ActorUnits.getKind(actors, actor, FLASH_ENEMY);
            if (kind != null)
            {
                final Transformable transformable = actors.getTransformable(id);
                final int x = ActorUnits.x(transformable.getX()) + TILE_LAST & COLUMN;
                final int y = ActorUnits.y(transformable.getY()) + FLASH_Y;
                flashA = ActorUnits.launch(actors, kind, x, y, Placed.LARGE_WINDOW);
                flashB = ActorUnits.launch(actors, kind, x, y, Placed.LARGE_WINDOW);
            }
            counter = WARNING;
            ActorUnits.sound(actors, id, actor, WARN_SOUND);
            phase = WARN;
        }
    }

    /**
     * Warn: 31 steps, then the lowering in the same step.
     *
     * @param actors The actors of the play.
     * @param id The object.
     */
    private void warn(Actors actors, long id)
    {
        counter--;
        if (counter < 0)
        {
            final Transformable transformable = actors.getTransformable(id);
            final double ground = ActorUnits.ground(actors,
                                               transformable.getX(),
                                               transformable.getY() - Scale.toMeters(FLASH_Y),
                                               GROUND_CELLS);
            bottom = Double.isNaN(ground) ? Integer.MAX_VALUE : ActorUnits.y(ground) - OVER_GROUND;
            phase = LOWER;
            lower(actors, id, actors.get(id));
        }
    }

    /**
     * Lower the first flash by 8 pixels; under the line of the ground it stops there and the beam appears.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void lower(Actors actors, long id, Actor actor)
    {
        if (flashA == World.NO_OBJECT || !actors.exists(flashA))
        {
            return;
        }
        final Transformable flash = actors.getTransformable(flashA);
        final int y = ActorUnits.y(flash.getY()) + LOWER_STEP;
        if (y > bottom)
        {
            flash.setPosition(flash.getX(), -Scale.toMeters(bottom));
            final ActorKind kind = ActorUnits.getKind(actors, actor, BEAM_ENEMY);
            if (kind != null)
            {
                final Transformable transformable = actors.getTransformable(id);
                beam = ActorUnits.launch(actors,
                                    kind,
                                    ActorUnits.x(transformable.getX()) + TILE_LAST & COLUMN,
                                    ActorUnits.y(transformable.getY()) + BEAM_Y,
                                    Placed.LARGE_WINDOW);
                actors.get(beam).setClip(-Scale.toMeters((double) bottom + CUT));
            }
            counter = actor.getRecord().getParam(PARAM_BURN);
            dust = 0;
            phase = BURN;
        }
        else
        {
            flash.setPosition(flash.getX(), -Scale.toMeters(y));
        }
    }

    /**
     * Burn: dust, then after the burning time all the parts are removed and the gun is off for its pause.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void burn(Actors actors, Actor actor)
    {
        dust(actors, actor);
        counter--;
        if (counter < 0)
        {
            erase(actors, flashA);
            erase(actors, flashB);
            erase(actors, beam);
            counter = actor.getRecord().getParam(PARAM_PAUSE);
            phase = OFF;
        }
    }

    /**
     * Make a dust at the first flash, where the beam meets the ground, every 4 to 7 steps at random, as the fast
     * processor does (requirement P9).
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void dust(Actors actors, Actor actor)
    {
        dust--;
        if (dust <= 0 && flashA != World.NO_OBJECT && actors.exists(flashA))
        {
            dust = random.next() % DUST_RANGE + DUST_MIN;
            final ActorKind kind = ActorUnits.getKind(actors, actor, DUST_ENEMY);
            if (kind != null)
            {
                final Transformable flash = actors.getTransformable(flashA);
                ActorUnits.launch(actors,
                             kind,
                             ActorUnits.x(flash.getX()) + DUST_SHIFT,
                             ActorUnits.y(flash.getY()) + DUST_SHIFT,
                             Placed.LARGE_WINDOW);
            }
        }
    }

    /**
     * Remove a part if it exists.
     *
     * @param actors The actors of the play.
     * @param part The part.
     */
    private static void erase(Actors actors, long part)
    {
        if (part != World.NO_OBJECT && actors.exists(part))
        {
            actors.erase(part);
        }
    }

    /**
     * Get the phase.
     *
     * @return {@link #OFF}, {@link #WARN}, {@link #LOWER} or {@link #BURN}.
     */
    public int getPhase()
    {
        return phase;
    }

    /**
     * Get the beam.
     *
     * @return The object of the beam, {@link World#NO_OBJECT} before the first burning.
     */
    public long getBeam()
    {
        return beam;
    }

    /**
     * Get the first flash.
     *
     * @return The object, {@link World#NO_OBJECT} before the first warning.
     */
    public long getFlash()
    {
        return flashA;
    }
}
