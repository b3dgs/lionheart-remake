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
package com.b3dgs.lionheart.actor.climber;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HitCheck;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 27: the small spider, it walks on the ground or the ceiling around its start, hunts the hero when he is near
 * and drops from the ceiling over him (docs/reference/specs/objects-swamp-tower.md, "Type 27: small spider").
 * 
 * <p>
 * Parameter 1: the speed, 16 for 1 pixel per step; 2: the horizontal distance at which it hunts the hero, 0 never; 3:
 * the half width of its walk around its start, 0 waits; 4: the hit points. Flag 0 of its record: it starts on the
 * ceiling. Parts of {@code move}: 0 ground right, 1 ground left, 2 ceiling right, 3 ceiling left; parts of
 * {@code turn} (the fall from the ceiling): 0 right, 1 left. The speeds are 16.16 pixels per step, {@code vy}
 * positive downwards as in the original.
 */
public final class DroppingClimber implements ActorBehaviour
{
    /** Effect of the start of a hunt. */
    public static final int SOUND_HUNT = 26;
    /** Steps without scan after the turn on the ceiling. */
    public static final int NO_SCAN = 25;
    /** Speed of the jump of a hunt, 4 pixels per step upwards, as {@code vy} ({@code -262,144}). */
    public static final int JUMP = -262_144;
    /** Fastest fall, 4 pixels per step. */
    public static final int FALL_MAX = 262_144;
    /** Gravity per step, 0.3125 pixel. */
    public static final int GRAVITY = 20_480;
    /** Factor of the speed of a climb, {@code (up + 24) x 6144}. */
    public static final int CLIMB = 6144;
    /** Parameter of the speed. */
    private static final int PARAM_SPEED = 1;
    /** Parameter of the distance of the hunt. */
    private static final int PARAM_HUNT = 2;
    /** Parameter of the half width of the walk. */
    private static final int PARAM_WALK = 3;
    /** Parameter of the hit points. */
    private static final int PARAM_HIT_POINTS = 4;
    /** Factor of the speed: 16 for 1 pixel per step, in 16.16. */
    private static final int SPEED_FACTOR = 4096;
    /** Pixels from the top to the feet. */
    private static final int BASE = 14;
    /** Start of the scan of the ground over the feet, pixels. */
    private static final int SCAN_START = 16;
    /** Cells of the first scan. */
    private static final int FIRST_CELLS = 6;
    /** Start of the first scan of the ceiling over the top, pixels. */
    private static final int CEILING_START = 40;
    /** Start of the scan of the ground over the feet, pixels. */
    private static final int GROUND_SCAN = 48;
    /** Start of the scan of the ceiling over the top, pixels. */
    private static final int CEILING_SCAN = 72;
    /** Cells of the scan of each step. */
    private static final int CELLS = 5;
    /** The top under the line of the ceiling, pixels. */
    private static final int CEILING_GAP = 24;
    /** Highest step it stands on instead of climbing, pixels. */
    private static final int STAND = 8;
    /** Tolerance of the middle under the hero to drop from the ceiling, pixels. */
    private static final int DROP_WIDTH = 8;
    /** Tolerance of the height to hunt, pixels. */
    private static final int HUNT_HEIGHT = 32;
    /** Shift of the speed when it falls. */
    private static final int FALL_SHIFT = 2;
    /** Mask of the flag of the ceiling. */
    private static final int CEILING_FLAG = 1;

    /** Error of the sums of the positions, pixels. */
    private static final double EPSILON = 1.0E-6;
    /** No line found. */
    private static final int NOTHING = -1;
    /** The reaction to the strokes. */
    private final HitCheck hits = new HitCheck();
    /** Vertical speed, 16.16 pixels, positive downwards. */
    private int vy;
    /** Steps without scan. */
    private int noscan;
    /** Steps without turn. */
    private int noturn;
    /** Mark: on the ceiling. */
    private boolean ceiling;
    /** Mark: looks left. */
    private boolean left;
    /** Mark: hunts. */
    private boolean hunting;
    /** Mark: falls. */
    private boolean falling;
    /** Mark: the animation stopped. */
    private boolean stopped;
    /** {@code true} once put on the ground. */
    private boolean placed;
    /** The x of its start, pixels. */
    private int startX;

