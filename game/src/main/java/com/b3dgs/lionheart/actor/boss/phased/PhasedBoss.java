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
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Cells;
import com.b3dgs.lionheart.actor.Chunks;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.boss.BossBody;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.BossRandom;
import com.b3dgs.lionheart.actor.duel.HeroLook;
import com.b3dgs.lionheart.actor.ground.WaterLine;
import com.b3dgs.lionheart.actor.part.PassivePart;
import com.b3dgs.lionheart.actor.shooter.Shot;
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
 * <li>{@value #DEAD}: beaten by the downward stroke of a jump ({@value #DOWNWARD}) only, its 269 points gone, it
 * explodes with its parts, the pose of the end lasts {@value #HAPPY_STEPS} steps, and the story ends.</li>
 * </ul>
 * The animation advances one step each 4 until the demon, then at each step. The figure stands up from the throne
 * ({@code warn}, its sixth part), walks to the front ({@code atck}, the man walking), changes shape ({@code gelo}),
 * stands up as the demon with its parts ({@code die}), walks ({@code move}), jumps ({@code jump}) and keeps its upper
 * body from step 48 of the jump on ({@code star}, the head of the demon). The demon and its parts are drawn with the
 * sway table (20061).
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
    /** Hit points (19629). */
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
    static final int SHOT_SPEED = -2 * Units.ONE;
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
    /** Seed of the generator at each attack of the balls (19900). */
    static final int BALL_SEED = 37;
    /** Place of a ball from x, pixels. */
    static final int BALL_X = 22;
    /** Place of a ball from y, pixels. */
    static final int BALL_Y = -8;
    /** Rule of a ball speed: one draw out of 16 gives 0. */
    private static final int BALL_STILL = 16;
    /** Rule of a ball speed: the range. */
    private static final int BALL_RANGE = 1025;
    /** Rule of a ball speed: the middle. */
    private static final int BALL_MIDDLE = 512;
    /** Rule of a ball speed: the least. */
    private static final int BALL_LEAST = 96;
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
    /** Colours 0 to 6, always the same (19569-19581). */
    private static final int[] FIXED_COLOURS =
    {
        0x000, 0xDDC, 0x8A9, 0x665, 0x543, 0x433, 0x222
    };
    /**
     * Colours 7 to 15 of the stage, before the first palette: those of the palette of 7_2
     * ({@code original/stages.tsv}), the colours the sheets of its set are converted with.
     */
    private static final int[] STAGE_COLOURS =
    {
        0x967, 0x745, 0x534, 0x323, 0x300, 0x572, 0x252, 0xA53, 0x000
    };
    /** Colours 7 to 15 of each palette ("Colours of boss 7"). */
    private static final int[][] PALETTES =
    {
        {
            0x669, 0x447, 0x335, 0xE42, 0x300, 0x572, 0x252, 0x821, 0x000
        },
        {
            0x880, 0x861, 0x640, 0x420, 0x300, 0x572, 0x252, 0x821, 0x000
        },
        {
            0x980, 0xA60, 0x840, 0x520, 0x400, 0x572, 0x252, 0x811, 0x000
        },
        {
            0xB80, 0xB50, 0x940, 0x720, 0x400, 0x572, 0x252, 0x811, 0x000
        },
        {
            0xC80, 0xC40, 0xA30, 0x810, 0x400, 0x572, 0x252, 0x811, 0x000
        },
        {
            0xF80, 0xF30, 0xC00, 0x900, 0x400, 0x572, 0x252, 0x811, 0x000
        }
    };
    /** Index of the column. */
    private static final int COLUMN = 0;
    /** Index of the row. */
    private static final int ROW = 1;
    /** Index of the columns. */
    private static final int COLUMNS = 2;
    /** Index of the rows. */
    private static final int ROWS = 3;
    /** Index of the first tile. */
    private static final int FIRST = 4;
    /** Values of the statue. */
    private static final int STATUE_VALUES = 5;

    /**
     * Set up the last fight at each start of the stage and after each death (3426-3448): the fight starts again, the
     * map shows the statue above the throne, the water of the stage is lava. Nothing for a stage without the boss.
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
                writeStatue(actors, kind.getInts(STATUE), new int[0], true);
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

    /**
     * Write the statue or its empty place in the map (20290-20349).
     *
     * @param actors The actors of the play.
     * @param statue The value {@value #STATUE}.
     * @param empty The value {@value #EMPTY}: its first tile and the tiles of a row of the tileset.
     * @param shown {@code true} for the statue, {@code false} for the empty place.
     */
    private static void writeStatue(Actors actors, int[] statue, int[] empty, boolean shown)
    {
        if (statue.length != STATUE_VALUES || !shown && empty.length != 2)
        {
            return;
        }
        final Cells cells = actors.getCells();
        final int mapRows = (int) Math.round(Units.mapHeight(actors) / Scale.TILE_PIXELS);
        for (int row = 0; row < statue[ROWS]; row++)
        {
            for (int column = 0; column < statue[COLUMNS]; column++)
            {
                final int tile;
                if (shown)
                {
                    tile = statue[FIRST] + row * statue[COLUMNS] + column;
                }
                else
                {
                    tile = empty[0] + row * empty[1] + column;
                }
                cells.setTile(statue[COLUMN] + column, mapRows - 1 - (statue[ROW] + row), tile, false);
            }
        }
    }

    /** The left, pixels. */
    private double x;
    /** The top, pixels from the top of the map. */
    private double y;
    /** The vertical offset, 1/64 pixel, negative upwards. */
    private int offset;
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
    private int palette;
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
        x = Units.x(actors, id) - FIRST_MOVE;
        y = Units.y(actors, id);
        hitPoints = actor.getKind().getFile().hits() > 0 ? actor.getKind().getFile().hits() : HIT_POINTS;
        actor.setHitPoints(hitPoints);
        palette = -1;
        offset = 0;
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
            swayCounter = (swayCounter + 1) % Units.SWAY_STEPS;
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
            final ActorKind kind = Units.getKind(actors, actor, FLYER_ENEMY);
            if (kind != null && place.length == 2)
            {
                PhasedFight.get(actors).setFlyer(Units.launch(actors, kind, place[0], place[1], Placed.LARGE_WINDOW));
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
            setLava(actors, fight.getLava() + 1);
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
        setLava(actors, Math.max(0, lava));
        if (lava < 0)
        {
            writeStatue(actors, actor.getKind().getInts(STATUE), actor.getKind().getInts(EMPTY), false);
            final int[] place = actor.getKind().getInts(STATUE_PLACE);
            final ActorKind kind = Units.getKind(actors, actor, STATUE_ENEMY);
            if (kind != null && place.length == 2)
            {
                Units.launch(actors, kind, place[0], place[1], Placed.LARGE_WINDOW);
            }
            palette = 0;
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
                palette = 1;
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
     * The flash, then the hit (19684-19703): only the downward stroke of a jump counts; effect 68, a flash of 39 steps
     * without hurting nor being hit, the points less the strength, the palette; the death at 0.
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
            hitPoints -= actor.getContacts().getStrength();
            actor.setHitPoints(Math.max(1, hitPoints));
            palette = (HIT_POINTS - hitPoints) / PALETTE_POINTS + 1;
            dead = hitPoints <= 0;
            if (dead)
            {
                die(actors, id, actor);
            }
        }
        return dead;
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
     * The death (19707-19720): state 12, the pose of the end of 400 steps, the jingle, the demon and its parts explode;
     * the platforms explode by themselves.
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
            startAll(actors, actor, Chunks.MOVE);
        }
    }

    /**
     * State 11: 96 steps of one pixel, right when the bit 1 of the walk counter is 0, else left; then the jump.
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
            startAll(actors, actor, Chunks.JUMP);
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
            offset += UPPER_SHIFT;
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
        final ActorKind kind = Units.getKind(actors, actor, PLATFORM_ENEMY);
        if (kind != null)
        {
            final int aside = walkedRight ? -PLATFORM_GOALS[index][0] : PLATFORM_GOALS[index][0];
            final int down = PLATFORM_GOALS[index][1];
            Units.launch(actors, kind, x + PLATFORM_X, PLATFORM_Y, Placed.LARGE_WINDOW, aside, down);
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
        final ActorKind kind = Units.getKind(actors, actor, SHOT_ENEMY);
        if (kind != null)
        {
            Units.launch(actors,
                         kind,
                         x + SHOT_X,
                         y,
                         Placed.LARGE_WINDOW | Shot.DESTRUCTIBLE,
                         Shot.params(0, SHOT_SPEED, HOMING, LIMIT));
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
            final ActorKind kind = Units.getKind(actors, actor, BALL_ENEMY);
            final int speedX = getBallSpeed(BossRandom.get(actors).next());
            if (kind != null)
            {
                Units.launch(actors, kind, x + BALL_X, y + BALL_Y, Placed.LARGE_WINDOW, speedX);
                ballCount++;
            }
        }
        if (steps >= BALLS_END)
        {
            startFall(actors);
        }
    }

    /**
     * Get the speed x of a ball from a draw (21256-21273): 0 for a draw multiple of 16, else {@code r mod 1025 - 512}
     * taken 96 further from 0; the ball goes left for a positive value.
     *
     * @param draw The draw of the generator.
     * @return The speed, 1/256 pixel per step, right positive.
     */
    static int getBallSpeed(int draw)
    {
        if (draw % BALL_STILL == 0)
        {
            return 0;
        }
        final int value = draw % BALL_RANGE - BALL_MIDDLE;
        return value >= 0 ? -(value + BALL_LEAST) : -(value - BALL_LEAST);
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
     * The gravity (20031-20041): offset less speed, then speed less 8; at 0 or more the ground, where it stops.
     *
     * @return {@code true} in the step it reaches the ground.
     */
    private boolean applyGravity()
    {
        if (falling)
        {
            offset -= speed;
            speed -= GRAVITY;
            if (offset >= 0)
            {
                offset = 0;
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
        Units.moveTo(actors, id, actor, x, y);
        final double lift = Scale.toMeters(-offset / OFFSET_UNIT) - Scale.toMeters(getSway());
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
                final long part = Units.launch(actors, kind, x, y, Placed.LARGE_WINDOW);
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
     * Start a chunk on the demon and its parts.
     *
     * @param actors The actors of the play.
     * @param actor Its trait.
     * @param chunk The chunk.
     */
    private void startAll(Actors actors, Actor actor, String chunk)
    {
        actor.getAnimation().start(chunk);
        for (final long part : partIds)
        {
            if (actors.exists(part))
            {
                actors.get(part).getAnimation().start(chunk);
            }
        }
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
     * Set the lava counter and the rest line of the lava: the bottom of the map less the counter.
     *
     * @param actors The actors of the play.
     * @param lava The counter.
     */
    private static void setLava(Actors actors, int lava)
    {
        PhasedFight.get(actors).setLava(lava);
        final WaterLine line = WaterLine.get(actors);
        line.setRest((int) Math.round(Units.mapHeight(actors)) - lava);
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

    /**
     * Get the colours 0 to 15 of a palette ("Colours of boss 7"): 0 to 6 always the same, 7 to 15 those of the stage
     * for -1, else of the palette, the palette 5 for the 1 to 4 last points (palette 6).
     *
     * @param palette The palette, -1 to 6.
     * @param colours The colours 0 to 15, written as 12-bit words {@code 0xRGB}, {@link BossBody#COLOURS} long.
     */
    static void getColours(int palette, int[] colours)
    {
        System.arraycopy(FIXED_COLOURS, 0, colours, 0, FIXED_COLOURS.length);
        final int[] high = palette < 0 ? STAGE_COLOURS : PALETTES[Math.min(palette, PALETTES.length - 1)];
        System.arraycopy(high, 0, colours, FIXED_COLOURS.length, high.length);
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
        return palette >= 0;
    }

    @Override
    public void getColours(int[] colours)
    {
        getColours(palette, colours);
    }

    /**
     * Get the sway of the demon in this step, added to the drawn y of the demon and its parts: 0 before the demon.
     *
     * @return The sway, pixels downwards, -2 to 2.
     */
    public int getSway()
    {
        return fullRate ? Units.sway(swayCounter) : 0;
    }

    /**
     * Get the palette of the colours 7 to 15 ("Colours of boss 7").
     *
     * @return The palette, 0 to 6, -1 for the colours of the stage.
     */
    public int getPalette()
    {
        return palette;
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
        return offset / OFFSET_UNIT;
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
