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
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Tool that extends a playtest of a stage toward goals: a beam search over holds of keys, each goal a point of the
 * level the hero must pass, or stand on, in its order. It finds the routes the beam of {@link PlaytestSearch} misses:
 * timed rides on moving blocks, climbs of towers. It is not a test: run its {@code main} (see docs/levels.md,
 * "Finding a playtest"). A playtest depends on the size of the view, so search at the size the tests play (320 x 240).
 */
public final class RouteSearch
{
    /** The keys of the holds, in the order of the ids of {@link Actions#LIST}: left, right, up, down, jump, attack. */
    static final String KEYS = "LRUDJA";
    /**
     * The keys of the options of the search, the system property {@code route.options} replacing them (keys of
     * {@link #KEYS} separated by commas, {@code -} for no key).
     */
    static final String[] OPTIONS = System.getProperty("route.options", "R,RJ,L,LJ,-,J,U,D,A,RA,RU,LU,LA,DA")
                                          .replace("-", "")
                                          .split(",", -1);
    /** Score of each goal reached. */
    private static final double GOAL = 1e5;
    /**
     * The pixels the expected x stays below the x of the last step: a runner that reads its probes once the stage ended
     * sees the next stage, so the expectation is met one tile earlier.
     */
    private static final int REACHED_MARGIN = 16;
    /** Score of a loss: a restart, a death or a bite. */
    private static final double LOSS = 1e8;
    /** Score of a run that will lose a life if the keys are released. */
    private static final double DOOMED = 1e7;
    /** Score of a hit point lost. */
    private static final double HURT = 50.0;
    /** Score of a hit point of an enemy to beat. */
    private static final double FOE = 40.0;
    /** Score of a meter to the next goal. */
    private static final double METER = 10.0;
    /** Score of the end of the stage. */
    private static final double ENDED = 1e9;
    /** Feet within this distance of a goal to stand on, meters. */
    private static final double FEET = 0.3;
    /** Half meters of the key of a node. */
    private static final double HALF = 2.0;
    /** Effect of a death or of the water. */
    private static final int DEATH = 13;
    /** Number of members of a goal: x, feet, radius, mode. */
    private static final int GOAL_MEMBERS = 4;
    /** Index of the argument of the hit points the hero may lose. */
    private static final int ARG_HURTS = 8;
    /** Index of the argument of the enemies to beat. */
    private static final int ARG_FOE = 9;
    /** Resources of the game. */
    private static final Resources RESOURCES = Game.createResources();

    /**
     * A hold: keys held for steps.
     * 
     * @param keys The keys, a bit for each action id.
     * @param steps The steps.
     * @param press {@code true} to press again, in its first step, a jump or an attack held by the hold before.
     */
    record Hold(int keys, int steps, boolean press)
    {
    }

    /**
     * A goal: a point of the level the hero passes.
     * 
     * @param x The middle of the hero, meters.
     * @param feet The feet of the hero, meters, y upwards.
     * @param radius The distance to the point, meters.
     * @param mode {@link #PASS} to pass there, {@link #STAND} to stand there, his feet within {@link #FEET},
     *            {@link #CARRIED} to stand on a walkable actor there.
     */
    record Goal(double x, double feet, double radius, int mode)
    {
        /** Mode of a goal to pass. */
        static final int PASS = 0;
        /** Mode of a goal to stand on. */
        static final int STAND = 1;
        /** Mode of a goal to be carried at. */
        static final int CARRIED = 2;

        /**
         * Tell whether the hero is at the goal.
         * 
         * @param run The run.
         * @return {@code true} if reached.
         */
        boolean isReached(Run run)
        {
            final double far;
            if (mode == STAND)
            {
                far = FEET;
            }
            else
            {
                far = radius;
            }
            return Math.abs(run.getX() - x) <= radius && Math.abs(run.getFeet() - feet) <= far
                   && (mode == PASS || !run.getHero().isInAir())
                   && (mode != CARRIED || run.getPlay().isCarried(0));
        }
    }

    /**
     * A node of the beam.
     * 
     * @param holds The holds after the start.
     * @param score The score, higher is better.
     * @param key The key of the place of the hero, one node by key.
     * @param done {@code true} if every goal is reached or the stage ended.
     * @param reached The goals reached.
     * @param run The run after the holds, before any look ahead, {@code null} until the node is kept.
     */
    private record Node(List<Hold> holds, double score, String key, boolean done, int reached, Run run)
    {
        /**
         * Get the node with its run.
         * 
         * @param kept The run after the holds.
         * @return The node.
         */
        Node with(Run kept)
        {
            return new Node(holds, score, key, done, reached, kept);
        }
    }

    /**
     * Read the holds of a playtest: one hold by run of steps with the same keys.
     * 
     * @param script The playtest.
     * @return The holds.
     */
    static List<Hold> read(JsonObject script)
    {
        final JsonArray events = script.get("input").asArray();
        final int steps = script.get("steps").asInt();
        final List<Hold> holds = new ArrayList<>();
        int keys = 0;
        int count = 0;
        int next = 0;
        for (int step = 0; step < steps; step++)
        {
            int now = keys;
            while (next < events.size() && events.get(next).asObject().get("step").asInt() == step)
            {
                final JsonObject event = events.get(next).asObject();
                final int bit = bit(action(event.get("action").asString()));
                if (event.get("down").asBoolean())
                {
                    now |= bit;
                }
                else
                {
                    now &= ~bit;
                }
                next++;
            }
            if (now != keys && count > 0)
            {
                holds.add(new Hold(keys, count, false));
                count = 0;
            }
            keys = now;
            count++;
        }
        if (count > 0)
        {
            holds.add(new Hold(keys, count, false));
        }
        return holds;
    }

    /**
     * Get the keys of a text.
     * 
     * @param text The letters of {@link #KEYS}.
     * @return The keys, a bit for each action id.
     */
    static int keys(String text)
    {
        int keys = 0;
        for (int i = 0; i < text.length(); i++)
        {
            keys |= 1 << KEYS.indexOf(text.charAt(i));
        }
        return keys;
    }

