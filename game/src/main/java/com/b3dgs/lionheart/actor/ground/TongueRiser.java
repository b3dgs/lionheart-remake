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
package com.b3dgs.lionheart.actor.ground;

import java.util.Arrays;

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
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 24: an alien that comes out of the ground when the hero is near, opens its mouth and puts out a tongue on which
 * he can walk (docs/reference/specs/objects-swamp-tower.md, "Type 24: alien with a tongue"). A hit on the body does no
 * damage; the hits on the tongue take its points. Killed, the tongue goes back exploding piece by piece, and the alien
 * stays hidden until it is created again. It is not drawn below the bottom of its area ({@link Actor#getClip()}).
 * Each step its picture and its box take the offset of the frame shown, as the original reads it ({@code GetOffset},
 * objects.md): the pictures looking left are drawn 14 pixels right of the place, so that both ways the body rises
 * from the same hole; then |{@code depth}| down (point 5).
 * 
 * <p>
 * Parameter 1: the length of the tongue, in pieces; 2: the pause with the tongue out, steps; 3: the distance at which
 * it comes, pixels; 4: the hit points. Values of the type file: {@code tipEnemy} and {@code pieceEnemy} the objects of
 * the set of the tip and the pieces (type 25), {@code tongueSound} the effect of the tongue. Parts: {@code move} 0
 * opens looking right, 1 closes; 2 opens looking left, 3 closes. A part of the tongue gets its picture and its bits
 * in the step after its creation, once it is in the world, before it is shown.
 */
public final class TongueRiser implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of the tip. */
    public static final String TIP_ENEMY = "tipEnemy";
    /** Name of the value of the type file: the object of the set of a piece. */
    public static final String PIECE_ENEMY = "pieceEnemy";
    /** Name of the value of the type file: the effect of the tongue. */
    public static final String TONGUE_SOUND = "tongueSound";
    /** Depth of the body at the start, pixels under its place. */
    public static final int DEPTH_START = -66;
    /** Depth of the hidden body. */
    public static final int HIDDEN = -68;
    /** Depth when it starts to come up. */
    public static final int RISING = 68;
    /** Rise per step. */
    public static final int RISE = 4;
    /** Steps of flash of the body after a hit. */
    public static final int FLASH_BODY = 14;
    /** Height of the hero under the bottom of the area for which it comes, pixels. */
    private static final int REACH_BELOW = 33;
    /** Base of the tongue under the position, pixels. */
    private static final int BASE_Y = 25;
    /** Base of the tongue right of the position looking right, pixels. */
    private static final int BASE_RIGHT = 48;
    /** Width of a piece, pixels. */
    private static final int PIECE = 16;
    /** Move of the tip per step, pixels. */
    private static final int TIP_STEP = 4;
    /** Steps of the tongue per piece. */
    private static final int STEPS = 4;
    /** Step of the tongue of a piece, its low bits. */
    private static final int PIECE_STEP = 2;
    /** Mask of the step of a piece. */
    private static final int PIECE_MASK = 3;
    /** Shift from a step of the tongue to its piece. */
    private static final int PIECE_SHIFT = 2;
    /** Part that opens looking left. */
    private static final int LEFT = 2;
    /** Parameter of the pause. */
    private static final int PARAM_PAUSE = 2;
    /** Parameter of the distance. */
    private static final int PARAM_DISTANCE = 3;
    /** Parameter of the hit points. */
    private static final int PARAM_HITS = 4;
    /** Flags of the record of the tip. */
    private static final int TIP_FLAGS = Placed.FORE_ENEMY | Placed.LARGE_WINDOW;
    /** Flags of the record of a piece. */
    private static final int PIECE_FLAGS = Placed.LARGE_WINDOW;

    /** Depth: above 0 rising, below 0 going down, 0 out. */
    private int depth = DEPTH_START;
    /** Step of the tongue: above 0 going out, below 0 going in, 0 none. */
    private int count;
    /** Pause with the tongue out, below 0 once killed. */
    private int pause;
    /** {@code true} when it looks right. */
    private boolean right;
    /** The tip, {@link World#NO_OBJECT} for none. */
    private long tip = World.NO_OBJECT;
    /** The pieces, {@link World#NO_OBJECT} for none. */
    private long[] pieces = new long[0];

    /**
     * Create the behaviour.
     */
    public TongueRiser()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        final Placed placed = actor.getRecord();
        actor.setBits(Actor.CHECKING | Actor.HITABLE);
        actor.setHitPoints(placed.getParam(PARAM_HITS));
        actor.setClip(placed.getY());
        actor.getAnimation().start(Chunks.STAR);
        depth = DEPTH_START;
        count = 0;
        pause = 0;
        tip = World.NO_OBJECT;
        pieces = new long[Math.max(0, placed.getParam(1))];
        Arrays.fill(pieces, World.NO_OBJECT);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (actor.getFlashSteps() != 0)
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
        }
        else if (actor.getContacts().isGotHit())
        {
            actor.setFlashSteps(FLASH_BODY);
        }
        if (depth != 0)
        {
            moveBody(actors, id, actor);
        }
        else if (count == 0)
        {
            mouth(actor);
        }
        else
        {
            tongue(actors, id, actor);
        }
        final ActorAnimation animation = actor.getAnimation();
        actor.setOffset(animation.getFrameOffsetX(), animation.getFrameOffsetY() - Scale.toMeters(Math.abs(depth)));
    }

    /**
     * Move the body up or down, and come out when the hero is near (point 2).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void moveBody(Actors actors, long id, Actor actor)
    {
        if (depth > 0)
        {
            depth -= RISE;
        }
        else
        {
            depth = Math.max(HIDDEN, depth - 1);
            if (depth == HIDDEN && pause >= 0)
            {
                comeOut(actors, id, actor);
            }
        }
    }

    /**
     * Come out when the hero is near (point 2).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void comeOut(Actors actors, long id, Actor actor)
    {
        final long hero = actors.findHero(id);
        if (hero == World.NO_OBJECT)
        {
            return;
        }
        final Placed placed = actor.getRecord();
        final int centre = ActorUnits.x(actors.getCenterX(id));
        final int heroX = ActorUnits.heroX(actors, hero);
        final boolean near = Math.abs(centre - heroX - ActorUnits.HERO_MIDDLE) <= placed.getParam(PARAM_DISTANCE);
        if (near && ActorUnits.y(placed.getY()) + REACH_BELOW >= ActorUnits.heroY(actors, hero))
        {
            depth = RISING;
            right = centre < heroX;
            actor.getAnimation().start(Chunks.MOVE, right ? 0 : LEFT);
        }
    }

    /**
     * Open or close the mouth (point 3). The opening part ends on a loop of its last picture: its end counts.
     * 
     * @param actor Its trait.
     */
    private void mouth(Actor actor)
    {
        actor.set(Actor.DAMAGING);
        final ActorAnimation animation = actor.getAnimation();
        final int code = animation.advance();
        final boolean opening = animation.getPart() == 0 || animation.getPart() == LEFT;
        if (opening && code != ActorAnimation.RUNNING)
        {
            count = 1;
        }
        else if (!opening && code == ActorAnimation.END)
        {
            actor.clear(Actor.DAMAGING);
            depth = -1;
        }
    }

    /**
     * Put the tongue out or in, and take the hits on it (point 4).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void tongue(Actors actors, long id, Actor actor)
    {
        if (pause > 0)
        {
            pause--;
            hits(actors, actor);
            return;
        }
        tongueStep(actors, id, actor);
        hits(actors, actor);
        final int length = STEPS * pieces.length;
        if (count > 0)
        {
            count++;
            if (count == length)
            {
                count = -length;
                pause = actor.getRecord().getParam(PARAM_PAUSE);
            }
        }
        else if (count < 0)
        {
            count++;
            if (count == 0)
            {
                actor.getAnimation().nextPart();
            }
        }
    }

    /**
     * Move the tongue by one step ("Tongue step").
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void tongueStep(Actors actors, long id, Actor actor)
    {
        final int c = Math.abs(count);
        final boolean out = count > 0;
        final Transformable transformable = actors.getTransformable(id);
        final double baseX = transformable.getX() + Scale.toMeters(right ? BASE_RIGHT : 0);
        final double baseTop = transformable.getY() - Scale.toMeters(BASE_Y);
        final int way = right ? 1 : -1;
        final int k = c >> PIECE_SHIFT;
        if (c == 1)
        {
            tip = out ? createTip(actors, id, actor, baseX, baseTop) : remove(actors, tip);
        }
        else
        {
            if ((c & PIECE_MASK) == PIECE_STEP && k < pieces.length)
            {
                pieces[k] = out ? createPiece(actors, actor, baseX + Scale.toMeters(way * PIECE * (double) k), baseTop)
                                : remove(actors, pieces[k]);
            }
            moveTip(actors, baseX + Scale.toMeters(way * TIP_STEP * (double) (c - 2)));
        }
    }

    /**
     * Move the tip of the tongue.
     * 
     * @param actors The actors of the play.
     * @param x The left of the tip, meters.
     */
    private void moveTip(Actors actors, double x)
    {
        if (isAlive(actors, tip))
        {
            final Transformable place = actors.getTransformable(tip);
            place.setPosition(x, place.getY());
        }
    }

    /**
     * Create the tip, harmful and with its picture at once, with the effect of the tongue.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param x The left, meters.
     * @param top The top, meters, y upwards.
     * @return The tip, {@link World#NO_OBJECT} if the set has none.
     */
    private long createTip(Actors actors, long id, Actor actor, double x, double top)
    {
        final int sound = actor.getKind().getInt(TONGUE_SOUND, -1);
        if (sound >= 0)
        {
            actors.sound(id, sound);
        }
        final long part = create(actors, actor, TIP_ENEMY, x, top, TIP_FLAGS);
        if (part != World.NO_OBJECT)
        {
            final Actor created = actors.get(part);
            created.getAnimation().start(Chunks.STAR, right ? 0 : 1);
            created.setBits(pause < 0 ? 0 : Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
        }
        return part;
    }

    /**
     * Create a piece of the tongue, walkable, with its picture.
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param x The left, meters.
     * @param top The top, meters, y upwards.
     * @return The piece, {@link World#NO_OBJECT} if the set has none.
     */
    private static long createPiece(Actors actors, Actor actor, double x, double top)
    {
        final long part = create(actors, actor, PIECE_ENEMY, x, top, PIECE_FLAGS);
        if (part != World.NO_OBJECT)
        {
            final Actor created = actors.get(part);
            created.getAnimation().start(Chunks.STAR);
            created.setBits(Actor.CHECKING | Actor.HITABLE | Actor.WALKABLE);
        }
        return part;
    }

    /**
     * Take the hits on the tongue: the first part hit gives its strength to the points of the alien ("Hits on the
     * tongue").
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void hits(Actors actors, Actor actor)
    {
        final long hit = findHit(actors);
        if (hit == World.NO_OBJECT || actors.get(hit).getFlashSteps() != 0)
        {
            return;
        }
        setFlash(actors, tip);
        for (final long piece : pieces)
        {
            setFlash(actors, piece);
        }
        actor.hit(actors.get(hit).getContacts().getStrength());
        if (actor.getHitPoints() <= 0)
        {
            killed(actors);
        }
    }

    /**
     * Killed: the tip harmless, and the tongue goes back, once.
     * 
     * @param actors The actors of the play.
     */
    private void killed(Actors actors)
    {
        if (isAlive(actors, tip))
        {
            actors.get(tip).setBits(0);
        }
        if (pause >= 0)
        {
            pause = -1;
            count = count > 0 ? -(count + 1) : count;
        }
    }

    /**
     * Find the first part of the tongue hit: the tip, then the pieces in order.
     * 
     * @param actors The actors of the play.
     * @return The part, {@link World#NO_OBJECT} for none.
     */
    private long findHit(Actors actors)
    {
        long found = isHit(actors, tip) ? tip : World.NO_OBJECT;
        for (int i = 0; found == World.NO_OBJECT && i < pieces.length; i++)
        {
            if (isHit(actors, pieces[i]))
            {
                found = pieces[i];
            }
        }
        return found;
    }

    /**
     * Tell if a part of the tongue was hit.
     * 
     * @param actors The actors of the play.
     * @param part The part.
     * @return {@code true} if it lives and was hit.
     */
    private static boolean isHit(Actors actors, long part)
    {
        return isAlive(actors, part) && actors.get(part).getContacts().isGotHit();
    }

    /**
     * Make a part of the tongue flash.
     * 
     * @param actors The actors of the play.
     * @param part The part.
     */
    private static void setFlash(Actors actors, long part)
    {
        if (isAlive(actors, part))
        {
            actors.get(part).setFlashSteps(HitCheck.FLASH_HIT);
        }
    }

    /**
     * Create a part of the tongue.
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param value The name of the value of the type file of its object.
     * @param x The left, meters.
     * @param top The top, meters, y upwards.
     * @param flags The flags of its record.
     * @return The part, {@link World#NO_OBJECT} if the set has none.
     */
    private static long create(Actors actors, Actor actor, String value, double x, double top, int flags)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, value);
        if (kind == null)
        {
            return World.NO_OBJECT;
        }
        return ActorUnits.create(actors, kind, x, top, flags);
    }

    /**
     * Remove a part of the tongue: silent, or an explosion once killed.
     * 
     * @param actors The actors of the play.
     * @param part The part.
     * @return {@link World#NO_OBJECT}.
     */
    private long remove(Actors actors, long part)
    {
        if (isAlive(actors, part) && pause < 0)
        {
            actors.explode(part);
        }
        else if (isAlive(actors, part))
        {
            actors.erase(part);
        }
        return World.NO_OBJECT;
    }

    /**
     * Tell if a part lives, or waits for the flush of its creation, and is not erased.
     * 
     * @param actors The actors of the play.
     * @param part The part.
     * @return {@code true} if it lives.
     */
    private static boolean isAlive(Actors actors, long part)
    {
        return actors.exists(part);
    }

    /**
     * Get the depth of the body.
     * 
     * @return The depth: above 0 rising, below 0 going down, 0 out.
     */
    public int getDepth()
    {
        return depth;
    }

    /**
     * Get the step of the tongue.
     * 
     * @return Above 0 going out, below 0 going in, 0 none.
     */
    public int getCount()
    {
        return count;
    }

    /**
     * Get the pause.
     * 
     * @return The steps left with the tongue out, below 0 once killed.
     */
    public int getPause()
    {
        return pause;
    }

    /**
     * Get the tip of the tongue.
     * 
     * @return The tip, {@link World#NO_OBJECT} for none.
     */
    public long getTip()
    {
        return tip;
    }
}
