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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.InboxEvent;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.platform.SystemCursor;
import com.b3dgs.lionengine.platform.VerticalSync;
import com.b3dgs.lionengine.platform.WindowSize;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.render.ScalingPolicy;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.DeviceSet;
import com.b3dgs.lionheart.menu.GameMode;
import com.b3dgs.lionheart.menu.LauncherModel;
import com.b3dgs.lionheart.menu.LauncherScene;
import com.b3dgs.lionheart.menu.LauncherValues;
import com.b3dgs.lionheart.menu.MenuFade;
import com.b3dgs.lionheart.menu.MenuScene;
import com.b3dgs.lionheart.random.JoinedLevel;
import com.b3dgs.lionheart.random.RandomStage;
import com.b3dgs.lionheart.random.Seam;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link LauncherFlow}: the launcher menu as the first scene of the game, the story that goes to its
 * introduction, the saved one that goes to its stage, a stage mode that plays its stage at once and comes back with its time, the quit of the main menu back
 * to the launcher menu, the frame of the play of the view chosen, and the display request of a change.
 */
final class LauncherFlowTest
{
    /** Resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** The frame of the play. */
    private static final ViewSize PLAY = new ViewSize(320, 240);

    /** Scenes switched to. */
    private final List<Scene> switched = new ArrayList<>();
    /** The sizes of the frame asked. */
    private final List<ViewSize> sizes = new ArrayList<>();
    /** The frame. */
    private final CommandBuffer frame = new CommandBuffer(PLAY.width(), PLAY.height(), Game.COMMAND_CAPACITY);
    /** The players. */
    private final List<Player> players = Actions.createPlayers(1);
    /** The storage of the saves. */
    private final MemoryProvider files = new MemoryProvider();
    /** The saves. */
    private final Saves saves = new Saves(files, new Log((level, message, error) ->
    {
        // Silent
    }));
    /** The audio of the game, heard by nobody until a test sets it. */
    private AudioSetup audio = AudioSetup.createSilent(RESOURCES);
    /** The menu scenes. */
    private MenuScenes menus;
    /** The flow under test. */
    private LauncherFlow flow;

    /**
     * Create the menu scenes with the launcher menu, in a frame that takes every size asked.
     * 
     * @param quit What quits the game, {@code null} for a platform that cannot.
     */
    private void create(Runnable quit)
    {
        create(quit, DeveloperMode.OFF);
    }

    /**
     * Create the game.
     * 
     * @param quit Called when the launcher menu quits, {@code null} for no quit.
     * @param developer What is added for a developer.
     */
    private void create(Runnable quit, DeveloperMode developer)
    {
        saves.loadOptions();
        final PlayServices services = new PlayServices(RESOURCES,
                                                       new RecordingBackend(),
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       audio,
                                                       quit,
                                                       null,
                                                       developer,
                                                       saves,
                                                       null,
                                                       null,
                                                       null,
                                                       null);
        menus = new MenuScenes(services, switched::add, new MenuScenes.Frame(frame, PLAY, wanted ->
        {
            frame.resize(wanted.width(), wanted.height());
            sizes.add(wanted);
            return wanted;
        }), players, false, filter -> true, 60);
        flow = new LauncherFlow(menus, switched::add, frame, players, false);
        flow.setFiles(new PackagedFiles(null));
        menus.setLauncher(flow::create);
    }

    /**
     * Enter the launcher menu, wait for the end of its fade, start the mode chosen and wait for the scene that
     * follows.
     * 
     * @return The scene that follows.
     */
    private Scene start()
    {
        return start(() -> flow.getModel().start());
    }

    /**
     * Enter the launcher menu, wait for the end of its fade, ask something of it and wait for the scene that follows.
     * 
     * @param asked Asks a start of the model.
     * @return The scene that follows.
     */
    private Scene start(Runnable asked)
    {
        final LauncherScene scene = (LauncherScene) menus.start();
        scene.enter();
        for (int i = 0; i < MenuFade.STEPS; i++)
        {
            scene.update(0.02);
        }
        asked.run();
        assertTrue(switched.isEmpty(), "the screen fades down first");
        for (int i = 0; i < MenuFade.STEPS; i++)
        {
            scene.update(0.02);
        }
        assertTrue(scene.isLeft());
        scene.exit();
        assertEquals(1, switched.size());
        return switched.remove(0);
    }

