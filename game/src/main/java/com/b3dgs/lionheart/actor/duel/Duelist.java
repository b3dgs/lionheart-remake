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
package com.b3dgs.lionheart.actor.duel;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HeroLook;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 41: a hooded fighter in a duel with the hero (docs/reference/specs/objects-swamp-tower.md, "Type 41: hooded
 * fighter"). It walks in its area, blocks the strokes from the front, jumps over a leg sweep, warns before a punch or a
 * charge, and is pushed back when hurt. It does not use randomness. Its jumps are an offset of the picture; its
 * position stays on the ground. Any contact hurts, except while it is hurt.
 *
 * <p>
 * Parameter 1: the area, how far it goes left of its start, pixels; 2: the hit points, unless the play keeps some
 * ({@code enemyHitPoints}). Values of the type file: {@code postEnemy} the object of the set of its post (type 42).
 * Every chunk has part 0 for the right and part 1 for the left. What it sees of the hero beyond his place is the look
 * of the play ({@link #setLook(Actors, HeroLook)}).
 */
public final class Duelist implements ActorBehaviour
{
    /** Name of the value of the type file: the object of the set of its post. */
    public static final String POST_ENEMY = "postEnemy";
    /** Mode: walk. */
    public static final int WALK = 0;
    /** Mode: block. */
    public static final int BLOCK = 1;
    /** Mode: jump. */
    public static final int JUMP = 2;
    /** Mode: punch. */
    public static final int PUNCH = 3;
    /** Mode: charge. */
    public static final int CHARGE = 4;
    /** Mode: warning. */
    public static final int WARNING = 5;
    /** Mode: hurt. */
    public static final int HURT = 6;
    /** Chunk of the jump over a leg sweep. */
    static final String JUMP_CHUNK = Chunks.JUMP;
    /** Chunk of the charge. */
    static final String HDBG = "hdbg";
    /** Chunk of the hurt. */
    static final String GEHI = "gehi";
    /** Chunk of the punch. */
    static final String ATCK = "atck";
    /** Chunk of the block. */
    static final String BLCK = "blck";
    /** Effect when it lands. */
    static final int SOUND_LAND = 2;
    /** Effect when it is hurt. */
    static final int SOUND_HURT = 37;
    /** Effect of the punch. */
    static final int SOUND_PUNCH = 38;
    /** Steps of flash after a hit. */
    static final int FLASH = 9;
    /** Countdown of the hurt, steps. */
    static final int HURT_STEPS = 30;
    /** Countdown of a block, steps. */
    static final int BLOCK_STEPS = 25;
    /** Countdown of the punch, steps. */
    static final int PUNCH_STEPS = 40;
    /** Countdown after a punch or a hurt, steps. */
    static final int AFTER_STEPS = 5;
    /** Warning before a punch, steps. */
    static final int WARN_PUNCH = 10;
    /** Warning before a charge, steps. */
    static final int WARN_CHARGE = 40;
    /** Speed of the jump over a leg sweep, 1/256 pixel per step. */
    static final int JUMP_SPEED = 1024;
    /** Speed of a hop (hurt, charge), 1/256 pixel per step. */
    static final int HOP_SPEED = 512;
    /** Gravity of the jumps, 1/256 pixel per step. */
    static final int GRAVITY = 32;
    /** Nearest distance of a punch, pixels. */
    static final int PUNCH_FROM = 0;
    /** Farthest distance of a punch, pixels. */
    static final int PUNCH_TO = 32;
    /** Nearest distance of a charge, pixels. */
    static final int CHARGE_FROM = 81;
    /** Farthest distance of a charge, pixels. */
    static final int CHARGE_TO = 100;
    /** Farthest distance of the defence, pixels. */
    static final int DEFENCE = 48;
    /** Margin of the area where the hero starts the duel, pixels. */
    static final int MARGIN = 48;
    /** Distance from {@code heroX} in the tests of distance ({@code heroX - 8}). */
    static final int HERO_OFFSET = 8;
    /** Extra length of a charge, pixels. */
    static final int CHARGE_EXTRA = 20;
    /** Divider of the length of a charge into steps. */
    static final int CHARGE_DIVIDER = 3;
    /** Speed of the charge, pixels per step. */
    static final int CHARGE_SPEED = 3;
    /** Place of the post right of the position, pixels ({@code (x + 48) & -16}). */
    static final int POST_X = 48;
    /** Place of the post under the position, pixels ({@code y + 66}). */
    static final int POST_Y = 66;
    /** Mask of a cell. */
    private static final int CELL = -16;
    /** Shift of the height of a jump into pixels. */
    private static final int HEIGHT_SHIFT = 8;
    /** Half a pixel: the speed of the walk. */
    private static final double HALF = 0.5;
    /** Parameter of the area. */
    private static final int PARAM_AREA = 1;
    /** Parameter of the hit points. */
    private static final int PARAM_HITS = 2;

    /** Start x, pixels. */
    private int startX;
    /** Countdown. */
    private int timer;
    /** The mode, {@link #WALK} to {@link #HURT}. */
    private int mode;
    /** Mode after the warning, {@link #PUNCH} or {@link #CHARGE}. */
    private int next;
    /** Direction: 1 right, -1 left. */
    private int dir;
    /** Steps during which it keeps its direction. */
    private int panic;
    /** Speed of a jump, 1/256 pixel per step, positive up. */
    private int vy;
    /** Height of a jump, 1/256 pixel, negative above the ground. */
    private int h;
    /** The hit points. */
    private int points;
    /** The post, {@link World#NO_OBJECT} until created. */
    private long post = World.NO_OBJECT;
    /** {@code true} once the post is created. */
    private boolean created;
    /** The object of the step. */
    private long self = World.NO_OBJECT;

    /**
     * Give the play the look of the heroes, read by the duelists: the actors do not reach the hero package. Without
     * it, they see no attack and no flicker.
     *
     * @param actors The actors of the play.
     * @param look The look of the heroes.
     */
    public static void setLook(Actors actors, HeroLook look)
    {
        actors.getShared(Shared.class, Shared::new).look = look;
    }

    /**
     * Get the hit points kept by the play ({@code enemyHitPoints}).
     *
     * @param actors The actors of the play.
     * @return The points kept, negative for none.
     */
    public static int getKeptPoints(Actors actors)
    {
        return actors.getShared(Shared.class, Shared::new).kept;
    }

    /**
     * Get the steps of a charge (start of the charge): the distance to the hero and 20 pixels, reduced to the area,
     * over 3; one step if it is already past the limit.
     *
     * @param x The x, pixels.
     * @param heroX The {@code heroX} of the hero.
     * @param dir The direction, 1 right, -1 left.
     * @param startX The start x, pixels.
     * @param area The area, pixels.
     * @return The countdown.
     */
    static int getChargeSteps(int x, int heroX, int dir, int startX, int area)
    {
        int length = Math.abs(x - heroX) + CHARGE_EXTRA;
        if (dir > 0)
        {
            length = Math.min(length, startX - x);
        }
        else
        {
            length = Math.min(length, x - (startX - area));
        }
        return length < 0 ? 0 : length / CHARGE_DIVIDER;
    }

    /**
     * Create the behaviour.
     */
    public Duelist()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(Actor.CHECKING | Actor.HITABLE | Actor.DAMAGING);
        final int kept = getKeptPoints(actors);
        points = kept >= 0 ? kept : actor.getRecord().getParam(PARAM_HITS);
        actor.setHitPoints(Math.max(1, points));
        final Transformable transformable = actors.getTransformable(id);
        startX = ActorUnits.x(transformable.getX());
        final long hero = actors.findHero(id);
        dir = hero != World.NO_OBJECT && ActorUnits.heroX(actors, hero) > startX ? 1 : -1;
        mode = WALK;
        start(actor, Chunks.MOVE);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        self = id;
        if (!created)
        {
            created = true;
            createPost(actors, id, actor);
        }
        final long hero = actors.findHero(id);
        final int x = ActorUnits.x(actors.getTransformable(id).getX());
        final int heroX = hero == World.NO_OBJECT ? x : ActorUnits.heroX(actors, hero);
        if (hit(actors, id, actor, x, heroX))
        {
            return;
        }
        final double speed = rule(actors, actor, hero, x, heroX);
        if (mode != BLOCK)
        {
            actor.set(Actor.HITABLE);
        }
        jump(actors, id);
        actor.setOffset(0.0, -Scale.toMeters(h >> HEIGHT_SHIFT));
        actor.setMotion(Scale.toMeters(speed), 0.0);
    }

    /**
     * Take a hit (point 1).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param x The x, pixels.
     * @param heroX The {@code heroX} of the hero.
     * @return {@code true} if it died.
     */
    private boolean hit(Actors actors, long id, Actor actor, int x, int heroX)
    {
        if (actor.getFlashSteps() != 0)
        {
            actor.setFlashSteps(actor.getFlashSteps() - 1);
        }
        else if (actor.getContacts().isGotHit() && mode != HURT)
        {
            points -= actor.getContacts().getStrength();
            actors.getShared(Shared.class, Shared::new).kept = points;
            actor.setHitPoints(Math.max(1, points));
            if (points < 0)
            {
                die(actors, id);
                return true;
            }
            startHurt(actors, id, actor, heroX > x ? 1 : -1);
        }
        return false;
    }

    /**
     * Die: the post is told to go down, and it explodes.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     */
    private void die(Actors actors, long id)
    {
        if (actors.exists(post) && actors.get(post).getBehaviour() instanceof final Barrier barrier)
        {
            barrier.lower();
        }
        actors.explode(id);
    }

    /**
     * Start the hurt: not hurting, flash 9, turned to the hero, a hop when on the ground, sound 37.
     * 
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param way The way to the hero, 1 right, -1 left.
     */
    private void startHurt(Actors actors, long id, Actor actor, int way)
    {
        actor.clear(Actor.DAMAGING);
        mode = HURT;
        actor.setFlashSteps(FLASH);
        dir = way;
        timer = HURT_STEPS;
        if (vy == 0 && h == 0)
        {
            vy = HOP_SPEED;
        }
        actors.sound(id, SOUND_HURT);
        start(actor, GEHI);
    }

    /**
     * Run the rule of the mode (point 2).
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param hero The hero, {@link World#NO_OBJECT} for none.
     * @param x The x, pixels.
     * @param heroX The {@code heroX} of the hero.
     * @return The speed of the step, pixels to the right.
     */
    private double rule(Actors actors, Actor actor, long hero, int x, int heroX)
    {
        final HeroLook look = actors.getShared(Shared.class, Shared::new).look;
        final int area = actor.getRecord().getParam(PARAM_AREA);
        final boolean inArea = startX - x > 0 && startX - x < area;
        return switch (mode)
        {
            case WALK -> walk(actor, look, hero, x, heroX);
            case BLOCK -> block(actor, look, hero, x, heroX);
            case JUMP -> leap(actor, inArea);
            case PUNCH -> attack(actor, AFTER_STEPS, 0.0);
            case CHARGE -> attack(actor, 0, CHARGE_SPEED * (double) dir);
            case WARNING -> warning(actors, actor, x, heroX, area);
            default -> hurt(actor, inArea);
        };
    }

    /**
     * Jump (mode 2): back to the walk once landed.
     * 
     * @param actor Its trait.
     * @param inArea {@code true} if it is inside its area.
     * @return The speed of the step, pixels to the right.
     */
    private double leap(Actor actor, boolean inArea)
    {
        if (vy == 0 && h == 0)
        {
            endMode(actor, 0);
        }
        return inArea ? dir : 0.0;
    }

    /**
     * Punch or charge (modes 3 and 4): the animation advances first, then the countdown.
     * 
     * @param actor Its trait.
     * @param after The countdown of the walk after it.
     * @param speed The speed of the step, pixels to the right.
     * @return The speed of the step.
     */
    private double attack(Actor actor, int after, double speed)
    {
        actor.getAnimation().advance();
        timer--;
        if (timer < 0)
        {
            endMode(actor, after);
        }
        return speed;
    }

    /**
     * Warning (mode 5): the punch or the charge at the end of the countdown.
     * 
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param x The x, pixels.
     * @param heroX The {@code heroX} of the hero.
     * @param area The area, pixels.
     * @return The speed of the step: 0.
     */
    private double warning(Actors actors, Actor actor, int x, int heroX, int area)
    {
        timer--;
        if (timer < 0)
        {
            startNext(actors, actor, x, heroX, area);
        }
        return 0.0;
    }

    /**
     * Walk (mode 0).
     *
     * @param actor Its trait.
     * @param look The look of the heroes.
     * @param hero The hero, {@link World#NO_OBJECT} for none.
     * @param x The x, pixels.
     * @param heroX The {@code heroX} of the hero.
     * @return The speed of the step, pixels to the right.
     */
    private double walk(Actor actor, HeroLook look, long hero, int x, int heroX)
    {
        actor.getAnimation().advance();
        defend(actor, look, hero, x, heroX);
        if (mode == WALK)
        {
            decide(actor, look, hero, x, heroX);
        }
        return HALF * dir;
    }

    /**
     * Choose the direction and the attack of a walk (points 2 to 5).
     *
     * @param actor Its trait.
     * @param look The look of the heroes.
     * @param hero The hero, {@link World#NO_OBJECT} for none.
     * @param x The x, pixels.
     * @param heroX The {@code heroX} of the hero.
     */
    private void decide(Actor actor, HeroLook look, long hero, int x, int heroX)
    {
        if (panic != 0)
        {
            panic--;
        }
        else
        {
            final int area = actor.getRecord().getParam(PARAM_AREA);
            turn(actor, x, heroX, area);
            if (timer != 0)
            {
                timer--;
            }
            else if (hero != World.NO_OBJECT
                     && !look.isPushed(hero)
                     && heroX >= startX - MARGIN - area
                     && heroX <= startX + MARGIN)
            {
                choose(actor, Math.abs(heroX - HERO_OFFSET - x));
            }
        }
    }

    /**
     * Turn back inside the area, keeping the direction for a while, else to the hero (point 3).
     * 
     * @param actor Its trait.
     * @param x The x, pixels.
     * @param heroX The {@code heroX} of the hero.
     * @param area The area, pixels.
     */
    private void turn(Actor actor, int x, int heroX, int area)
    {
        final int before = dir;
        if (x > startX)
        {
            panic = area >> 1;
            dir = -1;
        }
        else if (x < startX - area)
        {
            panic = area >> 1;
            dir = 1;
        }
        else
        {
            dir = heroX > x ? 1 : -1;
        }
        if (dir != before)
        {
            start(actor, Chunks.MOVE);
        }
    }

    /**
     * Choose the attack by the distance to the hero (point 5).
     * 
     * @param actor Its trait.
     * @param d The distance {@code |heroX - 8 - x|}, pixels.
     */
    private void choose(Actor actor, int d)
    {
        if (d >= PUNCH_FROM && d <= PUNCH_TO)
        {
            warn(actor, WARN_PUNCH, PUNCH);
        }
        else if (d >= CHARGE_FROM && d <= CHARGE_TO)
        {
            warn(actor, WARN_CHARGE, CHARGE);
        }
    }

    /**
     * Block (mode 1): the defence first, then the countdown.
     *
     * @param actor Its trait.
     * @param look The look of the heroes.
     * @param hero The hero, {@link World#NO_OBJECT} for none.
     * @param x The x, pixels.
     * @param heroX The {@code heroX} of the hero.
     * @return The speed of the step: 0.
     */
    private double block(Actor actor, HeroLook look, long hero, int x, int heroX)
    {
        defend(actor, look, hero, x, heroX);
        timer--;
        if (timer < 0)
        {
            endMode(actor, 0);
            actor.set(Actor.HITABLE);
        }
        return 0.0;
    }

    /**
     * Hurt (mode 6): pushed back until it lands and its countdown ends.
     *
     * @param actor Its trait.
     * @param inArea {@code true} if it is inside its area.
     * @return The speed of the step, pixels to the right.
     */
    private double hurt(Actor actor, boolean inArea)
    {
        timer--;
        if (vy == 0 && h == 0 && timer < 0)
        {
            actor.set(Actor.DAMAGING);
            endMode(actor, AFTER_STEPS);
        }
        return inArea ? -dir : 0.0;
    }

    /**
     * Test the defence, in modes 0 and 1 ("Defence").
     *
     * @param actor Its trait.
     * @param look The look of the heroes.
     * @param hero The hero, {@link World#NO_OBJECT} for none.
     * @param x The x, pixels.
     * @param heroX The {@code heroX} of the hero.
     */
    private void defend(Actor actor, HeroLook look, long hero, int x, int heroX)
    {
        if (hero == World.NO_OBJECT)
        {
            return;
        }
        final int d = heroX - HERO_OFFSET - x;
        final boolean looks = d >= 0 ? !look.isFacingRight(hero) : look.isFacingRight(hero);
        final int fight = look.getFightType(hero);
        if (Math.abs(d) <= DEFENCE && looks && fight != 0)
        {
            panic = 0;
            if (fight == HeroLook.LEG_SWEEP)
            {
                mode = JUMP;
                start(actor, JUMP_CHUNK);
                vy = JUMP_SPEED;
            }
            else
            {
                guard(actor, d);
            }
        }
    }

    /**
     * Block a stroke for 25 steps, not hit-able, turned to the hero.
     * 
     * @param actor Its trait.
     * @param d The distance {@code heroX - 8 - x}, pixels.
     */
    private void guard(Actor actor, int d)
    {
        timer = BLOCK_STEPS;
        if (mode != BLOCK)
        {
            mode = BLOCK;
            actor.clear(Actor.HITABLE);
            actor.getAnimation().start(BLCK, d >= 0 ? 0 : 1);
        }
    }

    /**
     * Start a warning.
     *
     * @param actor Its trait.
     * @param steps The steps of the warning.
     * @param then The mode after it.
     */
    private void warn(Actor actor, int steps, int then)
    {
        mode = WARNING;
        timer = steps;
        next = then;
        start(actor, Chunks.WARN);
    }

    /**
     * Start the punch or the charge after a warning.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param x The x, pixels.
     * @param heroX The {@code heroX} of the hero.
     * @param area The area, pixels.
     */
    private void startNext(Actors actors, Actor actor, int x, int heroX, int area)
    {
        mode = next;
        if (next == PUNCH)
        {
            timer = PUNCH_STEPS;
            actors.sound(self, SOUND_PUNCH);
            start(actor, ATCK);
        }
        else
        {
            start(actor, HDBG);
            vy = HOP_SPEED;
            timer = getChargeSteps(x, heroX, dir, startX, area);
        }
    }

    /**
     * End a mode: back to the walk.
     *
     * @param actor Its trait.
     * @param countdown The countdown of the walk.
     */
    private void endMode(Actor actor, int countdown)
    {
        mode = WALK;
        timer = countdown;
        start(actor, Chunks.MOVE);
    }

    /**
     * Move the jump (point 4): the height goes by the speed, the gravity acts above the ground.
     *
     * @param actors The actors of the play.
     * @param id The object.
     */
    private void jump(Actors actors, long id)
    {
        h -= vy;
        if (h >= 0)
        {
            h = 0;
            if (vy != 0)
            {
                actors.sound(id, SOUND_LAND);
                vy = 0;
            }
        }
        if (h != 0)
        {
            vy -= GRAVITY;
        }
    }

    /**
     * Start a chunk in the direction.
     *
     * @param actor Its trait.
     * @param chunk The chunk.
     */
    private void start(Actor actor, String chunk)
    {
        actor.getAnimation().start(chunk, dir > 0 ? 0 : 1);
    }

    /**
     * Create the post, a part of its chain (first step).
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void createPost(Actors actors, long id, Actor actor)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, POST_ENEMY);
        if (kind != null)
        {
            final Transformable transformable = actors.getTransformable(id);
            final int x = ActorUnits.x(transformable.getX()) + POST_X & CELL;
            final int y = ActorUnits.y(transformable.getY()) + POST_Y;
            post = ActorUnits.launch(actors, kind, x, y, 0);
            actors.get(post).set(Actor.CHAIN);
            actor.setChainNext(post);
        }
    }

    /**
     * Get the mode.
     *
     * @return The mode, {@link #WALK} to {@link #HURT}.
     */
    public int getMode()
    {
        return mode;
    }

    /**
     * Get the direction.
     *
     * @return 1 right, -1 left.
     */
    public int getDir()
    {
        return dir;
    }

    /**
     * Get the countdown.
     *
     * @return The countdown.
     */
    public int getTimer()
    {
        return timer;
    }

    /**
     * Get the height of a jump.
     *
     * @return The height, 1/256 pixel, negative above the ground.
     */
    public int getHeight()
    {
        return h;
    }

    /**
     * Get the hit points.
     *
     * @return The points.
     */
    public int getPoints()
    {
        return points;
    }

    /**
     * Get the post.
     *
     * @return The post, {@link World#NO_OBJECT} until created.
     */
    public long getPost()
    {
        return post;
    }

    /**
     * What the duelists of a play share: the look of the heroes and the hit points kept.
     */
    private static final class Shared
    {
        /** The look of the heroes. */
        private HeroLook look = HeroLook.NONE;
        /** The hit points kept ({@code enemyHitPoints}), negative for none: -1 when the stage is loaded. */
        private int kept = -1;

        /**
         * Create the state.
         */
        Shared()
        {
            super();
        }
    }
}
