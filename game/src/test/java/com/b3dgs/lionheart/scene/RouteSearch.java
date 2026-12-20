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
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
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
     */
    private record Node(List<Hold> holds, double score, String key, boolean done)
    {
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
     * @param args The stage file, the playtest to extend or {@code -}, the output, the steps of a hold, the most holds
     *            added, the width of the beam, the steps of the look ahead, the goals ({@link #goals(String)}), and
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
     * @param stage The stage file, played in its normal levels.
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
     * the nodes keep one by place, pose and goals reached.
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
        try
        {
            List<Node> nodes = List.of(evaluate(start, start.size(), goals));
            for (int d = 0; d < depth && !nodes.get(0).done(); d++)
            {
                final List<Future<Node>> futures = new ArrayList<>();
                for (final Node node : nodes)
                {
                    for (final String option : OPTIONS)
                    {
                        final List<Hold> holds = new ArrayList<>(node.holds());
                        holds.add(new Hold(keys(option), seg, true));
                        futures.add(pool.submit(() -> evaluate(holds, start.size(), goals)));
                    }
                }
                nodes = select(futures);
            }
            done = nodes.get(0).done();
            return nodes.get(0).holds();
        }
        finally
        {
            pool.shutdownNow();
        }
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
     * Evaluate holds by a replay: the goals reached, then the distance to the next one.
     * 
     * @param holds The holds.
     * @param from The first hold searched, the ones before are the start.
     * @param goals The goals.
     * @return The node.
     */
    private Node evaluate(List<Hold> holds, int from, List<Goal> goals)
    {
        try (Run run = new Run(create(stage, size)))
        {
            int reached = 0;
            int lost = 0;
            for (int i = 0; i < holds.size() && !run.isLost() && !over(run.getPlay()); i++)
            {
                run.play(holds.get(i));
                if (i == from - 1)
                {
                    lost = run.getHurts();
                }
                if (i >= from && reached < goals.size() && goals.get(reached).isReached(run))
                {
                    reached++;
                }
            }
            if (from == 0)
            {
                lost = 0;
            }
            lost = run.getHurts() - lost;
            final boolean ended = over(run.getPlay()) && !run.isLost();
            final boolean all = ended || reached == goals.size() && !run.isLost() && lost <= hurts;
            final String key = reached + ":" + Math.round(run.getX() * HALF) + "," + Math.round(run.getFeet() * HALF)
                               + "," + run.getPose() + "," + run.getHero().isInAir();
            return new Node(holds, score(run, goals, reached, lost, ended), key, all);
        }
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
     * Create the play of a stage in its normal levels, for one player.
     * 
     * @param stage The stage file.
     * @param size The size of the view.
     * @return The play.
     */
    static StagePlay create(ResourceKey stage, ViewSize size)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(stage, StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, false),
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
        /** The keys of the step before. */
        private int before;
        /** The steps played. */
        private int step;
        /** The hit points lost. */
        private int hurts;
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
        }

        /**
         * Play a hold, until its end or the end of the stage.
         * 
         * @param hold The hold.
         */
        void play(Hold hold)
        {
            for (int i = 0; i < hold.steps() && !over(play); i++)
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
                if (play.isHeard(effect))
                {
                    seen.putIfAbsent(SFX + effect, now);
                }
            }
            if (play.isCarried(0))
            {
                seen.putIfAbsent("carried", now);
            }
            if (play.getPickups() > 0)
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
            for (int i = 0; i < steps && !isLost() && !over(play); i++)
            {
                step(0);
            }
            return isLost();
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

        @Override
        public void close()
        {
            play.close();
        }
    }

    /**
     * Tell if a play is over: ended, or switched to its boss part.
     *
     * @param play The play.
     * @return {@code true} if over.
     */
    static boolean over(StagePlay play)
    {
        return play.isEnded() || play.getBossSwitch().isSwitched();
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
