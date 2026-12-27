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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.stream.Stream;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.platform.DisplayMode;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.GameLoop;
import com.b3dgs.lionengine.runtime.RenderCallback;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.runtime.SceneManager;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.HeroLook;
import com.b3dgs.lionheart.actor.HeroSight;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.boss.phased.PhasedBoss;
import com.b3dgs.lionheart.actor.boss.phased.PhasedFight;
import com.b3dgs.lionheart.actor.boss.segmented.SegmentedRegistry;
import com.b3dgs.lionheart.actor.gunner.GunnerRegistry;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.DeviceSet;
import com.b3dgs.lionheart.menu.LauncherScene;
import com.b3dgs.lionheart.menu.MenuFade;
import com.b3dgs.lionheart.menu.MenuScene;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * A game of the story driven by a test through the scenes of a start, with the loop, the switch of the frame size, the
 * sounds and the saves of the game on a platform without window: the launcher menu, the introduction, the main menu,
 * the play, the continue, the extro. {@link WholeStoryTest} walks the stages with it, {@link WholeStoryRoutesTest}
 * plays the recorded routes with it.
 */
final class StoryWalk implements AutoCloseable
{
    /** The resources of the game. */
    static final Resources RESOURCES = Game.createResources();
    /** The name of the story in the saves. */
    static final String STORY = "lionheart";
    /** The frame of the play, the one of the recorded routes. */
    private static final ViewSize PLAY = new ViewSize(320, 240);
    /** The width of the screen: a multiple of the frame of the menu in high resolution. */
    private static final int SCREEN_WIDTH = 1280;
    /** The height of the screen. */
    private static final int SCREEN_HEIGHT = 960;
    /** Nanoseconds in a second. */
    private static final double NANOS = 1.0E9;
    /** Most frames of a wait. */
    private static final int LIMIT = 2500;
    /** Most frames of the fight of a boss struck at each step. */
    private static final int FIGHT = 12000;
    /** Hit points taken at each step from what can be hit in a fight. */
    private static final int STROKE = 10;
    /** Steps between two hits on the statue of 7-2. */
    private static final int STATUE_STEPS = 20;
    /** Distance of the hero to the boss he comes to, m. */
    private static final double BOSS_REACH = 10.0;
    /** Height of the feet over the bottom of an exit, m. */
    private static final double OVER = Scale.toMeters(1.0);
    /** The stock of a new game in the normal difficulty. */
    static final Kept NEW_GAME = new Kept(4, 2, 0, 1, 6, false);
    /** The keys of the actions of a route, by the id of the action: left, right, up, down, jump, attack. */
    private static final int[] KEYS =
    {
        Key.LEFT, Key.RIGHT, Key.UP, Key.DOWN, Key.SPACE, Key.CONTROL_RIGHT
    };
    /** Most bytes of a route. */
    private static final int MAX_SCRIPT = 1 << 20;

    /** The scenes. */
    private final SceneManager scenes = new SceneManager();
    /** The frame of the scenes. */
    private final CommandBuffer frame = new CommandBuffer(PLAY.width(), PLAY.height(), Game.COMMAND_CAPACITY);
    /** The platform without window. */
    private final HeadlessPlatform platform = new HeadlessPlatform(PLAY.width(),
                                                                   PLAY.height(),
                                                                   Game.display(),
                                                                   new Log().getSink());
    /** The players. */
    private final List<Player> players = Actions.createPlayers(1);
    /** The storage of the options and the saves. */
    private final MemoryProvider storage;
    /** The options and the saves of the game. */
    private final Saves saves;
    /** The most rows of the first panel of the launcher menu. */
    private static final int ROWS = 8;

    /** The scenes of the menu. */
    private final MenuScenes menus;
    /** The time of the clock, nanoseconds. */
    private long nanos;