    /**
     * Get the keys held at a step of a hold.
     * 
     * @param hold The hold.
     * @param step The step in the hold.
     * @param before The keys held in the step before.
     * @return The keys, a bit for each action id.
     */
    static int held(Hold hold, int step, int before)
    {
        int keys = hold.keys();
        if (step == 0 && hold.press())
        {
            keys &= ~(before & keys("JA"));
        }
        return keys;
    }

    /**
     * Write the events of holds, as the {@code input} of a playtest.
     * 
     * @param holds The holds.
     * @return The events.
     */
    static String events(List<Hold> holds)
    {
        final StringBuilder events = new StringBuilder();
        int before = 0;
        int step = 0;
        for (final Hold hold : holds)
        {
            for (int i = 0; i < hold.steps(); i++)
            {
                final int keys = held(hold, i, before);
                for (final Action action : Actions.LIST)
                {
                    final int bit = bit(action);
                    if ((keys & bit) != (before & bit))
                    {
                        if (!events.isEmpty())
                        {
                            events.append(",\n");
                        }
                        events.append(String.format(Locale.ROOT,
                                                    "    {%n      \"step\": %d,%n      \"action\": \"%s\",%n"
                                                                 + "      \"down\": %b%n    }",
                                                    Integer.valueOf(step),
                                                    action.name(),
                                                    Boolean.valueOf((keys & bit) != 0)));
                    }
                }
                before = keys;
                step++;
            }
        }
        return events.toString().replace(System.lineSeparator(), "\n");
    }

