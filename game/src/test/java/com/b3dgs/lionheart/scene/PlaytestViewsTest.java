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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.b3dgs.lionengine.camera.CameraView;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.ActorSpawn;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Play every playtest in the three views (docs/remake/views.md, "Decisions"). In the view of the original mode, 280 x
 * 208, nothing of the remake changes the play: the trace of each playtest there is the one of the code before the
 * window of the logic, measured on it (the hashes below, {@link PlaytestTrace}). The base view of 320 x 240 and the wide
 * view of 426 x 240 share the window of the logic, so their play is the same at every step, the hero, the actors and
 * the window, but in the playtests of the forced scrolling, which holds the hero by the edges of the view drawn (the
 * ride of 5-1 and 5-e, the flight of 6-1 and 6-e, the same stages of the beginner: recorded in the base view, where their tests play them). No actor
 * created from the level appears or is removed for its distance inside the frame of the base and the wide view.
 */
final class PlaytestViewsTest
{
    /** The view of the original mode. */
    private static final ViewSize ORIGINAL = new ViewSize(280, 208);
    /** The base view and the wide view. */
    private static final List<ViewSize> LARGER = List.of(new ViewSize(320, 240), new ViewSize(426, 240));
    /** The playtests whose play depends on the larger view, recorded in the base view: the forced scrolling. */
    private static final Set<String> BY_VIEW = Set.of("stage-5-1.json",
                                                      "stage-5-e.json",
                                                      "stage-6-1.json",
                                                      "stage-6-e.json",
                                                      "stage-airship.json",
                                                      "stage-airship-boss.json",
                                                      "stage-dragonfly.json");
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();

    /**
     * Get the playtests with the hash of their trace in the view of the original mode, measured with the code before the
     * window of the logic (commit 0102680); those of 1-3, 3-2, 3-3, 5-1 and 5-e again since the boxes of the actors
     * follow the offsets of their frames and the shots end on the ground of the ride, rules of the original for its mode
     * too; those of the hard levels, which the first code cannot start, with the code that recorded them, but 1-3 and 3-3
     * with these two rules; those of 1-2, 5-e, 7-1 and of their hard levels again since a shot ends in a wall or a ceiling
     * as on a ground, a rule of the original for its mode too.
     * 
     * @return The file and the hash of each playtest.
     */
    static Stream<Arguments> playtests()
    {
        return Stream.of(Arguments.of("stage-1-1.json", "45cfa876bb6e7162"),
                         Arguments.of("stage-1-1-pickups.json", "8c6937da1121586e"),
                         Arguments.of("stage-1-2.json", "f5262325bd9e811a"),
                         Arguments.of("stage-1-3.json", "7d3d665489ba676f"),
                         Arguments.of("stage-1-e.json", "66c706943dee3e06"),
                         Arguments.of("stage-2-1.json", "4207a0dde049e8c8"),
                         Arguments.of("stage-2-2.json", "dd6d002fdc333a0"),
                         Arguments.of("stage-3-1.json", "9d5c0140d234c610"),
                         Arguments.of("stage-3-2.json", "fcbbb563517ee18d"),
                         Arguments.of("stage-3-3.json", "5493dae5b9e34ebb"),
                         Arguments.of("stage-4-1.json", "32990d2dab8b339e"),
                         Arguments.of("stage-5-1.json", "1f1ed61518982ce7"),
                         Arguments.of("stage-5-e.json", "631d82fe00345365"),
                         Arguments.of("stage-6-1.json", "618c5216470603f1"),
                         Arguments.of("stage-6-e.json", "f0ab5ecc1dd9602b"),
                         Arguments.of("stage-7-1.json", "6460618421713f4"),
                         Arguments.of("stage-7-2.json", "8a0f6de83ac4019f"),
                         Arguments.of("stage-8-1.json", "e71ba7d7a98641a1"),
                         Arguments.of("stage-d-1.json", "935f47b61dfc5ed9"),
                         Arguments.of("stage-d-2.json", "31c333e27a1f4288"),
                         Arguments.of("stage-d-e.json", "57af26879cc279ff"),
                         Arguments.of("stage-dusk.json", "52f0b0d03ade0120"),
                         Arguments.of("stage-meet-1.json", "7b1bd55d844de2cc"),
                         Arguments.of("stage-training.json", "d4da53b46f29530e"),
                         Arguments.of("stage-u-1.json", "554b3c9c2a97e044"),
                         Arguments.of("stage-u-2.json", "cf1fe3ecf9381acd"),
                         Arguments.of("stage-u-e.json", "7d0dd190ecc8d11f"),
                         Arguments.of("stage-1-1-hard.json", "6ad904a7a52f2671"),
                         Arguments.of("stage-1-2-hard.json", "9c48f37b7dc1b24f"),
                         Arguments.of("stage-1-3-hard.json", "5b60788adf2b1e7"),
                         Arguments.of("stage-2-1-hard.json", "6bc88ae278870686"),
                         Arguments.of("stage-2-2-hard.json", "b46734d0e4ed7176"),
                         Arguments.of("stage-3-1-hard.json", "df52e74c88b71a7c"),
                         Arguments.of("stage-3-2-hard.json", "5ca62a62bb6895f9"),
                         Arguments.of("stage-3-3-hard.json", "40cd7d4274ac73c4"),
                         Arguments.of("stage-4-1-hard.json", "dbe94a3abeb4625d"),
                         Arguments.of("stage-7-1-hard.json", "33c2dbc59052bcfe"),
                         Arguments.of("stage-7-2-hard.json", "b6541e8d71bf6458"),
                         Arguments.of("stage-8-1-hard.json", "c47bd569c38a8905"));
    }