    /**
     * Test the training: its stage at once whatever the story set, in the difficulty chosen, and back to the launcher
     * menu at its exit, without a time.
     */
    @Test
    void testTraining()
    {
        create(null);
        saves.setOptions(saves.getOptions().change().mode(GameMode.TRAINING.getId()).difficulty("hard").build());
        final PlayScene play = (PlayScene) start();
        play.enter();
        assertFalse(play.isLoading(), "no loading picture");
        assertNull(play.getRun(), "a stage alone");
        assertEquals("training.walk", TrainingHints.of(play.getPlay()).get(0).text());
        assertEquals(Stock.LIVES_NEW_GAME, play.getPlay().getStock(0).getLives());

        final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
        play.step(inputs);
        assertTrue(switched.isEmpty());
        play.getPlay().getStock(0).setLives(0);
        play.getPlay().getHeroes().get(play.getPlay().getHero(0)).die(play.getPlay().getPlace(0));
        for (int i = 0; i < 1000; i++)
        {
            play.step(inputs);
        }
        assertTrue(switched.isEmpty(), "a game over goes on");
        assertEquals(1, play.getPlay().getRestarts(0));

        play.getPlay().place(0, 240.0, 13.0);
        inputs.get(0).setDigital(Actions.RIGHT, true, true, false);
        for (int i = 0; i < 1000 && switched.isEmpty(); i++)
        {
            play.step(inputs);
        }
        play.exit();
        assertEquals(1, switched.size(), "the exit");
        assertInstanceOf(LauncherScene.class, switched.get(0));
        assertFalse(files.has(Saves.TIMES_KEY), "no time");
        assertEquals(GameMode.TRAINING, flow.getModel().getMode());
    }

    /**
     * Test the random mode: the level of the seed at once, the same after a death and a game over; the quit keeps the
     * seed, the exit takes the next one, written, and comes back to the menu without time.
     */
    @Test
    void testRandom()
    {
        create(null);
        saves.setOptions(saves.getOptions().change().mode(GameMode.RANDOM.getId()).difficulty("hard").seed(9999).build());
        final RandomStage stage = new RandomStage(RESOURCES, flow.getModel().getStageFile());
        final JoinedLevel level = new JoinedLevel(stage.getBlocks(), stage.choose(9999));
        final PlayScene play = (PlayScene) start();
        play.enter();
        assertFalse(play.isLoading(), "no loading picture");
        assertNull(play.getRun(), "a stage alone");
        assertEquals(level.getSeams().get(0).x(), play.getPlay().getPlace(0).getX());
        assertEquals(level.getWidth(), play.getPlay().getStage().getLevel().width());

        final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
        play.step(inputs);
        play.getPlay().getStock(0).setLives(0);
        play.getPlay().getHeroes().get(play.getPlay().getHero(0)).die(play.getPlay().getPlace(0));
        for (int i = 0; i < 1000; i++)
        {
            play.step(inputs);
        }
        assertTrue(switched.isEmpty(), "a game over goes on");
        assertEquals(1, play.getPlay().getRestarts(0));
        assertEquals(level.getWidth(), play.getPlay().getStage().getLevel().width(), "the same level");
        assertEquals(level.getSeams().get(0).x(), play.getPlay().getPlace(0).getX());

        final Seam end = level.getSeams().get(level.getSeams().size() - 1);
        play.getPlay().place(0, end.x(), end.feet());
        inputs.get(0).setDigital(Actions.RIGHT, true, true, false);
        for (int i = 0; i < 1000 && switched.isEmpty(); i++)
        {
            play.step(inputs);
        }
        play.exit();
        assertEquals(1, switched.size(), "the exit");
        assertInstanceOf(LauncherScene.class, switched.get(0));
        assertFalse(files.has(Saves.TIMES_KEY), "no time");
        assertEquals(0, flow.getModel().getSeed().get(), "the next seed, after the last the first");
        assertEquals(0, new Saves(files, new Log()).loadOptions().seed(), "written");
    }

