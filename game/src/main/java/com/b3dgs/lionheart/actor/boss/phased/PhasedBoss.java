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
package com.b3dgs.lionheart.actor.boss.phased;

import java.util.Arrays;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.HeroLook;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.ShotParams;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.boss.BossBody;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.BossRandom;
import com.b3dgs.lionheart.actor.part.PassivePart;
import com.b3dgs.lionheart.core.Scale;

/**
 * Type 77: the last boss, from the figure on the throne to the demon (docs/reference/specs/bosses.md, "Boss 7", "Boss
 * 7: before the demon", "Boss 7: the demon", "Death of boss 7", "The statue in colours 3, 4, 5"). Its state is the one
 * of the fight ({@link PhasedFight#getState()}, {@code boss7_state}):
 * <ul>
 * <li>{@value #SLEEP}: the figure sleeps 151 steps, changes its animation, waits 151 steps, creates the flyer;</li>
 * <li>{@value #RISE}: the lava rises 1 pixel each 2 steps, 116 at most, until the flyer dies;</li>
 * <li>{@value #SINK}: the lava and the posts go down; at the end the statue of the map becomes an object;</li>
 * <li>{@value #WAITING}: until the statue dies;</li>
 * <li>{@value #STAND}, {@value #FRONT}, {@value #SHAPE}: it stands up (204 steps), comes to the front (116 steps, 29
 * pixels), changes shape (276 steps), then moves by (-11, -72), hurts and can be hit;</li>
 * <li>the demon: {@value #UP} stands up with its 8 parts (48 steps), {@value #WALK} walks 96 pixels, {@value #LEAP}
 * jumps 107.5 pixels and keeps its upper body, {@value #PLATFORMS} throws platforms and homing shots, or
 * {@value #BALLS} 17 balls, {@value #FALL} falls and shakes the ground, and again;</li>
 * <li>{@value #DEAD}: beaten by the downward stroke of a jump ({@value #DOWNWARD}) only, its type and strength read one
 * step after the hit test, its 269 points gone, it explodes with its parts, the pose of the end lasts
 * {@value #HAPPY_STEPS} steps, and the story ends.</li>
 * </ul>
 * The animation advances one step each 4 until the demon, then at each step. The figure stands up from the throne
 * ({@code warn}, its sixth part), walks to the front ({@code atck}, the man walking), changes shape ({@code gelo}),
 * stands up as the demon with its parts ({@code die}), walks ({@code move}), jumps ({@code jump}) and keeps its upper
 * body from step 48 of the jump on ({@code star}, the head of the demon). The demon and its parts are drawn with the
 * sway table (bosses.md, "Constants and tables").
 *
 * <p>
 * Its colours are the registers of the objects of its set ({@link BossBody}, "Colours of boss 7"): the colours 0 to 6
 * never change, 7 to 15 are those of the stage until the statue appears ({@link #getPalette()} -1), then of the
 * palette 0 (the blue statue), 1 when it comes to the front, then the palette of its hit points after each hit
 * ({@code (269 - hit points) / 53 + 1}), so the demon goes from yellow to red as it loses its points. The 1 to 4 last
 * points, palette 6 in the original, read colours of its own code; they keep the palette 5 (docs/game.md).
 *
 * <p>
 * Values of the type file: {@value #STATUE} (column, row from the top, columns, rows, first tile of the statue in the
 * map), {@value #EMPTY} (first tile of the empty place, tiles of a row of the tileset), {@value #STATUE_ENEMY} and
 * {@value #STATUE_PLACE}, {@value #FLYER_ENEMY} and {@value #FLYER_PLACE}, {@value #PARTS} (first and last enemy),
 * {@value #PLATFORM_ENEMY}, {@value #BALL_ENEMY}, {@value #SHOT_ENEMY}, {@value #HAPPY}.
 */
