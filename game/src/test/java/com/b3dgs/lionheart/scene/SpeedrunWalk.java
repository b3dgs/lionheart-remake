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

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.GameMode;
import com.b3dgs.lionheart.menu.LauncherModel;
import com.b3dgs.lionheart.menu.LauncherScene;
import com.b3dgs.lionheart.menu.MenuFade;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The speedrun from the launcher menu, for the tests: a stage chosen and started, its recorded route replayed step by
 * step, in any view.
 */
final class SpeedrunWalk
{
    /** The resources. */
    static final Resources RESOURCES = Game.createResources();
    /** Most bytes of a script. */
    private static final int MAX_SCRIPT = 1 << 20;

    /** Most steps of a loading picture. */
    private static final int LOADING = 1000;

    /** The storage of the saves. */
    final MemoryProvider storage = new MemoryProvider();
    /** The scenes switched to. */
    final List<Scene> switched = new ArrayList<>();
    /** The saves. */
    private final Saves saves = createSaves();
    /** The players. */
    private final List<Player> players;
    /** The actions of each player in a step. */
    private final List<ActionFrame> inputs = new ArrayList<>();
    /** The frame. */
    private final CommandBuffer frame;
    /** The scenes of the menu. */
    private final MenuScenes menus;
    /** The flow of the launcher menu. */
    private final LauncherFlow flow;
    /** The play started, {@code null} before. */
    private PlayScene play;
    /** {@code true} if the next step of a route ends a pause. */
    private boolean paused;

    /**
     * Create the game of one player at the launcher menu.
     * 
     * @param size The size of the frame of the play.
     * @param original {@code true} for the original display.
     */
    SpeedrunWalk(ViewSize size, boolean original)
    {
        this(size, original, 1);
    }

    /**
     * Create the game of a player at the launcher menu.
     * 
     * @param size The size of the frame of the play.
     * @param original {@code true} for the original display.
     * @param count The number of players.
     */
    SpeedrunWalk(ViewSize size, boolean original, int count)
    {
        this(size, original, count, DeveloperMode.OFF);
    }

    /**
     * Create the game at the launcher menu.
     * 
     * @param size The size of the frame of the play.
     * @param original {@code true} for the original display.
     * @param count The number of players.
     * @param developer What is added for a developer.
     */
    SpeedrunWalk(ViewSize size, boolean original, int count, DeveloperMode developer)
    {
        super();

        players = Actions.createPlayers(count);
        players.forEach(player -> inputs.add(new ActionFrame(Actions.LIST)));
        saves.loadOptions();
        frame = new CommandBuffer(size.width(), size.height(), Game.COMMAND_CAPACITY);
        final PlayServices services = new PlayServices(RESOURCES,
                                                       new RecordingBackend(),
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       AudioSetup.createSilent(RESOURCES),
                                                       null,
                                                       null,
                                                       developer,
                                                       saves,
                                                       null,
                                                       null,
                                                       null,
                                                       null);
        menus = new MenuScenes(services, switched::add, new MenuScenes.Frame(frame, size, wanted ->
        {
            frame.resize(wanted.width(), wanted.height());
            return wanted;
        }), players, original, filter -> true, 60);
        flow = new LauncherFlow(menus, switched::add, frame, players, original);
        flow.setFiles(new PackagedFiles(null));
        menus.setLauncher(flow::create);
    }

    /**
     * Create saves over the storage, silent.
     * 
     * @return The saves.
     */
    Saves createSaves()
    {
        return new Saves(storage, new Log((level, message, error) ->
        {
            // Silent
        }));
    }

    /**
     * Set the sword of the panel, the option of the remake (requirement S1).
     * 
     * @param shown {@code true} to show it.
     */
    void showSword(boolean shown)
    {
        saves.setOptions(saves.getOptions().change().swordLevel(shown).build());
    }

    /**
     * Take the assisted jump off, as in the plays the routes of the arena are recorded in.
     */
    void setExactJump()
    {
        saves.setOptions(saves.getOptions().change().assistedJump(false).build());
    }

    /**
     * Get the model of the launcher menu.
     * 
     * @return The model.
     */
    LauncherModel getModel()
    {
        return flow.getModel();
    }

    /**
     * Get the play started.
     * 
     * @return The play.
     */
    PlayScene getPlay()
    {
        return play;
    }

    /**
     * Get the frame.
     * 
     * @return The frame.
     */
    CommandBuffer getFrame()
    {
        return frame;
    }

    /**
     * Choose a stage in the launcher menu, start it and wait for the fade.
     * 
     * @param mode The mode.
     * @param story The story set.
     * @param stage The stage.
     * @param difficulty The difficulty.
     * @return The play of the stage, entered.
     */
    PlayScene start(GameMode mode, String story, String stage, String difficulty)
    {
        saves.setOptions(saves.getOptions()
                              .change()
                              .mode(mode.getId())
                              .story(story)
                              .stage(stage)
                              .difficulty(difficulty)
                              .build());
        switched.clear();
        final LauncherScene menu = flow.create();
        menu.enter();
        for (int i = 0; i < MenuFade.STEPS; i++)
        {
            menu.update(0.02);
        }
        getModel().start();
        for (int i = 0; i < MenuFade.STEPS; i++)
        {
            menu.update(0.02);
        }
        menu.exit();
        assertEquals(1, switched.size());
        play = (PlayScene) switched.remove(0);
        play.enter();
        return play;
    }

