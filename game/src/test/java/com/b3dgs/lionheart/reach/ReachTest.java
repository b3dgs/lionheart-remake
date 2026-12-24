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
package com.b3dgs.lionheart.reach;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.DataExamples;
import com.b3dgs.lionheart.core.DataFiles;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.scene.StageStart;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * Test {@link Reach} on grounds built in memory (requirements E4 and E7): a jump reaches 70.3 pixels
 * ({@code HeroJumpTest}), 4 cells of 16 pixels and not 5.
 */
final class ReachTest
{
    /** Precision of a place, meters. */
    private static final double EXACT = 1.0E-6;
    /** Rows of the ground. */
    private static final int GROUND = 3;
    /** Columns before the obstacle. */
    private static final int BEFORE = 14;
    /** Place of the start. */
    private static final Place START = new Place(4.5, GROUND);
    /** Middle of the place after the obstacle. */
    private static final double AFTER = 19.5;
    /** Budget of the tests. */
    private static final Budget BUDGET = new Budget(1000, 400, 0);

    /**
     * Create a ground which rises after the column {@link #BEFORE}.
     * 
     * @param rows The rows it rises by.
     * @return The tool.
     */
    private static Reach rise(int rows)
    {
        return GroundStage.create(GroundStage.grounds(BEFORE, GROUND, 12, GROUND + rows));
    }

    /**
     * Check that an answer is a route that its replay ends at rest at a place.
     * 
     * @param reach The tool.
     * @param answer The answer.
     * @param place The place.
     */
    private static void checkAt(Reach reach, Answer answer, Place place)
    {
        assertTrue(answer.found(), answer.toString());
        assertEquals(0.0, answer.left());
        final Arrival arrival = reach.replay(START, answer.route());
        assertEquals(answer.arrival(), arrival);
        assertTrue(arrival.rest());
        assertFalse(arrival.lost());
        assertEquals(0, arrival.hurts());
        assertEquals(answer.route().getSteps(), arrival.steps());
        assertEquals(place.x(), arrival.place().x(), EXACT);
        assertEquals(place.feet(), arrival.place().feet(), EXACT);
    }

    /**
     * A place on a ledge that a jump reaches is reached, the hero at rest exactly there, and the same search gives the
     * same route.
     */
    @Test
    void testJump()
    {
        final Reach reach = rise(4);
        final Place place = new Place(AFTER, GROUND + 4.0);
        final Answer answer = reach.search(START, Goal.stand(place, 0.0), BUDGET);

        checkAt(reach, answer, place);
        assertEquals(answer, reach.search(START, Goal.stand(place, 0.0), BUDGET));
    }

    /**
     * No route over a wall higher than the highest jump: the nearest place reached is before it.
     */
    @Test
    void testWall()
    {
        final Reach reach = rise(5);
        final Answer answer = reach.search(START, Goal.stand(new Place(AFTER, GROUND + 5.0), 0.0), BUDGET);

        assertFalse(answer.found());
        assertTrue(answer.left() > 0.0);
        assertTrue(answer.arrival().place().x() < BEFORE, answer.toString());
        assertFalse(answer.arrival().lost());
        assertEquals(answer.arrival(), reach.replay(START, answer.route()));
    }

    /**
     * The budget stops a search: its plays, then the steps of the route.
     */
    @Test
    void testBudget()
    {
        final Reach reach = rise(4);
        final Goal goal = Goal.stand(new Place(AFTER, GROUND + 4.0), 0.0);
        final Answer few = reach.search(START, goal, new Budget(1000, 10, 0));

        assertFalse(few.found());
        assertEquals(10, few.tries());

        final Answer brief = reach.search(START, goal, new Budget(30, 100, 0));
        assertFalse(brief.found());
        assertTrue(brief.route().getSteps() <= 30);
    }

    /**
     * Routes from rest to rest are joined, on a ground with a hole, and a route is played at another column.
     */
    @Test
    void testJoin()
    {
        final int hole = 3;
        final Reach reach = GroundStage.create(GroundStage.grounds(8, GROUND, hole, 0, 11, GROUND, hole, 0, 12, GROUND));
        final Place middle = new Place(START.x() + 11 + hole, GROUND);
        final Place end = new Place(middle.x() + 11 + hole, GROUND);
        final Route first = reach.search(START, Goal.stand(middle, 0.0), BUDGET).route();
        final Answer second = reach.search(middle, Goal.stand(end, 0.0), BUDGET);
        assertTrue(second.found());

        final Arrival joined = reach.replay(START, first.then(second.route()));
        assertTrue(joined.rest());
        assertEquals(end.x(), joined.place().x(), EXACT);
        assertEquals(end.feet(), joined.place().feet(), EXACT);
        assertEquals(end.x(), reach.replay(START, first.then(first)).place().x(), EXACT);
    }