    /**
     * Test the quit of a random level: the seed is kept.
     */
    @Test
    void testRandomQuit()
    {
        create(null);
        saves.setOptions(saves.getOptions().change().mode(GameMode.RANDOM.getId()).seed(5).build());
        final PlayScene play = (PlayScene) start();
        play.enter();
        final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
        play.step(inputs);
        inputs.get(0).setDigital(Actions.BACK, true, true, false);
        play.step(inputs);
        inputs.get(0).clear();
        inputs.get(0).setDigital(Actions.ATTACK, true, true, false);
        play.step(inputs);
        inputs.get(0).clear();
        play.step(inputs);
        play.exit();
        assertInstanceOf(LauncherScene.class, switched.get(0));
        assertEquals(5, flow.getModel().getSeed().get());
    }

    /**
     * Test the first scene: the launcher menu, created again each time the game comes back to it, over one model.
     */
    @Test
    void testFirstScene()
    {
        create(null);
        final Scene first = menus.start();
        assertInstanceOf(LauncherScene.class, first);
        final LauncherModel model = flow.getModel();
        assertSame(model, ((LauncherScene) first).getModel());
        assertNull(model.getRequests().quit(), "a platform that cannot quit");
        assertTrue(model.getFeatures().view());

        menus.toLauncher();
        assertEquals(1, switched.size());
        assertInstanceOf(LauncherScene.class, switched.get(0));
        assertSame(model, ((LauncherScene) switched.get(0)).getModel());
    }

    /**
     * Go through the loading picture of a story, until its stage is played.
     * 
     * @param play The play, entered.
     */
    private static void load(PlayScene play)
    {
        final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
        for (int i = 0; i < 2000 && (play.isLoading() || play.getPlay().isBlack()); i++)
        {
            inputs.get(0).clear();
            inputs.get(0).setDigital(Actions.ATTACK, i % 2 == 0, i % 2 == 0, false);
            play.step(inputs);
        }
        assertFalse(play.isLoading());
    }

    /**
     * Quit a play by the back action and its confirmation.
     * 
     * @param play The play, in its stage.
     * @return The scene that follows.
     */
    private Scene quit(PlayScene play)
    {
        final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
        play.step(inputs);
        inputs.get(0).setDigital(Actions.BACK, true, true, false);
        play.step(inputs);
        inputs.get(0).clear();
        inputs.get(0).setDigital(Actions.ATTACK, true, true, false);
        play.step(inputs);
        inputs.get(0).clear();
        play.step(inputs);
        play.exit();
        assertEquals(1, switched.size());
        return switched.remove(0);
    }

    /**
     * Write a saved story at the stage 2-1.
     */
    private void save()
    {
        saves.setProgress("lionheart", "normal", new Progress("2-1", 1, 4, 4, 2, 3, 7, 2, 0L, false));
        saves.write();
    }

    /**
     * Test a new story: the launcher menu goes to the introduction when there is one, then to the loading picture of
     * the first stage, whatever the save, without the main menu of the original; the quit of the play, the game over
     * and the ending come back to the launcher menu.
     */
    @Test
    void testStory()
    {
        create(null);
        save();
        final List<Supplier<Scene>> followed = new ArrayList<>();
        final Scene intro = new CinematicScene(menus::getServices, frame, PLAY, players.get(0).getState(), switched::add,
                                               menus::title);
        menus.setIntro(next ->
        {
            followed.add(next);
            return intro;
        });
        assertSame(intro, start());
        assertEquals("2-1", saves.findProgress("lionheart", "normal").orElseThrow().stage(), "kept until the game starts");

        final PlayScene play = assertInstanceOf(PlayScene.class, followed.get(0).get(), "no main menu");
        play.enter();
        assertTrue(play.isLoading(), "the picture of the first stage");
        assertEquals("1-1", play.getRun().getStage().id());
        load(play);
        assertInstanceOf(LauncherScene.class, quit(play));

        menus.end();
        assertInstanceOf(LauncherScene.class, switched.remove(0), "the end of the story");
        menus.toTitle();
        assertInstanceOf(LauncherScene.class, switched.remove(0), "after a game over");

        menus.setIntro(null);
        assertInstanceOf(PlayScene.class, start(), "without introduction");
    }