public final class PhasedBoss implements ActorBehaviour, BossBody
{
    /** Name of the value of the type file: the statue in the map. */
    public static final String STATUE = "statue";
    /** Name of the value of the type file: the empty place of the statue in the map. */
    public static final String EMPTY = "empty";
    /** Name of the value of the type file: the enemy of the statue. */
    public static final String STATUE_ENEMY = "statueEnemy";
    /** Name of the value of the type file: the place of the statue, pixels from the top of the map. */
    public static final String STATUE_PLACE = "statuePlace";
    /** Name of the value of the type file: the enemy of the flyer. */
    public static final String FLYER_ENEMY = "flyerEnemy";
    /** Name of the value of the type file: the place of the flyer, pixels from the top of the map. */
    public static final String FLYER_PLACE = "flyerPlace";
    /** Name of the value of the type file: the first and the last enemy of the parts. */
    public static final String PARTS = "parts";
    /** Name of the value of the type file: the enemy of a platform. */
    public static final String PLATFORM_ENEMY = "platformEnemy";
    /** Name of the value of the type file: the enemy of a ball. */
    public static final String BALL_ENEMY = "ballEnemy";
    /** Name of the value of the type file: the enemy of a homing shot. */
    public static final String SHOT_ENEMY = "shotEnemy";
    /** Name of the value of the type file: the steps of the pose of the end. */
    public static final String HAPPY = "happy";
    /** State -1: the figure sleeps. */
    public static final int SLEEP = -1;
    /** State 0: the lava rises. */
    public static final int RISE = 0;
    /** State 1: the lava goes down. */
    public static final int SINK = 1;
    /** State 2: waits for the death of the statue. */
    public static final int WAITING = 2;
    /** State 3: stands up. */
    public static final int STAND = 3;
    /** State 4: comes to the front. */
    public static final int FRONT = 4;
    /** State 5: changes shape. */
    public static final int SHAPE = 5;
    /** State 6: the demon stands up. */
    public static final int UP = 6;
    /** State 7: jumps. */
    public static final int LEAP = 7;
    /** State 8: the platforms. */
    public static final int PLATFORMS = 8;
    /** State 9: falls. */
    public static final int FALL = 9;
    /** State 10: the balls. */
    public static final int BALLS = 10;
    /** State 11: walks. */
    public static final int WALK = 11;
    /** State 12: dead. */
    public static final int DEAD = 12;
    /** Hit points (bosses.md, "Boss 7"). */
    public static final int HIT_POINTS = 269;
    /** The {@code fightType} of the downward stroke of a jump, the only one that counts. */
    public static final int DOWNWARD = 24;
    /** Steps of the pose of the end ({@code happyRequest}). */
    public static final int HAPPY_STEPS = 400;
    /** Highest lava counter. */
    public static final int LAVA_TOP = 116;
    /** Move left in the first step, pixels. */
    static final int FIRST_MOVE = 8;
    /** Steps of the sleep, and of the wait after the change of animation. */
    static final int SLEEP_STEPS = 151;
    /** Steps between two pixels of the rise of the lava. */
    static final int RISE_RATE = 2;
    /** Fall of the lava counter by step while it goes down. */
    static final int SINK_SPEED = 4;
    /** Steps of the stand up: 26 pictures of 4 steps, then 25 more of 4. */
    static final int STAND_STEPS = 204;
    /** Steps to the front. */
    static final int FRONT_STEPS = 116;
    /** Move down to the front, pixels per step. */
    static final double FRONT_SPEED = 0.25;
    /** Steps of the change of shape: 69 pictures of 4 steps. */
    static final int SHAPE_STEPS = 276;
    /** Move in x at the end of the change of shape, pixels. */
    static final int SHAPE_X = -11;
    /** Move in y at the end of the change of shape, pixels. */
    static final int SHAPE_Y = -72;
    /** Steps of the stand up of the demon. */
    static final int UP_STEPS = 48;
    /** Steps of a walk, one pixel each. */
    static final int WALK_STEPS = 96;
    /** Step of the jump where the gravity starts. */
    static final int LEAP_GRAVITY = 30;
    /** Speed at the start of the jump, 1/64 pixel per step, upwards. */
    static final int LEAP_SPEED = 192;
    /** Step of the jump where the parts are erased. */
    static final int LEAP_UPPER = 48;
    /** Jump of the offset at the step {@value #LEAP_UPPER}, 1/64 pixel: -70 pixels. */
    static final int UPPER_SHIFT = -70 * 64;
    /** Step of the jump at its top. */
    static final int LEAP_TOP = 54;
    /** Gravity, 1/64 pixel per step per step. */
    static final int GRAVITY = 8;
    /** Units of a pixel of the offset. */
    static final double OFFSET_UNIT = 64.0;
    /** Steps on the ground after the fall. */
    static final int GROUND_STEPS = 71;
    /** Steps of the flash of a hit. */
    static final int FLASH = 39;
    /** Points of a palette of the demon. */
    static final int PALETTE_POINTS = 53;
    /** Effect of a hit. */
    static final int SOUND_HIT = 68;
    /** Effect of the landing of the fall. */
    static final int SOUND_LANDING = 65;
    /** Effect of a platform. */
    static final int SOUND_PLATFORM = 69;
    /** Effect of a homing shot. */
    static final int SOUND_SHOT = 70;
    /** Steps of the platforms. */
    static final int[] PLATFORM_STEPS =
    {
        1, 12, 23
    };
    /** Goals of the platforms from their place, pixels aside and down. */
    static final int[][] PLATFORM_GOALS =
    {
        {
            50, 80
        },
        {
            110, 38
        },
        {
            70, -8
        }
    };
    /** Place of a platform from x, pixels. */
    static final int PLATFORM_X = 20;
    /** Line of a platform, pixels from the top of the map. */
    static final int PLATFORM_Y = 309;
    /** Steps of the homing shots. */
    static final int[] SHOT_STEPS =
    {
        34, 235, 436
    };
    /** Step of the end of the attack of the platforms. */
    static final int PLATFORMS_END = 637;
    /** Place of a homing shot from x, pixels. */
    static final int SHOT_X = 30;
    /** First speed of a homing shot, 16.16 pixels per step upwards: 2 down. */
    static final int SHOT_SPEED = -2 * ActorUnits.ONE;
    /** Homing strength of a shot. */
    static final int HOMING = 5;
    /** Highest speed of a shot, hundredths. */
    static final int LIMIT = 100;
    /** Balls of an attack. */
    static final int BALL_COUNT = 17;
    /** Steps between two balls. */
    static final int BALL_RATE = 13;
    /** Step of the end of the attack of the balls. */
    static final int BALLS_END = 248;
    /** Seed of the generator at each attack of the balls (bosses.md, "Shared"). */
    static final int BALL_SEED = 37;
    /** Place of a ball from x, pixels. */
    static final int BALL_X = 22;
    /** Place of a ball from y, pixels. */
    static final int BALL_Y = -8;
    /** Rate of the animation before the demon. */
    private static final int QUARTER = 4;
    /** Last part of the waking played in the sleep. */
    private static final int LAST_WAKE = 4;
    /** Part of the stand up. */
    private static final int STAND_PART = 5;
    /** Chunk of the stand up of the demon. */
    static final String DIE = "die";
    /** Chunk of the change of shape. */
    static final String GELO = "gelo";

