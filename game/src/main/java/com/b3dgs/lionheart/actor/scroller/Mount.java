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
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.LevelHeight;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.part.PassivePart;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 82, {@code Flugdrache}: the dragon of the hero in world 6 (docs/reference/specs/objects-castle-flight.md, "82
 * Flugdrache"; objects-swamp-tower.md, "Type 25", "Flying dragon"). Created by the scene at
 * ({@code heroX}, {@code heroY} - {@value #START_Y}) at each start of a stage of the flight and by the switch to its
 * boss part. In its first step it creates its parts (the enemies of its value {@value #PARTS}, passive parts of
 * type 25, the last one the saddle the hero stands on). Each next step:
 * <ol>
 * <li>the fire ball tested goes to the next of 0, 1, 2 ({@link FlightRider#getTested()});</li>
 * <li>in a boss part, near the metal dragon ({@code x - 400 >= 0}): above the line 170 the {@code speedX} of the hero
 * is 0 unless his joystick is to the left ({@link FlightRider#isHalting()}, for the place it has at its next step);
 * from the line 170 down it is kept at {@code min(d + 170, 300)} at most; there is no shot;</li>
 * <li>outside a boss part its counter of shots, {@value #SHOTS_FIRST} at the start, decreases; below 0 it becomes
 * {@value #SHOTS_NEXT} and a fire ball starts (its value {@value #FIRE_BALL}), numbered 0, 1, 2 in turn, at a place and
 * with a vertical speed of the order of the joystick;</li>
 * <li>from the line {@value #LOWEST} down the order down is cancelled, up to the line {@value #HIGHEST} the order up;
 * its picture advances every third step; its x is {@code heroX} plus the forced scrolling less {@value #SHIFT_X};</li>
 * <li>it moves by {@value #SPEED} pixels up or down by the order, down first, and so do its parts.</li>
 * </ol>
 * The hero follows the saddle as on any platform: the x of the dragon follows him and does not carry him; its vertical
 * move does. Lines are pixels from the top of the map. The hover ({@code realSchweben}) is of the drawing
 * ({@code view.Hover}).
 */
public final class Mount implements ActorBehaviour
{
    /** Name of the value of the type file: the enemies of its parts, the saddle last. */
    public static final String PARTS = "parts";
    /** Name of the value of the type file: the enemy of its fire ball. */
    public static final String FIRE_BALL = "fireBall";
    /** Lines of its start above {@code heroY} (objects-castle-flight.md, "82 Flugdrache"). */
    static final int START_Y = 72;
    /** Lines it is put lower when its parts are created: its saddle shows a step later, under the falling hero. */
    static final int SETTLE_Y = 2;
    /** Columns between {@code heroX} and its x (objects-castle-flight.md, "82 Flugdrache"). */
    static final int SHIFT_X = 42;
    /** Steps of the counter of shots at the start (objects-castle-flight.md, "82 Flugdrache"). */
    static final int SHOTS_FIRST = 10;
    /** Steps of the counter of shots after a shot. */
    static final int SHOTS_NEXT = 20;
    /** Effect of a fire ball, never asked by the original (requirement S6; audio.md, "Which instrument"). */
    static final int SOUND_SPIT = 57;
    /** Vertical move by an order, pixels by step. */
    static final int SPEED = 2;
    /** Lowest line before the order down is cancelled. */
    static final int LOWEST = 324;
    /** Highest line before the order up is cancelled. */
    static final int HIGHEST = 83;
    /** Column of the metal dragon from which its limit holds, boss part (objects-castle-flight.md, "82 Flugdrache"). */
    static final int LIMIT_X = 400;
    /** Line of the limit near the metal dragon. */
    static final int LIMIT_Y = 170;
    /** Lowest line of the limit near the metal dragon. */
    static final int LIMIT_MAX = 300;
    /** Bits of the fraction of a speed of 16.16. */
    private static final int FRACTION = 16;
    /** Steps of a picture. */
    private static final int RATE = PassivePart.DRAGON_RATE;
    /** Place and vertical speed of a fire ball by the order: none, up, down (x, y, speed in 16.16 down). */
    private static final int[][] BALLS =
    {
        {
            80, 47, 0
        },
        {
            75, 42, -ActorUnits.ONE * 3 / 2
        },
        {
            75, 52, ActorUnits.ONE * 3 / 2
        }
    };
    /** Index of the order up in {@link #BALLS}. */
    private static final int ORDER_UP = 1;
    /** Index of the order down in {@link #BALLS}. */
    private static final int ORDER_DOWN = 2;

    /** Its parts, the saddle last, empty before its first step. */
    private long[] partIds = new long[0];
    /** Player of its rider. */
    private int player;
    /** Counter of the shots. */
    private int shots = SHOTS_FIRST;
    /** Number of the next fire ball. */
    private int ball;
    /** Steps before its next picture. */
    private int picture = RATE - 1;
    /** {@code true} once its parts are created. */
    private boolean started;
    /**
     * Its column for its rules, pixels: the one of its own step, before the camera carried its rider. The recorded
     * routes have the fire balls of this place.
     */
    private int column;
    /** Its column at the end of the last step, m, {@link Double#NaN} before its first one. */
    private double shown = Double.NaN;
    /** {@code true} if the saddle carried its rider at the end of the last step. */
    private boolean ridden;

    /**
     * Find the kind of the dragon of a set.
     * 
     * @param set The set.
     * @return The kind of type {@value ScrollerRegistry#MOUNT}, {@code null} if the set has none: no flight.
     */
    public static ActorKind findKind(ActorSet set)
    {
        for (final ActorKind kind : set.getEnemies().values())
        {
            if (kind.getType() == ScrollerRegistry.MOUNT)
            {
                return kind;
            }
        }
        return null;
    }

    /**
     * Create the dragon of a hero, at ({@code heroX}, {@code heroY} - {@value #START_Y}), {@code heroY} the line of his
     * feet: from the set of the boss part once started, else from the set of the stage. Its saddle is drawn 73 lines
     * lower, under his feet. It keeps the player of this hero, whatever the others do.
     * 
     * @param actors The actors of the play.
     * @param hero The hero.
     * @return The dragon, {@link World#NO_OBJECT} if the set has none.
     */
    public static long create(Actors actors, long hero)
    {
        final BossPart part = BossPart.get(actors);
        final ActorKind kind = findKind(part.isStarted() ? part.getSet() : actors.getSet());
        if (kind == null)
        {
            return World.NO_OBJECT;
        }
        return ActorUnits.launch(actors,
                            kind,
                            ActorUnits.heroX(actors, hero),
                            ActorUnits.heroY(actors, hero) - START_Y,
                            Placed.LARGE_WINDOW,
                            Math.max(0, actors.findPlayer(hero)));
    }

    /**
     * Create the behaviour.
     */
    public Mount()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(0);
        actor.getAnimation().start(Chunks.MOVE);
        player = actor.getRecord().getParamCount() > 0 ? actor.getRecord().getParam(1) : 0;
        partIds = new long[0];
        started = false;
        shots = SHOTS_FIRST;
        ball = 0;
        picture = RATE - 1;
        shown = Double.NaN;
        ridden = false;
        Flight.get(actors).getRider(player).setHalting(false);
    }

    /**
     * Put each dragon under its rider at the end of a step, once the camera carried him: {@code x} is the place of the
     * hero at the end of the step, less {@value #SHIFT_X} (objects-castle-flight.md, "82 Flugdrache", 4: {@code heroX}
     * plus his speed plus the forced scrolling). The dragon moves before the hero and the camera, so without it the
     * dragon is drawn where the hero was a step before. It keeps the column of the step before as its previous one, so
     * both move together between two steps.
     * 
     * @param actors The actors of the play.
     */
    public static void attach(Actors actors)
    {
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).getBehaviour() instanceof final Mount mount)
            {
                mount.attach(actors, id);
            }
        }
    }

    /**
     * Put it under its rider at the end of a step. The move of the saddle by its table goes with the picture of the
     * dragon, which changes at once: the previous places of the saddle and of the hero it carries take it as well, so
     * he keeps his place on the back of the dragon at every part of a step.
     * 
     * @param actors The actors of the play.
     * @param id The dragon.
     */
    private void attach(Actors actors, long id)
    {
        final long hero = actors.getSimulation().getHero(player);
        if (!started || hero == World.NO_OBJECT)
        {
            return;
        }
        final int under = ActorUnits.heroX(actors, hero) - SHIFT_X;
        final double x = Scale.toMeters(under);
        final double previous = Double.isNaN(shown) ? x : shown;
        shown = x;
        attach(actors.getTransformable(id), x, previous, 0.0);
        for (final long part : partIds)
        {
            if (actors.exists(part) && actors.get(part).getBehaviour() instanceof final PassivePart p)
            {
                attach(actors.getTransformable(part), x, previous, p.getBob());
            }
        }
        bob(actors, hero);
    }

    /**
     * Give the previous place of its rider the move of the saddle by its table, when the saddle carries him since the
     * step before.
     * 
     * @param actors The actors of the play.
     * @param hero Its rider.
     */
    private void bob(Actors actors, long hero)
    {
        final long saddle = partIds.length == 0 ? World.NO_OBJECT : partIds[partIds.length - 1];
        final boolean carrying = saddle != World.NO_OBJECT
                                 && actors.exists(saddle)
                                 && actors.get(saddle).getContacts().isStoodOnBy(player);
        if (carrying && ridden && actors.get(saddle).getBehaviour() instanceof final PassivePart p)
        {
            final Transformable rider = actors.getSimulation().getTransformables().get(hero);
            rider.setPreviousPosition(rider.getPreviousX(), rider.getPreviousY() + p.getBob());
        }
        ridden = carrying;
    }

    /**
     * Put an object at a column at the end of a step.
     * 
     * @param transformable The object.
     * @param x The column, m.
     * @param previous The column of the step before, m.
     * @param bob The move up not drawn between the two steps, m.
     */
    private static void attach(Transformable transformable, double x, double previous, double bob)
    {
        transformable.setPosition(x, transformable.getY());
        transformable.setPreviousPosition(previous, transformable.getPreviousY() + bob);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final long hero = actors.getSimulation().getHero(player);
        if (hero == World.NO_OBJECT)
        {
            leave(actors, id);
        }
        else if (started)
        {
            fly(actors, id, actor, hero);
        }
        else
        {
            started = true;
            column = ActorUnits.x(actors.getTransformable(id).getX());
            settle(actors, id, hero);
            createParts(actors, id, actor);
            move(actors, id, 0);
        }
    }

    /**
     * Fly under its rider: shoot, obey his orders and follow him.
     * 
     * @param actors The actors of the play.
     * @param id The dragon.
     * @param actor Its trait.
     * @param hero Its rider.
     */
    private void fly(Actors actors, long id, Actor actor, long hero)
    {
        final FlightRider flight = Flight.get(actors).getRider(player);
        flight.nextTested();
        final int y = getLine(actors, id);
        final boolean boss = ShotField.get(actors).isBoss();
        final int limit = boss ? getLimit(y) : -1;
        if (!boss)
        {
            shoot(actors, id, actor, flight.isUp(), flight.isDown());
        }
        final boolean up = flight.isUp() && y != limit && y > HIGHEST;
        final boolean down = flight.isDown() && y < LOWEST;
        picture--;
        if (picture < 0)
        {
            picture = RATE - 1;
            actor.getAnimation().advance();
        }
        follow(actors, id, hero);
        actor.setFrameOffset(0.0);
        final int dy = limit > y ? limit - y : getMove(up, down);
        move(actors, id, dy);
        flight.setHalting(boss && column >= LIMIT_X && y + dy < LIMIT_Y);
        tell(actors, flight);
    }

    /**
     * Leave with its parts, once its rider is no more in the play.
     * 
     * @param actors The actors of the play.
     * @param id The dragon.
     */
    private void leave(Actors actors, long id)
    {
        for (final long part : partIds)
        {
            if (actors.exists(part))
            {
                actors.erase(part);
            }
        }
        actors.erase(id);
    }

    /**
     * Get the limit near the metal dragon, in a boss part (objects-castle-flight.md, "82 Flugdrache"): from the column
     * {@value #LIMIT_X} and the line {@value #LIMIT_Y} down, the line {@code min(d + 170, 300)}, where it cannot go up
     * and above which it is put.
     * 
     * @param y Its line.
     * @return The line of the limit, -1 for none.
     */
    private int getLimit(int y)
    {
        final int d = column - LIMIT_X;
        int limit = -1;
        if (d >= 0 && y >= LIMIT_Y)
        {
            limit = Math.min(d + LIMIT_Y, LIMIT_MAX);
        }
        return limit;
    }

    /**
     * Create its parts at its place, the saddle last and walkable.
     * 
     * @param actors The actors of the play.
     * @param id The dragon.
     * @param actor Its trait.
     */
    private void createParts(Actors actors, long id, Actor actor)
    {
        final int[] enemies = actor.getKind().getInts(PARTS);
        final ActorSet set = BossPart.get(actors).isStarted() ? BossPart.get(actors).getSet() : actors.getSet();
        final Transformable place = actors.getTransformable(id);
        final long[] created = new long[enemies.length];
        for (int i = 0; i < enemies.length; i++)
        {
            final ActorKind kind = set.getEnemy(enemies[i]);
            created[i] = kind == null ? World.NO_OBJECT : ActorUnits.launch(actors,
                                                                       kind,
                                                                       ActorUnits.x(place.getX()),
                                                                       ActorUnits.y(place.getY()),
                                                                       Placed.LARGE_WINDOW);
            if (created[i] != World.NO_OBJECT && actors.get(created[i]).getBehaviour() instanceof final PassivePart p)
            {
                final boolean saddle = i == enemies.length - 1;
                p.setMarks(PassivePart.DRAGON | (saddle ? PassivePart.SADDLE : 0));
                actors.get(created[i]).getAnimation().start(Chunks.MOVE);
                if (saddle)
                {
                    p.setRider(player);
                    actors.get(created[i]).set(Actor.WALKABLE);
                }
            }
        }
        partIds = created;
    }

    /**
     * Start a fire ball when the counter of shots goes below 0, outside a boss part.
     * 
     * @param actors The actors of the play.
     * @param id The dragon.
     * @param actor Its trait.
     * @param up The order up.
     * @param down The order down.
     */
    private void shoot(Actors actors, long id, Actor actor, boolean up, boolean down)
    {
        shots--;
        if (shots < 0)
        {
            shots = SHOTS_NEXT;
            final ActorKind kind = ActorUnits.getKind(actors, actor, FIRE_BALL);
            if (kind != null)
            {
                ActorUnits.newSound(actors, player, id, SOUND_SPIT);
                final int[] place = BALLS[getOrder(up, down)];
                final Transformable transformable = actors.getTransformable(id);
                ActorUnits.launch(actors,
                             kind,
                             column + place[0],
                             ActorUnits.y(transformable.getY()) + place[1],
                             Placed.LARGE_WINDOW,
                             ball,
                             place[2],
                             getOrder(up, down) + 1,
                             player);
                ball = (ball + 1) % Flight.FIRE_BALLS;
            }
        }
    }

    /**
     * Get the order of the joystick as an index of {@link #BALLS}: down wins.
     * 
     * @param up The order up.
     * @param down The order down.
     * @return 0 for none, {@value #ORDER_UP} up, {@value #ORDER_DOWN} down.
     */
    static int getOrder(boolean up, boolean down)
    {
        if (down)
        {
            return ORDER_DOWN;
        }
        return up ? ORDER_UP : 0;
    }

    /**
     * Get the vertical move of an order: down first.
     * 
     * @param up The order up.
     * @param down The order down.
     * @return The move, pixels, down.
     */
    static int getMove(boolean up, boolean down)
    {
        final int order = getOrder(up, down);
        int move = 0;
        if (order == ORDER_DOWN)
        {
            move = SPEED;
        }
        else if (order == ORDER_UP)
        {
            move = -SPEED;
        }
        return move;
    }

    /**
     * Put the dragon and its parts at {@code heroX} plus the forced scrolling less {@value #SHIFT_X}, without a move
     * that would carry the hero.
     * 
     * @param actors The actors of the play.
     * @param id The dragon.
     * @param hero Its rider.
     */
    private void follow(Actors actors, long id, long hero)
    {
        column = ActorUnits.heroX(actors, hero) + (ShotField.get(actors).getForceX() >> FRACTION) - SHIFT_X;
        final double x = Scale.toMeters(column);
        place(actors.getTransformable(id), x);
        for (final long part : partIds)
        {
            if (actors.exists(part))
            {
                place(actors.getTransformable(part), x);
            }
        }
    }

    /**
     * Put it {@value #START_Y} lines above the feet of its hero, less {@value #SETTLE_Y}, when its parts are created:
     * the hero falls since its creation, and its saddle is placed a step later, under his feet.
     * 
     * @param actors The actors of the play.
     * @param id The dragon.
     * @param hero Its rider.
     */
    private static void settle(Actors actors, long id, long hero)
    {
        final Transformable self = actors.getTransformable(id);
        final double y = ActorUnits.feet(actors, hero) + Scale.toMeters((double) START_Y - SETTLE_Y);
        self.setPosition(self.getX(), y);
        self.setPreviousPosition(self.getPreviousX(), y);
    }

    /**
     * Put an object at a column, its previous place moved as much.
     * 
     * @param transformable The object.
     * @param x The column, m.
     */
    private static void place(Transformable transformable, double x)
    {
        final double shift = x - transformable.getX();
        transformable.setPosition(x, transformable.getY());
        transformable.setPreviousPosition(transformable.getPreviousX() + shift, transformable.getPreviousY());
    }

    /**
     * Move the dragon and its parts vertically.
     * 
     * @param actors The actors of the play.
     * @param id The dragon.
     * @param dy The move, pixels, down.
     */
    private void move(Actors actors, long id, int dy)
    {
        final double speed = -Scale.toMeters(dy);
        actors.get(id).setMotion(0.0, speed);
        for (final long part : partIds)
        {
            if (actors.exists(part) && actors.get(part).getBehaviour() instanceof final PassivePart p)
            {
                p.setSpeed(0.0, speed);
            }
        }
    }

    /**
     * Tell the flight what the saddle tells: whether it carries the hero, and its {@code dracheOffset}.
     * 
     * @param actors The actors of the play.
     * @param flight The facts of its rider.
     */
    private void tell(Actors actors, FlightRider flight)
    {
        final long saddle = partIds.length == 0 ? World.NO_OBJECT : partIds[partIds.length - 1];
        if (saddle != World.NO_OBJECT
            && actors.exists(saddle)
            && actors.get(saddle).getBehaviour() instanceof final PassivePart p)
        {
            flight.setSaddle(saddle, p.isCarrying(), p.getDracheOffset());
        }
    }

    /**
     * Get the line of an object from the top of the map.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @return The line, pixels.
     */
    static int getLine(Actors actors, long id)
    {
        final double height = LevelHeight.get(actors).getHeight(actors.getSimulation());
        return ActorUnits.y(actors.getTransformable(id).getY() - height);
    }
}
