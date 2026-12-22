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
package com.b3dgs.lionheart.actor.effect;

import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * Types 10 and 11: an explosion, or the stars of a pickup (docs/reference/specs/objects-common.md, "Type 10: big
 * explosion", "Type 11: small explosion"). No contact, no hit, no motion: it plays its animation and is removed at its
 * end or at its loop. The big explosion asks for the effect of the explosion every 8 steps, four times, and, as on a
 * fast Amiga everywhere (requirement P9), creates a small explosion in front each time.
 * 
 * <p>
 * Values of the type file: {@code "sound"} (boolean, default {@code true}): {@code false} in world 6, where the big
 * explosion makes no sound of its own.
 */
public final class Explosion implements ActorBehaviour
{
    /** Name of the value that tells if the big explosion makes its sound. */
    public static final String VALUE_SOUND = "sound";
    /** Steps between two sounds of the big explosion (objects-common.md, "Type 10", 2). */
    public static final int PERIOD = 8;
    /** Sounds of the big explosion, and small explosions with them (objects-common.md, "Type 10"). */
    public static final int EXPLOSION_SOUNDS = 4;
    /**
     * Number of changes of the note of the effect, -2 to 1, drawn even when the sound is refused (objects-common.md,
     * "Type 10", 2.2; game-loop.md, "All uses": + (r and 3) - 2).
     */
    public static final int NOTES = 4;
    /** Lowest change of the note of the effect, in half tones. */
    public static final int LOWEST_NOTE = -2;
    /** Offset of a small explosion from the top left of the box, 8 pixels (objects-common.md, "Type 10", 2.3). */
    private static final double SMALL_OFFSET = Scale.toMeters(8.0);
    /** Horizontal offsets of the small explosions, pixels, by the sounds left after the change: 0, 1, 2, 3. */
    private static final int[] SMALL_X =
    {
        12, -12, 10, -13
    };
    /** Vertical offsets of the small explosions, pixels, downwards, by the sounds left after the change. */
    private static final int[] SMALL_Y =
    {
        8, -8, -12, 6
    };

    /** Steps counted. */
    private int counted;
    /** Sounds left. */
    private int remaining = EXPLOSION_SOUNDS;
    /** Change of the note of the last sound, in half tones. */
    private int variant;

    /**
     * Create the behaviour.
     */
    public Explosion()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.STAR);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (actor.getAnimation().advance() != ActorAnimation.RUNNING)
        {
            actors.erase(id);
        }
        else if (actor.getType() == EffectRegistry.BIG_EXPLOSION)
        {
            counted++;
            if (counted % PERIOD == 0 && remaining != 0)
            {
                remaining--;
                sound(actors, id, actor);
                small(actors, id);
            }
        }
    }

    /**
     * Ask for the sound of the explosion with a change of its note drawn with the randomness of the world, -2 to 1
     * half tones, unless the type file forbids it.
     * 
     * @param actors The actors of the play.
     * @param id The big explosion.
     * @param actor Its trait.
     */
    private void sound(Actors actors, long id, Actor actor)
    {
        if (actor.getKind().getBoolean(VALUE_SOUND, true))
        {
            actors.soundAlways(id, Actors.SOUND_EXPLOSION);
            variant = actors.getRandom().nextInt(NOTES) + LOWEST_NOTE;
            actors.getSimulation().getEvents().soundNote(variant, actors.getLeft(id), actors.getTop(id));
        }
    }

    /**
     * Create a small explosion in front, at its place for the sounds left (objects-common.md, "Type 10", 2.3).
     * 
     * @param actors The actors of the play.
     * @param id The big explosion.
     */
    private void small(Actors actors, long id)
    {
        final ActorKind kind = actors.getSet().getRole(ActorSet.EXPLOSION_SMALL);
        if (kind != null)
        {
            final double x = actors.getLeft(id) + SMALL_OFFSET + Scale.toMeters(SMALL_X[remaining]);
            final double top = actors.getTop(id) - SMALL_OFFSET - Scale.toMeters(SMALL_Y[remaining]);
            actors.create(kind, Placed.at(kind.getType(), x, top, 0), x, top, Actors.CREATED_DELAY, true);
        }
    }

    /**
     * Get the change of the note of the last sound.
     * 
     * @return The change, {@link #LOWEST_NOTE} to {@link #LOWEST_NOTE} + {@link #NOTES} - 1 half tones, 0 before the
     *         first sound.
     */
    public int getNotes()
    {
        return variant;
    }

    /**
     * Get the sounds left.
     * 
     * @return The sounds left, 0 to {@link #EXPLOSION_SOUNDS}.
     */
    public int getRemaining()
    {
        return remaining;
    }
}