    /**
     * Set up the last fight at each start of the stage and after each death (bosses.md, "Boss 7: before the demon"):
     * the fight starts again, the map shows the statue above the throne, the water of the stage is lava. Nothing for a
     * stage without the boss.
     *
     * @param actors The actors of the play.
     */
    public static void setUp(Actors actors)
    {
        for (final ActorKind kind : actors.getSet().getEnemies().values())
        {
            if (kind.getType() == PhasedRegistry.PHASED_BOSS)
            {
                PhasedFight.get(actors).reset();
                WaterLine.get(actors).setLava(true);
                PhasedStatue.write(actors, kind.getInts(STATUE), new int[0], true);
                return;
            }
        }
    }

    /**
     * Give the boss the look of the heroes: their stroke.
     *
     * @param actors The actors of the play.
     * @param look The look.
     */
    public static void setLook(Actors actors, HeroLook look)
    {
        PhasedFight.get(actors).setLook(look);
    }

    /** The left, pixels. */
    private double x;
    /** The top, pixels from the top of the map. */
    private double y;
    /** The vertical offset, 1/64 pixel, negative upwards. */
    private int heightOffset;
    /** The vertical speed of the offset, 1/64 pixel per step, upwards. */
    private int speed;
    /** {@code true} while the gravity acts (flag 2). */
    private boolean falling;
    /** {@code true} when the animation runs at each step (flag 1). */
    private boolean fullRate;
    /** Steps of the animation at the quarter rate. */
    private int rate;
    /** Steps in the state. */
    private int steps;
    /** Hit points. */
    private int hitPoints;
    /** Flash counter. */
    private int flashSteps;
    /** Palette of the colours 7 to 15, -1 for the colours of the stage. */
    private int paletteIndex;
    /** Walk counter. */
    private int walks;
    /** {@code true} when the last walk went right. */
    private boolean walkedRight;
    /** {@code true} when the next attack is the balls (flag 3). */
    private boolean ballsNext;
    /** {@code true} once the fall landed. */
    private boolean landed;
    /** The parts. */
    private long[] partIds = new long[0];
    /** Platforms thrown. */
    private int platformCount;
    /** Homing shots. */
    private int shots;
    /** Balls thrown. */
    private int ballCount;
    /** Hits taken. */
    private int hits;
    /** The counter of the sway of the demon, 0 to 31. */
    private int swayCounter;

