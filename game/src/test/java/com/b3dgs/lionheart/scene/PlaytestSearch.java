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
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.composition.LevelProgress;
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
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Tool that finds a playtest of a stage: a beam search over segments of input, or the repair of a playtest that
 * stalls. It is not a test: run its {@code main} (see docs/levels.md, "Finding a playtest"). A playtest depends on
 * the size of the view, so search at the size the tests play (320 x 240).
 */
public final class PlaytestSearch
{
    /** Steps held by a segment. */
    static final int SEG = 12;
    /** Keys held by each option of a segment. */
    static final Action[][] OPTIONS =
    {
        {Actions.RIGHT}, {Actions.RIGHT, Actions.JUMP}, {Actions.LEFT}, {Actions.LEFT, Actions.JUMP}, {},
        {Actions.JUMP}, {Actions.UP}, {Actions.DOWN}, {Actions.ATTACK}, {Actions.RIGHT, Actions.ATTACK},
        {Actions.UP, Actions.RIGHT}, {Actions.UP, Actions.LEFT}
    };
    /** Width of the beam. */
    private static final int BEAM = 6;
    /** Cost of a straight move of the distance map. */
    private static final int COST_STRAIGHT = 10;
    /** Cost of a diagonal move of the distance map. */
    private static final int COST_DIAGONAL = 14;
    /** Extra cost of a climb of the distance map. */
    private static final int COST_CLIMB = 20;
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
    /** The order of the options, shuffled by the seed to break ties. */
    private final int[] order;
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
        final List<Integer> list = new ArrayList<>();
        for (int i = 0; i < OPTIONS.length; i++)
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
        order = list.stream().mapToInt(Integer::intValue).toArray();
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
        final int[] start = args.length > 6 ? search.read(Path.of(args[6])) : new int[0];
        final int[] found = search.search(start, Integer.parseInt(args[4]) / SEG, args.length > 6);
        final String json = search.write(found);
        Files.writeString(Path.of(args[5]), json);
        System.out.println("Wrote " + args[5] + ": " + found.length * SEG + " steps");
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
        try (StagePlay play = create())
        {
            distances(play);
        }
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
        final int count = (steps + SEG - 1) / SEG;
        final int[] segs = new int[count];
        int next = 0;
        for (int s = 0; s < count; s++)
        {
            final int at = s * SEG + 1;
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
        int step = 0;
        for (int s = 0; s < segs.length; s++)
        {
            for (int i = 0; i < SEG; i++)
            {
                final boolean[] down = held(segs[s], i, s > 0 ? segs[s - 1] : -1);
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
                step++;
            }
        }
        final int reached;
        int steps = step;
        try (StagePlay play = replay(segs))
        {
            reached = (int) Scale.toPixels(play.getPlace(0).getX());
            if (play.isEnded())
            {
                steps = Math.min(steps, (int) play.getSimulation().getStepCount());
            }
        }
        return "{\n  \"format\": \"lionengine.playtest\",\n  \"version\": 1,\n  \"level\": \"" + stage.path()
               + "\",\n  \"steps\": " + steps + ",\n  \"input\": [\n" + events + "\n  ],\n  \"expect\": [\n"
               + "    {\n      \"probe\": \"x\",\n      \"atLeast\": " + reached + ",\n      \"by\": " + steps
               + "\n    },\n    {\n      \"probe\": \"restarts\",\n      \"equals\": 0,\n      \"always\": true\n"
               + "    }\n  ],\n  \"frames\": [\n    0,\n    " + steps + "\n  ]\n}\n";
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
     * Replay segments until the end of the stage, a restart or the end of the segments.
     * 
     * @param segs The segments.
     * @return The play, to close.
     */
    private StagePlay replay(int[] segs)
    {
        return run(segs, null);
    }

    /**
     * Replay segments.
     * 
     * @param segs The segments.
     * @param failSeg The segment that failed (restart, death), set at index 0, {@code null} to ignore.
     * @return The play, to close.
     */
    private StagePlay run(int[] segs, int[] failSeg)
    {
        final StagePlay play = create();
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        boolean[] before = new boolean[Actions.LIST.size()];
        for (int s = 0; s < segs.length; s++)
        {
            for (int i = 0; i < SEG; i++)
            {
                final boolean[] down = held(segs[s], i, s > 0 ? segs[s - 1] : -1);
                final ActionFrame in = inputs.get(0);
                in.clear();
                for (final Action a : Actions.LIST)
                {
                    final int id = a.id();
                    in.setDigital(a, down[id], down[id] && !before[id], !down[id] && before[id]);
                }
                before = down;
                play.step(inputs);
                if (failSeg != null && failed(play))
                {
                    failSeg[0] = s;
                    return play;
                }
                if (play.isEnded())
                {
                    return play;
                }
            }
        }
        return play;
    }

    /**
     * Check if the hero lost a life.
     * 
     * @param play The play.
     * @return {@code true} if restarted, dying or eaten.
     */
    private static boolean failed(StagePlay play)
    {
        final var hero = play.getHeroes().get(play.getHero(0));
        return play.getRestarts(0) > 0 || hero.isDying() || hero.isEaten();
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
     * Score segments for the repair: the farthest x before a loss.
     * 
     * @param segs The segments.
     * @return The result.
     */
    private Result score(int[] segs)
    {
        final int[] fail =
        {
            -1
        };
        final StagePlay play = create();
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        boolean[] before = new boolean[Actions.LIST.size()];
        double best = 0.0;
        int bestSeg = 0;
        outer:
        for (int s = 0; s < segs.length; s++)
        {
            for (int i = 0; i < SEG; i++)
            {
                final boolean[] down = held(segs[s], i, s > 0 ? segs[s - 1] : -1);
                final ActionFrame in = inputs.get(0);
                in.clear();
                for (final Action a : Actions.LIST)
                {
                    final int id = a.id();
                    in.setDigital(a, down[id], down[id] && !before[id], !down[id] && before[id]);
                }
                before = down;
                play.step(inputs);
                if (failed(play))
                {
                    fail[0] = s;
                    break outer;
                }
                if (play.isEnded())
                {
                    break outer;
                }
            }
            final double x = play.getPlace(0).getX();
            if (x > best + 0.01)
            {
                best = x;
                bestSeg = s;
            }
        }
        final boolean ended = play.isEnded() && fail[0] < 0;
        play.close();
        final int at = fail[0] >= 0 ? fail[0] : bestSeg;
        return new Result(segs, ended, at, ended ? ENDED - segs.length : best * 1000 + at);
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
     */
    private record Node(int[] segs, double score, int cx, int cy)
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
        List<Node> nodes = List.of(new Node(start, 0.0, 0, 0));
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
            final Map<Long, Node> unique = new HashMap<>();
            final List<Node> next = new ArrayList<>();
            for (final Node c : children)
            {
                final long key = (long) c.cx() << 20 | c.cy() & 0xFFFFF;
                if (next.size() < BEAM && unique.putIfAbsent(key, c) == null)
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
     * Evaluate segments by a replay: the distance to the next target, or the x of the hero without an exit.
     * 
     * @param segs The segments.
     * @return The node.
     */
    private Node evaluate(int[] segs)
    {
        try (StagePlay play = run(segs, null))
        {
            final var place = play.getPlace(0);
            final int cx = (int) Math.floor(place.getX());
            final int cy = (int) Math.floor(place.getY() - place.getHeight() / 2.0 + 0.5);
            final double score;
            if (play.isEnded())
            {
                score = ENDED - segs.length;
            }
            else if (dists.length == 0)
            {
                score = place.getX() * COST_STRAIGHT;
            }
            else
            {
                final int px = Math.max(0, Math.min(width - 1, cx));
                final int py = Math.max(0, Math.min(height - 1, cy));
                final int target = Math.min(dists.length - 1, play.getProgress().getOrder() + 1);
                final int[][] dd = dists[target];
                int y = py;
                while (y < height - 1 && dd[px][y] == Integer.MAX_VALUE && y < py + 2)
                {
                    y++;
                }
                final int d = (dd[px][y] == Integer.MAX_VALUE ? FAR : dd[px][y]) - FAR * target;
                final var hero = play.getHeroes().get(play.getHero(0));
                score = -d - 5000.0 * play.getRestarts(0) - (hero.isDying() || hero.isEaten() ? 5000.0 : 0.0)
                        - 300.0 * (play.getStock(0).getHearts() - play.getStock(0).getHitPoints());
            }
            return new Node(segs, score, cx, cy);
        }
    }

    /**
     * Compute the distance maps to the checkpoints and the exit of the stage, none without an exit.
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
        if (exit == null)
        {
            return;
        }
        targets.add(new int[]
        {
            (int) exit.area().x(), (int) exit.area().y()
        });
        final boolean[][] solid = solids(map);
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
                solid[x][y] = map.query(cell, boxes) > 0 || map.queryPlatforms(cell, boxes) > 0
                              || map.querySlopes(cell, sl) > 0
                              || map.querySides(cell, sb) > 0 && sb[0].has(TileSides.TOP);
            }
        }
        return solid;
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
