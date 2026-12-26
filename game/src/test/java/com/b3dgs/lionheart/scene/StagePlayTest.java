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
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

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
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StageRules;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link StagePlay} on the test level: the start, the walk of the playtest script to the end of the level, the
 * death and the restart, the prompts, two heroes without a common state; an exit met by the head of the hero.
 */
final class StagePlayTest
{
    /** The playtest script that walks the test level. */
    static final ResourceKey SCRIPT = new ResourceKey("playtests/test-level.json");
    /** Size of the frame. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Largest size of the script. */
    private static final int MAX_SCRIPT = 1 << 20;
    /** Most steps of a death. */
    private static final int DEATH = 1000;
    /** The middle of the exit of 1-2, m. */
    private static final double EXIT_X = 434.5;
    /** The floor under the exit of 1-2, m. */
    private static final double FLOOR = 81.0;
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();

    /** The play under test. */
    private StagePlay play;
    /** The actions of each player. */
    private final List<ActionFrame> inputs = new ArrayList<>();
    /** The actions held by each player. */
    private final List<boolean[]> held = new ArrayList<>();

    /**
     * Create a play of the test level.
     * 
     * @param players The number of players.
     * @return The play.
     */
    private StagePlay create(int players)
    {
        return create(players, StageStart.of(PlaySetup.TEST.stage()));
    }

    /**
     * Create a play of a stage.
     * 
     * @param players The number of players.
     * @param start The stage played.
     * @return The play.
     */
    private StagePlay create(int players, StageStart start)
    {
        play = new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             start,
                             Actions.createPlayers(players),
                             PlayTouch.split(SIZE, players),
                             Strings.load(RESOURCES, Strings.REFERENCE));
        for (int player = 0; player < players; player++)
        {
            inputs.add(new ActionFrame(Actions.LIST));
            held.add(new boolean[Actions.LIST.size()]);
        }
        return play;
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
     * Run steps with actions held.
     * 
     * @param steps The number of steps.
     * @param player The player who holds the actions.
     * @param actions The actions held by the player, the others released.
     * @return The result of the last step.
     */
    private boolean step(int steps, int player, Action... actions)
    {
        boolean stepped = false;
        for (int s = 0; s < steps; s++)
        {
            for (int p = 0; p < inputs.size(); p++)
            {
                final ActionFrame input = inputs.get(p);
                final boolean[] before = held.get(p);
                input.clear();
                for (final Action action : Actions.LIST)
                {
                    boolean down = false;
                    for (final Action wanted : actions)
                    {
                        down |= p == player && wanted.equals(action);
                    }
                    input.setDigital(action, down, down && !before[action.id()], !down && before[action.id()]);
                    before[action.id()] = down;
                }
            }
            stepped = play.step(inputs);
        }
        return stepped;
    }

    /**
     * Get the place of a hero.
     * 
     * @param player The player.
     * @return The middle of his body, pixels.
     */
    private double x(int player)
    {
        return Scale.toPixels(play.getPlace(player).getX());
    }

    /**
     * Test the start: the hero at the start of the level, his camera on him, the music of the theme of world 1.
     */
    @Test
    void testStart()
    {
        create(1);

        assertEquals(100.0, x(0), 1.0E-9);
        assertEquals(48.0, Scale.toPixels(play.getPlace(0).getY() - play.getPlace(0).getHeight() / 2.0), 1.0E-9);
        assertEquals(1, play.getPlayerCount());
        assertEquals(Prompt.NONE, play.getPrompt());
        assertFalse(play.isQuitWanted());
        assertEquals(new Track("1-x", 0), PlaySetup.getMusic(play.getStage().getFile()));
        assertTrue(play.getCamera(0).getScreenX() >= 0);
        assertThrows(IllegalArgumentException.class, () -> play.step(List.of()));
    }

