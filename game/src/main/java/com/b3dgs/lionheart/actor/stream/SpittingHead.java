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
package com.b3dgs.lionheart.actor.stream;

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
import com.b3dgs.lionheart.actor.ShotParams;

/**
 * Type 63: a stone head of 7_1 that opens its mouth and spits a shot (docs/reference/specs/objects-castle-flight.md,
 * "63 StoneHead"). It can be stood on and takes hits under rule A ({@link HitCheck#FALLS}); its points are those of
 * its type file (100). Under the water ({@code realWaterLine} - 16 &lt; y) it waits, its counter standing still. The
 * mouth opens in its first step, the shot comes {@value #OPENING} + 1 steps later, the next opening p1 + 1 steps
 * later: a period of p1 + 22.
 *
 * <p>
 * Parameter 1: the pause in steps; 2: the speed of the shot in 1/16 pixel per step, below 0 to the left, where it
 * takes the third part of its animation instead of the first. Values of the type file: {@value #SHOT_ENEMY} the enemy
 * of the set of a shot, {@value #SHOT_SOUND} its effect.
 */
public final class SpittingHead implements ActorBehaviour
{
    /** Name of the value of the type file: the enemy of the set of a shot. */
    public static final String SHOT_ENEMY = "shotEnemy";
    /** Name of the value of the type file: the effect of a shot. */
    public static final String SHOT_SOUND = "shotSound";
    /** Counter of the opening of the mouth (objects-castle-flight.md, "63 StoneHead"). */
    static final int OPENING = 20;
    /** Lines over the wave under which the head is under water (objects-castle-flight.md, "63 StoneHead"). */
    static final int UNDER = 16;
    /** Place of a shot right of {@code floor(-p2 / 16)}, pixels. */
    static final int SHOT_X = 3;
    /** Place of a shot under the top, pixels (objects-castle-flight.md, "Shots and other objects created"). */
    static final int SHOT_Y = 17;
    /** Shift of the 1/16 of the speed of the shot to 16.16. */
    static final int SIXTEENTHS = 12;
    /** Shift of the 1/16 of the speed of the shot to pixels. */
    private static final int SIXTEENTH = 4;
    /** Part of the animation facing left: the third. */
    private static final int LEFT = 2;
    /** Part of the opening after the closed part. */
    private static final int OPEN = 1;
    /** Parameter of the pause. */
    private static final int PARAM_PAUSE = 1;
    /** Parameter of the speed of the shot. */
    private static final int PARAM_SPEED = 2;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** Steps before the next change, below 0 to change. */
    private int counter;
    /** {@code true} while the mouth is open: the next change is the shot. */
    private boolean opened;
    /** First part of its animation: closed. */
    private int base;
    /** Shots made. */
    private int shots;
    /** {@code true} if it was under the water in its last step. */
    private boolean underWater;

    /**
     * Create the behaviour.
     */
    public SpittingHead()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.WALKABLE);
        base = actor.getRecord().getParam(PARAM_SPEED) < 0 ? LEFT : 0;
        actor.getAnimation().start(Chunks.MOVE, base);
        counter = 0;
        opened = false;
        shots = 0;
        underWater = false;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final ActorAnimation animation = actor.getAnimation();
        // The opening is played once: a part that loops back before its start ends on the closed picture
        if (animation.advance() == ActorAnimation.LOOPED && animation.getPart() == base + OPEN)
        {
            animation.start(Chunks.MOVE, base);
        }
        if (!hits.check(actors, id, actor, HitCheck.FALLS))
        {
            underWater = StreamWater.water(actors) - UNDER < ActorUnits.y(actors.getTransformable(id).getY());
            if (!underWater)
            {
                count(actors, id, actor);
            }
        }
    }

    /**
     * Count the steps out of the water: below 0 the mouth opens, or it shoots (objects-castle-flight.md, "63
     * StoneHead").
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void count(Actors actors, long id, Actor actor)
    {
        counter--;
        if (counter < 0)
        {
            if (opened)
            {
                counter = actor.getRecord().getParam(PARAM_PAUSE);
                shoot(actors, id, actor);
            }
            else
            {
                counter = OPENING;
                actor.getAnimation().start(Chunks.MOVE, base + OPEN);
            }
            opened = !opened;
        }
    }

    /**
     * Spit a shot of type 19 that cannot be destroyed, at the speed p2 / 16 (section "Shots and other objects
     * created").
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void shoot(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, SHOT_ENEMY);
        if (kind != null)
        {
            final int speed = actor.getRecord().getParam(PARAM_SPEED);
            final Transformable transformable = actors.getTransformable(id);
            ActorUnits.launch(actors,
                         kind,
                         ActorUnits.x(transformable.getX()) + (-speed >> SIXTEENTH) + SHOT_X,
                         ActorUnits.y(transformable.getY()) + SHOT_Y,
                         Placed.LARGE_WINDOW,
                         ShotParams.of(-speed << SIXTEENTHS, 0, 0, 0));
            ActorUnits.sound(actors, id, actor, SHOT_SOUND);
            shots++;
        }
    }

    /**
     * Get the shots made.
     *
     * @return The count.
     */
    public int getShots()
    {
        return shots;
    }

    /**
     * Tell whether the mouth is open.
     *
     * @return {@code true} between the opening and the shot.
     */
    public boolean isOpen()
    {
        return opened;
    }

    /**
     * Tell whether it was under the water in its last step: its counter stood still.
     *
     * @return {@code true} under the water.
     */
    public boolean isUnder()
    {
        return underWater;
    }
}