    /**
     * Test the story of the original game: the main menu of the original follows the introduction and the play, its quit
     * comes back to the launcher menu.
     */
    @Test
    void testStoryOriginal()
    {
        create(() -> switched.add(null));
        saves.setOptions(saves.getOptions().change().originalGame(true).build());
        final Scene title = start();
        assertInstanceOf(MenuScene.class, title, "the main menu without introduction");
        assertEquals("Quit", menus.getModel().text("menu.quit"));
        title.enter();
        menus.getModel().getActions().quit().run();
        for (int i = 0; i < MenuFade.STEPS * 2; i++)
        {
            title.update(0.02);
        }
        assertEquals(1, switched.size());
        assertInstanceOf(LauncherScene.class, switched.remove(0), "the quit of the main menu");
        title.exit();

        final List<Supplier<Scene>> followed = new ArrayList<>();
        menus.setIntro(next ->
        {
            followed.add(next);
            return title;
        });
        assertSame(title, start());
        assertInstanceOf(MenuScene.class, followed.get(0).get(), "after the introduction");

        final PlayScene play = (PlayScene) menus.startGame();
        play.enter();
        load(play);
        assertInstanceOf(MenuScene.class, quit(play), "after the play");
    }

    /**
     * Test the row Continue: the stage of the save is loaded at once, without introduction nor main menu, in the
     * original game too; the launcher menu offers what was reached since.
     */
    @Test
    void testContinue()
    {
        create(null);
        flow.create();
        assertFalse(flow.getModel().getContinue().isOffered(), "no save");
        save();
        menus.setIntro(next ->
        {
            throw new IllegalStateException("No introduction");
        });

        final PlayScene play = assertInstanceOf(PlayScene.class, start(() -> flow.getModel().resume()));
        play.enter();
        assertEquals("2-1", play.getRun().getStage().id());
        assertEquals(1, play.getRun().getCheckpoint());
        load(play);
        assertEquals("2-1", play.getRun().getStage().id());
        assertInstanceOf(LauncherScene.class, quit(play));
        assertEquals("2-1", flow.getModel().getContinue().getStage(), "still there after a quit");

        saves.setOptions(saves.getOptions().change().originalGame(true).build());
        final PlayScene original = assertInstanceOf(PlayScene.class, start(() -> flow.getModel().resume()));
        original.enter();
        assertEquals("2-1", original.getRun().getStage().id());
        original.exit();

        saves.setOptions(saves.getOptions().change().originalGame(false).build());
        menus.setIntro(null);
        final PlayScene fresh = (PlayScene) start();
        fresh.enter();
        load(fresh);
        assertInstanceOf(LauncherScene.class, quit(fresh));
        assertFalse(flow.getModel().getContinue().isOffered(), "a new game has nothing to resume yet");
    }

    /**
     * Test a stage mode: the stage chosen is played at once, alone, without loading picture, in the difficulty chosen;
     * when its exit is taken and its time was told, the launcher menu comes back and says the best one.
     */
    @Test
    void testStageMode()
    {
        create(null);
        saves.setOptions(saves.getOptions()
                              .change()
                              .mode(GameMode.SPEEDRUN.getId())
                              .story("custom")
                              .difficulty("hard")
                              .build());
        final PlayScene play = (PlayScene) start();
        play.enter();
        assertFalse(play.isLoading(), "no loading picture");
        assertNull(play.getRun(), "a stage alone");
        assertEquals(0L, play.getResult(), "no step played yet");

        final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
        int steps = 0;
        while (switched.isEmpty() && steps < 1000)
        {
            inputs.get(0).clear();
            inputs.get(0).setDigital(Actions.RIGHT, true, steps == 0, false);
            inputs.get(0).setDigital(Actions.JUMP, steps >= 275 && steps < 295, steps == 275, steps == 295);
            play.step(inputs);
            steps++;
        }
        // The end of the run awaits a button (SpeedrunTest).
        assertEquals(1000, steps, "the time is told");
        steps = (int) play.getResult();
        assertTrue(steps < 700, "the exit of the stage dusk, as its playtest, steps " + steps);
        inputs.get(0).setDigital(Actions.ATTACK, true, true, false);
        play.step(inputs);
        play.step(inputs);
        assertEquals(1, switched.size(), "left once");
        assertEquals(steps, play.getResult(), "the time stops at the end of the stage");
        play.exit();

        assertInstanceOf(LauncherScene.class, switched.get(0));
        assertEquals("Best time " + LauncherValues.formatTime(steps), flow.getModel().getBestText());
    }

