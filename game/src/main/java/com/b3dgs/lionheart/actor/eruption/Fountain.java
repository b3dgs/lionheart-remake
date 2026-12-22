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
package com.b3dgs.lionheart.actor.eruption;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 48: a column of lava that rises and falls, with an optional stone on it (docs/reference/specs/
 * objects-swamp-tower.md, "Type 48: fountain"). It hurts, cannot be hit, and is drawn only above 20 pixels under its
 * record.
 *
 * <p>
 * Parameter 1: the pause when down, steps; 2: the pause when up, steps; 3: the height, pieces of 32 pixels; 4: the
 * speed, pixels per step. Bits of the record: 0 carries a stone; 1 waits for the hero to stand on the stone. Values of
 * the type file: {@value #PIECE_ENEMY} and {@value #STONE_ENEMY} the objects of the set of a piece (type 49) and of the
 * stone (type 50), {@value #RISE_SOUND} the effect of the rise, {@value #TOP_SOUND} the effect at the top with a stone.
 */
public final class Fountain implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a piece. */
    public static final String PIECE_ENEMY = "pieceEnemy";
    /** Name of the value of the type file: the object of the set of the stone. */
    public static final String STONE_ENEMY = "stoneEnemy";
    /** Name of the value of the type file: the effect of the rise (43). */
    public static final String RISE_SOUND = "riseSound";
    /** Name of the value of the type file: the effect at the top, with a stone (45). */
    public static final String TOP_SOUND = "topSound";
    /** Mode down. */
    public static final int DOWN = 0;
    /** Mode rising. */
    public static final int RISING = 1;
    /** Mode up. */
    public static final int UP = 2;
    /** Mode falling. */
    public static final int FALLING = 3;
    /** Bit of the record: carries a stone. */
    static final int BIT_STONE = 1;
    /** Bit of the record: waits for the hero on the stone. */
    static final int BIT_WAIT = 2;
    /** Height of a piece, pixels. */
    static final int PIECE = 32;
    /** Margin of the count of pieces ({@code (high + 24) >> 5}). */
    static final int PIECE_MARGIN = 24;
    /** Shift of the count of pieces. */
    static final int PIECE_SHIFT = 5;
    /** Lines under the record under which it is not drawn ({@code y + 20}). */
    static final int CLIP = 20;
    /** Shift of the fountain to the left at its first step, pixels ({@code x - 8}). */
    static final int SHIFT_X = 8;
    /** Height of the stone over the fountain at its creation, pixels ({@code y - 16}). */
    static final int STONE_Y = 16;
    /** Place of a piece right of the fountain and under it, pixels ({@code x + 8}, {@code y + 8}). */
    static final int PIECE_PLACE = 8;
    /** Rounding of the height of a piece ({@code (old + 15) & -16}). */
    private static final int PIECE_ROUND = 15;
    /** Mask of the height of a piece. */
    private static final int PIECE_MASK = -16;
    /** Parameter of the pause down. */
    private static final int PARAM_DOWN = 1;
    /** Parameter of the pause up. */
    private static final int PARAM_UP = 2;
    /** Parameter of the height. */
    private static final int PARAM_HEIGHT = 3;
    /** Parameter of the speed. */
    private static final int PARAM_SPEED = 4;

    /** The pieces, from the lowest. */
    private final List<Long> pieces = new ArrayList<>();
    /** The mode. */
    private int mode;
    /** The counter of the pause. */
    private int timer;
    /** The height of the column, pixels ({@code high}). */
    private int high;
    /** The stone, {@link World#NO_OBJECT} for none. */
    private long stone = World.NO_OBJECT;
    /** {@code true} once the first step is done. */
    private boolean started;

    /**
     * Create the behaviour.
     */
    public Fountain()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.DAMAGING);
        actor.setHitPoints(Actor.CANNOT_BE_HIT);
        actor.getAnimation().start(Chunks.MOVE);
        actor.setClip(actors.getTransformable(id).getY() - Scale.toMeters(CLIP));
        mode = DOWN;
        timer = actor.getRecord().getParam(PARAM_DOWN);
        high = 0;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final Transformable transformable = actors.getTransformable(id);
        if (!started)
        {
            started = true;
            start(actors, actor, transformable);
        }
        actor.getAnimation().advance();
        final Placed placed = actor.getRecord();
        switch (mode)
        {
            case DOWN -> down(actors, id, actor, placed);
            case RISING -> rise(actors, id, actor, placed, transformable);
            case UP -> up(actors, placed);
            default -> fall(actors, id, placed);
        }
        actor.setOffset(0.0, Scale.toMeters(high));
        if (actors.exists(stone) && actors.get(stone).getBehaviour() instanceof final FountainStone carried)
        {
            carried.setLine(ActorUnits.y(transformable.getY()) - high);
        }
    }

    /**
     * The first step: the stone, then the shift to the left.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param transformable Its position.
     */
    private void start(Actors actors, Actor actor, Transformable transformable)
    {
        final int x = ActorUnits.x(transformable.getX());
        final int y = ActorUnits.y(transformable.getY());
        final ActorKind kind = ActorUnits.getKind(actors, actor, STONE_ENEMY);
        if ((actor.getRecord().getFlags() & BIT_STONE) != 0 && kind != null)
        {
            stone = ActorUnits.launch(actors, kind, x, y - STONE_Y, Placed.LARGE_WINDOW);
            actors.get(stone).set(Actor.CHAIN);
            actor.setChainNext(stone);
        }
        final double left = transformable.getX() - Scale.toMeters(SHIFT_X);
        transformable.setPosition(left, transformable.getY());
        transformable.setPreviousPosition(left, transformable.getY());
    }

    /**
     * Tell if the hero stands on the stone.
     *
     * @param actors The actors of the play.
     * @return {@code true} if a hero stands on it.
     */
    private boolean isStoneStoodOn(Actors actors)
    {
        return actors.exists(stone) && actors.get(stone).getContacts().isStoodOn();
    }

    /**
     * Mode down: the pause, then the rise.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param placed Its record.
     */
    private void down(Actors actors, long id, Actor actor, Placed placed)
    {
        if ((placed.getFlags() & BIT_WAIT) != 0 && !isStoneStoodOn(actors))
        {
            return;
        }
        timer--;
        if (timer < 0)
        {
            mode = RISING;
            ActorUnits.sound(actors, id, actor, RISE_SOUND, true);
        }
    }

    /**
     * Mode rising: up by the speed, a new piece at each 32 pixels, the top brought back to its height.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param placed Its record.
     * @param transformable Its position.
     */
    private void rise(Actors actors, long id, Actor actor, Placed placed, Transformable transformable)
    {
        final int speed = placed.getParam(PARAM_SPEED);
        high += speed;
        final int count = high + PIECE_MARGIN >> PIECE_SHIFT;
        if (count == pieces.size())
        {
            return;
        }
        if (count > placed.getParam(PARAM_HEIGHT))
        {
            high &= -PIECE;
            mode = UP;
            timer = placed.getParam(PARAM_UP);
            if (stone != World.NO_OBJECT)
            {
                ActorUnits.sound(actors, id, actor, TOP_SOUND, true);
            }
        }
        else
        {
            addPiece(actors, id, actor, transformable, high - speed);
        }
    }

    /**
     * Add a piece at the end of the chain, in step with the previous one.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param transformable Its position.
     * @param old The height before this step, pixels.
     */
    private void addPiece(Actors actors, long id, Actor actor, Transformable transformable, int old)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, PIECE_ENEMY);
        if (kind == null)
        {
            return;
        }
        final int x = ActorUnits.x(transformable.getX()) + PIECE_PLACE;
        final int y = ActorUnits.y(transformable.getY()) + PIECE_PLACE - (old + PIECE_ROUND & PIECE_MASK);
        final long piece = ActorUnits.launch(actors, kind, x, y, Placed.LARGE_WINDOW);
        final Actor added = actors.get(piece);
        added.set(Actor.CHAIN);
        added.setClip(actor.getClip());
        final long last = getLast(id);
        if (!pieces.isEmpty())
        {
            final Actor previous = actors.get(pieces.get(pieces.size() - 1).longValue());
            final int frames = added.getAnimation().getFrameCount();
            for (int i = 0; i < frames && added.getAnimation().getIndex() != previous.getAnimation().getIndex(); i++)
            {
                added.getAnimation().advance();
            }
        }
        actors.get(last).setChainNext(piece);
        pieces.add(Long.valueOf(piece));
    }

    /**
     * Get the last object of the chain.
     *
     * @param id The fountain.
     * @return The last piece, else the stone, else the fountain.
     */
    private long getLast(long id)
    {
        if (!pieces.isEmpty())
        {
            return pieces.get(pieces.size() - 1).longValue();
        }
        return stone == World.NO_OBJECT ? id : stone;
    }

    /**
     * Mode up: the pause, held while the hero stands on the stone of a fountain that waits for him.
     *
     * @param actors The actors of the play.
     * @param placed Its record.
     */
    private void up(Actors actors, Placed placed)
    {
        if ((placed.getFlags() & BIT_WAIT) != 0 && isStoneStoodOn(actors))
        {
            return;
        }
        timer--;
        if (timer < 0)
        {
            mode = FALLING;
        }
    }

    /**
     * Mode falling: down by the speed, the last piece removed at each 32 pixels.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param placed Its record.
     */
    private void fall(Actors actors, long id, Placed placed)
    {
        high -= placed.getParam(PARAM_SPEED);
        if (high <= 0)
        {
            high = 0;
            mode = DOWN;
            timer = placed.getParam(PARAM_DOWN);
        }
        else if ((high + PIECE_MARGIN >> PIECE_SHIFT) != pieces.size() && !pieces.isEmpty())
        {
            final long last = pieces.remove(pieces.size() - 1).longValue();
            if (actors.exists(last))
            {
                actors.erase(last);
            }
            final long before = getLast(id);
            if (actors.exists(before))
            {
                actors.get(before).setChainNext(World.NO_OBJECT);
            }
        }
    }

    /**
     * Get the mode.
     *
     * @return {@link #DOWN}, {@link #RISING}, {@link #UP} or {@link #FALLING}.
     */
    public int getMode()
    {
        return mode;
    }

    /**
     * Get the height of the column.
     *
     * @return The height, pixels.
     */
    public int getHigh()
    {
        return high;
    }

    /**
     * Get the pieces.
     *
     * @return The pieces, from the lowest.
     */
    public long[] getPieces()
    {
        return pieces.stream().mapToLong(Long::longValue).toArray();
    }

    /**
     * Get the stone.
     *
     * @return The stone, {@link World#NO_OBJECT} for none.
     */
    public long getStone()
    {
        return stone;
    }
}
