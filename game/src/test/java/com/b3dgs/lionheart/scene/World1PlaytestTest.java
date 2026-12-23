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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Play the playtests of world 1 in their normal levels at 50 steps per second, with no restart, and check the
 * expectations of their routes: 1_e from the boss point of 1_3 to the victory over the boss (bosses.md, "Boss 1",
 * "Death of boss 1").
 */
final class World1PlaytestTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Most bytes of a script. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);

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
     * Play a script until it is done or its steps are over, then check that it is done with no restart and no game
     * over.
     * 
     * @param file The script.
     * @param stageFile The stage the script must play.
     * @param done The end of the script.
     * @return The play, to close.
     */
    private static StagePlay run(String file, String stageFile, Predicate<StagePlay> done)
    {
        final ResourceKey key = new ResourceKey(file);
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(key, MAX_SCRIPT), key.path()).asObject();
        final ResourceKey stage = new ResourceKey(script.get("level").asString());
        assertEquals(stageFile, stage.path());
        final JsonArray events = script.get("input").asArray();
        final int steps = script.get("steps").asInt();
        final StagePlay play = new StagePlay(RESOURCES,
                                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                                             new StageStart(stage,
                                                            StageStart.NORMAL,
                                                            1.0,
                                                            LevelProgress.NO_ORDER,
                                                            false),
                                             Actions.createPlayers(1),
                                             PlayTouch.split(SIZE, 1),
                                             Strings.load(RESOURCES, Strings.REFERENCE));
        final PlaytestSearch.Route route = new PlaytestSearch.Route();
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        final boolean[] down = new boolean[Actions.LIST.size()];
        int next = 0;
        for (int step = 0; step < steps && !done.test(play); step++)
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
            route.observe(play, step);
        }
        assertTrue(done.test(play), () -> "Reached x " + Scale.toPixels(play.getPlace(0).getX()));
        assertFalse(play.isGameOver());
        assertEquals(0, play.getRestarts(0));
        assertTrue(play.getSimulation().getStepCount() <= steps);
        assertExpectations(script, route.getSeen());
        return play;
    }

    /**
     * Check the boolean expectations of a script (docs/levels.md, "What a playtest expects") against the probes met.
     * 
     * @param script The script.
     * @param seen The first step of each event probe met.
     */
    static void assertExpectations(JsonObject script, Map<String, Integer> seen)
    {
        final JsonArray expect = script.get("expect").asArray();
        for (int i = 0; i < expect.size(); i++)
        {
            final JsonObject expectation = expect.get(i).asObject();
            final String probe = expectation.get("probe").asString();
            if (expectation.has("equals") && expectation.get("equals").getKind() == JsonValue.Kind.BOOLEAN)
            {
                final boolean expected = expectation.get("equals").asBoolean();
                final Integer step = seen.get(probe);
                assertEquals(expected, step != null && step.intValue() <= expectation.get("by").asInt(), probe);
            }
        }
    }

    /**
     * Test that the script of 1_2 ends the stage at its exit, the owner's straight route (batch G15c).
     */
    @Test
    void testStage12()
    {
        try (StagePlay play = run("playtests/stage-1-2.json", "worlds/world-1/levels/1-2/stage.json", StagePlay::isEnded))
        {
            assertEquals(0, play.getProgress().getExitPlayer());
        }
    }

    /**
     * Test that the script of 1_3 reaches its boss point, where the play switches to the boss part 1_e, the owner's
     * straight route (batch G15c), searched again by batch P11d with a jumping shooter that jumps in view, and by
     * batch D1 past the tongue alien of x 376, whose box looking left now takes the offset of its frame.
     */
    @Test
    void testStage13()
    {
        try (StagePlay play = run("playtests/stage-1-3.json",
                                  "worlds/world-1/levels/1-3/stage.json",
                                  p -> p.getBossSwitch().isSwitched()))
        {
            assertFalse(play.isEnded());
        }
    }

    /**
     * Test that the script beats the boss of 1_e, played in 1_3 from its boss point: the victory ends the stage.
     */
    @Test
    void testStage1e()
    {
        try (StagePlay play = run("playtests/stage-1-e.json", "worlds/world-1/levels/1-e/stage.json", StagePlay::isEnded))
        {
            assertTrue(play.isBossVictory());
            assertTrue(BossPart.get(play.getActors()).isVictory());
            assertNull(play.getExit());
        }
    }
}