    /**
     * Create the behaviour.
     */
    public PhasedBoss()
    {
        super();
    }

    @Override
    public void init(Actors actors, long id, Actor actor)
    {
        actor.setBits(0);
        x = MapUnits.x(actors, id) - FIRST_MOVE;
        y = MapUnits.y(actors, id);
        hitPoints = actor.getKind().getFile().hits() > 0 ? actor.getKind().getFile().hits() : HIT_POINTS;
        actor.setHitPoints(hitPoints);
        paletteIndex = -1;
        heightOffset = 0;
        speed = 0;
        falling = false;
        fullRate = false;
        swayCounter = 0;
        BossPart.get(actors).setBoss(id);
        enter(actors, SLEEP);
        actor.getAnimation().start(Chunks.WARN);
        place(actors, id, actor, 0.0);
    }

    @Override
    public void step(Actors actors, long id, Actor actor)
    {
        final int state = PhasedFight.get(actors).getState();
        if (state != DEAD)
        {
            animate(actor, state);
            final double lastX = x;
            if (state < UP)
            {
                before(actors, actor, state);
            }
            else if (!hit(actors, id, actor))
            {
                demon(actors, id, actor, state);
            }
            if (PhasedFight.get(actors).getState() != DEAD)
            {
                land(actors, id);
                sway();
                place(actors, id, actor, x - lastX);
            }
        }
    }

    /**
     * Advance the sway of the demon, once it is the demon.
     */
    private void sway()
    {
        if (fullRate)
        {
            swayCounter = (swayCounter + 1) % MapUnits.SWAY_STEPS;
        }
    }

    /**
     * Apply the gravity; on the ground in the fall, effect 65 and the earthquake.
     *
     * @param actors The actors of the play.
     * @param id The object.
     */
    private void land(Actors actors, long id)
    {
        if (applyGravity() && PhasedFight.get(actors).getState() == FALL)
        {
            landed = true;
            steps = 0;
            actors.sound(id, SOUND_LANDING);
            BossPart.get(actors).shake();
        }
    }

    /**
     * Advance the animation: one step each 4 until the demon (flag 1). The seated picture of the sleep stays until its
     * change of animation.
     *
     * @param actor Its trait.
     * @param state The state of the fight.
     */
    private void animate(Actor actor, int state)
    {
        rate++;
        if (fullRate || rate % QUARTER == 0)
        {
            final ActorAnimation animation = actor.getAnimation();
            final boolean seated = state == SLEEP && animation.getPart() == 0;
            if (animation.advance() == ActorAnimation.END
                && Chunks.WARN.equals(animation.getChunk())
                && animation.getPart() < LAST_WAKE
                && !seated)
            {
                animation.nextPart();
            }
        }
    }

    /**
     * Run a state before the demon.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param state The state.
     */
    private void before(Actors actors, Actor actor, int state)
    {
        steps++;
        switch (state)
        {
            case SLEEP -> sleep(actors, actor);
            case RISE -> rise(actors);
            case SINK -> sink(actors, actor);
            case WAITING -> waitStatue(actors, actor);
            default -> change(actors, actor, state);
        }
    }

