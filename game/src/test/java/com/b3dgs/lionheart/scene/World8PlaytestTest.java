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

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Play the playtest of world 8 in its normal levels at 50 steps per second, with no restart, and check the
 * expectations of its route: the secret stage 8_1 from its start over the swinging platforms, the spikes, the tower
 * and the flying shells to the amulet, its pose and the end of the stage (objects-common.md, "Type 60: amulet"; batch
 * G18c).
 */
final class World8PlaytestTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Most bytes of a script. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps of the pose at the amulet, from its first step to the step that ends the stage. */
    private static final int AMULET_POSE = 350;
    /** Fewest x of the amulet reached, in pixels. */
    private static final int AMULET_X = 280 * 16;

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
     * Test that the script of 8_1 takes the amulet with no restart, never leaves by an exit, shows the pose of
     * {@value #AMULET_POSE} steps and ends the stage by the amulet.
     */
    @Test
    void testStage81()
    {
        final ResourceKey key = new ResourceKey("playtests/stage-8-1.json");
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(key, MAX_SCRIPT), key.path()).asObject();
        final ResourceKey stage = new ResourceKey(script.get("level").asString());
        assertEquals("worlds/world-8/levels/8-1/stage.json", stage.path());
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
            final PlaytestSearch.Route route = new PlaytestSearch.Route();
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            final boolean[] down = new boolean[Actions.LIST.size()];
            final Hero hero = play.getHeroes().get(play.getHero(0));
            int next = 0;
            int happy = -1;
            int end = -1;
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
                route.observe(play, step);
                if (happy < 0 && Heroes.isHappy(hero))
                {
                    happy = step;
                }
                if (play.isEnded())
                {
                    end = step;
                }
            }
            assertTrue(play.getStock(0).hasAmulet(), "Reached x " + Scale.toPixels(play.getPlace(0).getX()));
            assertTrue(Scale.toPixels(play.getPlace(0).getX()) >= AMULET_X);
            assertTrue(play.isEnded());
            assertTrue(play.isBossVictory(), "ended by the amulet");
            assertNull(play.getExit(), "no exit");
            assertFalse(play.isGameOver());
            assertEquals(0, play.getRestarts(0));
            assertTrue(happy >= 0, "the pose at the amulet");
            assertEquals(AMULET_POSE, end - happy, "the steps of the pose");
            World1PlaytestTest.assertExpectations(script, route.getSeen());
        }
    }
}