    /**
     * Get the playtests of the larger views: those of the original mode, then those of the beginner levels and of the
     * arena, which did not exist before the window of the logic, so have no hash to keep.
     * 
     * @return The files.
     */
    static Stream<String> largerPlaytests()
    {
        return Stream.of(playtests().map(arguments -> (String) arguments.get()[0]),
                         BeginnerPlaytestTest.getFiles().stream(),
                         Stream.of("stage-battle.json"))
                     .flatMap(files -> files);
    }

    /**
     * An object created from the level, with its box.
     * 
     * @param id The object.
     * @param box Its box: left, bottom, right, top, meters.
     */
    private record Shown(long id, double[] box)
    {
        @Override
        public String toString()
        {
            return id + " " + Arrays.toString(box);
        }
    }

    /**
     * Get the area a camera of a view shows after the last step.
     * 
     * @param play The play.
     * @return The left, bottom, right and top, meters.
     */
    private static double[] frame(StagePlay play)
    {
        final CameraView view = new CameraView();
        view.sample(play.getView(0).getCamera(), 1.0);
        return new double[]
        {
            view.getLeft(), view.getBottom(), view.getLeft() + view.getWidth(), view.getBottom() + view.getHeight()
        };
    }

    /**
     * Get the box of an actor.
     * 
     * @param actors The actors.
     * @param id The object.
     * @return The left, bottom, right and top, meters.
     */
    private static double[] box(Actors actors, long id)
    {
        return new double[]
        {
            actors.getTransformable(id).getX(),
            actors.getTransformable(id).getY(),
            actors.getRight(id),
            actors.getBottom(id)
        };
    }

    /**
     * Tell if a box overlaps a frame, the edges excluded.
     * 
     * @param box The box: left, one of the bottom and the top, right, the other.
     * @param frame The frame: left, bottom, right, top.
     * @return {@code true} if they overlap.
     */
    private static boolean overlaps(double[] box, double[] frame)
    {
        final double low = Math.min(box[1], box[3]);
        final double high = Math.max(box[1], box[3]);
        return box[0] < frame[2] && box[2] > frame[0] && low < frame[3] && high > frame[1];
    }