    /**
     * State -1: sleeps 151 steps seated on the throne, changes its animation, waits 151 steps, then creates the flyer.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void sleep(Actors actors, Actor actor)
    {
        if (steps == SLEEP_STEPS)
        {
            actor.getAnimation().nextPart();
        }
        else if (steps >= SLEEP_STEPS * 2)
        {
            final int[] place = actor.getKind().getInts(FLYER_PLACE);
            final ActorKind kind = ActorUnits.getKind(actors, actor, FLYER_ENEMY);
            if (kind != null && place.length == 2)
            {
                final long flyer = MapUnits.launch(actors, kind, place[0], place[1], Placed.LARGE_WINDOW);
                PhasedFight.get(actors).setFlyer(flyer);
            }
            enter(actors, RISE);
        }
    }

    /**
     * State 0: the lava rises 1 pixel each 2 steps, 116 at most, until the flyer dies.
     *
     * @param actors The actors of the play.
     */
    private void rise(Actors actors)
    {
        final PhasedFight fight = PhasedFight.get(actors);
        if (steps % RISE_RATE == 0 && fight.getLava() < LAVA_TOP)
        {
            PhasedStatue.setLava(actors, fight.getLava() + 1);
        }
        if (!actors.exists(fight.getFlyer()))
        {
            enter(actors, SINK);
        }
    }

    /**
     * State 1: the lava goes down 4 pixels per step; below 0 the statue of the map becomes an object, palette 0.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void sink(Actors actors, Actor actor)
    {
        final int lava = PhasedFight.get(actors).getLava() - SINK_SPEED;
        PhasedStatue.setLava(actors, Math.max(0, lava));
        if (lava < 0)
        {
            PhasedStatue.write(actors, actor.getKind().getInts(STATUE), actor.getKind().getInts(EMPTY), false);
            final int[] place = actor.getKind().getInts(STATUE_PLACE);
            final ActorKind kind = ActorUnits.getKind(actors, actor, STATUE_ENEMY);
            if (kind != null && place.length == 2)
            {
                MapUnits.launch(actors, kind, place[0], place[1], Placed.LARGE_WINDOW);
            }
            paletteIndex = 0;
            enter(actors, WAITING);
        }
    }

    /**
     * State 2: waits until the statue dies, then stands up.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void waitStatue(Actors actors, Actor actor)
    {
        if (PhasedFight.get(actors).isStatueDead())
        {
            actor.getAnimation().start(Chunks.WARN, STAND_PART);
            enter(actors, STAND);
        }
    }

    /**
     * States 3 to 5: stands up, comes to the front (palette 1), changes shape, then becomes the demon.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param state The state.
     */
    private void change(Actors actors, Actor actor, int state)
    {
        if (state == STAND && steps >= STAND_STEPS)
        {
            actor.getAnimation().start(Chunks.ATCK);
            enter(actors, FRONT);
        }
        else if (state == FRONT)
        {
            y += FRONT_SPEED;
            if (steps >= FRONT_STEPS)
            {
                paletteIndex = 1;
                actor.getAnimation().start(GELO);
                enter(actors, SHAPE);
            }
        }
        else if (state == SHAPE && steps >= SHAPE_STEPS)
        {
            x += SHAPE_X;
            y += SHAPE_Y;
            fullRate = true;
            actor.setBits(Actor.CHECKING | Actor.DAMAGING | Actor.HITABLE);
            standUp(actors, actor);
        }
    }

    /**
     * The flash, then the hit (bosses.md, "Boss 7: the demon"): only the downward stroke of a jump counts; effect 68, a
     * flash of 39 steps without hurting nor being hit, the points less the strength, the palette; the death at 0.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return {@code true} if it died.
     */
    private boolean hit(Actors actors, long id, Actor actor)
    {
        if (flashSteps > 0)
        {
            flashSteps--;
            if (flashSteps == 0)
            {
                actor.set(Actor.DAMAGING | Actor.HITABLE);
            }
        }
        actor.setFlashSteps(flashSteps);
        boolean dead = false;
        if (actor.getContacts().isGotHit() && flashSteps == 0 && isDownward(actors, id))
        {
            actors.sound(id, SOUND_HIT);
            hits++;
            flashSteps = FLASH;
            actor.setFlashSteps(flashSteps);
            actor.clear(Actor.DAMAGING | Actor.HITABLE);
            hitPoints -= getStrength(actors, id, actor);
            actor.setHitPoints(Math.max(1, hitPoints));
            paletteIndex = (HIT_POINTS - hitPoints) / PALETTE_POINTS + 1;
            dead = hitPoints <= 0;
            if (dead)
            {
                die(actors, id, actor);
            }
        }
        return dead;
    }