    /**
     * Test the stage of a stage mode that is quit: the launcher menu comes back without a time.
     */
    @Test
    void testStageQuit()
    {
        create(null);
        saves.setOptions(saves.getOptions().change().mode(GameMode.SPEEDRUN.getId()).build());
        final PlayScene play = (PlayScene) start();
        play.enter();

        final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
        play.step(inputs);
        inputs.get(0).setDigital(Actions.BACK, true, true, false);
        play.step(inputs);
        inputs.get(0).clear();
        inputs.get(0).setDigital(Actions.ATTACK, true, true, false);
        play.step(inputs);
        inputs.get(0).clear();
        play.step(inputs);
        play.exit();

        assertEquals(1, switched.size());
        assertInstanceOf(LauncherScene.class, switched.get(0));
        assertEquals(PlayScene.NOT_ENDED, play.getResult());
        assertEquals("No best time yet", flow.getModel().getBestText());
    }

    /**
     * Test the cheat mode in a stage mode, which has it with the debug view only: once it was on the stage has no time, and the extro of its pose key leaves
     * for the launcher menu, not for the extro and the main menu.
     */
    @Test
    void testStageCheats()
    {
        create(null, DeveloperMode.DEBUG);
        saves.setOptions(saves.getOptions().change().mode(GameMode.SPEEDRUN.getId()).build());
        final PlayScene play = (PlayScene) start();
        play.enter();
        final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
        play.step(inputs);
        assertEquals(1L, play.getResult());

        play.getPlay().getCheats().toggle(play.getPlay());
        play.step(inputs);
        assertEquals(PlayScene.NOT_ENDED, play.getResult());
        play.getPlay().getCheats().toggle(play.getPlay());
        play.step(inputs);
        assertEquals(PlayScene.NOT_ENDED, play.getResult(), "no time once the cheat mode was on");

        play.getPlay().getCheats().toggle(play.getPlay());
        inputs.get(0).setDigital(Actions.POSE, true, true, false);
        play.step(inputs);
        inputs.get(0).clear();
        int steps = 0;
        while (switched.isEmpty() && steps < 1000)
        {
            play.step(inputs);
            steps++;
        }
        play.exit();

        assertEquals(1, switched.size(), "the pose of the cheat mode ends the stage");
        assertInstanceOf(LauncherScene.class, switched.get(0));
        assertEquals("No best time yet", flow.getModel().getBestText());
    }

    /**
     * Test the quit of the launcher menu: the options are written before the game is left, so that a choice of the
     * first panel is kept.
     */
    @Test
    void testQuitWrites()
    {
        final MemoryProvider storage = new MemoryProvider();
        final Saves kept = new Saves(storage, new Log((level, message, error) ->
        {
            // Silent
        }));
        kept.loadOptions();
        final List<String> quits = new ArrayList<>();
        final PlayServices services = new PlayServices(RESOURCES,
                                                       new RecordingBackend(),
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       AudioSetup.createSilent(RESOURCES),
                                                       () -> quits.add("quit"),
                                                       null,
                                                       false,
                                                       kept);
        menus = new MenuScenes(services, switched::add, new MenuScenes.Frame(frame, PLAY, wanted ->
        {
            frame.resize(wanted.width(), wanted.height());
            return wanted;
        }), players, false, filter -> true, 60);
        flow = new LauncherFlow(menus, switched::add, frame, players, false);
        flow.setFiles(new PackagedFiles(null));
        menus.setLauncher(flow::create);
        final LauncherScene scene = (LauncherScene) menus.start();
        scene.enter();
        for (int i = 0; i < MenuFade.STEPS; i++)
        {
            scene.update(0.02);
        }

        flow.getModel().changeMode(1);
        assertFalse(storage.has(Saves.OPTIONS_KEY));
        flow.getModel().quit();
        assertTrue(storage.has(Saves.OPTIONS_KEY), "written before the fade down");
        assertTrue(quits.isEmpty());
        for (int i = 0; i < MenuFade.STEPS; i++)
        {
            scene.update(0.02);
        }
        assertEquals(List.of("quit"), quits);
        scene.exit();
    }