    /**
     * Start the platform and wire the scenes as a start does ({@link Startup}), no scene shown yet.
     * 
     * @param storage The storage of the options and the saves, which outlives the game.
     * @param difficulty The difficulty of the options, {@code null} for the one of the storage.
     */
    StoryWalk(MemoryProvider storage, String difficulty)
    {
        super();

        this.storage = storage;
        saves = createSaves(storage);
        saves.loadOptions();
        if (difficulty != null)
        {
            saves.setOptions(saves.getOptions().change().difficulty(difficulty).build());
        }
        final RenderCallback render = (alpha, delta) ->
        {
            frame.clear();
            scenes.render(alpha, delta);
        };
        final GameLoop loop = new GameLoop(Game.loop(Scale.RATE, LoopDriver.UNCAPPED),
                                           () -> nanos,
                                           new Log(),
                                           scenes,
                                           render);
        final Launch launch = new Launch(inbox -> DeviceSet.of(),
                                         FakeAudioBackend::new,
                                         storage,
                                         DeveloperMode.OFF,
                                         null,
                                         () -> nanos,
                                         LoopDriver.UNCAPPED,
                                         false,
                                         null,
                                         DisplayMode.UNKNOWN,
                                         new Log());
        final RecordingBackend renderer = new RecordingBackend();
        final PlayServices services = PlayServices.of(launch,
                                                      RESOURCES,
                                                      renderer,
                                                      Strings.load(RESOURCES, Strings.REFERENCE),
                                                      AudioSetup.create(launch.audio().apply(loop.getInbox()),
                                                                        RESOURCES,
                                                                        new Log()),
                                                      loop::stop,
                                                      saves);
        menus = new MenuScenes(services,
                               scenes::switchTo,
                               FrameSwitch.frame(platform, frame, PLAY),
                               players,
                               false,
                               filter -> true,
                               Scale.RATE);
        menus.setOverlay(scenes::push, scenes::pop);
        LauncherStart.wire(menus,
                           new DisplayFilters(platform, renderer, launch.log()),
                           launch,
                           frame,
                           players,
                           scenes::switchTo,
                           CinematicEffects.NONE);
        platform.start(loop, loop.getInbox());
        platform.resize(SCREEN_WIDTH, SCREEN_HEIGHT);
        frame();
    }

    /**
     * Create the saves over a storage, silent.
     * 
     * @param storage The storage.
     * @return The saves.
     */
    private static Saves createSaves(MemoryProvider storage)
    {
        return new Saves(storage, new Log((level, message, error) ->
        {
            // Silent
        }));
    }

    /**
     * Get the stage file of a stage of the story of the game played.
     * 
     * @param id The id of the stage.
     * @return Its key.
     */
    ResourceKey getStageKey(String id)
    {
        return getRun().getStory().getStage(id).stage();
    }

    /**
     * Get the scenes of the menu.
     * 
     * @return The scenes.
     */
    MenuScenes getMenus()
    {
        return menus;
    }

    /**
     * Get the scene shown.
     * 
     * @return The scene.
     */
    Scene getActive()
    {
        return scenes.getActive();
    }

    /**
     * Get the scene of the play shown.
     * 
     * @return The scene.
     */
    PlayScene getScene()
    {
        return assertInstanceOf(PlayScene.class, scenes.getActive());
    }

    /**
     * Get the play of the stage loaded.
     * 
     * @return The play.
     */
    StagePlay getPlay()
    {
        return getScene().getPlay();
    }

    /**
     * Get the game of the story.
     * 
     * @return The game.
     */
    StoryRun getRun()
    {
        return getScene().getRun();
    }

    /**
     * Get what the player holds.
     * 
     * @param play The play.
     * @return What a stage gives to the next.
     */
    Kept getKept(StagePlay play)
    {
        return getKept(play, getRun());
    }

    /**
     * Get what the player holds in a play, also once it is ended and another scene is shown.
     * 
     * @param play The play.
     * @param run The game of the story of the play.
     * @return What a stage gives to the next.
     */
    static Kept getKept(StagePlay play, StoryRun run)
    {
        final Stock stock = play.getStock(0);
        return new Kept(stock.getHearts(),
                        stock.getLives(),
                        stock.getCrystals(),
                        stock.getSword(),
                        run.getContinues(),
                        stock.hasAmulet());
    }

    /**
     * Get the hero of the play.
     * 
     * @return The hero.
     */
    Hero getHero()
    {
        return getPlay().getHeroes().get(getPlay().getHero(0));
    }

    /**
     * Read the save written in the storage for a difficulty, as a new start of the game would.
     * 
     * @param difficulty The difficulty.
     * @return The progress.
     */
    Progress readSave(String difficulty)
    {
        return createSaves(storage).loadProgress(STORY, difficulty).orElseThrow();
    }