    /**
     * Test the walk of the playtest script: the hero reaches the end of the level without dying, at 50 steps per
     * second, his camera following him.
     */
    @Test
    void testScriptWalksToTheEnd()
    {
        create(1);
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(SCRIPT, MAX_SCRIPT), SCRIPT.path())
                                                  .asObject();
        final JsonArray events = script.get("input").asArray();
        final int steps = script.get("steps").asInt();
        final boolean[] down = new boolean[Actions.LIST.size()];
        int next = 0;
        int cameraStart = play.getCamera(0).getScreenX();
        for (int step = 0; step < steps; step++)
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
        }

        assertTrue(x(0) >= 2500.0, () -> "Reached " + x(0));
        assertEquals(0, play.getRestarts(0));
        assertTrue(play.getCamera(0).getScreenX() > cameraStart + 2000);
        assertEquals(steps, play.getSimulation().getStepCount());
    }

    /**
     * Find an action by name.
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
     * Test the death and the restart: the hero dies, then starts again at the start of the level with his hearts, the
     * panel refreshed.
     */
    @Test
    void testRestartAfterDeath()
    {
        create(1);
        step(40, 0, Actions.RIGHT);
        final double walked = x(0);
        final int hearts = play.getSimulation().getStock(0).getHearts();
        play.getSimulation().getStock(0).setHitPoints(1);
        play.getPanel(0).refreshHearts();
        final Hero hero = play.getHeroes().get(play.getHero(0));

        assertTrue(hero.die(play.getPlace(0)));
        int steps = 0;
        while (play.getRestarts(0) == 0 && steps < DEATH)
        {
            step(1, 0);
            steps++;
        }

        assertEquals(1, play.getRestarts(0));
        assertTrue(walked > 100.0);
        assertEquals(100.0, x(0), 1.0E-9);
        assertFalse(hero.isDying());
        assertEquals(play.getSimulation().getStock(0).getHearts(), play.getSimulation().getStock(0).getHitPoints());
        assertEquals(0, play.getPanel(0).getHearts()[hearts - 1]);
    }

    /**
     * Test the pause and the prompt to quit: no step while shown, the stroke quits.
     */
    @Test
    void testPrompts()
    {
        create(1);
        step(1, 0);
        final long steps = play.getSimulation().getStepCount();

        assertFalse(step(1, 0, Actions.PAUSE));
        assertEquals(Prompt.PAUSE, play.getPrompt());
        assertEquals(Prompt.PAUSE, play.getPanel(0).getPrompt());
        assertFalse(step(5, 0));
        assertEquals(steps, play.getSimulation().getStepCount());
        step(1, 0, Actions.PAUSE);
        assertEquals(Prompt.NONE, play.getPrompt());
        assertTrue(step(1, 0));

        step(1, 0, Actions.BACK);
        assertEquals(Prompt.QUIT, play.getPrompt());
        step(1, 0);
        step(1, 0, Actions.JUMP);
        assertEquals(Prompt.NONE, play.getPrompt());
        step(1, 0, Actions.BACK);
        step(1, 0);
        step(1, 0, Actions.ATTACK);
        assertTrue(play.isQuitWanted());
    }

    /**
     * Test two heroes at once: each moves by the actions of his player only, with his own stock, camera and panel.
     */
    @Test
    void testTwoHeroes()
    {
        create(2);
        step(60, 1, Actions.RIGHT);

        assertEquals(100.0, x(0), 1.0E-9);
        assertTrue(x(1) > 150.0, () -> "Walked " + x(1));
        assertNotSame(play.getSimulation().getStock(0), play.getSimulation().getStock(1));
        assertNotSame(play.getCamera(0), play.getCamera(1));
        assertNotSame(play.getPanel(0), play.getPanel(1));
        assertTrue(play.getCamera(1).getScreenX() > play.getCamera(0).getScreenX());

        final Hero first = play.getHeroes().get(play.getHero(0));
        first.die(play.getPlace(0));
        int steps = 0;
        while (play.getRestarts(0) == 0 && steps < DEATH)
        {
            step(1, 1, Actions.LEFT);
            steps++;
        }
        assertEquals(1, play.getRestarts(0));
        assertEquals(0, play.getRestarts(1));
        assertFalse(play.getHeroes().get(play.getHero(1)).isDying());
        assertEquals(play.getSimulation().getStock(1).getHearts(), play.getSimulation().getStock(1).getHitPoints());
        final StageFile file = play.getStage().getFile();
        assertNull(PlaySetup.getMusic(new StageFile(new ResourceKey("theme.json"),
                                                    PlaySetup.TEST.stage(),
                                                    null,
                                                    file.difficulties(),
                                                    file.actors(),
                                                    file.objects(),
                                                    StageRules.DEFAULT,
                                                    List.of(),
                                                    null,
                                                    null)));
    }

    /**
     * Test that a stroke of a hero hurts another one with the rule of the versus only: off in a stage of the story.
     */
    @Test
    void testStrokeBetweenHeroes()
    {
        create(2);
        step(60, 0);
        assertEquals(4, strikeSecond());
        assertEquals(3, strikeOn());
    }

    /**
     * Strike the second hero with the rule of the versus.
     * 
     * @return The hit points of the second hero.
     */
    private int strikeOn()
    {
        play.getFights().setDuel(true);
        return strikeSecond();
    }

    /**
     * Put the second hero before the first one, who strikes him.
     * 
     * @return The hit points of the second hero.
     */
    private int strikeSecond()
    {
        final Transformable first = play.getPlace(0);
        play.place(1, first.getX() + 2.0, first.getY() - first.getHeight() / 2.0);
        step(20, 0, Actions.ATTACK);
        step(20, 0, Actions.ATTACK, Actions.RIGHT);
        step(1, 0);
        return play.getStock(1).getHitPoints();
    }

    /**
     * Test that a hero meets an exit by the top of his body: the exit of 1-2, from 3 to 4 meters over the floor,
     * ends the stage of a hero standing under it (objects-common.md, "Type 12: revive point"), which his box of
     * collision, 3 meters high, would not touch.
     */
    @Test
    void testExitMetByTheHead()
    {
        create(1, StageStart.of(new ResourceKey("worlds/world-1/levels/1-2/stage.json")));
        final Transformable place = play.getPlace(0);
        place.setPosition(EXIT_X, FLOOR + place.getHeight() / 2.0);
        place.setPreviousPosition(place.getX(), place.getY());
        step(2, 0);

        assertTrue(play.isEnded());
        assertEquals(0, play.getProgress().getExitPlayer());
        assertEquals(FLOOR, place.getY() - place.getHeight() / 2.0, 1.0E-9);
    }
}