    /**
     * A replay tells the life lost in a hole and stops there.
     */
    @Test
    void testLost()
    {
        final Reach reach = GroundStage.create(GroundStage.grounds(8, GROUND, 12, 0, 4, GROUND));
        final Route route = new Route(List.of(Hold.of(500, Actions.RIGHT)));
        final Arrival arrival = reach.replay(START, route);

        assertTrue(arrival.lost());
        assertFalse(arrival.rest());
        assertTrue(arrival.steps() < route.getSteps());
        assertFalse(reach.search(START, Goal.stand(new Place(22.5, GROUND), 0.0), new Budget(500, 100, 0)).found());
    }

    /**
     * A start in the air is refused.
     */
    @Test
    void testStart()
    {
        final Reach reach = rise(4);
        final Place air = new Place(START.x(), GROUND + 4.0);
        final Goal goal = Goal.stand(START, 0.0);

        assertThrows(IllegalArgumentException.class, () -> reach.search(air, goal, BUDGET));
        checkAt(reach, reach.search(START, goal, BUDGET), START);
        assertEquals(START.x(), reach.search(null, goal, BUDGET).arrival().place().x(), EXACT);
    }

    /**
     * A checkpoint is touched and an exit taken, from the start of a stage or from the restart of its checkpoint; the
     * playtest of the stage, read as a route, takes the exit.
     */
    @Test
    void testStage()
    {
        final Resources resources = DataExamples.resources();
        final ResourceKey dusk = new ResourceKey("worlds/custom/levels/dusk/stage.json");
        final StageFile file = StageFile.load(resources, dusk);
        final ObjectLayer objects = file.loadLevel(resources, file.getDifficultyOrFirst(StageStart.NORMAL))
                                        .layers()
                                        .stream()
                                        .filter(ObjectLayer.class::isInstance)
                                        .map(ObjectLayer.class::cast)
                                        .findFirst()
                                        .orElseThrow();
        final Reach reach = new Reach(resources, StageStart.of(dusk), Reach.VIEW);
        final LevelCheckpoint checkpoint = objects.checkpoints().get(0);
        final Answer touched = reach.search(null, Goal.checkpoint(checkpoint), BUDGET);
        assertTrue(touched.found());
        assertNull(touched.arrival().exit());

        final StageStart restart = new StageStart(dusk, StageStart.NORMAL, 1.0, checkpoint.order(), false);
        final Goal exit = Goal.exit(objects.exits().get(0));
        final Answer ended = new Reach(resources, restart, Reach.VIEW).search(null, exit, BUDGET);
        assertTrue(ended.found());
        assertEquals(exit.toString(), ended.arrival().exit());

        final JsonObject playtest = DataFiles.read(resources, new ResourceKey("playtests/stage-dusk.json")).asObject();
        assertEquals(exit.toString(), reach.replay(null, Route.read(playtest)).exit());
    }

    /**
     * The end at rest of a route of 1-1 between foes: the holds kept are those played, so the route played again ends
     * exactly at the place (a short hold after which the hero is still at once kept a step never played).
     */
    @Test
    void testEnd()
    {
        final StageStart start = StageStart.of(new ResourceKey("worlds/world-1/levels/1-1/stage.json"));
        final Plays plays = new Plays(DataExamples.resources(), start, Reach.VIEW);
        final Place from = new Place(165.5, 9.0);
        final Place to = new Place(190.5, 9.0);
        final Route beside = new Route(List.of(Hold.of(48, Actions.RIGHT),
                                               Hold.of(6, Actions.RIGHT, Actions.JUMP),
                                               Hold.of(18, Actions.RIGHT),
                                               Hold.of(24, Actions.JUMP),
                                               Hold.of(12, Actions.RIGHT),
                                               Hold.of(42, Actions.RIGHT, Actions.JUMP),
                                               Hold.of(12, Actions.DOWN, Actions.ATTACK),
                                               Hold.of(36, Actions.RIGHT, Actions.JUMP),
                                               Hold.of(24, Actions.RIGHT),
                                               Hold.of(6, Actions.RIGHT, Actions.ATTACK),
                                               Hold.of(30, Actions.RIGHT)));
        final Route route = new Settle(() -> plays.open(from), Goal.stand(to, 0.0)).end(beside);

        final Arrival arrival = new Reach(DataExamples.resources(), start, Reach.VIEW).replay(from, route);
        assertTrue(arrival.rest());
        assertEquals(route.getSteps(), arrival.steps());
        assertEquals(to.x(), arrival.place().x(), EXACT);
    }
}
