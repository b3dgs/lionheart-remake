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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.physics.Box;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.device.Checkpoint;
import com.b3dgs.lionheart.actor.device.DeviceRegistry;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.StageProgress;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Replay each playtest of a stage in its normal levels and check that the checkpoints of its level are in the order
 * the hero first touches them (docs/game.md, "Order of the checkpoints"; docs/levels.md, "Order of the checkpoints"):
 * the touched ones in the order of their first touch, all before the untouched ones. The order is written by the
 * converter from its order files; a stage of a new playtest without an order file fails here when its order by x then
 * y is not the order of the route. A boss part played alone starts at the boss point of its host, its farthest
 * checkpoint: it only checks that no checkpoint it touches is farther. The checkpoints of a kind reached by the column
 * of the hero (world 6, {@link Checkpoint#VALUE_COLUMN}) count as touched once his x passes the left of their area, at
 * any height, as the play reaches them.
 */
final class CheckpointOrderTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The provenance of the playtests, which lists them. */
    private static final ResourceKey PLAYTESTS = new ResourceKey("playtests/provenance.json");
    /** Folder of the playtests. */
    private static final String FOLDER = "playtests/";
    /** Most enemy index of a set. */
    private static final int ENEMIES = 256;
    /** Prefix of the playtest of a stage. */
    private static final String STAGE = "stage-";
    /** Most bytes of a script. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);

    /**
     * List the playtests of the stages.
     *
     * @return The keys of the playtests.
     */
    static Stream<String> playtests()
    {
        final JsonObject files = new JsonReader().read(RESOURCES.readBytes(PLAYTESTS, MAX_SCRIPT), PLAYTESTS.path())
                                                 .asObject()
                                                 .get("files")
                                                 .asObject();
        final List<String> found = new ArrayList<>();
        for (int i = 0; i < files.size(); i++)
        {
            if (files.getKey(i).startsWith(STAGE))
            {
                found.add(FOLDER + files.getKey(i));
            }
        }
        return found.stream();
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
     * Get the checkpoints of a level.
     *
     * @param layers The layers of the level.
     * @return The checkpoints.
     */
    private static List<LevelCheckpoint> checkpoints(List<LevelLayer> layers)
    {
        final List<LevelCheckpoint> checkpoints = new ArrayList<>();
        for (final LevelLayer layer : layers)
        {
            if (layer instanceof final ObjectLayer objects)
            {
                checkpoints.addAll(objects.checkpoints());
            }
        }
        return checkpoints;
    }

    /**
     * Tell if a box overlaps an area, strictly, as the progress of the level sees it.
     *
     * @param box The box.
     * @param area The area, its bottom left corner and its size.
     * @return {@code true} if they overlap.
     */
    static boolean touches(Box box, LevelArea area)
    {
        return Box.overlaps(box.getMinX(), box.getMaxX(), area.x(), area.x() + area.width())
               && Box.overlaps(box.getMinY(), box.getMaxY(), area.y(), area.y() + area.height());
    }

    /**
     * Tell if the hero passes a checkpoint reached by his column: his x at the left of its area, the place of its object,
     * or beyond.
     *
     * @param x The x of the hero, m.
     * @param area The area of the checkpoint, its bottom left corner and its size.
     * @return {@code true} if passed.
     */
    static boolean passes(double x, LevelArea area)
    {
        return x >= area.x();
    }

    /**
     * Tell if the checkpoints of a set are reached by the column of the hero.
     *
     * @param set The kinds of the stage.
     * @return {@code true} if its checkpoint kind has the value {@link Checkpoint#VALUE_COLUMN}.
     */
    private static boolean isColumn(ActorSet set)
    {
        for (int enemy = 0; enemy < ENEMIES; enemy++)
        {
            final ActorKind kind = set.getEnemy(enemy);
            if (kind != null && kind.getType() == DeviceRegistry.CHECKPOINT
                && kind.getBoolean(Checkpoint.VALUE_COLUMN, false))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Check that checkpoints touched in an order are in that order in the level, before the untouched ones.
     *
     * @param touched The checkpoints in the order of their first touch.
     * @param all The checkpoints of the level.
     * @return The problem found, {@code null} if none.
     */
    static String check(List<LevelCheckpoint> touched, List<LevelCheckpoint> all)
    {
        int last = LevelProgress.NO_ORDER;
        for (final LevelCheckpoint checkpoint : touched)
        {
            if (checkpoint.order() <= last)
            {
                return checkpoint.name() + " touched after an order " + last;
            }
            last = checkpoint.order();
        }
        for (final LevelCheckpoint checkpoint : all)
        {
            if (!touched.contains(checkpoint) && checkpoint.order() <= last)
            {
                return checkpoint.name() + " untouched before a touched one";
            }
        }
        return null;
    }

    /**
     * Check that checkpoints touched by a play that starts at a checkpoint (a boss part alone, at the boss point of its
     * host) are not farther than it: the restart stays there.
     * 
     * @param touched The checkpoints in the order of their first touch.
     * @param start The order of the checkpoint of the start.
     * @return The problem found, {@code null} if none.
     */
    static String checkBelow(List<LevelCheckpoint> touched, int start)
    {
        for (final LevelCheckpoint checkpoint : touched)
        {
            if (checkpoint.order() > start)
            {
                return checkpoint.name() + " farther than the start " + start;
            }
        }
        return null;
    }

    /**
     * Get the names of checkpoints.
     *
     * @param checkpoints The checkpoints.
     * @return The names, in their order.
     */
    private static List<String> names(List<LevelCheckpoint> checkpoints)
    {
        return checkpoints.stream().map(LevelCheckpoint::name).toList();
    }

    /**
     * Test the order of the check on made up checkpoints.
     */
    @Test
    void testCheck()
    {
        final LevelArea area = new LevelArea(0.0, 0.0, 1.0, 1.0);
        final LevelCheckpoint a = new LevelCheckpoint("a", area, 0.0, 0.0, 0);
        final LevelCheckpoint b = new LevelCheckpoint("b", area, 0.0, 0.0, 1);
        final LevelCheckpoint c = new LevelCheckpoint("c", area, 0.0, 0.0, 2);

        assertNull(check(List.of(a, b), List.of(a, b, c)));
        assertNotNull(check(List.of(a, c), List.of(a, b, c)), "b untouched before c");
        assertNotNull(check(List.of(b, a), List.of(a, b, c)), "a touched after b");
        assertNull(check(List.of(), List.of(a, b, c)));
        assertNull(checkBelow(List.of(b, a), 1));
        assertNotNull(checkBelow(List.of(c), 1), "c farther than the start");
    }

    /**
     * Test the strict overlap of a box and an area.
     */
    @Test
    void testTouches()
    {
        final LevelArea area = new LevelArea(2.0, 3.0, 1.0, 1.0);

        assertTrue(touches(new Box(2.5, 3.5, 0.5, 0.5), area));
        assertFalse(touches(new Box(1.0, 3.5, 2.0, 0.5), area), "Touching by an edge");
        assertFalse(touches(new Box(2.5, 5.0, 0.5, 0.5), area));
    }

    /**
     * Test the column of the hero passing a checkpoint of world 6: from the left of its area, at any height.
     */
    @Test
    void testPasses()
    {
        final LevelArea area = new LevelArea(2.0, 3.0, 1.0, 1.0);

        assertFalse(passes(1.9, area));
        assertTrue(passes(2.0, area));
        assertTrue(passes(9.0, area));
    }

    /**
     * Test that the checkpoints of the level of a playtest are in the order of their first touch.
     *
     * @param file The playtest.
     */
    @ParameterizedTest
    @MethodSource("playtests")
    void testOrderOfFirstTouch(String file)
    {
        final ResourceKey key = new ResourceKey(file);
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(key, MAX_SCRIPT), key.path()).asObject();
        final ResourceKey stage = new ResourceKey(script.get("level").asString());
        final JsonArray events = script.get("input").asArray();
        final int steps = script.get("steps").asInt();
        try (StagePlay play = new StagePlay(RESOURCES,
                                            new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                                            new StageStart(stage,
                                                           StageStart.NORMAL,
                                                           1.0,
                                                           LevelProgress.NO_ORDER,
                                                           false),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(SIZE, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE)))
        {
            final List<LevelCheckpoint> all = checkpoints(play.getStage().getLevel().layers());
            final int start = play.getProgress().getOrder();
            final boolean column = isColumn(play.getActors().getSet());
            final Set<LevelCheckpoint> touched = new LinkedHashSet<>();
            final Box box = new Box();
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            final boolean[] down = new boolean[Actions.LIST.size()];
            int next = 0;
            for (int step = 0; step < steps && !play.isEnded(); step++)
            {
                final boolean[] before = down.clone();
                while (next < events.size() && events.get(next).asObject().get("step").asInt() == step)
                {
                    final JsonObject event = events.get(next).asObject();
                    down[action(event.get("action").asString()).id()] = event.get("down").asBoolean();
                    next++;
                }
                final ActionFrame input = inputs.get(0);
                input.clear();
                for (final Action action : Actions.LIST)
                {
                    final int i = action.id();
                    input.setDigital(action, down[i], down[i] && !before[i], !down[i] && before[i]);
                }
                play.step(inputs);
                final Transformable place = play.getPlace(0);
                StageProgress.setBox(box, play.getFights().getHeroBody(), play.getSimulation().getHero(0));
                for (final LevelCheckpoint checkpoint : all)
                {
                    if (touches(box, checkpoint.area()) || column && passes(place.getX(), checkpoint.area()))
                    {
                        touched.add(checkpoint);
                    }
                }
            }
            final List<LevelCheckpoint> first = List.copyOf(touched);
            final String problem = start == LevelProgress.NO_ORDER ? check(first, all) : checkBelow(first, start);
            assertNull(problem,
                       () -> file + ": " + problem + ", first touch " + names(first) + ", level " + names(all));
        }
    }
}