    /**
     * Start the story by the launcher menu, the first scene, whose mode is the story, then the introduction, skipped.
     */
    void start()
    {
        launch();
        startAgain();
    }

    /**
     * Start the story by the launcher menu that comes back, then the introduction, skipped.
     */
    void startAgain()
    {
        choose("menu.start");
        startMode();
    }

    /**
     * Resume the saved story by the row Continue of the launcher menu, the first scene: the play comes at once.
     */
    void resumeFromLauncher()
    {
        launch();
        choose("menu.continue");
        final Object launcher = scenes.getActive();
        tap(Key.SPACE);
        until(() -> scenes.getActive() != launcher, "the scene after the launcher menu");
        assertInstanceOf(PlayScene.class, scenes.getActive(), "neither introduction nor main menu");
    }

    /**
     * Wait for the launcher menu and move its cursor down to a row.
     * 
     * @param key The key of the text of the row.
     */
    private void choose(String key)
    {
        final LauncherScene launcher = awaitLauncher();
        final String label = launcher.getModel().text(key);
        for (int i = 0; i < ROWS && !label.equals(launcher.getPage().getCursorRow().getLabel()); i++)
        {
            tap(Key.DOWN);
        }
        assertEquals(label, launcher.getPage().getCursorRow().getLabel());
    }

    /**
     * Start the mode of the launcher menu, whose cursor is on its row, then skip the introduction. In the original game
     * start the game by the main menu, which the remake does not show.
     */
    void startMode()
    {
        tap(Key.SPACE);
        until(() -> scenes.getActive() instanceof CinematicScene, "the introduction");
        skipCinematic();
        if (menus.isOriginalGame())
        {
            chooseStartGame();
        }
        assertInstanceOf(PlayScene.class, scenes.getActive(), "the play");
    }

    /**
     * Put the game in the background, where the saves are written.
     */
    void toBackground()
    {
        saves.onForegroundChanged(false);
    }

    /**
     * Run a frame of the loop: a step of the scene shown, then its drawing.
     */
    void frame()
    {
        nanos += Math.round(Scale.STEP_SECONDS * NANOS);
        platform.iterate();
    }

    /**
     * Run frames until a condition holds.
     * 
     * @param condition The condition.
     * @param wait What is awaited.
     */
    void until(BooleanSupplier condition, String wait)
    {
        until(condition, LIMIT, wait);
    }

    /**
     * Run frames until a condition holds.
     * 
     * @param condition The condition.
     * @param limit The most frames.
     * @param wait What is awaited.
     */
    private void until(BooleanSupplier condition, int limit, String wait)
    {
        int frames = 0;
        while (!condition.getAsBoolean() && frames < limit)
        {
            frame();
            frames++;
        }
        assertTrue(condition.getAsBoolean(), wait);
    }

    /**
     * Tap a key: a frame with the key down, then a frame with the key up.
     * 
     * @param key The key.
     */
    void tap(int key)
    {
        players.get(0).getState().press(key);
        frame();
        players.get(0).getState().release(key);
        frame();
    }

    /**
     * Show the launcher menu, the first scene of the game.
     * 
     * @return The scene, shown.
     */
    LauncherScene launch()
    {
        scenes.switchTo(menus.start());
        return awaitLauncher();
    }

    /**
     * Wait for the launcher menu to be shown.
     * 
     * @return The scene, shown.
     */
    LauncherScene awaitLauncher()
    {
        until(() -> scenes.getActive() instanceof final LauncherScene launcher
                    && launcher.getFade().getState() == MenuFade.State.SHOWN,
              "the launcher menu");
        return (LauncherScene) scenes.getActive();
    }

    /**
     * Wait for a menu of the original to be shown.
     */
    void awaitMenu()
    {
        until(() -> scenes.getActive() instanceof final MenuScene menu
                    && menu.getPage() != null
                    && menu.getFade().getState() == MenuFade.State.SHOWN,
              "a menu");
    }

    /**
     * Skip the cinematic shown, the introduction or the extro, by its button, then wait for the next scene.
     */
    void skipCinematic()
    {
        final CinematicScene cinematic = assertInstanceOf(CinematicScene.class, scenes.getActive());
        players.get(0).getState().press(Key.SPACE);
        until(() -> cinematic.getPlayer().isSkipped(), "the cinematic skipped");
        players.get(0).getState().release(Key.SPACE);
        until(() -> scenes.getActive() != cinematic, "the scene after the cinematic");
    }