    /**
     * Get the objects created from the level and alive, by their record, with their box.
     * 
     * @param play The play.
     * @param records The numbers of the records followed.
     * @return Each object, by the number of its record.
     */
    private static Map<Integer, Shown> alive(StagePlay play, List<Integer> records)
    {
        final Map<Integer, Shown> found = new HashMap<>();
        final ActorSpawn spawn = play.getActors().getSpawn();
        final World world = play.getSimulation().getWorld();
        for (final Integer number : records)
        {
            final long id = spawn.getObject(number.intValue());
            if (id != World.NO_OBJECT && world.isAlive(id))
            {
                found.put(number, new Shown(id, box(play.getActors(), id)));
            }
        }
        return found;
    }

    /**
     * Get the records created by the spawn alone: neither attached to another record, created where they are, nor
     * created by a generator only.
     * 
     * @param placement The placement.
     * @return The numbers of the records.
     */
    private static List<Integer> records(PlacementFile placement)
    {
        final Set<Integer> attached = new HashSet<>();
        for (final Placed placed : placement.records())
        {
            attached.add(Integer.valueOf(placed.getAttached()));
        }
        final List<Integer> records = new ArrayList<>();
        for (final Placed placed : placement.records())
        {
            final Integer number = Integer.valueOf(placed.getRecord());
            if (placed.hasObject() && !placed.hasFlag(Placed.GENERATED_ONLY) && !attached.contains(number))
            {
                records.add(number);
            }
        }
        return records;
    }

    /**
     * Check that no record of the level is created inside the frame of a view in a step, by its area as the spawn
     * tests it, and that no object created from the level is removed for its distance inside it, by its box.
     * 
     * @param play The play.
     * @param before The objects before the step, by record.
     * @param after The objects after the step, by record.
     * @param frameBefore The frame before the step.
     * @param name The playtest, the view and the step, for the message.
     */
    private static void checkFrame(StagePlay play,
                                   Map<Integer, Shown> before,
                                   Map<Integer, Shown> after,
                                   double[] frameBefore,
                                   String name)
    {
        final double[] frameAfter = frame(play);
        final ActorSpawn spawn = play.getActors().getSpawn();
        for (final Map.Entry<Integer, Shown> entry : after.entrySet())
        {
            final Shown old = before.get(entry.getKey());
            if (old == null || old.id() != entry.getValue().id())
            {
                final Placed placed = spawn.find(entry.getKey().intValue());
                final double[] area =
                {
                    placed.getX(), placed.getY(), placed.getX() + placed.getWidth(), placed.getTop()
                };
                assertFalse(overlaps(area, frameAfter),
                            () -> name + ": created in the frame " + placed + " " + Arrays.toString(frameAfter));
            }
        }
        final World world = play.getSimulation().getWorld();
        for (final Map.Entry<Integer, Shown> entry : before.entrySet())
        {
            final long id = entry.getValue().id();
            if (!world.isAlive(id) && spawn.getObject(entry.getKey().intValue()) != id)
            {
                assertFalse(overlaps(entry.getValue().box(), frameBefore),
                            () -> name + ": removed in the frame " + entry + " " + Arrays.toString(frameBefore));
            }
        }
    }

    /**
     * Test a playtest in the view of the original mode: the larger views leave its trace as it was.
     * 
     * @param file The playtest.
     * @param hash The hash of its trace ({@link #playtests()}).
     */
    @ParameterizedTest
    @MethodSource("playtests")
    void testOriginalUnchanged(String file, String hash)
    {
        final PlaytestTrace probe = new PlaytestTrace(RESOURCES, file);
        try (StagePlay play = RouteSearch.create(probe.getStage(), ORIGINAL))
        {
            assertEquals(hash, PlaytestTrace.play(RESOURCES, file, play).getHash(), file);
        }
    }