    /**
     * Test the tune of the sound test of the main menu: it stops when the main menu is left for the launcher menu,
     * where it would play on and keep the tune effect silent.
     */
    @Test
    void testTuneStopped()
    {
        audio = AudioSetup.create(new FakeAudioBackend(new NoInbox()), RESOURCES, new Log((level, message, error) ->
        {
            // Silent
        }));
        create(null);
        menus.sound().tune(1);
        assertTrue(menus.sound().hasTune());

        menus.toLauncher();
        assertFalse(menus.sound().hasTune());
        assertInstanceOf(LauncherScene.class, switched.get(0));
    }

    /**
     * Test the system cursor: it is shown over the launcher menu, where the mouse chooses the rows.
     */
    @Test
    void testSystemCursor()
    {
        create(null);
        final boolean[] visible =
        {
            false
        };
        final SystemCursor cursor = new SystemCursor()
        {
            @Override
            public void setVisible(boolean shown)
            {
                visible[0] = shown;
            }

            @Override
            public boolean isVisible()
            {
                return visible[0];
            }
        };

        FrameRender.showCursor(cursor, menus.start());
        assertTrue(visible[0]);
        FrameRender.showCursor(cursor, null);
        assertFalse(visible[0]);
    }

    /**
     * Test that only a stage alone is the play of a stage mode: a story is refused.
     */
    @Test
    void testStageModeNeedsAStage()
    {
        create(null);
        final PlayScene story = new PlayScene(frame, PLAY, players, menus.getServices(), PlaySetup.ORIGINAL_STORY);
        final StageStart start = StageStart.of(PlaySetup.TEST.stage());

        assertThrows(IllegalArgumentException.class, () -> story.alone(start, () -> switched.add(null)));
        assertTrue(switched.isEmpty());
    }

    /**
     * Test the view chosen in the launcher menu: the frame of the play takes its size before the mode starts, the
     * scenes created for a size are given again, and the scene that follows gets the frame of the scenes for it (320 x
     * 240 for the view of the original); a size that the platform refuses changes nothing.
     */
    @Test
    void testView()
    {
        create(null);
        final List<ViewSize> resized = new ArrayList<>();
        final boolean[] refused =
        {
            false
        };
        menus.setView(options -> refused[0] ? new ViewSize(4000, 3000) : options.playedView().size(1280, 720),
                      resized::add);
        saves.setOptions(saves.getOptions().change().originalGame(true).build());
        assertEquals(PLAY, menus.getSize());

        start();
        assertEquals(new ViewSize(280, 208), menus.getSize());
        assertEquals(List.of(new ViewSize(280, 208)), resized);
        assertEquals(new ViewSize(320, 240),
                     sizes.get(sizes.size() - 1),
                     "the frame of the scenes given to the scene that follows: 320 x 240 in the view of the original");

        start();
        assertEquals(1, resized.size(), "the same view: nothing changes");

        refused[0] = true;
        final MenuScenes fixed = new MenuScenes(menus.getServices(),
                                                switched::add,
                                                frame,
                                                PLAY,
                                                players,
                                                false,
                                                filter -> true,
                                                60);
        fixed.setView(options -> new ViewSize(4000, 3000), resized::add);
        fixed.applyView();
        assertEquals(PLAY, fixed.getSize(), "refused by a frame that never changes");
        assertEquals(1, resized.size());
    }