    /**
     * Choose "Start game" in the main menu, whose cursor starts on the row under it, and wait for the play.
     */
    void chooseStartGame()
    {
        awaitMenu();
        tap(Key.UP);
        assertEquals(0, ((MenuScene) scenes.getActive()).getPage().getCursor(), "the row Start game");
        tap(Key.SPACE);
        until(() -> scenes.getActive() instanceof PlayScene, "the play");
    }

    /**
     * Answer the question of the continue, whose cursor starts on YES.
     * 
     * @param yes {@code true} for YES, {@code false} for NO.
     */
    void answerContinue(boolean yes)
    {
        awaitMenu();
        if (!yes)
        {
            tap(Key.RIGHT);
        }
        tap(Key.SPACE);
    }

    /**
     * Start the game of the story of the options from the save of the storage: {@link MenuScenes#play()}, which no row
     * of the menu asks for.
     */
    void resume()
    {
        final Scene play = menus.play();
        scenes.switchTo(play);
        until(() -> scenes.getActive() == play, "the play");
    }

    /**
     * Write the save of a game at a place of the story, then start the game from it ({@link #resume()}).
     * 
     * @param id The id of the stage reached.
     * @param checkpoint The order of its farthest checkpoint.
     * @param kept The stock.
     */
    void resumeAt(String id, int checkpoint, Kept kept)
    {
        saves.setProgress(STORY, saves.getOptions().difficulty(), kept.toProgress(id, checkpoint));
        saves.write();
        resume();
    }

    /**
     * Pass the loading picture, if one is shown, with the fire button; the button is released before the play.
     * 
     * @return {@code true} if a loading picture was shown.
     */
    boolean passLoading()
    {
        final boolean shown = getScene().isLoading();
        int frames = 0;
        while (getScene().isLoading() && frames < LIMIT)
        {
            players.get(0).getState().press(Key.CONTROL_RIGHT);
            frame();
            players.get(0).getState().release(Key.CONTROL_RIGHT);
            if (getScene().isLoading())
            {
                frame();
            }
            frames++;
        }
        assertTrue(!getScene().isLoading(), "the loading picture passed");
        return shown;
    }

    /**
     * Wait for the end of the black steps of a load or a death.
     */
    void passBlack()
    {
        until(() -> !getPlay().isBlack(), "the end of the black steps");
    }

    /**
     * Strike forward as the player does, the fire button held then the stick pushed, the hero standing.
     * 
     * @return The hit points taken by the stroke.
     */
    int strike()
    {
        final InputState state = players.get(0).getState();
        state.press(Key.CONTROL_RIGHT);
        frame();
        state.press(Key.RIGHT);
        until(() -> getPlay().getFights().get(0).getStrength() > 0, "a stroke");
        state.release(Key.RIGHT);
        state.release(Key.CONTROL_RIGHT);
        return getPlay().getFights().get(0).getStrength();
    }

    /**
     * Put the hero in the exit of the level played, read from the level, that leads to a stage, then wait for the load
     * of the next stage.
     * 
     * @param id The id of the stage the exit leads to.
     */
    void takeExit(String id)
    {
        final LevelExit exit = findExit(StageFile.load(RESOURCES, getStageKey(id)).level());
        getPlay().place(0, exit.area().x() + exit.area().width() / 2.0, exit.area().y() + OVER);
        awaitNext(() ->
        {
            // Nothing to check.
        });
    }

    /**
     * Wait for the end of the stage: the load of the next one, or another scene.
     * 
     * @param check Called after each step of the stage.
     */
    void awaitNext(Runnable check)
    {
        final PlayScene scene = getScene();
        final int loads = scene.getLoads();
        int frames = 0;
        frame();
        while (scenes.getActive() == scene && scene.getLoads() == loads && frames < LIMIT)
        {
            check.run();
            frame();
            frames++;
        }
        assertTrue(scenes.getActive() != scene || scene.getLoads() == loads + 1, "the end of the stage");
    }