    /**
     * Get the bit of an action in the keys of a hold: the actions of {@link #KEYS} only. The other actions (the cheat
     * mode, whose ids go beyond the bits of an int) are never held by a playtest.
     * 
     * @param action The action.
     * @return The bit, 0 for an action out of {@link #KEYS}.
     */
    static int bit(Action action)
    {
        int bit = 0;
        if (action.id() < KEYS.length())
        {
            bit = 1 << action.id();
        }
        return bit;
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
     * Read goals: {@code x,feet,radius,mode} separated by {@code ;}, mode 0 to pass there, 1 to stand there, 2 to be
     * carried there.
     * 
     * @param text The text.
     * @return The goals.
     */
    static List<Goal> goals(String text)
    {
        final List<Goal> goals = new ArrayList<>();
        for (final String goal : text.split(";"))
        {
            final String[] members = goal.split(",");
            if (members.length == GOAL_MEMBERS)
            {
                goals.add(new Goal(Double.parseDouble(members[0]),
                                   Double.parseDouble(members[1]),
                                   Double.parseDouble(members[2]),
                                   Integer.parseInt(members[GOAL_MEMBERS - 1])));
            }
        }
        return goals;
    }

    /**
     * Run the tool.
     * 
     * @param args The stage file (or the hard level or differences of a stage), the playtest to extend or {@code -},
     *            the output, the steps of a hold, the most holds added, the width of the beam, the steps of the look ahead, the goals ({@link #goals(String)}), and
     *            optionally the hit points he may lose and the type file of the enemies to beat on the way.
     * @throws IOException If a file cannot be read or written.
     * @throws InterruptedException If interrupted.
     * @throws ExecutionException If a search failed.
     */
    public static void main(String[] args) throws IOException, InterruptedException, ExecutionException
    {
        final RouteSearch search = new RouteSearch(new ResourceKey(args[0]),
                                                   new ViewSize(320, 240),
                                                   Integer.parseInt(args[3]),
                                                   Integer.parseInt(args[5]),
                                                   Integer.parseInt(args[6]));
        if (args.length > ARG_HURTS)
        {
            search.setHurts(Integer.parseInt(args[ARG_HURTS]));
        }
        if (args.length > ARG_FOE)
        {
            search.setFoe(args[ARG_FOE]);
        }
        List<Hold> start = List.of();
        if (!"-".equals(args[1]))
        {
            final Path path = Path.of(args[1]);
            start = read(new JsonReader().read(Files.readAllBytes(path), path.toString()).asObject());
        }
        final List<Hold> found = search.extend(start, goals(args[7]), Integer.parseInt(args[4]));
        Files.writeString(Path.of(args[2]), search.write(found));
        System.out.println("Wrote " + args[2] + ", goals reached: " + search.isDone());
    }

    /** The stage. */
    private final ResourceKey stage;
    /** The size of the view. */
    private final ViewSize size;
    /** The steps of a hold of the search. */
    private final int seg;
    /** The width of the beam. */
    private final int beam;
    /** The steps of the look ahead, keys released, to see a loss coming. */
    private final int look;
    /** The hit points the hero may lose in a search. */
    private int hurts;
    /** The type file of the enemies to beat, their hit points scored, empty for none. */
    private String foe = "";
    /** {@code true} if the last search reached its goals. */
    private boolean done;

    /**
     * Create the search.
     * 
     * @param stage The stage file, played in its normal levels, or the hard level or differences of a stage.
     * @param size The size of the view.
     * @param seg The steps of a hold of the search.
     * @param beam The width of the beam.
     * @param look The steps of the look ahead, 0 for none.
     */
    public RouteSearch(ResourceKey stage, ViewSize size, int seg, int beam, int look)
    {
        super();

        this.stage = stage;
        this.size = size;
        this.seg = seg;
        this.beam = beam;
        this.look = look;
    }

    /**
     * Set the hit points the hero may lose in a search, 0 by default.
     * 
     * @param hurts The hit points.
     */
    public void setHurts(int hurts)
    {
        this.hurts = hurts;
    }

    /**
     * Set the enemies to beat on the way: their hit points count against a node, so the beam keeps the strokes that
     * hit them (a duelist and his post that blocks the way).
     * 
     * @param foe The name of their type file, as {@code duelist-type.json}, empty for none.
     */
    public void setFoe(String foe)
    {
        this.foe = foe;
    }

    /**
     * Tell whether the last search reached its goals.
     * 
     * @return {@code true} if reached.
     */
    public boolean isDone()
    {
        return done;
    }

    /**
     * Extend holds with a beam search until the hero reaches the goals in their order, the stage ends or the most
     * holds are added. A node that loses a life, or more hit points than allowed, scores less than any other;
     * the nodes keep one by place, pose and goals reached. The start is replayed once; each node keeps its run, and
     * each try plays its hold on a copy of the run of its node ({@link Run#fork()}), never from step 0 again.
     * 
     * @param start The holds to start from.
     * @param goals The goals.
     * @param depth The most holds added.
     * @return The holds of the best node.
     * @throws InterruptedException If interrupted.
     * @throws ExecutionException If a search failed.
     */
    public List<Hold> extend(List<Hold> start, List<Goal> goals, int depth)
                                                                            throws InterruptedException,
                                                                            ExecutionException
    {
        final ExecutorService pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
        final Run first = new Run(create(stage, size));
        for (int i = 0; i < start.size() && !first.isLost() && !first.isOver(); i++)
        {
            first.play(start.get(i));
        }
        final int base;
        if (start.isEmpty())
        {
            base = 0;
        }
        else
        {
            base = first.getHurts();
        }
        List<Node> nodes = List.of(evaluate(first, start, 0, goals, base, true).with(first));
        try
        {
            for (int d = 0; d < depth && !nodes.get(0).done(); d++)
            {
                final List<Future<Node>> futures = new ArrayList<>();
                for (final Node node : nodes)
                {
                    for (final String option : OPTIONS)
                    {
                        final Hold hold = new Hold(keys(option), seg, true);
                        futures.add(pool.submit(() -> child(node, hold, goals, base)));
                    }
                }
                final List<Node> kept = keep(pool, nodes, select(futures));
                nodes.forEach(node -> node.run().close());
                nodes = kept;
            }
            done = nodes.get(0).done();
            return nodes.get(0).holds();
        }
        finally
        {
            nodes.forEach(node -> node.run().close());
            pool.shutdownNow();
        }
    }

    /**
     * Give the nodes kept their run: the hold of each played again on a copy of the run of its parent.
     * 
     * @param pool The threads.
     * @param parents The nodes of the depth before.
     * @param kept The nodes kept.
     * @return The nodes with their run, the best first.
     * @throws InterruptedException If interrupted.
     * @throws ExecutionException If a copy failed.
     */
    private static List<Node> keep(ExecutorService pool, List<Node> parents, List<Node> kept)
                                                                                                throws InterruptedException,
                                                                                                ExecutionException
    {
        final List<Future<Node>> futures = new ArrayList<>();
        for (final Node node : kept)
        {
            final List<Hold> holds = node.holds();
            final List<Hold> before = holds.subList(0, holds.size() - 1);
            Node parent = parents.get(0);
            for (final Node candidate : parents)
            {
                if (candidate.holds().equals(before))
                {
                    parent = candidate;
                    break;
                }
            }
            final Run from = parent.run();
            futures.add(pool.submit(() ->
            {
                final Run run = from.fork();
                if (!run.isLost() && !run.isOver())
                {
                    run.play(holds.get(holds.size() - 1));
                }
                return node.with(run);
            }));
        }
        final List<Node> nodes = new ArrayList<>();
        for (final Future<Node> future : futures)
        {
            nodes.add(future.get());
        }
        return nodes;
    }

    /**
     * Keep the best nodes, one by key.
     * 
     * @param futures The nodes evaluated.
     * @return The nodes kept, the best first.
     * @throws InterruptedException If interrupted.
     * @throws ExecutionException If a search failed.
     */
    private List<Node> select(List<Future<Node>> futures) throws InterruptedException, ExecutionException
    {
        final List<Node> children = new ArrayList<>();
        for (final Future<Node> future : futures)
        {
            children.add(future.get());
        }
        children.sort(Comparator.comparingDouble(Node::score).reversed());
        final Set<String> keys = new HashSet<>();
        final List<Node> next = new ArrayList<>();
        for (final Node child : children)
        {
            if (next.size() < beam && keys.add(child.key()))
            {
                next.add(child);
            }
        }
        return next;
    }

    /**
     * Try a hold after a node, on a copy of its run.
     * 
     * @param node The node.
     * @param hold The hold.
     * @param goals The goals.
     * @param base The hit points lost by the start.
     * @return The child, without its run.
     */
    private Node child(Node node, Hold hold, List<Goal> goals, int base)
    {
        final List<Hold> holds = new ArrayList<>(node.holds());
        holds.add(hold);
        try (Run run = node.run().fork())
        {
            int reached = node.reached();
            if (!run.isLost() && !run.isOver())
            {
                run.play(hold);
                if (reached < goals.size() && goals.get(reached).isReached(run))
                {
                    reached++;
                }
            }
            return evaluate(run, holds, reached, goals, base, false);
        }
    }

    /**
     * Evaluate a run: the goals reached, then the distance to the next one.
     * 
     * @param run The run after the holds.
     * @param holds The holds.
     * @param reached The goals reached.
     * @param goals The goals.
     * @param base The hit points lost by the start.
     * @param kept {@code true} to keep the run as it is: the look ahead plays on a copy, else on the run.
     * @return The node, without its run.
     */
    private Node evaluate(Run run, List<Hold> holds, int reached, List<Goal> goals, int base, boolean kept)
    {
        final int lost = run.getHurts() - base;
        final boolean ended = run.isOver() && !run.isLost();
        final boolean all = ended || reached == goals.size() && !run.isLost() && lost <= hurts;
        final String key = reached + ":" + Math.round(run.getX() * HALF) + "," + Math.round(run.getFeet() * HALF) + ","
                           + run.getPose() + "," + run.getHero().isInAir();
        final double score;
        if (kept && look > 0 && !ended && !run.isLost() && lost <= hurts)
        {
            try (Run ahead = run.fork())
            {
                score = score(ahead, goals, reached, lost, ended);
            }
        }
        else
        {
            score = score(run, goals, reached, lost, ended);
        }
        return new Node(holds, score, key, all, reached, null);
    }

    /**
     * Score a run.
     * 
     * @param run The run.
     * @param goals The goals.
     * @param reached The goals reached.
     * @param lost The hit points lost since the start.
     * @param ended {@code true} if the stage ended.
     * @return The score.
     */
    private double score(Run run, List<Goal> goals, int reached, int lost, boolean ended)
    {
        if (ended)
        {
            return ENDED;
        }
        double score = reached * GOAL - lost * HURT;
        if (reached < goals.size())
        {
            final Goal goal = goals.get(reached);
            score -= METER * Math.hypot(run.getX() - goal.x(), run.getFeet() - goal.feet());
        }
        score -= FOE * foes(run);
        if (run.isLost() || lost > hurts)
        {
            score -= LOSS;
        }
        else if (doomed(run, lost))
        {
            score -= DOOMED;
        }
        return score;
    }

    /**
     * Get the hit points left to the enemies to beat, plus one for each.
     * 
     * @param run The run.
     * @return The hit points.
     */
    private int foes(Run run)
    {
        int points = 0;
        final Actors actors = run.getPlay().getActors();
        for (int i = 0; !foe.isEmpty() && i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id))
            {
                final Actor actor = actors.get(id);
                if (actor.getKind().getKey().path().endsWith(foe) && !actor.isDead())
                {
                    points += actor.getHitPoints() + 1;
                }
            }
        }
        return points;
    }

    /**
     * Write the playtest of holds, with the expectations its replay meets: every effect, pose change, ride and pickup
     * as true by the last step, the effect of a death as false when never met, the x reached and no restart.
     * 
     * @param holds The holds.
     * @return The JSON of the playtest.
     */
    String write(List<Hold> holds)
    {
        final Map<String, Integer> seen;
        final int steps;
        final int reached;
        try (Run run = new Run(create(stage, size)))
        {
            for (final Hold hold : holds)
            {
                run.play(hold);
            }
            seen = run.getSeen();
            steps = run.getStep();
            reached = (int) Scale.toPixels(run.getX()) - REACHED_MARGIN;
        }
        final StringBuilder expect = new StringBuilder();
        expect.append(String.format(Locale.ROOT, "    {%n      \"probe\": \"x\",%n      \"atLeast\": %d,%n", reached))
              .append(String.format(Locale.ROOT, "      \"by\": %d%n    },%n", steps))
              .append(String.format(Locale.ROOT, "    {%n      \"probe\": \"restarts\",%n      \"equals\": 0,%n"))
              .append(String.format(Locale.ROOT, "      \"always\": true%n    }"));
        final Map<String, Boolean> probes = new TreeMap<>(Comparator.comparing(RouteSearch::order));
        seen.keySet().forEach(probe -> probes.put(probe, Boolean.TRUE));
        probes.putIfAbsent(Run.SFX + DEATH, Boolean.FALSE);
        probes.forEach((probe, met) -> expect.append(String.format(Locale.ROOT,
                                                                   ",%n    {%n      \"probe\": \"%s\",%n"
                                                                                   + "      %s,%n"
                                                                                   + "      \"by\": %d%n    }",
                                                                   probe,
                                                                   "pickups".equals(probe)
                                                                       ? "\"atLeast\": 1"
                                                                       : "\"equals\": " + met,
                                                                   Integer.valueOf(steps))));
        return String.format(Locale.ROOT,
                             "{%n  \"format\": \"lionengine.playtest\",%n  \"version\": 1,%n  \"level\": \"%s\",%n"
                                          + "  \"steps\": %d,%n  \"input\": [%n%s%n  ],%n  \"expect\": [%n%s%n  ],%n"
                                          + "  \"frames\": [%n    0,%n    %d%n  ]%n}%n",
                             stage.path(),
                             Integer.valueOf(steps),
                             events(holds),
                             expect,
                             Integer.valueOf(steps))
                     .replace(System.lineSeparator(), "\n");
    }

    /**
     * Get the sort key of a probe: the effects by number, then the rest by name.
     * 
     * @param probe The probe.
     * @return The key.
     */
    private static String order(String probe)
    {
        if (probe.startsWith(Run.SFX))
        {
            return String.format(Locale.ROOT, "0%03d", Integer.valueOf(probe.substring(Run.SFX.length())));
        }
        return "1" + probe;
    }

    /**
     * Create the play of a stage for one player, in the levels its key names ({@link StageStart#ofLevel}).
     * 
     * @param stage The stage file, or the hard level or differences of a stage.
     * @param size The size of the view.
     * @return The play.
     */
    static StagePlay create(ResourceKey stage, ViewSize size)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             StageStart.ofLevel(RESOURCES, stage),
                             Actions.createPlayers(1),
                             PlayTouch.split(size, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * A replay of holds, with the first step of each probe met.
     */
    static final class Run implements AutoCloseable
    {
        /** Prefix of the probes of the effects. */
        static final String SFX = "sfx";
        /** Prefix of the probes of the poses. */
        private static final String BECAME = "became";
        /** Most steps of the switch of a boss part played alone. */
        private static final int ALONE = 30;

        /**
         * Get the probe of a pose, as the playtest hook of the editor names it.
         * 
         * @param pose The pose.
         * @return The probe.
         */
        static String probe(String pose)
        {
            final StringBuilder name = new StringBuilder(BECAME);
            for (final String word : pose.split("-"))
            {
                if (!word.isEmpty())
                {
                    name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
                }
            }
            return name.toString();
        }

        /** The play. */
        private final StagePlay play;
        /** The input of the player. */
        private final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        /** The first step of each probe met. */
        private final Map<String, Integer> seen = new TreeMap<>();
        /** The first step of each hit given or taken ({@link HitProbes}), apart: no probe of the playtest format. */
        private final Map<String, Integer> hits = new TreeMap<>();
        /** The keys of the step before. */
        private int before;
        /** The steps played. */
        private int step;
        /** The hit points lost. */
        private int hurts;
        /** The step of the switch to the boss part, -1 before. */
        private int switched = -1;
        /** The pose of the step before. */
        private String pose = "";

        /**
         * Create the run.
         * 
         * @param play The play, closed with the run.
         */
        Run(StagePlay play)
        {
            super();

            this.play = play;
            HitProbes.listen(play, probe -> hits.putIfAbsent(probe, Integer.valueOf(step)));
        }

        /**
         * Play a hold, until its end or the end of the stage.
         * 
         * @param hold The hold.
         */
        void play(Hold hold)
        {
            for (int i = 0; i < hold.steps() && !isOver(); i++)
            {
                step(held(hold, i, before));
            }
        }

        /**
         * Play a step.
         * 
         * @param keys The keys held, a bit for each action id.
         */
        void step(int keys)
        {
            final ActionFrame input = inputs.get(0);
            input.clear();
            for (final Action action : Actions.LIST)
            {
                final int bit = bit(action);
                final boolean down = (keys & bit) != 0;
                final boolean was = (before & bit) != 0;
                input.setDigital(action, down, down && !was, !down && was);
            }
            before = keys;
            final int hitPoints = play.getStock(0).getHitPoints();
            play.step(inputs);
            if (play.getStock(0).getHitPoints() < hitPoints)
            {
                hurts++;
            }
            if (switched < 0 && play.getBossSwitch().isSwitched())
            {
                switched = step;
            }
            probe();
            step++;
        }

        /**
         * Keep the probes met in the step.
         */
        private void probe()
        {
            final Integer now = Integer.valueOf(step);
            final String current = getPose();
            if (!current.equals(pose))
            {
                seen.putIfAbsent(probe(current), now);
                pose = current;
            }
            for (int effect = 0; effect < StagePlay.EFFECTS; effect++)
            {
                if (play.getLog().isHeard(effect))
                {
                    seen.putIfAbsent(SFX + effect, now);
                }
            }
            if (play.isCarried(0))
            {
                seen.putIfAbsent("carried", now);
            }
            if (play.getLog().getPickups() > 0)
            {
                seen.putIfAbsent("pickups", now);
            }
        }

        /**
         * Tell whether the run loses a life if the keys are released.
         * 
         * @param steps The steps to look ahead, 0 for none.
         * @return {@code true} if lost within the steps.
         */
        boolean isDoomed(int steps)
        {
            for (int i = 0; i < steps && !isLost() && !isOver(); i++)
            {
                step(0);
            }
            return isLost();
        }

        /**
         * Tell if the run is over: the stage ended, or switched to its boss part. A switch in the first
         * {@link #ALONE} steps is that of a boss part played alone (5-e switches to the airship at step 2) and a switch
         * in place (4-1) keeps the map: it goes on.
         * 
         * @return {@code true} if over.
         */
        boolean isOver()
        {
            return play.isEnded() || switched > ALONE && !play.getBossSwitch().isInPlace();
        }

        /**
         * Tell whether the hero lost a life.
         * 
         * @return {@code true} if restarted, dying or eaten.
         */
        boolean isLost()
        {
            final Hero hero = getHero();
            return play.getRestarts(0) > 0 || hero.isDying() || hero.isEaten();
        }

        /**
         * Get the play.
         * 
         * @return The play.
         */
        StagePlay getPlay()
        {
            return play;
        }

        /**
         * Get the hero.
         * 
         * @return The hero.
         */
        Hero getHero()
        {
            return play.getHeroes().get(play.getHero(0));
        }

        /**
         * Get the pose of the hero.
         * 
         * @return The pose.
         */
        String getPose()
        {
            return play.getHeroes().getPose(getHero());
        }

        /**
         * Get the middle of the hero.
         * 
         * @return The x, meters.
         */
        double getX()
        {
            return play.getPlace(0).getX();
        }

        /**
         * Get the feet of the hero.
         * 
         * @return The feet, meters, y upwards.
         */
        double getFeet()
        {
            return play.getPlace(0).getY() - play.getPlace(0).getHeight() / 2.0;
        }

        /**
         * Get the steps played.
         * 
         * @return The steps.
         */
        int getStep()
        {
            return step;
        }

        /**
         * Get the hit points lost.
         * 
         * @return The count.
         */
        int getHurts()
        {
            return hurts;
        }

        /**
         * Get the first step of each probe met.
         * 
         * @return The probes.
         */
        Map<String, Integer> getSeen()
        {
            return seen;
        }

        /**
         * Get the first step of each hit given or taken ({@link HitProbes}).
         * 
         * @return The hits.
         */
        Map<String, Integer> getHits()
        {
            return hits;
        }

        /**
         * Copy the run as it is: its play, its input, its probes and counters, so that a search tries holds from a
         * kept state without a replay from step 0 ({@link Copy}). The copy draws to a picture cache of the calling
         * thread; it plays the same steps as the run would, given the same keys.
         * 
         * @return The copy, to close apart.
         */
        Run fork()
        {
            final RecordingBackend backend = new RecordingBackend();
            final ImageCache cache = new ImageCache(RESOURCES, backend);
            return Copy.of(this, Map.of(backend.getClass(), backend, cache.getClass(), cache));
        }

        @Override
        public void close()
        {
            play.close();
        }
    }

    /**
     * Deep copy of the objects a run reaches. Shared and never copied: the values of the static fields of the classes
     * met, strings, boxes, enums, classes, class loaders, the records whose components are of these kinds only, and
     * the lambdas that capture nothing. Replaced by the objects given for their class: the picture cache and its
     * backend, confined to the thread that made them. A collection of the JDK is copied through its API, its order
     * kept (one that cannot be changed becomes an unmodifiable view); a record or a lambda is made again by its
     * constructor; an object of the game or of the engine is allocated without a constructor and its fields copied.
     * Any other object of the JDK fails the copy: a copy is complete or refused.
     */
    static final class Copy
    {
        /** Marks a record or a lambda being made, met again through a cycle. */
        private static final Object BUSY = new Object();
        /** Size of the stack of the thread that copies, bytes: the copy recurses along the references. */
        private static final long STACK = 1L << 26;
        /** The instance fields of each class, accessible. */
        private static final Map<Class<?>, Field[]> FIELDS = new ConcurrentHashMap<>();
        /** Tells for each record class if its components are of shared kinds only. */
        private static final Map<Class<?>, Boolean> IMMUTABLE = new ConcurrentHashMap<>();
        /** The classes whose static fields were read. */
        private static final Set<Class<?>> SCANNED = ConcurrentHashMap.newKeySet();
        /** The values of static fields, shared by every copy, replaced as a whole when a class adds some. */
        private static volatile Map<Object, Object> statics = new IdentityHashMap<>();
        /** The allocation of {@code sun.misc.Unsafe}, an instance without a constructor. */
        private static final Method ALLOCATE;
        /** The instance of {@code sun.misc.Unsafe}. */
        private static final Object UNSAFE;

        static
        {
            try
            {
                final Class<?> unsafe = Class.forName("sun.misc.Unsafe");
                final Field instance = unsafe.getDeclaredField("theUnsafe");
                instance.setAccessible(true);
                UNSAFE = instance.get(null);
                ALLOCATE = unsafe.getMethod("allocateInstance", Class.class);
            }
            catch (final ReflectiveOperationException exception)
            {
                throw new ExceptionInInitializerError(exception);
            }
        }

        /**
         * Copy an object and every object it reaches.
         * 
         * @param <T> The type of the object.
         * @param root The object.
         * @param swaps The objects that replace those of their class.
         * @return The copy.
         * @throws IllegalStateException If an object cannot be copied.
         */
        static <T> T of(T root, Map<Class<?>, Object> swaps)
        {
            final Object[] result = new Object[1];
            final RuntimeException[] error = new RuntimeException[1];
            final Thread thread = new Thread(null, () ->
            {
                try
                {
                    final Copy copy = new Copy(swaps);
                    result[0] = copy.copy(root);
                    copy.fixes.forEach(Runnable::run);
                    copy.later.forEach(Runnable::run);
                }
                catch (final RuntimeException exception)
                {
                    error[0] = exception;
                }
            }, "copy", STACK);
            thread.start();
            try
            {
                thread.join();
            }
            catch (final InterruptedException exception)
            {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(exception);
            }
            if (error[0] != null)
            {
                throw error[0];
            }
            @SuppressWarnings("unchecked")
            final T copied = (T) result[0];
            return copied;
        }

        /**
         * Tell whether an object is shared by every copy, by its kind.
         * 
         * @param object The object, not {@code null}.
         * @return {@code true} if shared.
         */
        private static boolean isShared(Object object)
        {
            final Class<?> type = object.getClass();
            return object instanceof String || object instanceof Number && type.getName().startsWith("java.lang.")
                   || object instanceof Boolean || object instanceof Character || object instanceof Class<?>
                   || object instanceof Enum<?> || object instanceof ClassLoader
                   || type.isRecord() && isImmutable(type)
                   || type.isHidden() && fields(type).length == 0;
        }

        /**
         * Tell whether a type holds shared values only: a primitive, a string, a box, an enum, or a record of them.
         * 
         * @param type The type.
         * @return {@code true} if immutable.
         */
        private static boolean isImmutable(Class<?> type)
        {
            final Boolean known = IMMUTABLE.get(type);
            if (known != null)
            {
                return known.booleanValue();
            }
            boolean immutable = type.isPrimitive() || type == String.class || type.isEnum() || type == Boolean.class
                                || type == Character.class
                                || Number.class.isAssignableFrom(type) && type.getName().startsWith("java.lang.");
            if (type.isRecord())
            {
                IMMUTABLE.put(type, Boolean.FALSE);
                immutable = true;
                for (final RecordComponent component : type.getRecordComponents())
                {
                    immutable &= isImmutable(component.getType());
                }
            }
            IMMUTABLE.put(type, Boolean.valueOf(immutable));
            return immutable;
        }

        /**
         * Get the instance fields of a class and of its parents, accessible.
         * 
         * @param type The class.
         * @return The fields.
         * @throws IllegalStateException If the class extends a class of the JDK other than {@link Object} or
         *             {@link Record}.
         */
        private static Field[] fields(Class<?> type)
        {
            return FIELDS.computeIfAbsent(type, t ->
            {
                final List<Field> fields = new ArrayList<>();
                for (Class<?> k = t; k != Object.class && k != Record.class; k = k.getSuperclass())
                {
                    if (k.getName().startsWith("java.") && !t.isHidden())
                    {
                        throw new IllegalStateException("No copy of " + t.getName() + ", it extends " + k.getName());
                    }
                    for (final Field field : k.getDeclaredFields())
                    {
                        if (!Modifier.isStatic(field.getModifiers()))
                        {
                            field.setAccessible(true);
                            fields.add(field);
                        }
                    }
                }
                return fields.toArray(new Field[0]);
            });
        }

        /**
         * Keep the values of the static fields of a class, of its parents and of its inner classes as shared, once.
         * 
         * @param type The class.
         */
        private static void statics(Class<?> type)
        {
            if (!SCANNED.contains(type))
            {
                synchronized (SCANNED)
                {
                    final Set<Class<?>> met = new HashSet<>();
                    final Map<Object, Object> values = new IdentityHashMap<>(statics);
                    scan(type, met, values);
                    statics = values;
                    SCANNED.addAll(met);
                }
            }
        }

        /**
         * Read the values of the static fields of a class, of its parents and of its inner classes.
         * 
         * @param type The class.
         * @param met The classes read in this scan.
         * @param values The values read.
         */
        private static void scan(Class<?> type, Set<Class<?>> met, Map<Object, Object> values)
        {
            for (Class<?> k = type; k != null && !SCANNED.contains(k) && met.add(k); k = k.getSuperclass())
            {
                if (k.isArray() || k.isHidden() || k.getName().startsWith("java."))
                {
                    continue;
                }
                for (final Field field : k.getDeclaredFields())
                {
                    if (Modifier.isStatic(field.getModifiers()) && !field.getType().isPrimitive())
                    {
                        final Object value = read(field);
                        if (value != null)
                        {
                            values.put(value, value);
                            scan(value.getClass(), met, values);
                        }
                    }
                }
                for (final Class<?> inner : k.getDeclaredClasses())
                {
                    scan(inner, met, values);
                }
            }
        }

        /**
         * Read a static field, {@code null} if it cannot be read.
         * 
         * @param field The field.
         * @return The value.
         */
        private static Object read(Field field)
        {
            try
            {
                field.setAccessible(true);
                return field.get(null);
            }
            catch (final ReflectiveOperationException | RuntimeException exception)
            {
                return null;
            }
        }

        /**
         * Set a field.
         * 
         * @param field The field.
         * @param target The object.
         * @param value The value.
         */
        private static void set(Field field, Object target, Object value)
        {
            try
            {
                field.set(target, value);
            }
            catch (final IllegalAccessException exception)
            {
                throw new IllegalStateException(field.toString(), exception);
            }
        }

        /**
         * Get a field.
         * 
         * @param field The field.
         * @param target The object.
         * @return The value.
         */
        private static Object get(Field field, Object target)
        {
            try
            {
                return field.get(target);
            }
            catch (final IllegalAccessException exception)
            {
                throw new IllegalStateException(field.toString(), exception);
            }
        }

        /**
         * Allocate an object without its constructor.
         * 
         * @param type The class.
         * @return The object, its fields at their default values.
         */
        private static Object allocate(Class<?> type)
        {
            try
            {
                return ALLOCATE.invoke(UNSAFE, type);
            }
            catch (final IllegalAccessException | InvocationTargetException exception)
            {
                throw new IllegalStateException(type.getName(), exception);
            }
        }

        /** The objects that replace those of their class. */
        private final Map<Class<?>, Object> swaps;
        /** The copy of each object met. */
        private final Map<Object, Object> done = new IdentityHashMap<>();
        /** The objects whose fields are being copied. */
        private final Map<Object, Object> filling = new IdentityHashMap<>();
        /** The references to records or lambdas met through a cycle, set once they are made. */
        private final List<Runnable> fixes = new ArrayList<>();
        /** The maps and sets whose keys were being copied, filled at the end. */
        private final List<Runnable> later = new ArrayList<>();

        /**
         * Create a copy.
         * 
         * @param swaps The objects that replace those of their class.
         */
        private Copy(Map<Class<?>, Object> swaps)
        {
            super();

            this.swaps = swaps;
        }

        /**
         * Copy an object.
         * 
         * @param object The object.
         * @return The copy, {@link #BUSY} for a record or a lambda being made.
         */
        private Object copy(Object object)
        {
            if (object == null || isShared(object))
            {
                return object;
            }
            final Object known = done.get(object);
            if (known != null)
            {
                return known;
            }
            final Class<?> type = object.getClass();
            statics(type);
            if (statics.containsKey(object))
            {
                return object;
            }
            final Object swap = swaps.get(type);
            if (swap != null)
            {
                done.put(object, swap);
                return swap;
            }
            final Object copy;
            if (type.isArray())
            {
                copy = array(object, type);
            }
            else if (type.isRecord() || type.isHidden())
            {
                copy = make(object, type);
            }
            else if (type.getName().startsWith("java."))
            {
                copy = jdk(object, type);
            }
            else
            {
                copy = fill(object, type);
            }
            return copy;
        }

        /**
         * Copy an object of the game or of the engine, field by field.
         * 
         * @param object The object.
         * @param type Its class.
         * @return The copy.
         */
        private Object fill(Object object, Class<?> type)
        {
            final Object copy = allocate(type);
            done.put(object, copy);
            filling.put(object, object);
            for (final Field field : fields(type))
            {
                final Object value = get(field, object);
                if (field.getType().isPrimitive())
                {
                    set(field, copy, value);
                    continue;
                }
                statics(field.getType());
                final Object copied;
                try
                {
                    copied = copy(value);
                }
                catch (final IllegalStateException exception)
                {
                    throw new IllegalStateException(type.getSimpleName() + "." + field.getName() + " > "
                                                    + exception.getMessage(), exception);
                }
                if (copied == BUSY)
                {
                    fixes.add(() -> set(field, copy, done.get(value)));
                }
                else
                {
                    set(field, copy, copied);
                }
            }
            filling.remove(object);
            return copy;
        }

        /**
         * Copy an array.
         * 
         * @param object The array.
         * @param type Its class.
         * @return The copy.
         */
        private Object array(Object object, Class<?> type)
        {
            final int length = Array.getLength(object);
            final Object copy = Array.newInstance(type.getComponentType(), length);
            done.put(object, copy);
            if (type.getComponentType().isPrimitive())
            {
                System.arraycopy(object, 0, copy, 0, length);
                return copy;
            }
            final Object[] source = (Object[]) object;
            final Object[] target = (Object[]) copy;
            for (int i = 0; i < length; i++)
            {
                final Object copied = copy(source[i]);
                if (copied == BUSY)
                {
                    final int index = i;
                    fixes.add(() -> target[index] = done.get(source[index]));
                }
                else
                {
                    target[i] = copied;
                }
            }
            return copy;
        }

        /**
         * Make a record or a lambda again by its constructor, from the copies of its components.
         * 
         * @param object The record or the lambda.
         * @param type Its class.
         * @return The copy.
         */
        private Object make(Object object, Class<?> type)
        {
            done.put(object, BUSY);
            final Field[] fields;
            final Class<?>[] params;
            if (type.isRecord())
            {
                final RecordComponent[] components = type.getRecordComponents();
                fields = new Field[components.length];
                params = new Class<?>[components.length];
                for (int i = 0; i < components.length; i++)
                {
                    params[i] = components[i].getType();
                    fields[i] = field(type, components[i].getName());
                }
            }
            else
            {
                fields = fields(type);
                params = null;
            }
            final Object[] args = new Object[fields.length];
            for (int i = 0; i < fields.length; i++)
            {
                args[i] = element(get(fields[i], object));
            }
            try
            {
                final Constructor<?> constructor;
                if (params == null)
                {
                    constructor = type.getDeclaredConstructors()[0];
                }
                else
                {
                    constructor = type.getDeclaredConstructor(params);
                }
                constructor.setAccessible(true);
                final Object copy = constructor.newInstance(args);
                done.put(object, copy);
                return copy;
            }
            catch (final ReflectiveOperationException exception)
            {
                throw new IllegalStateException(type.getName(), exception);
            }
        }

        /**
         * Get the field of a record component, accessible.
         * 
         * @param type The record class.
         * @param name The component.
         * @return The field.
         */
        private static Field field(Class<?> type, String name)
        {
            for (final Field field : fields(type))
            {
                if (field.getName().equals(name))
                {
                    return field;
                }
            }
            throw new IllegalStateException(type.getName() + "." + name);
        }

        /**
         * Copy an element of a collection or a component, refused through a cycle.
         * 
         * @param element The element.
         * @return The copy.
         * @throws IllegalStateException If the element is a record or a lambda being made.
         */
        private Object element(Object element)
        {
            final Object copied = copy(element);
            if (copied == BUSY)
            {
                throw new IllegalStateException("No copy of a cycle through " + element.getClass().getName());
            }
            return copied;
        }

        /**
         * Copy an object of the JDK: a collection, a bit set or an atomic reference.
         * 
         * @param object The object.
         * @param type Its class.
         * @return The copy.
         * @throws IllegalStateException If the class has no copy.
         */
        @SuppressWarnings({"unchecked", "rawtypes"})
        private Object jdk(Object object, Class<?> type)
        {
            final String name = type.getName();
            final boolean fixed = name.startsWith("java.util.ImmutableCollections$")
                                  || name.startsWith("java.util.Collections$Unmodifiable")
                                  || name.startsWith("java.util.Collections$Empty")
                                  || name.startsWith("java.util.Collections$Singleton")
                                  || name.startsWith("java.util.Arrays$ArrayList");
            if (object instanceof ArrayList || object instanceof LinkedList || object instanceof ArrayDeque
                || fixed && object instanceof List)
            {
                final Collection target = fixed ? new ArrayList<>() : (Collection) create(type);
                final Object copy = fixed ? Collections.unmodifiableList((List) target) : target;
                done.put(object, copy);
                for (final Object element : (Collection<?>) object)
                {
                    target.add(element(element));
                }
                return copy;
            }
            if (object instanceof HashMap || object instanceof TreeMap || object instanceof IdentityHashMap
                || fixed && object instanceof Map)
            {
                final Map target;
                if (fixed)
                {
                    target = new LinkedHashMap<>();
                }
                else if (object instanceof final TreeMap<?, ?> tree)
                {
                    target = new TreeMap<>((Comparator) element(tree.comparator()));
                }
                else
                {
                    target = (Map) create(type);
                }
                final Object copy = fixed ? Collections.unmodifiableMap(target) : target;
                done.put(object, copy);
                put(target, (Map<?, ?>) object);
                return copy;
            }
            if (object instanceof HashSet || object instanceof TreeSet || fixed && object instanceof Set)
            {
                final Set target;
                if (fixed)
                {
                    target = new LinkedHashSet<>();
                }
                else if (object instanceof final TreeSet<?> tree)
                {
                    target = new TreeSet<>((Comparator) element(tree.comparator()));
                }
                else
                {
                    target = (Set) create(type);
                }
                final Object copy = fixed ? Collections.unmodifiableSet(target) : target;
                done.put(object, copy);
                add(target, (Set<?>) object);
                return copy;
            }
            if (object instanceof final BitSet bits)
            {
                final Object copy = bits.clone();
                done.put(object, copy);
                return copy;
            }
            if (object instanceof final AtomicReference<?> reference)
            {
                final AtomicReference copy = new AtomicReference<>();
                done.put(object, copy);
                copy.set(element(reference.get()));
                return copy;
            }
            throw new IllegalStateException("No copy of " + name);
        }

        /**
         * Create a collection of the JDK by its public constructor without argument.
         * 
         * @param type The class.
         * @return The collection.
         */
        private static Object create(Class<?> type)
        {
            try
            {
                return type.getConstructor().newInstance();
            }
            catch (final ReflectiveOperationException exception)
            {
                throw new IllegalStateException(type.getName(), exception);
            }
        }

        /**
         * Put the copies of the entries of a map in their order, at the end of the copy if a key is being copied.
         * 
         * @param target The copy of the map.
         * @param source The map.
         */
        @SuppressWarnings({"unchecked", "rawtypes"})
        private void put(Map target, Map<?, ?> source)
        {
            final List<Object> keys = new ArrayList<>(source.size());
            final List<Object> values = new ArrayList<>(source.size());
            boolean busy = false;
            for (final Map.Entry<?, ?> entry : source.entrySet())
            {
                keys.add(element(entry.getKey()));
                values.add(element(entry.getValue()));
                busy |= filling.containsKey(entry.getKey());
            }
            final Runnable put = () ->
            {
                for (int i = 0; i < keys.size(); i++)
                {
                    target.put(keys.get(i), values.get(i));
                }
            };
            if (busy)
            {
                later.add(put);
            }
            else
            {
                put.run();
            }
        }

        /**
         * Add the copies of the elements of a set in their order, at the end of the copy if one is being copied.
         * 
         * @param target The copy of the set.
         * @param source The set.
         */
        @SuppressWarnings({"unchecked", "rawtypes"})
        private void add(Set target, Set<?> source)
        {
            final List<Object> elements = new ArrayList<>(source.size());
            boolean busy = false;
            for (final Object element : source)
            {
                elements.add(element(element));
                busy |= filling.containsKey(element);
            }
            if (busy)
            {
                later.add(() -> target.addAll(elements));
            }
            else
            {
                target.addAll(elements);
            }
        }
    }

    /**
     * Tell if a run is doomed: lost, or hurt beyond the hit points allowed, in the look ahead with the keys released.
     *
     * @param run The run.
     * @param lost The hit points lost so far.
     * @return {@code true} if doomed.
     */
    private boolean doomed(Run run, int lost)
    {
        final int before = run.getHurts();
        final boolean doomed = run.isDoomed(look);
        return doomed || lost + run.getHurts() - before > hurts;
    }
}