    /**
     * Test the display request of a change of the filter or of the scaling: the screen mode and the window of the
     * request applied are kept, and the launcher menu asks for it at each change.
     */
    @Test
    void testDisplay()
    {
        final DisplayRequest window = new DisplayRequest(ScreenMode.WINDOWED,
                                                         null,
                                                         new WindowSize(960, 720),
                                                         ScalingPolicy.FIT,
                                                         List.of());
        final Options options = Options.DEFAULT.change().filter(OutputFilter.CRT.id()).wholeScaling(true).build();
        final DisplayRequest request = Game.display(window, options);
        assertEquals(ScreenMode.WINDOWED, request.screenMode());
        assertEquals(new WindowSize(960, 720), request.windowSize());
        assertEquals(ScalingPolicy.INTEGER, request.scalingPolicy());
        assertEquals(List.of(OutputFilter.CRT), request.filters());

        create(null);
        final List<String> applied = new ArrayList<>();
        flow.setDisplay(changed -> applied.add(changed.filter() + " " + changed.wholeScaling()), false);
        assertFalse(flow.getModel().getFeatures().verticalSync(), "fixed by the display");
        flow.getModel().getPicture().changeFilter(1);
        flow.getModel().getPicture().toggleScaling();
        assertEquals(List.of("lionengine:bilinear false", "lionengine:bilinear true"), applied);

        final HeadlessPlatform platform = new HeadlessPlatform(320, 240, window, new Log().getSink());
        assertEquals(PLAY, Game.frameOriginal());
        assertEquals(240, Game.frame(platform, options).height());
        final DisplayRequest live = Game.display(platform, options);
        assertEquals(ScreenMode.WINDOWED, live.screenMode());
        assertEquals(new WindowSize(960, 720), live.windowSize());
        assertEquals(List.of(OutputFilter.CRT), live.filters());
        assertEquals(ScalingPolicy.INTEGER, live.scalingPolicy());

        platform.apply(window.withWindowSize(new WindowSize(640, 480)));
        final DisplayRequest pending = Game.display(platform, options);
        assertEquals(ScreenMode.WINDOWED, pending.screenMode());
        assertEquals(new WindowSize(640, 480), pending.windowSize(), "the last request given, not applied yet");
        assertEquals(List.of(OutputFilter.CRT), pending.filters());
    }

    /**
     * Test the vertical synchronization at a start: the launcher menu offers it on a platform that turns it on and off,
     * and its row changes the request at once; not on a platform that fixes it, as AWT or Android.
     */
    @Test
    void testVerticalSync()
    {
        final HeadlessPlatform platform = new HeadlessPlatform(320, 240, Game.display(), new Log().getSink());
        final LauncherModel model = wire(platform);
        assertTrue(model.getFeatures().verticalSync());
        model.getPicture().toggleVerticalSync();
        assertEquals(VerticalSync.OFF, platform.getDisplayRequest().verticalSync());
        model.getPicture().toggleVerticalSync();
        assertEquals(VerticalSync.ON, platform.getDisplayRequest().verticalSync());

        for (final VerticalSync fixed : List.of(VerticalSync.ON, VerticalSync.OFF))
        {
            final HeadlessPlatform other = new HeadlessPlatform(320, 240, Game.display(), new Log().getSink());
            other.setFixedVerticalSync(fixed);
            final LauncherModel hidden = wire(other);
            assertFalse(hidden.getFeatures().verticalSync(), fixed.name());
            hidden.getPicture().toggleScaling();
            assertEquals(VerticalSync.DEFAULT, other.getDisplayRequest().verticalSync());
        }
    }

    /**
     * Wire the launcher menu on a platform as a start does.
     * 
     * @param platform The platform.
     * @return The model of the launcher menu.
     */
    private LauncherModel wire(HeadlessPlatform platform)
    {
        create(null);
        final RecordingBackend renderer = new RecordingBackend();
        final Launch launch = new Launch(inbox -> DeviceSet.of(),
                                         FakeAudioBackend::new,
                                         files,
                                         DeveloperMode.OFF,
                                         null,
                                         () -> 0L,
                                         LoopDriver.UNCAPPED,
                                         false,
                                         null,
                                         60,
                                         new Log());
        LauncherStart.wire(menus,
                           new DisplayFilters(platform, renderer, launch.log()),
                           FrontEnd.of(platform, renderer, launch),
                           launch.setup(),
                           players,
                           CinematicEffects.NONE);
        return ((LauncherScene) menus.start()).getModel();
    }

    /**
     * An inbox that delivers nothing.
     */
    private static final class NoInbox implements Inbox
    {
        /**
         * Create the inbox.
         */
        NoInbox()
        {
            super();
        }

        @Override
        public boolean post(InboxEvent event)
        {
            return true;
        }

        @Override
        public void deliverAll()
        {
            // Nothing is kept.
        }

        @Override
        public long getDroppedCount()
        {
            return 0L;
        }
    }
}
