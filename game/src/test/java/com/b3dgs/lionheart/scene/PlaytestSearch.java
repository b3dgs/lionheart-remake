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
package com.b3dgs.lionheart.scene;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.physics.SidedBox;
import com.b3dgs.lionengine.physics.Slope;
import com.b3dgs.lionengine.physics.TileSides;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.tilemap.TileMap;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.brood.BroodBoss;
import com.b3dgs.lionheart.actor.boss.segmented.SegmentedBoss;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Tool that finds a playtest of a stage: a beam search over segments of input, or the repair of a playtest that
 * stalls. It is not a test: run its {@code main} (see docs/levels.md, "Finding a playtest"). A playtest depends on
 * the size of the view, so search at the size the tests play (320 x 240).
 * 
 * <p>
 * System properties: {@code playtest.seg}, the steps of a segment ({@value #SEG} by default);
 * {@code playtest.lookahead}, the steps played with no key after each segment of the beam, a loss in them counting as
 * a loss ({@value #LOOKAHEAD}); {@code playtest.aheadHolds}, {@code true} to hold the keys of the segment in them;
 * {@code playtest.aheadLands}, {@code true} to hold them only until the hero lands, then none;
 * {@code playtest.gravity}, {@code true} to close, for the walking distance, the walls, the tiles under the water line and those
 * neither above a ground nor in the reach of a jump, {@code playtest.jump} tiles aside and up ({@code 4,5});
 * {@code playtest.heart}, the cost of a heart lost (300, a straight tile costing 10);
 * {@code playtest.kill}, the score of an explosion heard, an enemy beaten (0); {@code playtest.meet}, the hits of
 * {@link HitProbes} to meet before the exit, as {@code hit3,hurtBy105|hurtBy25} (each one scored, the exit refused
 * before all are met); {@code playtest.beam}, the width of the beam (6 by default), {@code playtest.bossBeam} while the
 * boss can be hit (24); {@code playtest.options}, the options to use (the first 12 of {@link #OPTIONS} by default,
 * all in a boss part); {@code playtest.waypoints}, the tiles
 * to pass in order before the exit, as {@code x,y;x,y} (Y up), instead of the checkpoints; {@code playtest.extend},
 * {@code true} to extend the playtest given with the beam instead of repairing it; {@code playtest.keep}, {@code true}
 * to keep its input as it is, step by step, and extend it with the beam (the budget counts its steps); {@code playtest.reach}, the
 * distances in x and y from the middle of the hero that pass a waypoint ({@code 2,4} tiles). A stage that hosts a boss
 * part ends at the switch to it; a boss part is played from its boss point, scored by the hits on the boss, with the
 * strokes added to the options, until its victory. A stage that switches to its boss part in place, in its own map
 * (4_1, {@link BossSwitch#isInPlace()}), or fights its boss in the whole stage ({@link BossSwitch#isWholeFight()}, with
 * all the options), goes on after the switch, scored as a boss part from then on; its exits are
 * secret (-8888): taking one counts as a loss, never as the end.
 * </p>
 */
public final class PlaytestSearch
{
    /** Steps held by a segment. */
    static final int SEG = 12;
    /** Keys held by each option of a segment: the first {@link #BASE_OPTIONS} for a stage, all for a boss part. */
    static final Action[][] OPTIONS =
    {
        {Actions.RIGHT}, {Actions.RIGHT, Actions.JUMP}, {Actions.LEFT}, {Actions.LEFT, Actions.JUMP}, {},
        {Actions.JUMP}, {Actions.UP}, {Actions.DOWN}, {Actions.ATTACK}, {Actions.RIGHT, Actions.ATTACK},
        {Actions.UP, Actions.RIGHT}, {Actions.UP, Actions.LEFT}, {Actions.LEFT, Actions.ATTACK},
        {Actions.UP, Actions.ATTACK}, {Actions.DOWN, Actions.ATTACK}, {Actions.JUMP, Actions.ATTACK},
        {Actions.RIGHT, Actions.JUMP, Actions.ATTACK}, {Actions.LEFT, Actions.JUMP, Actions.ATTACK}
    };
    /** Options of a stage, the first of {@link #OPTIONS}. */
    static final int BASE_OPTIONS = 12;
    /** Steps played with no key after a segment to see a loss coming, by default. */
    private static final int LOOKAHEAD = 48;
    /** Width of the beam by default. */
    private static final int BEAM = 6;
    /** Width of the beam by default while the boss can be hit. */
    private static final int BOSS_BEAM = 24;
    /** Distance in x to a waypoint that counts as passed, tiles. */
    private static final double REACH_X = 2.0;
    /** Distance in y to a waypoint that counts as passed, tiles. */
    private static final double REACH_Y = 4.0;
    /** Score of the boss part, above any score of a stage. */
    private static final double BOSS = 1e7;
    /** Score of the victory over the boss. */
    private static final double VICTORY = 5e6;
    /** Score of a hit on the boss. */
    private static final double BOSS_HIT = 1e4;
    /** Score of a change of phase of a boss that tells its phases, the attacks going on. */
    private static final double BOSS_PHASE = 200.0;
    /** Cost of a meter between the hero and the nearest actor he can hit, in a boss part. */
    private static final double BOSS_NEAR = 10.0;
    /** Place of the hero to hit the head of the brood boss, right of its place, m (found on its dives). */
    private static final double HEAD_X = 2.0;
    /** Place of the hero to hit the head of the brood boss, below its place, m (found on its dives). */
    private static final double HEAD_Y = 4.0;
    /** Tiles aside and up of a jump for the distance with gravity, by default. */
    private static final String JUMP = "4,5";
    /** Distance in x of the hero from the place of the segmented boss to strike its head, m. */
    private static final double STRIKE_X = 2.5;
    /** Place of the hero while the brood boss waits for its dive, left of it, m: its lowest point is 150 pixels left. */
    private static final double DIVE_AHEAD = 7.0;
    /** Cost of a restart: a playtest has none. */
    private static final double RESTART = 1e6;
    /** Effect of an explosion (an enemy beaten). */
    private static final int SOUND_EXPLOSION = 12;
    /** Score of a hit to meet ({@code playtest.meet}). */
    private static final double MEET = 3000.0;
    /** Cost of a heart lost by default. */
    private static final double HEART = 300.0;
    /** Cost of a loss of life. */
    private static final double LOSS = 5000.0;
    /** Cost of a straight move of the distance map. */
    private static final int COST_STRAIGHT = 10;
    /** Cost of a diagonal move of the distance map. */
    private static final int COST_DIAGONAL = 14;
    /** Extra cost of a climb of the distance map. */
    private static final int COST_CLIMB = 20;
    /** Tiles looked at around the hero when his own cannot reach the target. */
    private static final int AROUND = 3;
    /** Distance of a tile that cannot reach the target. */
    private static final int FAR = 100000;
    /** Multiplier of the linear congruential generator that shuffles the options (Knuth, MMIX). */
    private static final long LCG_MULTIPLIER = 6_364_136_223_846_793_005L;
    /** Increment of the linear congruential generator that shuffles the options (Knuth, MMIX). */
    private static final long LCG_INCREMENT = 1_442_695_040_888_963_407L;
    /** Bits dropped from the state of the generator, the low bits being the weakest. */
    private static final int LCG_SHIFT = 33;
    /** Score of a run that ends the stage. */
    private static final double ENDED = 1e9;
    /** Resources of the game. */
    private static final Resources RESOURCES = Game.createResources();

    /** The stage. */
    private final ResourceKey stage;
    /** The version of the levels of the difficulty. */
    private final String levels;
    /** The size of the view. */
    private final ViewSize size;
    /** The seed of the order of the options. */
    private final long seed;
    /** The steps held by a segment. */
    final int seg;
    /** The steps played after a segment to see a loss coming. */
    private final int lookahead;
    /** {@code true} to hold the keys of the last segment in the steps played after it, {@code false} for none. */
    private final boolean aheadHolds;
    /** {@code true} to hold the keys of the last segment in the steps played after it while the hero is in the air. */
    private final boolean aheadLands;
    /** {@code true} to close the tiles the hero cannot be in for the walking distance (water, out of reach). */
    private final boolean gravity;
    /** Tiles aside of a jump for the distance with gravity. */
    private final int jumpX;
    /** Tiles up of a jump for the distance with gravity. */
    private final int jumpY;
    /** The distance in x to a waypoint that counts as passed, tiles. */
    private final double reachX;
    /** The distance in y to a waypoint that counts as passed, tiles. */
    private final double reachY;
    /** The cost of a heart lost. */
    private final double heart;
    /** The score of an explosion heard (an enemy beaten). */
    private final double kill;
    /** The probes of the hits to meet before the exit, each a choice of probes split by {@code |}. */
    private final String[] meet;
    /** The width of the beam. */
    private final int beam;
    /** The width of the beam while the boss can be hit. */
    private final int bossBeam;
    /** The tiles to pass in order before the exit, empty to follow the checkpoints. */
    private final int[][] waypoints;
    /** The keys held at each step of the prefix kept as it is, before the segments. */
    private boolean[][] prefix = new boolean[0][];
    /** The order of the options, shuffled by the seed to break ties. */
    private int[] order;
    /** {@code true} if the stage hosts a boss part: the playtest ends at the switch. */
    private boolean host;
    /** {@code true} if the stage is a boss part: the playtest beats the boss. */
    private boolean boss;
    /** {@code true} if the stage switches to its boss part in place: the playtest beats the boss after the switch. */
    private boolean inPlace;
    /** The distance maps to each target (the checkpoints, then the exit), empty without an exit. */
    private int[][][] dists = new int[0][][];
    /** Width of the map. */
    private int width;
    /** Height of the map. */
    private int height;

    /**
     * Create the search.
     * 
     * @param stage The stage file.
     * @param levels The version of the levels of the difficulty.
     * @param size The size of the view.
     * @param seed The seed of the order of the options.
     */
    public PlaytestSearch(ResourceKey stage, String levels, ViewSize size, long seed)
    {
        super();

        this.stage = stage;
        this.levels = levels;
        this.size = size;
        this.seed = seed;
        seg = Integer.getInteger("playtest.seg", SEG).intValue();
        lookahead = Integer.getInteger("playtest.lookahead", LOOKAHEAD).intValue();
        aheadHolds = Boolean.getBoolean("playtest.aheadHolds");
        aheadLands = Boolean.getBoolean("playtest.aheadLands");
        gravity = Boolean.getBoolean("playtest.gravity");
        final String[] jump = System.getProperty("playtest.jump", JUMP).split(",");
        jumpX = Integer.parseInt(jump[0]);
        jumpY = Integer.parseInt(jump[1]);
        beam = Integer.getInteger("playtest.beam", BEAM).intValue();
        heart = Double.parseDouble(System.getProperty("playtest.heart", String.valueOf(HEART)));
        kill = Double.parseDouble(System.getProperty("playtest.kill", "0"));
        final String meets = System.getProperty("playtest.meet", "");
        meet = meets.isEmpty() ? new String[0] : meets.split(",");
        bossBeam = Integer.getInteger("playtest.bossBeam", BOSS_BEAM).intValue();
        waypoints = parseWaypoints(System.getProperty("playtest.waypoints", ""));
        final String[] reach = System.getProperty("playtest.reach", REACH_X + "," + REACH_Y).split(",");
        reachX = Double.parseDouble(reach[0]);
        reachY = Double.parseDouble(reach[1]);
        order = shuffle(seed, BASE_OPTIONS);
    }

    /**
     * Shuffle the options by a seed.
     * 
     * @param seed The seed, 0 to keep the order.
     * @param count The options.
     * @return The order of the options.
     */
    private static int[] shuffle(long seed, int count)
    {
        final List<Integer> list = new ArrayList<>();
        for (int i = 0; i < count; i++)
        {
            list.add(Integer.valueOf(i));
        }
        long state = seed;
        for (int i = list.size() - 1; seed != 0L && i > 0; i--)
        {
            state = state * LCG_MULTIPLIER + LCG_INCREMENT;
            final int j = (int) Long.remainderUnsigned(state >>> LCG_SHIFT, i + 1L);
            list.set(j, list.set(i, list.get(j)));
        }
        return list.stream().mapToInt(Integer::intValue).toArray();
    }

    /**
     * Parse the waypoints.
     * 
     * @param text The tiles as {@code x,y;x,y}, empty for none.
     * @return The tiles.
     */
    static int[][] parseWaypoints(String text)
    {
        if (text.isBlank())
        {
            return new int[0][];
        }
        final String[] points = text.split(";");
        final int[][] tiles = new int[points.length][];
        for (int i = 0; i < points.length; i++)
        {
            final String[] xy = points[i].trim().split(",");
            tiles[i] = new int[]
            {
                Integer.parseInt(xy[0].trim()), Integer.parseInt(xy[1].trim())
            };
        }
        return tiles;
    }

    /**
     * Run the tool.
     * 
     * @param args The stage file, the levels, the view size (as 320x240), the seed, the budget in steps, the output
     *            path, and optionally the playtest to repair.
     * @throws IOException If a file cannot be read or written.
     * @throws InterruptedException If interrupted.
     * @throws ExecutionException If a search failed.
     */
    public static void main(String[] args) throws IOException, InterruptedException, ExecutionException
    {
        if (args.length < 6)
        {
            System.err.println("Usage: stage levels WxH seed budgetSteps output [playtestToRepair]");
            return;
        }
        final String[] wh = args[2].split("x");
        final PlaytestSearch search = new PlaytestSearch(new ResourceKey(args[0]),
                                                         args[1],
                                                         new ViewSize(Integer.parseInt(wh[0]),
                                                                      Integer.parseInt(wh[1])),
                                                         Long.parseLong(args[3]));
        final boolean keep = args.length > 6 && Boolean.getBoolean("playtest.keep");
        if (keep)
        {
            search.keep(Path.of(args[6]));
        }
        final int[] start = args.length > 6 && !keep ? search.read(Path.of(args[6])) : new int[0];
        final boolean repair = args.length > 6 && !keep && !Boolean.getBoolean("playtest.extend");
        final int[] found = search.search(start,
                                          Math.max(0, Integer.parseInt(args[4]) - search.prefix.length) / search.seg,
                                          repair);
        final String json = search.write(found);
        Files.writeString(Path.of(args[5]), json);
        System.out.println("Wrote " + args[5] + ": " + (search.prefix.length + found.length * search.seg) + " steps");
    }

    /**
     * Search or repair, then return the segments of the best run.
     * 
     * @param start The segments to start from, empty for none.
     * @param maxSegs The most segments.
     * @param repair {@code true} to repair the start, {@code false} to extend it with the beam.
     * @return The segments.
     * @throws InterruptedException If interrupted.
     * @throws ExecutionException If a search failed.
     */
    public int[] search(int[] start, int maxSegs, boolean repair) throws InterruptedException, ExecutionException
    {
        final ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime()
                                                                                       .availableProcessors()));
        prepare();
        try
        {
            int[] segs = start;
            if (repair)
            {
                segs = repair(pool, start, maxSegs);
            }
            if (!score(segs).ended() && segs.length < maxSegs)
            {
                segs = beam(pool, segs, maxSegs);
            }
            return segs;
        }
        finally
        {
            pool.shutdownNow();
        }
    }

    /**
     * Read the stage before a search: its boss part, the options and the distance maps to its targets.
     */
    void prepare()
    {
        try (StagePlay play = create())
        {
            final ResourceKey part = play.getBossSwitch().getBossPart();
            boss = stage.equals(part);
            host = part != null && !boss;
            final boolean whole = play.getBossSwitch().isWholeFight();
            inPlace = play.getBossSwitch().isInPlace() || whole;
            final int all = boss || whole ? OPTIONS.length : BASE_OPTIONS;
            final int count = Integer.getInteger("playtest.options", all).intValue();
            if (count != BASE_OPTIONS)
            {
                order = shuffle(seed, Math.min(OPTIONS.length, count));
            }
            distances(play);
        }
    }

    /**
     * Get the number of targets of the search, after {@link #prepare()}: the waypoints or the checkpoints, then the
     * exit unless it is secret.
     *
     * @return The targets.
     */
    int getTargets()
    {
        return dists.length;
    }

    /**
     * Tell if the boss is fought in a step: in a boss part, or after the switch of a stage that switches in place.
     *
     * @param play The play.
     * @return {@code true} while the boss is fought.
     */
    boolean isBossFight(StagePlay play)
    {
        return boss || inPlace && play.getBossSwitch().isSwitched();
    }

    /**
     * Tell if the hero took a secret exit of a stage that switches to its boss part in place: a loss, never the end.
     *
     * @param play The play.
     * @return {@code true} if taken.
     */
    boolean isSecretExit(StagePlay play)
    {
        return inPlace && play.getExit() != null;
    }

    /**
     * Read a playtest back into segments, by the keys held at the second step of each segment.
     * 
     * @param path The playtest file.
     * @return The segments.
     * @throws IOException If the file cannot be read.
     */
    int[] read(Path path) throws IOException
    {
        final JsonObject script = new JsonReader().read(Files.readAllBytes(path), path.toString()).asObject();
        final JsonArray events = script.get("input").asArray();
        final int steps = script.get("steps").asInt();
        final boolean[] down = new boolean[Actions.LIST.size()];
        final int count = (steps + seg - 1) / seg;
        final int[] segs = new int[count];
        int next = 0;
        for (int s = 0; s < count; s++)
        {
            final int at = s * seg + 1;
            while (next < events.size() && events.get(next).asObject().get("step").asInt() <= at)
            {
                final JsonObject event = events.get(next).asObject();
                down[action(event.get("action").asString()).id()] = event.get("down").asBoolean();
                next++;
            }
            segs[s] = closest(down);
        }
        return segs;
    }

    /**
     * Find the option closest to the keys held.
     * 
     * @param down The keys held.
     * @return The option.
     */
    private static int closest(boolean[] down)
    {
        int best = 0;
        int bestDiff = Integer.MAX_VALUE;
        for (int o = 0; o < OPTIONS.length; o++)
        {
            final boolean[] held = held(o, 1, -1);
            int diff = 0;
            for (int i = 0; i < held.length; i++)
            {
                diff += held[i] == down[i] ? 0 : 1;
            }
            if (diff < bestDiff)
            {
                bestDiff = diff;
                best = o;
            }
        }
        return best;
    }

    /**
     * Find an action by its name.
     * 
     * @param name The name.
     * @return The action.
     */
    private static Action action(String name)
    {
        for (final Action action : Actions.LIST)
        {
            if (action.name().equals(name))
            {
                return action;
            }
        }
        throw new IllegalArgumentException(name);
    }

    /**
     * Write the playtest of segments.
     * 
     * @param segs The segments.
     * @return The JSON of the playtest, with its expectations from a replay.
     */
    String write(int[] segs)
    {
        final StringBuilder events = new StringBuilder();
        boolean[] before = new boolean[Actions.LIST.size()];
        final int total = prefix.length + segs.length * seg;
        for (int step = 0; step < total; step++)
        {
            final boolean[] down = keysAt(segs, step);
            for (final Action a : Actions.LIST)
            {
                if (down[a.id()] != before[a.id()])
                {
                    events.append(events.isEmpty() ? "" : ",\n")
                          .append("    {\n      \"step\": ")
                          .append(step)
                          .append(",\n      \"action\": \"")
                          .append(a.name())
                          .append("\",\n      \"down\": ")
                          .append(down[a.id()])
                          .append("\n    }");
                }
            }
            before = down;
        }
        final int reached;
        int steps = total;
        final Track track = new Track();
        track.route = new Route();
        try (StagePlay play = run(segs, false, track))
        {
            reached = (int) Scale.toPixels(play.getPlace(0).getX());
            if (done(play))
            {
                steps = Math.min(steps, (int) play.getSimulation().getStepCount());
            }
        }
        return "{\n  \"format\": \"lionengine.playtest\",\n  \"version\": 1,\n  \"level\": \"" + stage.path()
               + "\",\n  \"steps\": " + steps + ",\n  \"input\": [\n" + events + "\n  ],\n  \"expect\": [\n"
               + "    {\n      \"probe\": \"x\",\n      \"atLeast\": " + reached + ",\n      \"by\": " + steps
               + "\n    },\n    {\n      \"probe\": \"restarts\",\n      \"equals\": 0,\n      \"always\": true\n"
               + "    }" + track.route.write(steps) + "\n  ],\n  \"frames\": [\n    0,\n    "
               + steps + "\n  ]\n}\n";
    }

    /**
     * Create the play of the stage.
     * 
     * @return The play.
     */
    private StagePlay create()
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(stage, levels, 1.0, LevelProgress.NO_ORDER, false),
                             Actions.createPlayers(1),
                             PlayTouch.split(size, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Get the keys held at a step of a segment: a jump or an attack already held by the previous segment is released
     * for the first step, to press it again.
     * 
     * @param option The option of the segment.
     * @param stepInSeg The step in the segment.
     * @param previous The option of the previous segment, -1 for none.
     * @return The keys held, by action id.
     */
    static boolean[] held(int option, int stepInSeg, int previous)
    {
        final boolean[] down = new boolean[Actions.LIST.size()];
        for (final Action a : OPTIONS[option])
        {
            down[a.id()] = true;
        }
        if (stepInSeg == 0 && previous >= 0)
        {
            for (final Action a : new Action[]
            {
                Actions.JUMP, Actions.ATTACK
            })
            {
                if (down[a.id()] && Arrays.asList(OPTIONS[previous]).contains(a))
                {
                    down[a.id()] = false;
                }
            }
        }
        return down;
    }

    /**
     * The event probes a route meets (docs/levels.md, "What a playtest expects"): the effects asked ({@code sfxN}), the
     * poses taken ({@code becameX}), carried by an actor ({@code carried}), a pickup taken ({@code pickups}), each by
     * the first step it is met.
     */
    static final class Route
    {
        /** The first step of each probe met, by name. */
        private final Map<String, Integer> seen = new TreeMap<>();
        /** The pose of the hero at the last step. */
        private String pose = "";

        /**
         * Create the route.
         */
        Route()
        {
            super();
        }

        /**
         * Get the name of the event probe of a pose, as the playtest hook of the editor names it.
         * 
         * @param pose The pose, as {@code stroke-forward}.
         * @return The probe, as {@code becameStrokeForward}.
         */
        static String poseProbe(String pose)
        {
            final StringBuilder name = new StringBuilder("became");
            for (final String word : pose.split("-"))
            {
                if (!word.isEmpty())
                {
                    name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
                }
            }
            return name.toString();
        }

        /**
         * See the probes met in a step.
         * 
         * @param play The play, after the step.
         * @param step The step, from 0.
         */
        void observe(StagePlay play, int step)
        {
            final String now = play.getHeroes().getPose(play.getHeroes().get(play.getHero(0)));
            if (!now.equals(pose))
            {
                seen.putIfAbsent(poseProbe(now), Integer.valueOf(step));
                pose = now;
            }
            for (int effect = 0; effect < StagePlay.EFFECTS; effect++)
            {
                if (play.getLog().isHeard(effect))
                {
                    seen.putIfAbsent("sfx" + effect, Integer.valueOf(step));
                }
            }
            if (play.isCarried(0))
            {
                seen.putIfAbsent("carried", Integer.valueOf(step));
            }
            if (play.getLog().getPickups() > 0)
            {
                seen.putIfAbsent("pickups", Integer.valueOf(step));
            }
        }

        /**
         * Get the probes met.
         * 
         * @return The first step of each probe met, by name.
         */
        Map<String, Integer> getSeen()
        {
            return seen;
        }

        /**
         * Write the expectations of the probes met, each by the last step.
         * 
         * @param steps The last step.
         * @return The JSON members of the array, each after a comma.
         */
        String write(int steps)
        {
            final StringBuilder json = new StringBuilder();
            for (final String probe : seen.keySet())
            {
                json.append(",\n    {\n      \"probe\": \"")
                    .append(probe)
                    .append("pickups".equals(probe) ? "\",\n      \"atLeast\": 1,\n      \"by\": "
                                                    : "\",\n      \"equals\": true,\n      \"by\": ")
                    .append(steps)
                    .append("\n    }");
            }
            return json.toString();
        }
    }

    /**
     * Tell if the playtest is done: the stage ended, or the switch to its boss part for a stage that hosts one.
     * 
     * @param play The play.
     * @return {@code true} if done.
     */
    private boolean done(StagePlay play)
    {
        return play.isEnded() || host && play.getBossSwitch().isSwitched();
    }

    /**
     * What a replay saw.
     */
    private static final class Track
    {
        /** The segment of the loss, -1 for none. */
        private int failSeg = -1;
        /** The waypoints passed. */
        private int waypoint;
        /** The hits on the boss. */
        private int hits;
        /** The hit points kept by the boss at the last step. */
        private int kept = BossPart.NONE;
        /** The changes of phase of the boss. */
        private int phases;
        /** The phase of the boss at the last step, -1 for none. */
        private int phase = -1;
        /** The farthest x, m. */
        private double bestX;
        /** The segment of the farthest x. */
        private int bestSeg;
        /** The explosions heard (effect {@value #SOUND_EXPLOSION}): the enemies beaten. */
        private int explosions;
        /** {@code true} once the boss is fought: a boss part, or after the switch in place. */
        private boolean fight;
        /** The probes met, {@code null} to skip them. */
        private Route route;
        /** The probes of the hits met. */
        private final Set<String> met = new TreeSet<>();

        /**
         * Create the track.
         */
        Track()
        {
            super();
        }
    }

    /**
     * Get the keys held at a step: those of the prefix kept as it is, then those of the segments after it.
     * 
     * @param segs The segments after the prefix.
     * @param step The step, from 0.
     * @return The keys held, by action id.
     */
    private boolean[] keysAt(int[] segs, int step)
    {
        if (step < prefix.length)
        {
            return prefix[step];
        }
        final int s = (step - prefix.length) / seg;
        final int i = (step - prefix.length) % seg;
        final boolean[] down = held(segs[s], i, s > 0 ? segs[s - 1] : -1);
        if (s == 0 && i == 0 && prefix.length > 0)
        {
            for (final Action a : new Action[]
            {
                Actions.JUMP, Actions.ATTACK
            })
            {
                down[a.id()] = down[a.id()] && !prefix[prefix.length - 1][a.id()];
            }
        }
        return down;
    }

    /**
     * Keep the input of a playtest as it is, step by step, before the segments of the search ({@code playtest.keep}):
     * the timings finer than a segment found by hand stay.
     * 
     * @param path The playtest file.
     * @throws IOException If the file cannot be read.
     */
    void keep(Path path) throws IOException
    {
        final JsonObject script = new JsonReader().read(Files.readAllBytes(path), path.toString()).asObject();
        final JsonArray events = script.get("input").asArray();
        final int steps = script.get("steps").asInt();
        final boolean[] down = new boolean[Actions.LIST.size()];
        prefix = new boolean[steps][];
        int next = 0;
        for (int step = 0; step < steps; step++)
        {
            while (next < events.size() && events.get(next).asObject().get("step").asInt() == step)
            {
                final JsonObject event = events.get(next).asObject();
                down[action(event.get("action").asString()).id()] = event.get("down").asBoolean();
                next++;
            }
            prefix[step] = down.clone();
        }
    }

    /**
     * Replay segments.
     * 
     * @param segs The segments.
     * @param stopOnFail {@code true} to stop at the first loss (restart, death).
     * @param track What the replay saw, filled.
     * @return The play, to close.
     */
    private StagePlay run(int[] segs, boolean stopOnFail, Track track)
    {
        final StagePlay play = create();
        HitProbes.listen(play, track.met::add);
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        boolean[] before = new boolean[Actions.LIST.size()];
        for (int s = -1; s < segs.length; s++)
        {
            final int first = s < 0 ? 0 : prefix.length + s * seg;
            final int last = s < 0 ? prefix.length : first + seg;
            for (int step = first; step < last; step++)
            {
                final boolean[] down = keysAt(segs, step);
                final ActionFrame in = inputs.get(0);
                in.clear();
                for (final Action a : Actions.LIST)
                {
                    final int id = a.id();
                    in.setDigital(a, down[id], down[id] && !before[id], !down[id] && before[id]);
                }
                before = down;
                play.step(inputs);
                follow(play, track);
                if (track.route != null)
                {
                    track.route.observe(play, step);
                }
                if (track.failSeg < 0 && failed(play))
                {
                    track.failSeg = Math.max(0, s);
                    if (stopOnFail)
                    {
                        return play;
                    }
                }
                if (done(play))
                {
                    return play;
                }
            }
            final double x = play.getPlace(0).getX();
            if (s >= 0 && x > track.bestX + 0.01)
            {
                track.bestX = x;
                track.bestSeg = s;
            }
        }
        return play;
    }

    /**
     * Follow a step of a replay: the waypoints passed and the hits on the boss.
     * 
     * @param play The play.
     * @param track What the replay saw.
     */
    private void follow(StagePlay play, Track track)
    {
        if (play.getLog().isHeard(SOUND_EXPLOSION))
        {
            track.explosions++;
        }
        if (track.waypoint < waypoints.length)
        {
            final var place = play.getPlace(0);
            final int[] w = waypoints[track.waypoint];
            final double dx = place.getX() - (w[0] + 0.5);
            final double dy = place.getY() - place.getHeight() / 2.0 - (w[1] + 0.5);
            if (Math.abs(dx) <= reachX && Math.abs(dy) <= reachY)
            {
                track.waypoint++;
            }
        }
        if (isBossFight(play))
        {
            track.fight = true;
            final int kept = BossPart.get(play.getActors()).getKept();
            if (kept != track.kept)
            {
                track.kept = kept;
                track.hits++;
            }
            final BroodBoss brood = getBrood(play);
            if (brood != null && brood.getPhase() != track.phase)
            {
                track.phase = brood.getPhase();
                track.phases++;
            }
        }
    }

    /**
     * Check if the hero lost a life.
     * 
     * @param play The play.
     * @return {@code true} if restarted, dying, eaten or out by a secret exit of a stage that switches in place.
     */
    boolean failed(StagePlay play)
    {
        final var hero = play.getHeroes().get(play.getHero(0));
        return play.getRestarts(0) > 0 || hero.isDying() || hero.isEaten() || isSecretExit(play);
    }

    /**
     * Result of a run.
     * 
     * @param segs The segments.
     * @param ended {@code true} if the stage ended without a loss.
     * @param failSeg The segment of the loss, or of the farthest x.
     * @param score The score, higher is better.
     */
    private record Result(int[] segs, boolean ended, int failSeg, double score)
    {
    }

    /**
     * Score segments for the repair: the farthest x before a loss, the hits on the boss in a boss part.
     * 
     * @param segs The segments.
     * @return The result.
     */
    private Result score(int[] segs)
    {
        final Track track = new Track();
        try (StagePlay play = run(segs, true, track))
        {
            final boolean ended = done(play) && track.failSeg < 0 && getMet(track) == meet.length;
            final int at = track.failSeg >= 0 ? track.failSeg : track.bestSeg;
            final double value = track.fight ? BOSS + track.hits * BOSS_HIT + at : track.bestX * 1000 + at;
            return new Result(segs, ended, at, ended ? ENDED - segs.length : value);
        }
    }

    /**
     * Repair segments: around the loss, delete, insert or replace segments, keep the best, and widen the span when
     * nothing improves.
     * 
     * @param pool The pool of threads.
     * @param start The segments.
     * @param maxSegs The most segments.
     * @return The repaired segments.
     * @throws InterruptedException If interrupted.
     * @throws ExecutionException If a search failed.
     */
    private int[] repair(ExecutorService pool, int[] start, int maxSegs) throws InterruptedException,
                                                                          ExecutionException
    {
        Result cur = score(start);
        int span = 8;
        for (int iter = 0; iter < 40 && !cur.ended() && span <= 64; iter++)
        {
            final int[] old = cur.segs();
            final List<int[]> candidates = new ArrayList<>();
            for (int p = Math.max(1, cur.failSeg() - span); p <= Math.min(old.length - 1, cur.failSeg() + 1); p++)
            {
                for (int d = 1; d <= 3 && p + d <= old.length; d++)
                {
                    final int[] c = new int[old.length - d];
                    System.arraycopy(old, 0, c, 0, p);
                    System.arraycopy(old, p + d, c, p, old.length - p - d);
                    candidates.add(c);
                }
                for (final int o : order)
                {
                    for (int k = 1; k <= 3 && old.length + k <= maxSegs; k++)
                    {
                        final int[] c = new int[old.length + k];
                        System.arraycopy(old, 0, c, 0, p);
                        Arrays.fill(c, p, p + k, o);
                        System.arraycopy(old, p, c, p + k, old.length - p);
                        candidates.add(c);
                    }
                    final int[] r = old.clone();
                    r[p] = o;
                    candidates.add(r);
                }
            }
            final List<Future<Result>> futures = new ArrayList<>();
            for (final int[] c : candidates)
            {
                futures.add(pool.submit(() -> score(c)));
            }
            Result best = cur;
            for (final Future<Result> f : futures)
            {
                final Result r = f.get();
                if (r.score() > best.score())
                {
                    best = r;
                }
            }
            span = best == cur ? span * 2 : 8;
            cur = best;
            System.out.println("repair " + iter + " ended " + cur.ended() + " score " + cur.score());
        }
        return cur.segs();
    }

    /**
     * Result of a node of the beam.
     * 
     * @param segs The segments.
     * @param score The score.
     * @param cx The tile x.
     * @param cy The tile y.
     * @param wide {@code true} to widen the beam: the boss can be hit and does not hurt.
     */
    private record Node(int[] segs, double score, int cx, int cy, boolean wide)
    {
    }

    /**
     * Beam search: extend the segments with each option, keep the best nodes of distinct tiles.
     * 
     * @param pool The pool of threads.
     * @param start The segments to extend.
     * @param maxSegs The most segments.
     * @return The best segments.
     * @throws InterruptedException If interrupted.
     * @throws ExecutionException If a search failed.
     */
    private int[] beam(ExecutorService pool, int[] start, int maxSegs) throws InterruptedException, ExecutionException
    {
        List<Node> nodes = List.of(new Node(start, 0.0, 0, 0, false));
        Node best = nodes.get(0);
        for (int depth = start.length; depth < maxSegs; depth++)
        {
            final List<Future<Node>> futures = new ArrayList<>();
            for (final Node node : nodes)
            {
                for (final int o : order)
                {
                    final int[] segs = Arrays.copyOf(node.segs(), node.segs().length + 1);
                    segs[segs.length - 1] = o;
                    futures.add(pool.submit(() -> evaluate(segs)));
                }
            }
            final List<Node> children = new ArrayList<>();
            for (final Future<Node> f : futures)
            {
                children.add(f.get());
            }
            children.sort(Comparator.comparingDouble(Node::score).reversed());
            final int keep = children.get(0).wide() ? bossBeam : beam;
            final Map<Long, Node> unique = new HashMap<>();
            final List<Node> next = new ArrayList<>();
            for (final Node c : children)
            {
                final long key = (long) c.cx() << 20 | c.cy() & 0xFFFFF;
                if (next.size() < keep && unique.putIfAbsent(key, c) == null)
                {
                    next.add(c);
                }
            }
            nodes = next;
            best = nodes.get(0);
            if (depth % 10 == 0)
            {
                System.out.println("depth " + depth + " score " + best.score() + " at " + best.cx() + "," + best.cy());
            }
            if (best.score() > ENDED / 10)
            {
                break;
            }
        }
        return best.segs();
    }

    /**
     * Count the hits to meet that a replay met.
     * 
     * @param track What the replay saw.
     * @return The count, at most the length of {@code playtest.meet}.
     */
    private int getMet(Track track)
    {
        int met = 0;
        for (final String choice : meet)
        {
            for (final String probe : choice.split("\\|"))
            {
                if (track.met.contains(probe))
                {
                    met++;
                    break;
                }
            }
        }
        return met;
    }

    /**
     * Evaluate segments by a replay: the distance to the next target, or the x of the hero without an exit, or the
     * hits on the boss in a boss part.
     * 
     * @param segs The segments.
     * @return The node.
     */
    private Node evaluate(int[] segs)
    {
        final Track track = new Track();
        try (StagePlay play = run(segs, false, track))
        {
            final var place = play.getPlace(0);
            final double x = place.getX();
            final int cx = (int) Math.floor(x);
            final int cy = (int) Math.floor(place.getY() - place.getHeight() / 2.0 + 0.5);
            final var hero = play.getHeroes().get(play.getHero(0));
            final int restarts = play.getRestarts(0);
            final boolean secret = isSecretExit(play);
            final double losses = RESTART * (restarts + (secret ? 1 : 0))
                                  + (hero.isDying() || hero.isEaten() ? LOSS : 0.0)
                                  + heart * (play.getStock(0).getHearts() - play.getStock(0).getHitPoints());
            final int met = getMet(track);
            final boolean ended = done(play) && restarts == 0 && !secret && met == meet.length;
            final boolean fight = isBossFight(play);
            final boolean wide = fight && window(play);
            final double near = fight ? BOSS_NEAR * near(play, place) : 0.0;
            final boolean victory = fight && BossPart.get(play.getActors()).isVictory();
            final int reached = play.getProgress().getOrder();
            final double ahead = done(play) ? 0.0 : lookahead(play, segs[segs.length - 1]);
            final double score;
            if (ended)
            {
                score = ENDED - segs.length;
            }
            else if (fight)
            {
                score = BOSS + (victory ? VICTORY : 0.0) + track.hits * BOSS_HIT + track.phases * BOSS_PHASE - near
                        - losses - ahead;
            }
            else if (dists.length == 0)
            {
                score = x * COST_STRAIGHT - losses - ahead + kill * track.explosions + MEET * met
                        - (done(play) && !ended ? LOSS : 0.0);
            }
            else
            {
                final int px = Math.max(0, Math.min(width - 1, cx));
                final int py = Math.max(0, Math.min(height - 1, cy));
                final int next = waypoints.length > 0 ? track.waypoint : reached + 1;
                final int target = Math.min(dists.length - 1, next);
                final int d = distance(dists[target], px, py) - FAR * target;
                score = -d - losses - ahead + kill * track.explosions + MEET * met
                        - (done(play) && !ended ? LOSS : 0.0);
            }
            return new Node(segs, score, cx, cy, wide);
        }
    }

    /**
     * Get the distance of the hero to a target: that of his tile, or of the tiles up to two above, or of the nearest
     * tile around that reaches the target (a tile closed by the sides of the map) plus the way to it.
     * 
     * @param dd The distances to the target, by tile.
     * @param px The tile x of the hero.
     * @param py The tile y of the hero.
     * @return The distance, {@link #FAR} if none reaches the target.
     */
    private int distance(int[][] dd, int px, int py)
    {
        int y = py;
        while (y < height - 1 && dd[px][y] == Integer.MAX_VALUE && y < py + 2)
        {
            y++;
        }
        if (dd[px][y] != Integer.MAX_VALUE)
        {
            return dd[px][y];
        }
        int best = FAR;
        for (int dx = -AROUND; dx <= AROUND; dx++)
        {
            for (int dy = -AROUND; dy <= AROUND; dy++)
            {
                final int nx = px + dx;
                final int ny = py + dy;
                if (nx >= 0 && ny >= 0 && nx < width && ny < height && dd[nx][ny] != Integer.MAX_VALUE)
                {
                    best = Math.min(best, dd[nx][ny] + COST_STRAIGHT * (Math.abs(dx) + Math.abs(dy)));
                }
            }
        }
        return best;
    }

    /**
     * Play steps after a segment, with no key or holding its keys, and count the losses that come.
     * 
     * @param play The play, at the end of the segment.
     * @param last The option of the last segment, its keys released at the first step.
     * @return The cost of the losses in those steps.
     */
    private double lookahead(StagePlay play, int last)
    {
        final int restarts = play.getRestarts(0);
        final int hitPoints = play.getStock(0).getHitPoints();
        final boolean lost = failed(play);
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        final boolean[] keys = held(last, 1, -1);
        final boolean[] none = new boolean[keys.length];
        final var hero = play.getHeroes().get(play.getHero(0));
        boolean air = aheadLands && hero.isInAir();
        boolean[] before = keys;
        for (int i = 0; i < lookahead && !done(play); i++)
        {
            air = air && hero.isInAir();
            final boolean[] down = aheadHolds || air ? keys : none;
            final ActionFrame in = inputs.get(0);
            in.clear();
            for (final Action a : Actions.LIST)
            {
                final int id = a.id();
                in.setDigital(a, down[id], false, before[id] && !down[id]);
            }
            before = down;
            play.step(inputs);
            if (!lost && failed(play))
            {
                return LOSS + RESTART * (play.getRestarts(0) - restarts);
            }
        }
        return heart * Math.max(0, hitPoints - play.getStock(0).getHitPoints());
    }

    /**
     * Get the distance to the place to strike the head of the segmented boss (boss 4) from: beside it, on the side of
     * the hero, at the distance of a stroke.
     * 
     * @param play The play.
     * @param place The hero.
     * @return The distance, m, 0 for another boss or none.
     */
    private static double nearHead(StagePlay play, Transformable place)
    {
        final long id = BossPart.get(play.getActors()).getBoss();
        if (!play.getActors().exists(id) || !(play.getActors().get(id).getBehaviour() instanceof SegmentedBoss))
        {
            return 0.0;
        }
        final var head = play.getSimulation().getTransformables().get(id);
        final double side = place.getX() < head.getX() ? -STRIKE_X : STRIKE_X;
        return Math.abs(head.getX() + side - place.getX());
    }

    /**
     * Get the boss that tells its phases.
     * 
     * @param play The play.
     * @return The boss, {@code null} for none.
     */
    private static BroodBoss getBrood(StagePlay play)
    {
        final long id = BossPart.get(play.getActors()).getBoss();
        if (play.getActors().exists(id) && play.getActors().get(id).getBehaviour() instanceof final BroodBoss brood)
        {
            return brood;
        }
        return null;
    }

    /**
     * Tell if the boss is in a window to hit it: low and not hurting (its dive, its lift).
     * 
     * @param play The play.
     * @return {@code true} in a window.
     */
    private static boolean window(StagePlay play)
    {
        final BroodBoss brood = getBrood(play);
        return brood != null
               && (brood.getAttack() == BroodBoss.EGGS && brood.getStep() == BroodBoss.DIVE
                   || brood.getAttack() == BroodBoss.GROUND && brood.getStep() == BroodBoss.LIFT);
    }

    /**
     * Get the distance to the place the hero should be: under the head of the boss when it can be hit without hurting
     * (its dive, its lift) or lies before its lift, ahead of its dive while it waits for it, the nearest actor he can
     * hit while the trunk waits for a hit, none else.
     * 
     * @param play The play.
     * @param place The hero.
     * @return The distance, m, 0 for none.
     */
    private static double near(StagePlay play, Transformable place)
    {
        final BroodBoss brood = getBrood(play);
        if (brood == null)
        {
            return nearHead(play, place);
        }
        final var body = play.getSimulation().getTransformables().get(BossPart.get(play.getActors()).getBoss());
        final int attack = brood.getAttack();
        final int step = brood.getStep();
        if (window(play) || attack == BroodBoss.GROUND && step == BroodBoss.LIE)
        {
            return Math.hypot(body.getX() + HEAD_X - place.getX(), body.getY() - HEAD_Y - place.getY());
        }
        if (attack == BroodBoss.EGGS && step == BroodBoss.WAIT_STEP)
        {
            return Math.abs(body.getX() - DIVE_AHEAD - place.getX());
        }
        if (attack != BroodBoss.TRUNK || step != BroodBoss.WAIT_STEP)
        {
            return 0.0;
        }
        final var actors = play.getActors();
        double best = Double.MAX_VALUE;
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (play.getSimulation().getWorld().isAlive(id) && actors.exists(id)
                && actors.get(id).has(Actor.HITABLE))
            {
                final var other = play.getSimulation().getTransformables().get(id);
                best = Math.min(best, Math.hypot(other.getX() - place.getX(), other.getY() - place.getY()));
            }
        }
        return best == Double.MAX_VALUE ? 0.0 : best;
    }

    /**
     * Compute the distance maps to the targets: the waypoints or the checkpoints, then the exit; none without an exit
     * nor waypoints.
     * 
     * @param play The play of the stage.
     */
    private void distances(StagePlay play)
    {
        final TileMap map = play.getStage().getMap();
        width = map.getWidth();
        height = map.getHeight();
        LevelExit exit = null;
        final List<int[]> targets = new ArrayList<>();
        for (final LevelLayer layer : play.getStage().getLevel().layers())
        {
            if (layer instanceof final ObjectLayer o && !o.exits().isEmpty())
            {
                exit = o.exits().get(0);
                for (final var c : o.checkpoints())
                {
                    targets.add(new int[]
                    {
                        (int) c.area().x(), (int) c.area().y()
                    });
                }
            }
        }
        if (waypoints.length > 0)
        {
            targets.clear();
            targets.addAll(Arrays.asList(waypoints));
        }
        else if (exit == null)
        {
            return;
        }
        if (exit != null && !inPlace)
        {
            targets.add(new int[]
            {
                (int) exit.area().x(), (int) exit.area().y()
            });
        }
        boolean[][] solid = solids(map);
        if (gravity)
        {
            solid = reachable(solid, play.getStage().getWaterLine());
            System.out.println("gravity, water line " + play.getStage().getWaterLine());
        }
        dists = new int[targets.size()][][];
        for (int t = 0; t < targets.size(); t++)
        {
            dists[t] = dijkstra(solid, targets.get(t)[0], targets.get(t)[1]);
        }
    }

    /**
     * Find the solid tiles.
     * 
     * @param map The map.
     * @return The solid tiles.
     */
    private boolean[][] solids(TileMap map)
    {
        final Box[] boxes =
        {
            new Box(), new Box()
        };
        final boolean[][] solid = new boolean[width][height];
        for (int x = 0; x < width; x++)
        {
            for (int y = 0; y < height; y++)
            {
                final Box cell = new Box(x + 0.25, y + 0.25, 0.5, 0.5);
                final SidedBox[] sb =
                {
                    new SidedBox()
                };
                final Slope[] sl =
                {
                    new Slope()
                };
                final int sides = gravity ? TileSides.TOP | TileSides.LEFT | TileSides.RIGHT : TileSides.TOP;
                solid[x][y] = map.query(cell, boxes) > 0 || map.queryPlatforms(cell, boxes) > 0
                              || map.querySlopes(cell, sl) > 0
                              || map.querySides(cell, sb) > 0 && (sb[0].getSides() & sides) != 0;
            }
        }
        return solid;
    }

    /**
     * Close the tiles the hero cannot be in: those under the water line, and those neither above a ground in their
     * column nor in the reach of a jump from a tile he stands on ({@code playtest.jump}: tiles aside and up),
     * so the walking distance does not cross a sea of lava under the slopes.
     * 
     * @param solid The solid tiles.
     * @param line The line of the water, m, y upwards.
     * @return The closed tiles.
     */
    private boolean[][] reachable(boolean[][] solid, double line)
    {
        final int bottom = (int) Math.floor(line);
        final boolean[][] stand = new boolean[width][height];
        final boolean[][] closed = new boolean[width][height];
        for (int x = 0; x < width; x++)
        {
            boolean ground = false;
            for (int y = 0; y < height; y++)
            {
                if (y < bottom)
                {
                    ground = false;
                    closed[x][y] = true;
                    continue;
                }
                stand[x][y] = !solid[x][y] && y > 0 && solid[x][y - 1] && y - 1 >= bottom;
                ground = solid[x][y] || ground;
                closed[x][y] = solid[x][y] || !ground;
            }
        }
        for (int x = 0; x < width; x++)
        {
            for (int y = bottom; y < height; y++)
            {
                if (closed[x][y] && !solid[x][y] && nearStand(stand, x, y))
                {
                    closed[x][y] = false;
                }
            }
        }
        return closed;
    }

    /**
     * Tell if a tile is in the reach of a jump from a tile the hero stands on.
     * 
     * @param stand The tiles the hero stands on.
     * @param x The tile x.
     * @param y The tile y.
     * @return {@code true} if in reach.
     */
    private boolean nearStand(boolean[][] stand, int x, int y)
    {
        for (int dx = -jumpX; dx <= jumpX; dx++)
        {
            for (int dy = 0; dy <= jumpY; dy++)
            {
                final int sx = x + dx;
                final int sy = y - dy;
                if (sx >= 0 && sx < width && sy >= 0 && stand[sx][sy])
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Compute the walking distance to a tile, a climb costing more.
     * 
     * @param solid The solid tiles.
     * @param tx The tile x of the target.
     * @param ty The tile y of the target.
     * @return The distances, by tile.
     */
    private int[][] dijkstra(boolean[][] solid, int tx, int ty)
    {
        final int[][] dist = new int[width][height];
        for (final int[] col : dist)
        {
            Arrays.fill(col, Integer.MAX_VALUE);
        }
        dist[tx][ty] = 0;
        final PriorityQueue<int[]> queue = new PriorityQueue<>(Comparator.comparingInt(a -> a[2]));
        queue.add(new int[]
        {
            tx, ty, 0
        });
        while (!queue.isEmpty())
        {
            final int[] c = queue.poll();
            if (c[2] > dist[c[0]][c[1]])
            {
                continue;
            }
            for (int dx = -1; dx <= 1; dx++)
            {
                for (int dy = -1; dy <= 1; dy++)
                {
                    final int nx = c[0] + dx;
                    final int ny = c[1] + dy;
                    if (dx == 0 && dy == 0 || nx < 0 || ny < 0 || nx >= width || ny >= height || solid[nx][ny]
                        || dx != 0 && dy != 0 && (solid[nx][c[1]] || solid[c[0]][ny]))
                    {
                        continue;
                    }
                    final int cost = (dx != 0 && dy != 0 ? COST_DIAGONAL : COST_STRAIGHT)
                                     + (c[1] - ny > 0 ? COST_CLIMB : 0);
                    if (c[2] + cost < dist[nx][ny])
                    {
                        dist[nx][ny] = c[2] + cost;
                        queue.add(new int[]
                        {
                            nx, ny, c[2] + cost
                        });
                    }
                }
            }
        }
        return dist;
    }
}
