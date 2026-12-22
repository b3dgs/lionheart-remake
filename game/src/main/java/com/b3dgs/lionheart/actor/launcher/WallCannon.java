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
package com.b3dgs.lionheart.actor.launcher;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.actor.Placed;

/**
 * Type 33: a cannon in a wall that shoots at the hero at a rhythm (docs/reference/specs/objects-swamp-tower.md, "Type
 * 33: wall cannon"). Its shots are shots of type 19: not homing, they cannot be hit and stop at walls
 * from their 11th step.
 *
 * <p>
 * Parameter 1: the pause, steps; 2: the speed of the shots, 16 = 1 pixel per step. Values of the type file:
 * {@code shotEnemy} the object of the set of a shot, {@code shotSound} its effect.
 */
public final class WallCannon implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a shot. */
    public static final String SHOT_ENEMY = "shotEnemy";
    /** Name of the value of the type file: the effect of a shot. */
    public static final String SHOT_SOUND = "shotSound";
    /** Place of a shot from the position, pixels ({@code x + 4}, {@code y + 4}). */
    static final int SHOT_PLACE = 4;
    /** Height of the aim over the feet of the hero, pixels ({@code heroY - 16}). */
    static final int AIM_HEIGHT = 16;
    /** Factor of the speed in the aim ({@code d * speed * 16}). */
    private static final int AIM_FACTOR = 16;
    /** Shift of the aim into 16.16 ({@code << 8}). */
    private static final int AIM_SHIFT = 8;
    /** Bits of a word. */
    private static final int WORD = 16;
    /** Mask of a word. */
    private static final int WORD_MASK = 0xFFFF;
    /** Parameter of the pause. */
    private static final int PARAM_PAUSE = 1;
    /** Parameter of the speed. */
    private static final int PARAM_SPEED = 2;

    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** Steps before the next shot, below 0 to shoot. */
    private int counter;

    /**
     * Get the stored speeds of a shot aimed at a hero: {@code -(((d * speed * 16) / n) << 8)}, {@code n} the whole
     * root of the squared distance.
     *
     * @param dx The distance x, pixels, to the right.
     * @param dy The distance y, pixels, down.
     * @param speed The speed, 16 = 1 pixel per step.
     * @return The stored speeds x and y (positive to the left and up), empty if the distance is 0.
     */
    static int[] aim(int dx, int dy, int speed)
    {
        final int n = (int) Math.sqrt((double) dx * dx + (double) dy * dy);
        if (n == 0)
        {
            return new int[0];
        }
        return new int[]
        {
            -((dx * speed * AIM_FACTOR / n) << AIM_SHIFT), -((dy * speed * AIM_FACTOR / n) << AIM_SHIFT)
        };
    }

    /**
     * Get the parameters of the record of a shot of type 19: the stored speeds as longs in two words each, no homing.
     * 
     * @param speedX The stored speed x, 16.16, positive to the left.
     * @param speedY The stored speed y, 16.16, positive upwards.
     * @return The parameters, words.
     */
    static int[] shotParams(int speedX, int speedY)
    {
        return new int[]
        {
            speedX >> WORD, speedX & WORD_MASK, speedY >> WORD, speedY & WORD_MASK, 0, 0
        };
    }

    /**
     * Create the behaviour.
     */
    public WallCannon()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE);
        actor.getAnimation().start(Chunks.STAR);
        counter = 1;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (hits.check(actors, id, actor, HitCheck.NO_PUSH))
        {
            return;
        }
        counter--;
        if (counter < 0)
        {
            final Placed placed = actor.getRecord();
            counter = placed.getParam(PARAM_PAUSE);
            shoot(actors, id, actor, placed.getParam(PARAM_SPEED));
        }
    }

    /**
     * Shoot at the hero.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param speed The speed of the shot, 16 = 1 pixel per step.
     */
    private static void shoot(Actors actors, long id, Actor actor, int speed)
    {
        final long hero = actors.findHero(id);
        final ActorKind kind = ActorUnits.getKind(actors, actor, SHOT_ENEMY);
        if (hero == World.NO_OBJECT || kind == null)
        {
            return;
        }
        final Transformable transformable = actors.getTransformable(id);
        final int x = ActorUnits.x(transformable.getX()) + SHOT_PLACE;
        final int y = ActorUnits.y(transformable.getY()) + SHOT_PLACE;
        final int dx = ActorUnits.heroX(actors, hero) + ActorUnits.HERO_MIDDLE - x;
        final int dy = ActorUnits.heroY(actors, hero) - AIM_HEIGHT - y;
        final int[] speeds = aim(dx, dy, speed);
        if (speeds.length > 0)
        {
            ActorUnits.launch(actors, kind, x, y, Placed.LARGE_WINDOW, shotParams(speeds[0], speeds[1]));
            ActorUnits.sound(actors, id, actor, SHOT_SOUND);
        }
    }

    /**
     * Get the counter.
     *
     * @return The steps before the next shot, below 0 to shoot.
     */
    public int getCounter()
    {
        return counter;
    }
}