    /**
     * Test a playtest in the base and the wide views: the same play at each step but where the forced scrolling holds
     * the hero by the edges of the view; no object of the level appears or vanishes inside the frame of either.
     * 
     * @param file The playtest.
     */
    @ParameterizedTest
    @MethodSource("largerPlaytests")
    void testLargerViews(String file)
    {
        final PlaytestTrace trace = new PlaytestTrace(RESOURCES, file);
        final boolean same = !BY_VIEW.contains(file);
        final List<StagePlay> plays = new ArrayList<>();
        try
        {
            for (final ViewSize size : LARGER)
            {
                plays.add(RouteSearch.create(trace.getStage(), size));
            }
            final boolean[] calm = new boolean[LARGER.size()];
            for (int step = 0; step < trace.getSteps() && !plays.get(0).isEnded(); step++)
            {
                final List<ActionFrame> inputs = trace.input(step);
                final String name = file + " step " + step;
                for (int view = 0; view < plays.size(); view++)
                {
                    calm[view] = stepView(plays.get(view), inputs, name + " " + LARGER.get(view), calm[view]);
                }
                if (same)
                {
                    assertSame(plays.get(0), plays.get(1), name);
                }
            }
        }
        finally
        {
            plays.forEach(StagePlay::close);
        }
    }

    /**
     * Run a step of a play and check its frame, but in the step after one where the window of the logic jumped by more
     * than the margin of the creation (what it reaches is created even in sight, as in the original: a climb;
     * objects.md, "Each frame"), the hero restarted or the map changed (the records are created
     * again, in view at once), since the spawn of a step reads the window placed in the step before.
     * 
     * @param play The play.
     * @param inputs The input of the step.
     * @param name The playtest, the step and the view, for the messages.
     * @param calm {@code true} if the step before was calm: no jump of the window, no restart, the same map.
     * @return {@code true} if this step was calm.
     */
    private static boolean stepView(StagePlay play, List<ActionFrame> inputs, String name, boolean calm)
    {
        final PlacementFile placement = play.getStage().getObjects();
        final List<Integer> records = placement == null ? List.of() : records(placement);
        final Map<Integer, Shown> before = alive(play, records);
        final double[] frameBefore = frame(play);
        final double left = play.getSimulation().getWindow(0).getLeft();
        final double bottom = play.getSimulation().getWindow(0).getBottom();
        final boolean switched = play.getBossSwitch().isSwitched();
        final int restarts = play.getRestarts(0);
        play.step(inputs);
        final CameraView window = play.getSimulation().getWindow(0);
        final boolean now = Math.abs(window.getLeft() - left) <= ActorSpawn.CREATION
                            && Math.abs(window.getBottom() - bottom) <= ActorSpawn.CREATION
                            && placement == play.getStage().getObjects()
                            && switched == play.getBossSwitch().isSwitched()
                            && restarts == play.getRestarts(0);
        if (calm && now)
        {
            checkFrame(play, before, alive(play, records), frameBefore, name);
        }
        return now;
    }

    /**
     * Check that the plays of the base and the wide views are the same after a step: the hero, his hit points, the
     * window of the logic, the actors.
     * 
     * @param base The play of the base view.
     * @param wide The play of the wide view.
     * @param name The playtest and the step, for the messages.
     */
    private static void assertSame(StagePlay base, StagePlay wide, String name)
    {
        assertEquals(base.getPlace(0).getX(), wide.getPlace(0).getX(), () -> name + ": the hero x");
        assertEquals(base.getPlace(0).getY(), wide.getPlace(0).getY(), () -> name + ": the hero y");
        assertEquals(base.getStock(0).getHitPoints(), wide.getStock(0).getHitPoints(), () -> name + ": hit points");
        assertEquals(base.getActors().getCount(), wide.getActors().getCount(), () -> name + ": the actors");
        assertEquals(base.getSimulation().getWindow(0).getLeft(),
                     wide.getSimulation().getWindow(0).getLeft(),
                     () -> name + ": the window");
        assertEquals(base.getSimulation().getWindow(0).getBottom(),
                     wide.getSimulation().getWindow(0).getBottom(),
                     () -> name + ": the window");
        assertEquals(base.isEnded(), wide.isEnded(), () -> name + ": the end");
    }
}