    /**
     * Get the players, with the devices of the first one.
     * 
     * @return The players.
     */
    List<Player> getPlayers()
    {
        return players;
    }

    /**
     * Run a step of the play with the actions pressed in it alone.
     * 
     * @param pressed The actions.
     */
    void step(Action... pressed)
    {
        inputs.forEach(ActionFrame::clear);
        for (final Action action : pressed)
        {
            inputs.get(0).setDigital(action, true, true, false);
        }
        play.step(inputs);
    }

    /**
     * Run a step of the play with the actions each player holds in it, pressed if he did not hold them in the step
     * before.
     * 
     * @param held The actions of each player.
     */
    void hold(List<List<Action>> held)
    {
        for (int player = 0; player < inputs.size(); player++)
        {
            final ActionFrame input = inputs.get(player);
            for (final Action action : Actions.LIST)
            {
                final boolean before = input.isDown(action);
                final boolean now = held.get(player).contains(action);
                input.setDigital(action, now, now && !before, before && !now);
            }
        }
        play.step(inputs);
    }

    /**
     * Pause the play for some steps, before a step of a route, which ends the pause.
     * 
     * @param steps The steps of the pause.
     */
    void pause(int steps)
    {
        step(Actions.PAUSE);
        for (int i = 1; i < steps; i++)
        {
            step();
        }
        paused = true;
    }

    /**
     * Start the story of the game without the menu, until its first step drawn.
     * 
     * @return The play of its first stage.
     */
    PlayScene startStory()
    {
        play = new PlayScene(frame, menus.getSize(), players, menus.getServices(), PlaySetup.ORIGINAL_STORY);
        play.enter();
        int steps = 0;
        while ((play.isLoading() || play.getPlay().isBlack()) && steps < LOADING)
        {
            step(Actions.ATTACK);
            steps++;
        }
        return play;
    }

    /**
     * Choose the views of the co-op, before it starts.
     * 
     * @param split {@code true} for a view for each player.
     */
    void setSplitScreen(boolean split)
    {
        saves.setOptions(saves.getOptions().change().splitScreen(split).build());
    }

    /**
     * Start the co-op from the launcher menu: the main menu of the story, then a new game.
     * 
     * @param story The story set.
     * @param difficulty The difficulty.
     * @param over {@code true} for a new game, {@code false} to go on from the save.
     * @return The scene, its first stage loaded.
     */
    PlayScene startCoop(String story, String difficulty, boolean over)
    {
        saves.setOptions(saves.getOptions()
                              .change()
                              .mode(GameMode.COOP.getId())
                              .story(story)
                              .difficulty(difficulty)
                              .build());
        play = (PlayScene) (over ? menus.startGame() : menus.play());
        play.enter();
        for (int steps = 0; play.isLoading() && steps < LOADING; steps++)
        {
            step(Actions.ATTACK);
        }
        return play;
    }

    /**
     * Replay the recorded route of a stage until the scene has its end or the test stops it.
     * 
     * @param id The id of the stage, {@code playtests/stage-<id>.json}.
     * @param before Told the number of the step before it is played, {@code false} to stop the route.
     * @return The steps of the route played, to the end of the stage or to the stop.
     */
    int replay(String id, IntPredicate before)
    {
        final ResourceKey key = new ResourceKey("playtests/stage-" + id + ".json");
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(key, MAX_SCRIPT), key.path()).asObject();
        final JsonArray events = script.get("input").asArray();
        final int steps = script.get("steps").asInt();
        final boolean[] down = new boolean[Actions.LIST.size()];
        int next = 0;
        int step = 0;
        while (step < steps && !play.getPlay().isEnded() && before.test(step))
        {
            final boolean[] held = down.clone();
            while (next < events.size() && events.get(next).asObject().get("step").asInt() == step)
            {
                final JsonObject event = events.get(next).asObject();
                down[find(event.get("action").asString())] = event.get("down").asBoolean();
                next++;
            }
            inputs.get(0).clear();
            for (final Action action : Actions.LIST)
            {
                final int i = action.id();
                inputs.get(0).setDigital(action, down[i], down[i] && !held[i], !down[i] && held[i]);
            }
            if (paused)
            {
                inputs.get(0).setDigital(Actions.PAUSE, true, true, false);
                paused = false;
            }
            play.step(inputs);
            step++;
        }
        return step;
    }

    /**
     * Find the index of an action by its name.
     * 
     * @param name The name.
     * @return The index.
     */
    private static int find(String name)
    {
        for (final Action action : Actions.LIST)
        {
            if (action.name().equals(name))
            {
                return action.id();
            }
        }
        throw new IllegalArgumentException(name);
    }

    /**
     * Get what the end of the run of the play tells.
     * 
     * @return The lines, {@code null} until the end.
     */
    String getEnd()
    {
        return play.getModeRun().getText();
    }

    /**
     * Leave the end of the run with a button, back to the launcher menu.
     */
    void leave()
    {
        for (int i = 0; i < Speedrun.DELAY; i++)
        {
            step();
        }
        step(Actions.ATTACK);
        close();
    }

    /**
     * Close the play.
     */
    void close()
    {
        play.exit();
    }
}