    /**
     * Create the behaviour.
     */
    public DroppingClimber()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        actor.setHitPoints(actor.getRecord().getParam(PARAM_HIT_POINTS));
        ceiling = (actor.getRecord().getFlags() & CEILING_FLAG) != 0;
        final int x = ActorUnits.x(actors.getTransformable(id).getX());
        startX = x;
        final long hero = actors.findHero(id);
        left = hero != World.NO_OBJECT && x >= ActorUnits.heroX(actors, hero);
        if (actor.getRecord().getParam(PARAM_HUNT) == 0 && actor.getRecord().getParam(PARAM_WALK) == 0)
        {
            hunting = true;
            vy = JUMP;
        }
        actor.getAnimation().start(Chunks.MOVE, getMovePart());
    }

    /**
     * Get the part of {@code move} of its place and direction.
     * 
     * @return The part, 0 to 3.
     */
    private int getMovePart()
    {
        return (ceiling ? 2 : 0) + (left ? 1 : 0);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        if (!placed)
        {
            placed = true;
            putOnGround(actors, id, actor);
        }
        if (!hits.check(actors, id, actor, HitCheck.FALLS))
        {
            run(actors, id, actor);
        }
    }

    /**
     * Run the step: the decisions, the animation and the move.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void run(Actors actors, long id, Actor actor)
    {
        if (noturn != 0)
        {
            noturn--;
        }
        final Transformable transformable = actors.getTransformable(id);
        final int x = ActorUnits.x(transformable.getX());
        final int y = ActorUnits.y(transformable.getY());
        final long hero = actors.findHero(id);
        final boolean seen = hero != World.NO_OBJECT;
        final Place place = new Place(x,
                                      y,
                                      ActorUnits.x(actors.getCenterX(id)),
                                      seen ? ActorUnits.heroX(actors, hero) : x + ActorUnits.HERO_MIDDLE,
                                      seen ? ActorUnits.heroY(actors, hero) : y,
                                      seen);
        if (falling || decide(actors, id, actor, place))
        {
            final int speed = actor.getRecord().getParam(PARAM_SPEED) * SPEED_FACTOR;
            final int shifted = falling ? speed >> FALL_SHIFT : speed;
            final int speedX = left ? -shifted : shifted;
            if (animate(actor))
            {
                move(actors, id, actor, speedX);
            }
            else
            {
                fall(actor, speedX);
            }
        }
        else
        {
            actor.setMotion(0.0, 0.0);
        }
    }

    /**
     * Put it on the ground, or under the ceiling, in its first step.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void putOnGround(Actors actors, long id, Actor actor)
    {
        final ActorGround ground = actors.getGround();
        final Transformable transformable = actors.getTransformable(id);
        final double base = actor.getKind().getFile().baseLine();
        if (ceiling)
        {
            if (ground.find(actors.getCenterX(id), transformable.getY() + Scale.toMeters(CEILING_START), FIRST_CELLS))
            {
                transformable.setPosition(transformable.getX(),
                                          ground.getHeight() - Scale.toMeters(CEILING_GAP));
            }
        }
        else if (ground.find(actors.getCenterX(id),
                             transformable.getY() - base + Scale.toMeters(SCAN_START),
                             FIRST_CELLS))
        {
            transformable.setPosition(transformable.getX(), ground.getHeight() + base);
        }
    }

    /**
     * Take the decisions of the steps 3 to 6: drop, hunt or turn at the end of the walk.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param place The place of the spider and of the hero.
     * @return {@code false} if it ends with no speed.
     */
    private boolean decide(Actors actors, long id, Actor actor, Place place)
    {
        final boolean below = ceiling && noscan == 0 && place.seen();
        final int gap = Math.abs(place.middle() - place.heroX() - ActorUnits.HERO_MIDDLE);
        if (below && place.heroY() >= place.y() && gap < DROP_WIDTH)
        {
            noscan = NO_SCAN;
            actor.getAnimation().start(Chunks.TURN, left ? 1 : 0);
        }
        final boolean moves;
        if (hunting)
        {
            final boolean toLeft = place.middle() - ActorUnits.HERO_MIDDLE >= place.heroX();
            if (toLeft != left)
            {
                left = toLeft;
                actor.getAnimation().start(Chunks.MOVE, getMovePart());
            }
            moves = true;
        }
        else if (isNear(actor, place))
        {
            hunting = true;
            vy = JUMP;
            actors.sound(id, SOUND_HUNT);
            moves = true;
        }
        else
        {
            moves = walk(actor, place.x());
        }
        return moves;
    }

    /**
     * Tell if the hero is near enough to start the hunt (step 5).
     * 
     * @param actor Its trait.
     * @param place The place of the spider and of the hero.
     * @return {@code true} to hunt.
     */
    private static boolean isNear(Actor actor, Place place)
    {
        final int distance = actor.getRecord().getParam(PARAM_HUNT);
        boolean near = false;
        if (place.seen() && distance != 0)
        {
            near = Math.abs(place.middle() - place.heroX() - ActorUnits.HERO_MIDDLE) < distance
                   && Math.abs(place.y() + BASE - place.heroY()) <= HUNT_HEIGHT;
        }
        return near;
    }

    /**
     * Walk around its start (step 6).
     * 
     * @param actor Its trait.
     * @param x The x, whole pixels.
     * @return {@code false} if it waits.
     */
    private boolean walk(Actor actor, int x)
    {
        final int width = actor.getRecord().getParam(PARAM_WALK);
        final boolean moves = noturn != 0 || width != 0;
        if (noturn == 0 && width != 0 && Math.abs(x - startX) >= width)
        {
            left = !left;
            noturn = width;
            actor.getAnimation().start(Chunks.MOVE, getMovePart());
        }
        return moves;
    }

    /**
     * Advance the animation (step 8).
     * 
     * @param actor Its trait.
     * @return {@code true} if the scan of the ground goes on, {@code false} to fall at once.
     */
    private boolean animate(Actor actor)
    {
        boolean scan = true;
        if (!stopped)
        {
            final int code = actor.getAnimation().advance();
            if (falling && code != ActorAnimation.RUNNING)
            {
                scan = land(actor);
            }
        }
        return scan;
    }

    /**
     * The animation ended while it falls: stop it, and choose the ground part if it was on the ceiling.
     * 
     * @param actor Its trait.
     * @return {@code true} if it was on the ceiling, {@code false} to fall at once.
     */
    private boolean land(Actor actor)
    {
        stopped = true;
        final boolean wasCeiling = ceiling;
        if (wasCeiling)
        {
            ceiling = false;
            actor.getAnimation().start(Chunks.MOVE, getMovePart());
        }
        return wasCeiling;
    }

    /**
     * Count the steps without scan and scan the ground (steps 9 to 11).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param speedX The horizontal speed, 16.16 pixels per step, to the right.
     */
    private void move(Actors actors, long id, Actor actor, int speedX)
    {
        if (noscan != 0)
        {
            noscan--;
        }
        if (noscan != 0 || vy < 0)
        {
            fall(actor, speedX);
        }
        else
        {
            scan(actors, id, actor, speedX);
        }
    }

    /**
     * Scan the ground: stand on it, climb it or fall (step 11).
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param speedX The horizontal speed, 16.16 pixels per step, to the right.
     */
    private void scan(Actors actors, long id, Actor actor, int speedX)
    {
        final int up = findUp(actors, id, actor);
        if (up < 0)
        {
            lost(actor, speedX);
        }
        else if (up < STAND)
        {
            stand(actors, id, actor, up, speedX);
        }
        else
        {
            vy = -(up + CEILING_GAP) * CLIMB;
            fall(actor, speedX);
        }
    }

    /**
     * Stand on the line, lifted to it.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param up The height of the line, pixels.
     * @param speedX The horizontal speed, 16.16 pixels per step, to the right.
     */
    private void stand(Actors actors, long id, Actor actor, int up, int speedX)
    {
        falling = false;
        stopped = false;
        vy = 0;
        final Transformable transformable = actors.getTransformable(id);
        transformable.setPosition(transformable.getX(), transformable.getY() + Scale.toMeters(up));
        actor.setMotion(ActorUnits.right(speedX), 0.0);
    }

    /**
     * Find the height of the line above its feet, or under the ceiling.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return The height, pixels, {@link #NOTHING} (negative) if there is no line.
     */
    private int findUp(Actors actors, long id, Actor actor)
    {
        final Transformable transformable = actors.getTransformable(id);
        final ActorGround ground = actors.getGround();
        final double base = actor.getKind().getFile().baseLine();
        final double reference = ceiling ? transformable.getY() : transformable.getY() - base;
        final double start = reference + Scale.toMeters(ceiling ? CEILING_SCAN : GROUND_SCAN);
        int up = NOTHING;
        if (ground.find(actors.getCenterX(id), start, CELLS))
        {
            final double line = ceiling ? ground.getHeight() - Scale.toMeters(CEILING_GAP) : ground.getHeight();
            up = (int) Math.floor(Scale.toPixels(line - reference) + EPSILON);
        }
        return up;
    }

    /**
     * Nothing under it: on the ceiling it turns and drops, then it falls.
     * 
     * @param actor Its trait.
     * @param speedX The horizontal speed, 16.16 pixels per step, to the right.
     */
    private void lost(Actor actor, int speedX)
    {
        if (ceiling)
        {
            noscan = NO_SCAN;
            actor.getAnimation().start(Chunks.TURN, left ? 1 : 0);
        }
        fall(actor, speedX);
    }

    /**
     * Fall: the gravity and the speeds (steps 12 and 13).
     * 
     * @param actor Its trait.
     * @param speedX The horizontal speed, 16.16 pixels per step, to the right.
     */
    private void fall(Actor actor, int speedX)
    {
        falling = true;
        vy += GRAVITY;
        vy = Math.min(vy, FALL_MAX);
        actor.setMotion(ActorUnits.right(speedX), ActorUnits.right(-vy));
    }

    /**
     * Tell if it looks left.
     * 
     * @return {@code true} to the left.
     */
    public boolean isLeft()
    {
        return left;
    }

    /**
     * Tell if it hunts the hero.
     * 
     * @return {@code true} if it hunts.
     */
    public boolean isHunting()
    {
        return hunting;
    }

    /**
     * Tell if it falls.
     * 
     * @return {@code true} if it falls.
     */
    public boolean isFalling()
    {
        return falling;
    }

    /**
     * Tell if it is on the ceiling.
     * 
     * @return {@code true} on the ceiling.
     */
    public boolean isCeiling()
    {
        return ceiling;
    }

    /**
     * Get the vertical speed.
     * 
     * @return The speed, 16.16 pixels per step, positive downwards.
     */
    public int getVy()
    {
        return vy;
    }

    /**
     * Get the steps without scan left.
     * 
     * @return The steps.
     */
    public int getNoscan()
    {
        return noscan;
    }

    /**
     * The place of the spider and of the hero, whole pixels, y downwards.
     * 
     * @param x The x of the spider.
     * @param y The y of the spider.
     * @param middle The x of its middle.
     * @param heroX The x of the hero.
     * @param heroY The y of the feet of the hero.
     * @param seen {@code true} if there is a hero.
     */
    private record Place(int x, int y, int middle, int heroX, int heroY, boolean seen)
    {
    }
}