    /**
     * Get the strength of a hit, read with the fight type one step after the hit test (bosses.md, "Boss 7: the demon",
     * "When the fight type is read"): the strength of the last hitting step of the hero, so that a jump stroke turned
     * into the downward stroke in the step of the hit takes 15 x sword, not 10.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @return The strength, the one given with the hit when the look of the play does not know it.
     */
    private static int getStrength(Actors actors, long id, Actor actor)
    {
        final long hero = actors.findHero(id);
        final int read = hero == World.NO_OBJECT ? 0 : PhasedFight.get(actors).getLook().getStrength(hero);
        return read > 0 ? read : actor.getContacts().getStrength();
    }

    /**
     * Tell if the hero who hit it gave the downward stroke of a jump.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @return {@code true} for the {@code fightType} {@value #DOWNWARD}.
     */
    private static boolean isDownward(Actors actors, long id)
    {
        final long hero = actors.findHero(id);
        return hero != World.NO_OBJECT && PhasedFight.get(actors).getLook().getFightType(hero) == DOWNWARD;
    }

    /**
     * The death (bosses.md, "Death of boss 7"): state 12, the pose of the end of 400 steps, the jingle, the demon and
     * its parts explode; the platforms explode by themselves.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void die(Actors actors, long id, Actor actor)
    {
        PhasedFight.get(actors).setState(DEAD);
        BossPart.get(actors).win(actor.getKind().getInt(HAPPY, HAPPY_STEPS));
        erase(actors, true);
        actors.explode(id);
    }

    /**
     * Run a state of the demon.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param state The state.
     */
    private void demon(Actors actors, long id, Actor actor, int state)
    {
        steps++;
        switch (state)
        {
            case UP -> up(actors, actor);
            case WALK -> walk(actors, actor);
            case LEAP -> leap(actors, actor);
            case PLATFORMS -> platforms(actors, id, actor);
            case BALLS -> balls(actors, actor);
            default -> fall(actors, actor);
        }
    }

    /**
     * Stand up: the eight parts created, 48 steps.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void standUp(Actors actors, Actor actor)
    {
        enter(actors, UP);
        actor.getAnimation().start(DIE);
        createParts(actors, actor);
    }

    /**
     * State 6: 48 steps, then the walk.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void up(Actors actors, Actor actor)
    {
        if (steps >= UP_STEPS)
        {
            walks++;
            walkedRight = (walks & 2) == 0;
            enter(actors, WALK);
            if (walkedRight)
            {
                PhasedAnimations.startAll(actors, actor, partIds, Chunks.MOVE);
            }
            else
            {
                PhasedAnimations.startAllBackward(actors, actor, partIds, Chunks.MOVE);
            }
        }
    }

    /**
     * State 11: 96 steps of one pixel, right when the bit 1 of the walk counter is 0, else left; then the jump. The
     * walk to the left plays {@code move} backwards on the demon and its parts, so its feet stay on the ground as in
     * the walk to the right: the owner's recording of 7_2 ({@code c66a43fa-7_2.mp4}) shows a foot of the walk to the
     * left rise in 8 frames and come down in 17 (video frames 5162 to 5186), where a foot of the walk to the right
     * rises in 16 and comes down in 8 (4565 to 4589), the frames of {@code move} in the other order.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void walk(Actors actors, Actor actor)
    {
        x += walkedRight ? 1 : -1;
        if (steps >= WALK_STEPS)
        {
            enter(actors, LEAP);
            PhasedAnimations.startAll(actors, actor, partIds, Chunks.JUMP);
        }
    }

    /**
     * State 7: the gravity from the step 30 with the speed 192; at the step 48 the parts are erased and the offset
     * jumps by -70 pixels; at the step 54, the top, the gravity stops and the next attack starts, in turn.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void leap(Actors actors, Actor actor)
    {
        if (steps == LEAP_GRAVITY)
        {
            falling = true;
            speed = LEAP_SPEED;
        }
        else if (steps == LEAP_UPPER)
        {
            erase(actors, false);
            heightOffset += UPPER_SHIFT;
            actor.getAnimation().start(Chunks.STAR);
        }
        else if (steps == LEAP_TOP)
        {
            falling = false;
            speed = 0;
            enter(actors, ballsNext ? BALLS : PLATFORMS);
            if (ballsNext)
            {
                BossRandom.get(actors).reseed(BALL_SEED);
            }
            ballsNext = !ballsNext;
        }
    }

    /**
     * State 8: platforms at the steps 1, 12 and 23, homing shots at the steps 34, 235 and 436; the fall at the step
     * 637, or at once when it flashes.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     */
    private void platforms(Actors actors, long id, Actor actor)
    {
        for (int i = 0; i < PLATFORM_STEPS.length; i++)
        {
            if (steps == PLATFORM_STEPS[i])
            {
                throwPlatform(actors, id, actor, i);
            }
        }
        for (final int step : SHOT_STEPS)
        {
            if (steps == step)
            {
                shoot(actors, id, actor);
            }
        }
        if (steps >= PLATFORMS_END || flashSteps != 0)
        {
            startFall(actors);
        }
    }

