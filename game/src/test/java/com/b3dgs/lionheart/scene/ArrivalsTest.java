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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.device.Checkpoint;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.Arrivals;
import com.b3dgs.lionheart.stage.StageProgress;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Tests the places that all the heroes of a co-op must reach, the exits and the points of the bosses: nothing happens
 * for the one who is there first, then for both, without moving anybody (docs/remake/coop.md, "Arrivals").
 */
final class ArrivalsTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The view of each player. */
    private static final ViewSize SIZE = new ViewSize(426, 240);
    /** Steps one hero waits. */
    private static final int LONG = 400;
    /** Most steps of a death and of the return after it. */
    private static final int DEATH = 1000;
    /** No action. */
    private static final List<Action> NONE = List.of();

    /** The inputs of the players. */
    private final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST), new ActionFrame(Actions.LIST));
    /** The events of the ends of the stage. */
    private final List<Integer> ends = new ArrayList<>();
    /** The play. */
    private StagePlay play;

    /**
     * Create the test.
     */
    ArrivalsTest()
    {
        super();
    }

    /**
     * Close the play.
     */
    @AfterEach
    void close()
    {
        if (play != null)
        {
            play.close();
        }
    }

    /**
     * Start a stage for two players.
     * 
     * @param level The folder of the stage.
     * @param views The views, one that the players share, or one for each.
     */
    private void start(String level, int views)
    {
        play = new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             StageStart.ofLevel(RESOURCES, new ResourceKey("worlds/" + level + "/stage.json")),
                             Actions.createPlayers(2),
                             PlayTouch.split(SIZE, views),
                             Strings.load(RESOURCES, Strings.REFERENCE));
        play.getSimulation().getEvents().addListener(event ->
        {
            if (event.getKind() == EventKind.STAGE_END)
            {
                ends.add(Integer.valueOf(event.getValue()));
            }
        });
        hold(5, NONE);
    }

    /**
     * Step the play, the hit points kept.
     * 
     * @param steps The steps.
     * @param first The actions of the first player.
     */
    private void hold(int steps, List<Action> first)
    {
        for (int step = 0; step < steps; step++)
        {
            for (final Action action : Actions.LIST)
            {
                final boolean before = inputs.get(0).isDown(action);
                final boolean now = first.contains(action);
                inputs.get(0).setDigital(action, now, now && !before, before && !now);
            }
            for (int player = 0; player < 2; player++)
            {
                play.getStock(player).setHitPoints(play.getStock(player).getHearts());
            }
            play.step(inputs);
        }
    }

    /**
     * Step the play until a condition is met.
     * 
     * @param met The condition.
     */
    private void await(BooleanSupplier met)
    {
        for (int steps = 0; !met.getAsBoolean(); steps++)
        {
            hold(1, NONE);
            assertTrue(steps < DEATH, "Never met");
        }
    }

    /**
     * Kill a hero.
     * 
     * @param player The index of his player.
     * @param last {@code true} for his last try.
     */
    private void kill(int player, boolean last)
    {
        if (last)
        {
            play.getStock(player).setLives(0);
        }
        play.getFights().kill(player);
    }

    /**
     * Put a hero on the ground at a place.
     * 
     * @param player The index of his player.
     * @param x The place, meters.
     * @param line A height over the ground, meters.
     */
    private void put(int player, double x, double line)
    {
        play.place(player, x, play.getStarts().getStartFeet(x, line));
    }

    /**
     * Get the x of a hero.
     * 
     * @param player The index of his player.
     * @return The x, meters.
     */
    private double x(int player)
    {
        return play.getPlace(player).getX();
    }

    /**
     * Get the first point of the boss of the stage.
     * 
     * @return The point.
     */
    private Placed getPoint()
    {
        return play.getStage()
                   .getObjects()
                   .records()
                   .stream()
                   .filter(placed -> BossPoints.isPoint(placed, Checkpoint.BOSS)
                                     || BossPoints.isPoint(placed, Checkpoint.IN_PLACE))
                   .findFirst()
                   .orElseThrow();
    }

    /**
     * Put a hero at the point of the boss.
     * 
     * @param player The index of his player.
     */
    private void putAtBoss(int player)
    {
        final Placed point = getPoint();
        play.place(player, point.getX() + 0.5, point.getY());
    }

    /**
     * Put a hero at the first exit of the stage.
     * 
     * @param player The index of his player.
     */
    private void putAtExit(int player)
    {
        final LevelArea area = getExits(play.getStage().getLevel()).get(0).area();
        put(player, area.x() + area.width() / 2.0, area.y());
    }

    /**
     * Get the exits of a level.
     * 
     * @param level The level.
     * @return The exits.
     */
    private static List<LevelExit> getExits(Level level)
    {
        return level.getObjectLayers().stream().flatMap(layer -> layer.exits().stream()).toList();
    }

    /**
     * Check who waits for whom.
     * 
     * @param first The one that the first player waits for.
     * @param second The one that the second player waits for.
     */
    private void assertMissing(int first, int second)
    {
        assertEquals(first, play.getArrivals().getMissing(0), "First");
        assertEquals(second, play.getArrivals().getMissing(1), "Second");
    }

    /**
     * Test the point of a boss: with one hero there and the other one far, nothing starts, neither the cage nor the
     * music nor the boss, and the one there is free; it starts with both, where they are.
     * 
     * @param level The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "world-1/levels/1-3", "world-1/levels/swamp", "world-4/levels/4-1", "world-4/levels/lava"
    })
    void testBoss(String level)
    {
        start(level, 2);
        final double far = x(1);
        final Object song = play.getMusic().getPlayed();
        putAtBoss(0);
        hold(LONG, List.of(Actions.RIGHT));
        hold(LONG, NONE);
        assertFalse(play.getBossSwitch().isSwitched());
        assertMissing(1, Arrivals.NONE);
        assertEquals(song, play.getMusic().getPlayed());
        assertEquals(0, play.getCamera(0).getLeftLimit());
        assertEquals(far, x(1), 10.0, "Not moved but by the monsters");
        assertEquals(0, play.getRestarts(0));
        final double last = x(0);
        hold(20, List.of(Actions.LEFT));
        assertTrue(x(0) < last - 0.5, "Free");

        final double first = x(0);
        putAtBoss(1);
        final double second = x(1);
        await(() -> play.getBossSwitch().isSwitched());
        assertEquals(first, x(0), 1.0);
        assertEquals(second, x(1), 1.0);
        assertTrue(play.isIn(0) && play.isIn(1));
        assertMissing(Arrivals.NONE, Arrivals.NONE);
        assertEquals(0, play.getRestarts(0) + play.getRestarts(1));
    }

    /**
     * Test a hero who reached the point of a boss and went back out of its arena: the boss starts with the other one,
     * and he is put beside him, where the cage would have held him over a hole.
     */
    @Test
    void testBossLeft()
    {
        start("world-1/levels/1-3", 2);
        putAtBoss(0);
        await(() -> play.getArrivals().getMissing(0) == 1);
        final double start = 20.0;
        put(0, start, 60.0);
        hold(LONG, NONE);
        assertMissing(1, Arrivals.NONE);
        putAtBoss(1);
        await(() -> play.getBossSwitch().isSwitched());
        assertEquals(x(1), x(0), 1.5);
        assertEquals(2, play.getStock(0).getLives());
    }

    /**
     * Test the ride and the flight: the scrolling brings both to the boss, and waits for nobody; the one who dies just
     * before the point is awaited until he is back, then the boss starts.
     * 
     * @param level The stage.
     * @param views The views.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "world-5/levels/5-1, 1", "world-5/levels/5-1, 2", "world-6/levels/6-1, 1", "world-6/levels/6-1, 2"
    })
    void testRide(String level, int views)
    {
        start(level, views);
        final Placed point = getPoint();
        final double feet = play.getPlace(0).getY() - play.getPlace(0).getHeight() / 2.0;
        final double before = point.getX() - 16.0;
        for (int player = 0; player < 2; player++)
        {
            play.place(player, before, feet);
        }
        hold(20, NONE);
        kill(1, false);
        await(() -> !play.isIn(1));
        for (int step = 0; step < DEATH && !play.getBossSwitch().isSwitched(); step++)
        {
            hold(1, List.of(Actions.RIGHT));
            assertTrue(!play.getBossSwitch().isSwitched() || play.isIn(1), "Awaited");
        }
        assertTrue(play.getBossSwitch().isSwitched());
        assertTrue(play.isIn(0) && play.isIn(1));
    }

    /**
     * Test an exit: one hero there and the other one far, the stage goes on, and the one there is free and never falls
     * out of the map; with both it ends, once.
     * 
     * @param level The stage.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "world-1/levels/1-1", "world-1/levels/1-2", "world-2/levels/2-1", "world-2/levels/2-2", "world-3/levels/3-1",
        "world-3/levels/3-2", "world-3/levels/3-3", "world-7/levels/7-1", "world-2/levels/2-3",
        "world-3/levels/ancient-town", "world-8/levels/secret", "desert/levels/d-1", "underworld/levels/u-1",
        "underworld/levels/u-2"
    })
    void testExit(String level)
    {
        start(level, 2);
        putAtExit(0);
        hold(LONG, NONE);
        hold(LONG, List.of(Actions.RIGHT));
        assertFalse(play.isEnded());
        assertTrue(ends.isEmpty());
        assertMissing(1, Arrivals.NONE);
        assertEquals(0, play.getRestarts(0), "Alive");
        assertTrue(x(0) < play.getStage().getLevel().width());
        final double last = x(0);
        hold(20, List.of(Actions.LEFT));
        assertTrue(x(0) < last - 0.5, "Free");

        putAtExit(1);
        await(() -> play.isEnded());
        hold(10, NONE);
        assertEquals(List.of(Integer.valueOf(0)), ends);
        assertNotNull(play.getExit());
    }

    /**
     * Test an exit of a view that both share: nothing ends for the one there until the other one walks to it.
     */
    @Test
    void testExitShared()
    {
        start("world-1/levels/1-1", 1);
        putAtExit(1);
        final double exit = x(1);
        put(0, exit - 6.0, 24.0);
        hold(50, NONE);
        assertFalse(play.isEnded());
        assertMissing(Arrivals.NONE, 0);
        for (int step = 0; step < LONG && !play.isEnded(); step++)
        {
            hold(1, List.of(Actions.RIGHT));
        }
        assertTrue(play.isEnded());
        assertEquals(1, ends.size());
        assertEquals(exit, x(0), 1.0);
        assertEquals(exit, x(1), 1.0);
    }

    /**
     * Test the death of the hero who waits: he is not ready any more, back at the farthest checkpoint, which is the
     * point of a boss but not an exit.
     */
    @Test
    void testDeathOfReady()
    {
        start("world-1/levels/1-1", 2);
        putAtExit(0);
        hold(5, NONE);
        assertMissing(1, Arrivals.NONE);
        kill(0, false);
        hold(1, NONE);
        assertMissing(Arrivals.NONE, Arrivals.NONE);
        await(() -> !play.isIn(0));
        await(() -> play.isIn(0));
        hold(5, NONE);
        assertMissing(Arrivals.NONE, Arrivals.NONE);
        putAtExit(1);
        hold(LONG, NONE);
        assertFalse(play.isEnded(), "He is awaited now");
        assertMissing(Arrivals.NONE, 0);
        close();

        start("world-1/levels/1-3", 2);
        putAtBoss(0);
        await(() -> play.getArrivals().getMissing(0) == 1);
        kill(0, false);
        await(() -> !play.isIn(0));
        assertMissing(Arrivals.NONE, Arrivals.NONE);
        putAtBoss(1);
        await(() -> play.getArrivals().getMissing(1) == 0);
        assertFalse(play.getBossSwitch().isSwitched());
        assertFalse(play.isIn(0));
        await(() -> play.isIn(0));
        putAtBoss(0);
        await(() -> play.getBossSwitch().isSwitched());
    }

    /**
     * Test the hero awaited: his death changes nothing, his last one ends the wait, at an exit and at a boss.
     */
    @Test
    void testDeathOfAwaited()
    {
        start("world-1/levels/1-1", 2);
        putAtExit(0);
        hold(5, NONE);
        kill(1, false);
        await(() -> !play.isIn(1));
        await(() -> play.isIn(1));
        hold(LONG, NONE);
        assertFalse(play.isEnded());
        assertMissing(1, Arrivals.NONE);
        kill(1, true);
        assertFalse(play.isEnded());
        await(() -> play.isEnded());
        assertTrue(play.getTeam().isOut(1));
        close();

        start("world-1/levels/1-3", 2);
        putAtBoss(0);
        hold(LONG, NONE);
        kill(1, true);
        await(() -> play.getBossSwitch().isSwitched());
        assertTrue(play.getTeam().isOut(1));
        assertMissing(Arrivals.NONE, Arrivals.NONE);
    }

    /**
     * Test the awaited player who leaves a network game: the boss starts and the stage ends for the one there.
     */
    @Test
    void testDeparture()
    {
        start("world-1/levels/1-1", 2);
        putAtExit(0);
        hold(5, NONE);
        play.getTeam().depart(1);
        hold(2, NONE);
        assertTrue(play.isEnded());
        close();

        start("world-4/levels/4-1", 2);
        putAtBoss(0);
        hold(LONG, NONE);
        play.getTeam().depart(1);
        hold(2, NONE);
        assertTrue(play.getBossSwitch().isSwitched());
    }

    /**
     * Test the two exits of a stage that lead to different ones: each hero at one of them, the stage goes on; both at
     * the same one, it ends by it. The two exits of the hard 1-1, which lead to the same stage, are one.
     */
    @Test
    void testTwoExits()
    {
        start("world-1/levels/1-1", 2);
        final Level level = play.getStage().getLevel();
        final List<LevelLayer> layers = new ArrayList<>();
        for (final LevelLayer layer : level.layers())
        {
            if (layer instanceof final ObjectLayer objects && !objects.exits().isEmpty())
            {
                final LevelExit exit = objects.exits().get(0);
                final LevelExit other = new LevelExit("other",
                                                      new LevelArea(x(1), play.getPlace(1).getY() - 1.0, 1.0, 1.0),
                                                      new ResourceKey("worlds/world-8/levels/8-1/level.json"),
                                                      exit.entry(),
                                                      exit.transition());
                layers.add(new ObjectLayer(objects.name(),
                                           objects.objects(),
                                           objects.shapes(),
                                           objects.entries(),
                                           objects.checkpoints(),
                                           List.of(exit, other)));
            }
            else
            {
                layers.add(layer);
            }
        }
        final StageProgress progress = new StageProgress(play.getSimulation(),
                                                         play.getHeroes(),
                                                         play.getFights().getHeroBody(),
                                                         new Level(level.width(),
                                                                   level.height(),
                                                                   level.tileSize(),
                                                                   layers,
                                                                   level.properties(),
                                                                   level.references()));
        final Arrivals arrivals = Arrivals.create(2);
        progress.withArrivals(arrivals);
        final double second = x(1);
        final double feet = play.getPlace(1).getY() - play.getPlace(1).getHeight() / 2.0;
        final LevelArea area = getExits(level).get(0).area();
        put(0, area.x() + 0.5, area.y());
        progress.update(0.0);
        progress.update(0.0);
        assertNull(progress.getExit());
        assertEquals(1, arrivals.getMissing(0));
        assertEquals(0, arrivals.getMissing(1));
        play.place(0, second, feet);
        progress.update(0.0);
        assertEquals("other", progress.getExit().name());
        close();

        start("world-1/levels/1-1", 2);
        final Arrivals both = Arrivals.create(2);
        both.reach(0, 0);
        assertEquals(Arrivals.NONE, both.getReached());
        both.reach(1, Arrivals.BOSS);
        assertEquals(Arrivals.NONE, both.getReached());
        both.setAwaited(player -> player == 1);
        assertEquals(Arrivals.BOSS, both.getReached());
        both.setAwaited(player -> false);
        assertEquals(Arrivals.NONE, both.getReached());
    }

    /**
     * Test the text of the hero who waits: on his half only, or on the view of both.
     */
    @Test
    void testText()
    {
        start("world-1/levels/1-1", 2);
        assertEquals(Arrivals.NONE, WaitDrawing.getMissing(play, 0));
        putAtExit(1);
        hold(5, NONE);
        assertEquals(Arrivals.NONE, WaitDrawing.getMissing(play, 0));
        assertEquals(0, WaitDrawing.getMissing(play, 1));
        close();

        start("world-1/levels/1-1", 1);
        putAtExit(1);
        hold(5, NONE);
        assertEquals(0, WaitDrawing.getMissing(play, 0));
    }
}
