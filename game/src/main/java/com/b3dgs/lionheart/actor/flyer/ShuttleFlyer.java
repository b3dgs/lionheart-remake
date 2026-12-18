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
package com.b3dgs.lionheart.actor.flyer;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 26: a flying shell going back and forth between two points (docs/reference/specs/objects-swamp-tower.md, "Type
 * 26: flying shell"). A hit stuns it: it stops, harmless, and the hero can walk on it; 40 steps before the end of the
 * pause it shakes and can be hit again. It cannot die.
 * 
 * <p>
 * Parameters 1 and 2: the target, tiles from the top left of the map; 3: the speed, 16 for 1 pixel per step; 4: the
 * pause after a hit, steps. Value of the type file: {@code shellEnemy}, the object of the set of its shell (type 25),
 * created in its first step, given its picture and its bit in the next one (once in the world), placed by it at each
 * step: part 0 of {@code move} flying, 1 stunned, 2 shaking.
 */
public final class ShuttleFlyer implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of the shell. */
    public static final String SHELL_ENEMY = "shellEnemy";
    /** Steps of the pause left when it can be hit again and shakes. */
    public static final int SHAKE = 40;
    /** Steps of the shaking. */
    public static final int WARN = 28;
    /** Steps of flash after a hit. */
    public static final int FLASH = 5;
    /** Bobbing of the picture, pixels, by quarter of the wave ({@code u}). */
    static final int[] WAVE =
    {
        0, 1, 2, 3, 4, 3, 2, 1, 0, -1
    };
    /** Shaking of the picture, pixels, by half of the warning ({@code t}). */
    static final int[] SHAKING =
    {
        0, 1, 0, -1, -1, 0, 1, -1, 0, 1, 0, 1, -1, 0, 1
    };
    /** Length of the wave, steps. */
    private static final int WAVE_LENGTH = 40;
    /** Shift of the wave to its quarter. */
    private static final int WAVE_SHIFT = 2;
    /** Place of the shell right of the position, pixels. */
    private static final int SHELL_X = 8;
    /** Place of the shell over the position, pixels. */
    private static final int SHELL_Y = 5;
    /** Parameter of the pause. */
    private static final int PARAM_PAUSE = 4;

    /** The line. */
    private final Line line = new Line();
    /** The shell, {@link World#NO_OBJECT} before the first step. */
    private long shell = World.NO_OBJECT;
    /** {@code true} once the shell is created. */
    private boolean created;
    /** {@code true} once the shell has its picture and its bit. */
    private boolean shellReady;
    /** Count of the wave, 0 to 39. */
    private int wave;
    /** Steps of shaking left. */
    private int warn;
    /** Steps of the pause left. */
    private int pause;

    /**
     * Create the behaviour.
     */
    public ShuttleFlyer()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE);
        line.start(actors, actor.getRecord());
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!created)
        {
            created = true;
            createShell(actors, id, actor);
        }
        else if (!shellReady && hasShell(actors))
        {
            shellReady = true;
            final Actor part = actors.get(shell);
            part.setBits(Actor.CHAIN);
            part.getAnimation().start(Chunks.MOVE, 0);
        }
        actor.getAnimation().advance();
        wave = (wave + 1) % WAVE_LENGTH;
        if (warn != 0)
        {
            warn--;
        }
        if (actor.getFlashSteps() != 0)
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
        }
        if (actor.getContacts().isGotHit())
        {
            stun(actors, id, actor);
        }
        final Transformable transformable = actors.getTransformable(id);
        if (pause == 0 || isPauseOver(actors, actor))
        {
            line.turn(Units.x(transformable.getX()), Units.y(transformable.getY()));
            actor.setMotion(Units.motionX(line.getSpeedX()), Units.motionY(line.getSpeedY()));
        }
        actor.setOffset(Scale.toMeters(SHAKING[warn >> 1]), -Scale.toMeters(WAVE[wave >> WAVE_SHIFT]));
        placeShell(actors, actor, transformable);
    }

    /**
     * Count the pause after a hit: it shakes and can be hit again in its last 40 steps (point 3).
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @return {@code true} if the pause is over in this step: it moves.
     */
    private boolean isPauseOver(Actors actors, Actor actor)
    {
        if (pause == SHAKE)
        {
            warn = WARN;
            actor.set(Actor.HITABLE);
            if (hasShell(actors))
            {
                actors.get(shell).getAnimation().nextPart();
            }
        }
        pause--;
        final boolean over = pause == 0;
        if (over)
        {
            actor.set(Actor.DAMAGING);
            actor.clear(Actor.WALKABLE);
        }
        return over;
    }

    /**
     * Put the shell at the new position with the offsets, and give it the flash (point 6).
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param transformable Its position.
     */
    private void placeShell(Actors actors, Actor actor, Transformable transformable)
    {
        if (hasShell(actors))
        {
            final Actor part = actors.get(shell);
            actors.getTransformable(shell)
                  .setPosition(transformable.getX()
                               + actor.getMotionX()
                               + actor.getOffsetX()
                               + Scale.toMeters(SHELL_X),
                               transformable.getY()
                               + actor.getMotionY()
                               + actor.getOffsetY()
                               + Scale.toMeters(SHELL_Y));
            part.setFlashSteps(actor.getFlashSteps());
        }
    }

    /**
     * Stunned by a hit (point 2).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void stun(Actors actors, long id, Actor actor)
    {
        actors.sound(id, HitCheck.SOUND_HIT);
        if (hasShell(actors))
        {
            actors.get(shell).getAnimation().start(Chunks.MOVE, 1);
        }
        actor.setFlashSteps(FLASH);
        actor.clear(Actor.HITABLE | Actor.DAMAGING);
        actor.set(Actor.WALKABLE);
        pause = actor.getRecord().getParam(PARAM_PAUSE);
    }

    /**
     * Create the shell, in front, a part of its chain.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void createShell(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = Units.getKind(actors, actor, SHELL_ENEMY);
        if (kind == null)
        {
            return;
        }
        final Transformable transformable = actors.getTransformable(id);
        shell = Units.createPart(actors,
                                 kind,
                                 transformable.getX() + Scale.toMeters(SHELL_X),
                                 transformable.getY() + Scale.toMeters(SHELL_Y),
                                 Placed.FORE_ENEMY);
        actor.setChainNext(shell);
    }

    /**
     * Tell if the shell lives.
     * 
     * @param actors The actors of the play.
     * @return {@code true} if it lives.
     */
    private boolean hasShell(Actors actors)
    {
        return shell != World.NO_OBJECT && actors.getSimulation().getWorld().isAlive(shell);
    }

    /**
     * Get the pause left.
     * 
     * @return The steps of the pause left, 0 when it flies.
     */
    public int getPause()
    {
        return pause;
    }

    /**
     * Get the shell.
     * 
     * @return The shell, {@link World#NO_OBJECT} before the first step.
     */
    public long getShell()
    {
        return shell;
    }

    /**
     * Get the stored speed x.
     * 
     * @return The speed, 16.16, positive to the left.
     */
    public int getSpeedX()
    {
        return line.getSpeedX();
    }
}