    /**
     * Throw a platform from {@code x + 20}, 309, to its goal, on the left after a walk to the right.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param index The platform, 0 to 2.
     */
    private void throwPlatform(Actors actors, long id, Actor actor, int index)
    {
        final ActorKind kind = ActorUnits.getKind(actors, actor, PLATFORM_ENEMY);
        if (kind != null)
        {
            final int aside = walkedRight ? -PLATFORM_GOALS[index][0] : PLATFORM_GOALS[index][0];
            final int down = PLATFORM_GOALS[index][1];
            MapUnits.launch(actors, kind, x + PLATFORM_X, PLATFORM_Y, Placed.LARGE_WINDOW, aside, down);
            actors.sound(id, SOUND_PLATFORM);
            platformCount++;
        }
    }

    /**
     * Shoot a homing shot of type 19 at {@code x + 30}, y without the offset: 2 pixels down first, homing 5, limit 1
     * pixel per step, destroyed by a hit.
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
            MapUnits.launch(actors,
                         kind,
                         x + SHOT_X,
                         y,
                         Placed.LARGE_WINDOW | ShotParams.DESTRUCTIBLE,
                         ShotParams.of(0, SHOT_SPEED, HOMING, LIMIT));
            actors.sound(id, SOUND_SHOT);
            shots++;
        }
    }

    /**
     * State 10: a ball at the steps 1, 14, 27 and so on, 17 of them, then the fall at the step 248. Hits do not stop
     * it.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void balls(Actors actors, Actor actor)
    {
        if ((steps - 1) % BALL_RATE == 0 && (steps - 1) / BALL_RATE < BALL_COUNT)
        {
            final ActorKind kind = ActorUnits.getKind(actors, actor, BALL_ENEMY);
            final int speedX = PhasedBalls.getSpeed(BossRandom.get(actors).next());
            if (kind != null)
            {
                MapUnits.launch(actors, kind, x + BALL_X, y + BALL_Y, Placed.LARGE_WINDOW, speedX);
                ballCount++;
            }
        }
        if (steps >= BALLS_END)
        {
            startFall(actors);
        }
    }

    /**
     * Start the fall.
     *
     * @param actors The actors of the play.
     */
    private void startFall(Actors actors)
    {
        falling = true;
        speed = 0;
        landed = false;
        enter(actors, FALL);
    }

    /**
     * State 9: falls by the gravity; on the ground effect 65 and the earthquake ({@link #step}), 71 steps, then the
     * stand up.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void fall(Actors actors, Actor actor)
    {
        if (landed && steps >= GROUND_STEPS)
        {
            standUp(actors, actor);
        }
    }

    /**
     * The gravity (bosses.md, "Boss 7: the demon"): offset less speed, then speed less 8; at 0 or more the ground,
     * where it stops.
     *
     * @return {@code true} in the step it reaches the ground.
     */
    private boolean applyGravity()
    {
        if (falling)
        {
            heightOffset -= speed;
            speed -= GRAVITY;
            if (heightOffset >= 0)
            {
                heightOffset = 0;
                speed = 0;
                falling = false;
                return true;
            }
        }
        return false;
    }