    /**
     * Find the exit of the level played that leads to a level.
     * 
     * @param level The level it leads to.
     * @return The first exit.
     */
    private LevelExit findExit(ResourceKey level)
    {
        for (final LevelLayer layer : getPlay().getStage().getLevel().layers())
        {
            if (layer instanceof final ObjectLayer objects)
            {
                for (final LevelExit exit : objects.exits())
                {
                    if (level.equals(exit.level()))
                    {
                        return exit;
                    }
                }
            }
        }
        throw new AssertionError("No exit to " + level.path());
    }

    /**
     * Find the record of a type in the objects of the stage played.
     * 
     * @param type The type.
     * @return The first record, {@code null} for none.
     */
    Placed findRecord(int type)
    {
        return findRecords(type).findFirst().orElse(null);
    }

    /**
     * Find the records of a type in the objects of the stage played.
     * 
     * @param type The type.
     * @return The records.
     */
    private Stream<Placed> findRecords(int type)
    {
        return getPlay().getStage().getObjects().records().stream().filter(placed -> placed.getType() == type);
    }

    /**
     * Find the record of the boss beside which the hero is held in the fight: the boss of 4-1, whose ground is full of
     * lava, and the helmsman at the far end of the airship 5-e.
     * 
     * @return The record, {@code null} for a boss that comes to the hero.
     */
    private Placed findStand()
    {
        final Placed stand;
        if (getPlay().getBossSwitch().isInPlace())
        {
            stand = findRecord(SegmentedRegistry.SEGMENTED_BOSS);
        }
        else if (getPlay().getBossSwitch().hasOwnMap())
        {
            // The helmsman is the guard with the most hit points, his first parameter.
            stand = findRecords(GunnerRegistry.AREA_GUARD).max(Comparator.comparingInt(placed -> placed.getParam(1)))
                                                          .orElse(null);
        }
        else
        {
            stand = null;
        }
        return stand;
    }

    /**
     * Bring the hero to the fight of the boss of the stage: in place for 4-1, near the record of its boss; else at the
     * boss point of the level, where he restarts after a death that takes him no life ({@link Hero#die}, without the hit of
     * the fight), since the flight of 6-1 creates his dragon at a restart only. 7-2 is the fight from its first step.
     */
    void reachBoss()
    {
        final StagePlay play = getPlay();
        final int point = BossPoints.getBossPointOrder(play.getStage());
        if (play.getBossSwitch().isInPlace())
        {
            final Placed boss = findStand();
            play.place(0, boss.getX() - BOSS_REACH, boss.getY());
        }
        else if (point != LevelProgress.NO_ORDER)
        {
            play.getProgress().setOrder(point);
            assertTrue(getHero().die(play.getPlace(0)));
            until(() -> play.getRestarts(0) == 1 && !play.isBlack(), "the restart at the boss point");
        }
        until(() -> play.getBossSwitch().isSwitched(), "the boss part");
    }

    /**
     * Beat the boss of the stage: the hero is kept alive, and at each step what can be hit is struck through
     * {@link Actor#strike(int, int)}, the call of a stroke of the sword.
     */
    void beatBoss()
    {
        final StagePlay play = getPlay();
        final Actors actors = play.getActors();
        final BossPart part = BossPart.get(actors);
        HeroSight.get(actors).setLook(new Downward());
        final Placed stand = findStand();
        int steps = 0;
        while (!part.isVictory() && steps < FIGHT)
        {
            play.getStock(0).setHitPoints(play.getStock(0).getHearts());
            if (stand != null)
            {
                play.place(0, stand.getX() - BOSS_REACH, stand.getY());
            }
            strike(actors, steps);
            frame();
            steps++;
        }
        assertTrue(part.isVictory(), "the boss beaten");
    }

