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
package com.b3dgs.lionheart.actor.scroller;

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
 * Type 91, {@code ShadowBoss}: a caster of 6_1 that flies to three places around the hero and throws magic fire from
 * each (docs/reference/specs/objects-castle-flight.md, "91 ShadowBoss"). In spite of its name it is no boss. Its
 * animation advances, then hit rule C ({@link FlashHits}). Its movements are relative to the screen:
 * <ol>
 * <li>choose, in its first step and at the end of each spell: the place {@code i} of {@link #PLACES} from the hero,
 * aimed at 2 pixels by step, {@code n = dist >> 1}; after three spells it flees;</li>
 * <li>move: {@code n} steps of movement, then {@value #REST} steps of rest; at the next one the spell starts, with the
 * animation "atck";</li>
 * <li>spell: no movement; {@value #CAST} steps after its start five magic fires (its value {@value #FIRE_ENEMY}, the
 * speeds of {@link #FIRES}) and the effect of its value {@value #FIRE_SOUND}; {@value #SPELL} steps after its start it
 * chooses;</li>
 * <li>flee: {@value #FLEE} pixels to the left of the screen.</li>
 * </ol>
 */
public final class MagicCaster implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of a magic fire. */
    public static final String FIRE_ENEMY = "fireEnemy";
    /** Name of the value of the type file: the effect of the spell. */
    public static final String FIRE_SOUND = "fireSound";
    /** Mode: it moves to its place, then rests. */
    public static final int MOVE = 0;
    /** Mode: it casts. */
    public static final int CAST_MODE = 1;
    /** Mode: it flees. */
    public static final int FLEE_MODE = 2;
    /** Steps of rest after the movement. */
    static final int REST = 29;
    /** Steps from the start of the spell to the magic fires. */
    static final int CAST = 25;
    /** Steps from the start of the spell to the next choice. */
    static final int SPELL = 40;
    /** Speed of the flight to a place, 1/16 pixel by step: 2 pixels. */
    static final int AIM_SPEED = 32;
    /** Speed of the flight away, pixels by step, to the left. */
    static final int FLEE = 2;
    /** Places from the hero, pixels: x, y. */
    static final int[][] PLACES =
    {
        {
            0, -120
        },
        {
            130, -90
        },
        {
            60, -105
        }
    };
    /** Speeds of the five magic fires, 1/16 pixel by step: x, y. */
    static final int[][] FIRES =
    {
        {
            -16, 48
        },
        {
            -4, 48
        },
        {
            -28, 48
        },
        {
            -16, 64
        },
        {
            -16, 32
        }
    };
    /**
     * Place of a magic fire from the position, pixels
     * (objects-castle-flight.md, "Shots and other objects created").
     */
    static final int FIRE_X = 16;
    /** Place of a magic fire from the position, pixels. */
    static final int FIRE_Y = -30;

    /** The mode. */
    private int mode = MOVE;
    /** The next place, 0 to 3. */
    private int place;
    /** The aimed speed, 16.16, right and down, {@code null} before the first choice. */
    private int[] speed;
    /** Steps of movement left. */
    private int moves;
    /** Steps spent in the rest or the spell. */
    private int counter;

    /**
     * Create the behaviour.
     */
    public MagicCaster()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        actor.getAnimation().start(Chunks.MOVE);
        mode = MOVE;
        place = 0;
        speed = null;
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().advance();
        if (FlashHits.check(actors, id, actor, FlashHits.FLASH))
        {
            return;
        }
        if (speed == null)
        {
            choose(actors, id, actor);
        }
        switch (mode)
        {
            case MOVE -> move(actor, actors);
            case CAST_MODE -> cast(actors, id, actor);
            default -> actor.setMotion(ScreenUnits.screen(actors, -FLEE * ActorUnits.ONE), 0.0);
        }
    }

    /**
     * Choose the next place from the hero, or flee after three.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void choose(Actors actors, long id, Actor actor)
    {
        actor.getAnimation().start(Chunks.MOVE);
        speed = new int[2];
        if (place >= PLACES.length)
        {
            mode = FLEE_MODE;
            return;
        }
        final long hero = actors.findHero(id);
        final Transformable transformable = actors.getTransformable(id);
        final int dx;
        final int dy;
        if (hero == World.NO_OBJECT)
        {
            dx = 0;
            dy = 0;
        }
        else
        {
            dx = ActorUnits.heroX(actors, hero) + PLACES[place][0] - ActorUnits.x(transformable.getX());
            dy = ActorUnits.heroY(actors, hero) + PLACES[place][1] - ActorUnits.y(transformable.getY());
        }
        speed = ActorUnits.aim(dx, dy, AIM_SPEED);
        moves = ActorUnits.distance(dx, dy) >> 1;
        counter = 0;
        place++;
        mode = MOVE;
    }

    /**
     * Move for {@code n} steps, rest, then start the spell.
     *
     * @param actor Its trait.
     * @param actors The actors of the play.
     */
    private void move(Actor actor, Actors actors)
    {
        if (moves > 0)
        {
            moves--;
            actor.setMotion(ScreenUnits.screen(actors, speed[0]), ActorUnits.down(speed[1]));
            return;
        }
        actor.setMotion(ScreenUnits.screen(actors, 0), 0.0);
        counter++;
        if (counter > REST)
        {
            mode = CAST_MODE;
            counter = 0;
            actor.getAnimation().start(Chunks.ATCK);
        }
    }

    /**
     * Cast: the magic fires, then the next choice.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void cast(Actors actors, long id, Actor actor)
    {
        actor.setMotion(ScreenUnits.screen(actors, 0), 0.0);
        counter++;
        if (counter == CAST)
        {
            throwFires(actors, id, actor);
        }
        else if (counter >= SPELL)
        {
            choose(actors, id, actor);
        }
    }

    /**
     * Throw the five magic fires from (x + 16, y - 30).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private static void throwFires(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, FIRE_ENEMY);
        if (kind != null)
        {
            final Transformable transformable = actors.getTransformable(id);
            final int x = ActorUnits.x(transformable.getX()) + FIRE_X;
            final int y = ActorUnits.y(transformable.getY()) + FIRE_Y;
            for (final int[] fire : FIRES)
            {
                ActorUnits.launch(actors, kind, x, y, Placed.LARGE_WINDOW, fire[0], fire[1]);
            }
            ActorUnits.sound(actors, id, actor, FIRE_SOUND);
        }
    }

    /**
     * Get the mode.
     *
     * @return {@link #MOVE}, {@link #CAST_MODE} or {@link #FLEE_MODE}.
     */
    public int getMode()
    {
        return mode;
    }

    /**
     * Get the next place.
     *
     * @return The place, 0 to 3.
     */
    public int getPlace()
    {
        return place;
    }
}