    /**
     * Place the demon and give its parts its move and its offset.
     *
     * @param actors The actors of the play.
     * @param id The object.
     * @param actor Its trait.
     * @param moveX The move of the step, pixels.
     */
    private void place(Actors actors, long id, Actor actor, double moveX)
    {
        MapUnits.moveTo(actors, id, actor, x, y);
        final double lift = Scale.toMeters(-heightOffset / OFFSET_UNIT) - Scale.toMeters(getSway());
        final ActorAnimation animation = actor.getAnimation();
        actor.setOffset(animation.getFrameOffsetX(), animation.getFrameOffsetY() + lift);
        for (final long part : partIds)
        {
            if (actors.exists(part)
                && actors.get(part).getBehaviour() instanceof final PassivePart driven)
            {
                driven.setSpeed(Scale.toMeters(moveX), 0.0);
                driven.setPartOffset(0.0, lift);
            }
        }
    }

    /**
     * Create the eight parts at its place, driven by it, playing its chunk.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     */
    private void createParts(Actors actors, Actor actor)
    {
        final int[] range = actor.getKind().getInts(PARTS);
        if (range.length != 2 || range[1] < range[0])
        {
            return;
        }
        partIds = new long[range[1] - range[0] + 1];
        int count = 0;
        for (int enemy = range[0]; enemy <= range[1]; enemy++)
        {
            final ActorKind kind = actors.getSet().getEnemy(enemy);
            if (kind != null)
            {
                final long part = MapUnits.launch(actors, kind, x, y, Placed.LARGE_WINDOW);
                actors.get(part).getAnimation().start(DIE);
                if (actors.get(part).getBehaviour() instanceof final PassivePart driven)
                {
                    driven.setMarks(PassivePart.DRIVEN);
                }
                partIds[count] = part;
                count++;
            }
        }
        partIds = Arrays.copyOf(partIds, count);
    }

    /**
     * Erase or explode the parts.
     *
     * @param actors The actors of the play.
     * @param explode {@code true} to explode them.
     */
    private void erase(Actors actors, boolean explode)
    {
        for (final long part : partIds)
        {
            if (actors.exists(part) && !actors.get(part).isErased())
            {
                if (explode)
                {
                    actors.explode(part);
                }
                else
                {
                    actors.erase(part);
                }
            }
        }
        partIds = new long[0];
    }

    /**
     * Enter a state.
     *
     * @param actors The actors of the play.
     * @param state The state.
     */
    private void enter(Actors actors, int state)
    {
        PhasedFight.get(actors).setState(state);
        steps = 0;
    }

    /**
     * Get the hit points.
     *
     * @return The hit points.
     */
    public int getHitPoints()
    {
        return hitPoints;
    }

    @Override
    public int getPicture()
    {
        return NO_PICTURE;
    }

    @Override
    public int getShiftX()
    {
        return 0;
    }

    @Override
    public int getShiftY()
    {
        return getSway();
    }

    @Override
    public boolean hasColours()
    {
        return paletteIndex >= 0;
    }

    @Override
    public void getColours(int[] colours)
    {
        PhasedColours.get(paletteIndex, colours);
    }

    /**
     * Get the sway of the demon in this step, added to the drawn y of the demon and its parts: 0 before the demon.
     *
     * @return The sway, pixels downwards, -2 to 2.
     */
    public int getSway()
    {
        return fullRate ? MapUnits.sway(swayCounter) : 0;
    }

    /**
     * Get the palette of the colours 7 to 15 ("Colours of boss 7").
     *
     * @return The palette, 0 to 6, -1 for the colours of the stage.
     */
    public int getPalette()
    {
        return paletteIndex;
    }

    /**
     * Get the left.
     *
     * @return The left, pixels.
     */
    public double getX()
    {
        return x;
    }

    /**
     * Get the top.
     *
     * @return The top, pixels from the top of the map.
     */
    public double getY()
    {
        return y;
    }

    /**
     * Get the vertical offset.
     *
     * @return The offset, pixels, negative upwards.
     */
    public double getOffset()
    {
        return heightOffset / OFFSET_UNIT;
    }

    /**
     * Get the parts alive.
     *
     * @return The count.
     */
    public int getParts()
    {
        return partIds.length;
    }

    /**
     * Get the platforms thrown.
     *
     * @return The count.
     */
    public int getPlatforms()
    {
        return platformCount;
    }

    /**
     * Get the homing shots.
     *
     * @return The count.
     */
    public int getShots()
    {
        return shots;
    }

    /**
     * Get the balls thrown.
     *
     * @return The count.
     */
    public int getBalls()
    {
        return ballCount;
    }

    /**
     * Get the hits taken.
     *
     * @return The count.
     */
    public int getHits()
    {
        return hits;
    }
}
