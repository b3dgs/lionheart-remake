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
package com.b3dgs.lionheart.actor.thrower;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;

/**
 * Type 66: the catapult of the ship (docs/reference/specs/objects-castle-flight.md, "66 Katapult"). Its first step
 * puts its stone on it; the first stroke, of any strength, throws the stone with the speed of its parameters. Its
 * contact does not hurt.
 *
 * <p>
 * Parameters 1 and 2: the speed of the stone to the right and upwards, in 1/16; parameter 1 below 0 takes the left
 * animation. Values of the type file: {@code stoneEnemy} the object of the set of the stone, {@code stoneSound} the
 * effect of the throw.
 */
public final class Catapult implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of the stone. */
    public static final String STONE_ENEMY = "stoneEnemy";
    /** Name of the value of the type file: the effect of the throw. */
    public static final String STONE_SOUND = "stoneSound";
    /** Place of the stone from the position, pixels: (0, 22), or (64, 22) to the left. */
    static final int STONE_Y = 22;
    /** Place of the stone of a catapult to the left, pixels. */
    static final int STONE_LEFT_X = 64;
    /** Factor of a speed in 1/16 into 16.16. */
    static final int SIXTEENTH = 4096;
    /** Part of the animation to the right. */
    private static final int RIGHT = 0;
    /** Part of the animation to the left. */
    private static final int LEFT = 2;
    /** Parameter of the speed x. */
    private static final int PARAM_X = 1;
    /** Parameter of the speed up. */
    private static final int PARAM_UP = 2;

    /** The stone, {@link World#NO_OBJECT} before its first step. */
    private long stone = World.NO_OBJECT;
    /** {@code true} once thrown. */
    private boolean thrown;

    /**
     * Create the behaviour.
     */
    public Catapult()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE);
        actor.getAnimation().start(Chunks.MOVE, actor.getRecord().getParam(PARAM_X) < 0 ? LEFT : RIGHT);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        if (stone == World.NO_OBJECT)
        {
            stone = load(actors, id, actor, placed.getParam(PARAM_X) < 0);
        }
        actor.getAnimation().advance();
        if (!thrown && actor.getContacts().isGotHit())
        {
            thrown = true;
            ActorUnits.sound(actors, id, actor, STONE_SOUND);
            actor.getAnimation().nextPart();
            if (actors.exists(stone) && actors.get(stone).getBehaviour() instanceof final CatapultStone free)
            {
                free.free(placed.getParam(PARAM_X) * SIXTEENTH, -placed.getParam(PARAM_UP) * SIXTEENTH);
            }
        }
    }

    /**
     * Put the stone on the catapult, at (x, y + 22), or (x + 64, y + 22) to the left.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param left {@code true} to the left.
     * @return The stone, its own object if none (objects-castle-flight.md, "Edge cases").
     */
    private static long load(Actors actors, long id, Actor actor, boolean left)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, STONE_ENEMY);
        long created = id;
        if (kind != null)
        {
            final Transformable transformable = actors.getTransformable(id);
            created = ActorUnits.launch(actors,
                                   kind,
                                   ActorUnits.x(transformable.getX()) + (left ? STONE_LEFT_X : 0),
                                   ActorUnits.y(transformable.getY()) + STONE_Y,
                                   Placed.LARGE_WINDOW);
        }
        return created;
    }

    /**
     * Tell whether the stone is thrown.
     *
     * @return {@code true} after the first stroke.
     */
    public boolean isThrown()
    {
        return thrown;
    }

    /**
     * Get the stone.
     *
     * @return The object of the stone.
     */
    public long getStone()
    {
        return stone;
    }
}