    /**
     * Strike what can be hit, and the statue of 7-2 when its fight waits for it.
     * 
     * @param actors The actors.
     * @param steps The steps of the fight.
     */
    private static void strike(Actors actors, int steps)
    {
        final PhasedFight fight = PhasedFight.get(actors);
        if (fight.getState() == PhasedBoss.WAITING && actors.exists(fight.getStatue()) && steps % STATUE_STEPS == 0)
        {
            fight.hitStatue();
        }
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id) && actors.get(id).has(Actor.HITABLE))
            {
                actors.get(id).strike(STROKE, Actor.RIGHT);
            }
        }
    }

    /**
     * Stay without action during the steps of a load, which the game does not play, until its first step: the first of
     * a recorded route, which is played at once.
     * 
     * @param passed The steps of the load already passed.
     */
    void awaitFirstStep(long passed)
    {
        for (long step = passed; step < StagePlay.LOAD_WAIT; step++)
        {
            frame();
        }
        assertEquals(0, getPlay().getSimulation().getStepCount(), "the first step is the next one");
    }

    /**
     * Play the recorded route of a stage with the keys of the player, a step of the route in each frame, until its end.
     * 
     * @param id The id of the stage, {@code playtests/stage-<id>.json}, followed by {@code -hard} for its hard level.
     * @param end The end of the route.
     * @return The steps played.
     */
    int playRoute(String id, Predicate<StagePlay> end)
    {
        final ResourceKey key = new ResourceKey("playtests/stage-" + id + ".json");
        final JsonObject script = new JsonReader().read(RESOURCES.readBytes(key, MAX_SCRIPT), key.path()).asObject();
        final JsonArray events = script.get("input").asArray();
        final int steps = script.get("steps").asInt();
        final PlayScene scene = getScene();
        final StagePlay play = getPlay();
        final boolean[] down = new boolean[KEYS.length];
        int next = 0;
        int step = 0;
        while (step < steps && !end.test(play))
        {
            final boolean[] before = down.clone();
            while (next < events.size() && events.get(next).asObject().get("step").asInt() == step)
            {
                final JsonObject event = events.get(next).asObject();
                down[findAction(event.get("action").asString())] = event.get("down").asBoolean();
                next++;
            }
            hold(before, down);
            frame();
            step++;
            final int at = step;
            assertSame(scene, scenes.getActive(), () -> id + " left at step " + at);
            assertEquals(0, play.getRestarts(0), () -> id + ": a death before step " + at);
        }
        hold(down, new boolean[KEYS.length]);
        final double x = play.getPlace(0).getX();
        assertTrue(end.test(play), () -> id + ": the end of the route, reached x " + x);
        return step;
    }

    /**
     * Find the index of an action of a route by its name.
     * 
     * @param name The name.
     * @return The id of the action, the index of its key.
     */
    private static int findAction(String name)
    {
        for (int i = 0; i < KEYS.length; i++)
        {
            if (Actions.LIST.get(i).name().equals(name))
            {
                return i;
            }
        }
        throw new IllegalArgumentException(name);
    }

    /**
     * Press and release the keys that change.
     * 
     * @param before The keys down.
     * @param after The keys to have down.
     */
    private void hold(boolean[] before, boolean[] after)
    {
        for (int i = 0; i < KEYS.length; i++)
        {
            if (after[i] && !before[i])
            {
                players.get(0).getState().press(KEYS[i]);
            }
            else if (!after[i] && before[i])
            {
                players.get(0).getState().release(KEYS[i]);
            }
        }
    }

    /**
     * What a stage gives to the next.
     * 
     * @param hearts The most hearts.
     * @param lives The lives.
     * @param crystals The crystals.
     * @param sword The level of the sword.
     * @param continues The continues.
     * @param amulet {@code true} with the amulet.
     */
    record Kept(int hearts, int lives, int crystals, int sword, int continues, boolean amulet)
    {
        /**
         * Get the save of a stage reached with it.
         * 
         * @param stage The id of the stage.
         * @param checkpoint The order of the farthest checkpoint.
         * @return The progress saved: the hearts full, the tries a life more.
         */
        Progress toProgress(String stage, int checkpoint)
        {
            return new Progress(stage, checkpoint, hearts, hearts, lives + 1, continues, crystals, sword, 0L, amulet);
        }
    }

    /**
     * A look of the heroes that always gives the downward stroke of a jump, the one that hurts the demon of 7-2.
     */
    private static final class Downward implements HeroLook
    {
        /**
         * Create the look.
         */
        Downward()
        {
            super();
        }

        @Override
        public boolean isFacingRight(long hero)
        {
            return true;
        }

        @Override
        public int getFightType(long hero)
        {
            return PhasedBoss.DOWNWARD;
        }

        @Override
        public boolean isPushed(long hero)
        {
            return false;
        }
    }

    @Override
    public void close()
    {
        scenes.clear();
    }
}
