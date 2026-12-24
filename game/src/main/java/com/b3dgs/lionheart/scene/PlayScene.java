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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.debug.DebugView;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.TouchControls;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryLink;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.stage.StoryStage;
import com.b3dgs.lionheart.view.OriginalScreen;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The scene of the play, the one the launchers start on: a stage alone (the test level of a development build) or a
 * story in a difficulty from its saved progress. Each stage is a {@link StagePlay}, stepped with the actions of the
 * devices of each player and the touch controls of the first one, drawn by {@link PlayDrawing}, with its sounds and,
 * in a development build, the debug view. Each player has his view, side by side.
 * 
 * <p>
 * The flow of a story (game-loop.md, "Events"): a stage loads, shows its loading picture until the fire button if its
 * rules name one, then plays; an exit ends it, the progress is saved (requirement P2) and the stage of the link of the
 * story loads; a death restarts at the farthest checkpoint; with no try left a continue is spent, the stage going on
 * from its start, or without one the game starts again from the first stage. A stage alone gives its tries back at a
 * game over. The question of the continue of the menu is an overlay of this scene: the play stays alive under it,
 * neither stepped nor drawn, and goes on in the same stage after a YES (game-loop.md, "Game over and continue": a
 * restart without load).
 * </p>
 * 
 * <p>
 * A stage whose link leads without interruption to a stage it meets is not ended by its exit: the next stage, loaded
 * during the play, goes on in the same play ({@link PassageRun}, docs/remake/passage.md).
 * </p>
 * 
 * <p>
 * Before it draws, the scene asks for the logical frame of what it draws: the frame of the play, or the one of the
 * other scenes while a loading picture is shown ({@link MenuScenes#getSceneSize(ViewSize)}, 320 x 240 in the view of
 * the original, owner 2026-12-24); so the play gets its frame back after the continue shown over it.
 * </p>
 */
// CHECKSTYLE OFF: ClassFanOutComplexity
public final class PlayScene implements Scene
// CHECKSTYLE ON: ClassFanOutComplexity
{
    /** The time of the stage of a stage mode that is not ended. */
    public static final long NOT_ENDED = -1L;

    /** The frame, cleared by the loop before each rendering. */
    private final CommandBuffer frame;
    /** The size of the frame. */
    private final ViewSize size;
    /** The players. */
    private final List<Player> players;
    /** The services of the launcher. */
    private final PlayServices services;
    /** What is played. */
    private final PlaySetup setup;
    /** The actions of each player in a step. */
    private final List<ActionFrame> inputs = new ArrayList<>();
    /** The views of the players. */
    private final List<PlayerView> views;
    /** The game of the story, {@code null} for a stage alone. */
    private StoryRun run;
    /** The stage loaded, {@code null} until entered. */
    private PlayStage stage;
    /** The play of the stage, {@code null} until entered. */
    private StagePlay play;
    /** The sounds, {@code null} outside the scene. */
    private Sounds sounds;
    /** The touch controls, {@code null} for none. */
    private PlayTouch touch;
    /** The debug view, {@code null} outside a development build. */
    private DebugView debug;
    /** The loading picture shown, {@code null} when none. */
    private PlayLoading loading;
    /** {@code true} for the original display. */
    private final boolean original;
    /** The loads of a stage since the scene was entered. */
    private final PlayLoads loads = PlayLoads.create();
    /** {@code true} once the scene asked another one of the menu. */
    private boolean leaving;
    /** {@code true} while the menu asks the question of the continue: the play is not stepped. */
    private boolean asking;
    /** {@code true} from the question of the continue until the play is updated again: nothing is drawn. */
    private boolean covered;
    /** The load awaiting its loading picture, {@code null} for none. */
    private PendingLoad pending;
    /** The play closed by a load, its cheat mode kept in the next one, {@code null} for none. */
    private StagePlay previous;
    /** How the stage of a stage mode starts, {@code null} for the start of a stage alone. */
    private StageStart alone;
    /** Told when the stage of a stage mode ends or is quit, {@code null} outside a stage mode. */
    private Runnable told;
    /** The time of the play since the scene was entered. */
    private final SpeedrunClock clock = SpeedrunClock.create();
    /** The run of the speedrun, {@code null} outside this mode. */
    private Speedrun speedrun;

    /**
     * Create the scene.
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param players The players, by index, at least one.
     * @param services The services of the launcher.
     * @param setup What is played.
     * @throws IllegalArgumentException If there is no player.
     */
    public PlayScene(CommandBuffer frame, ViewSize size, List<Player> players, PlayServices services, PlaySetup setup)
    {
        this(frame, size, players, services, setup, false);
    }

    /**
     * Create the scene, in the original display or in the view of the frame.
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param players The players, by index, at least one.
     * @param services The services of the launcher.
     * @param setup What is played.
     * @param original {@code true} for the original display: the views share the picture of 280 x 208 placed in the
     *            frame as the Amiga placed it ({@link OriginalScreen}), the rest of the frame black; {@code false} for
     *            views that share the whole frame.
     * @throws IllegalArgumentException If there is no player.
     */
    public PlayScene(CommandBuffer frame,
                     ViewSize size,
                     List<Player> players,
                     PlayServices services,
                     PlaySetup setup,
                     boolean original)
    {
        super();

        if (players.isEmpty())
        {
            throw new IllegalArgumentException("A play needs a player");
        }
        this.frame = frame;
        this.size = size;
        this.players = List.copyOf(players);
        this.services = services;
        this.setup = setup;
        this.original = original;
        views = original ? splitOriginal(players.size()) : PlayTouch.split(size, players.size());
        for (int player = 0; player < players.size(); player++)
        {
            inputs.add(new ActionFrame(Actions.LIST));
        }
    }

    /**
     * Get the size of the frame of the loading pictures, from the size of the frame.
     * 
     * @return 320 x 240 in the view of the original, else the frame.
     */
    private ViewSize getLoadingSize()
    {
        return MenuScenes.getSceneSize(size);
    }

    /**
     * Tell if the scene plays in the original mode, every wait of the original kept
     * ({@link MenuScenes#isOriginalMode()}): the original display or the view of the original.
     * 
     * @return {@code true} in the original mode.
     */
    private boolean isOriginalTimings()
    {
        return original || MenuScenes.isOriginalView(size);
    }

    /**
     * Create the views of the original display, at the place of a stage with two playfields until a stage is loaded.
     * 
     * @param players The number of players.
     * @return The views, by player.
     */
    private static List<PlayerView> splitOriginal(int players)
    {
        final List<PlayerView> views = new ArrayList<>(players);
        for (int player = 0; player < players; player++)
        {
            views.add(new PlayerView(player, OriginalScreen.getViewport(OriginalScreen.getLeftTwo(), player, players)));
        }
        return views;
    }

    /**
     * Place the views of the original display at the left of the picture of the loaded stage: it depends on its
     * playfields (copper.md, "Screen").
     */
    private void placeOriginal()
    {
        final int left = play.getStage().getParts().hasTwoPlayfields() ? OriginalScreen.getLeftTwo()
                                                                   : OriginalScreen.getLeftOne();
        for (int player = 0; player < views.size(); player++)
        {
            views.get(player).getView().setViewport(OriginalScreen.getViewport(left, player, views.size()));
        }
    }

    /**
     * Get the play of the stage.
     * 
     * @return The play, {@code null} before {@link #enter()} and while a loading picture fades in before the load.
     */
    public StagePlay getPlay()
    {
        return play;
    }

    /**
     * Get the game of the story.
     * 
     * @return The game, {@code null} for a stage alone.
     */
    public StoryRun getRun()
    {
        return run;
    }

    /**
     * Tell once that a stage was loaded since the last call: the time the load took is not caught up by the loop
     * ({@link Startup}), so the fades of the loading picture are seen from their first step.
     * 
     * @return {@code true} if a stage was loaded since the last call.
     */
    boolean takeLoaded()
    {
        return loads.take();
    }

    /**
     * Tell if the loading picture is shown.
     * 
     * @return {@code true} while it shows.
     */
    public boolean isLoading()
    {
        return loading != null;
    }

    /**
     * Get the loads of a stage since the scene was entered.
     * 
     * @return The count, 1 after {@link #enter()}.
     */
    public int getLoads()
    {
        return loads.getCount();
    }

    /**
     * Get the sounds of the play.
     * 
     * @return The sounds, {@code null} outside the scene.
     */
    Sounds getSounds()
    {
        return sounds;
    }

    /**
     * Get the touch controls.
     * 
     * @return The controls, {@code null} if the launcher has no touch.
     */
    public TouchControls getTouch()
    {
        return touch == null ? null : touch.getControls();
    }

    /**
     * Make this scene the play of a stage mode: the stage alone starts as told, and when it ends, by an exit or the
     * victory over its boss, the scene is left, without the stage starting again; a quit leaves it too. The listener
     * switches to the scene that follows and reads {@link #getResult()}.
     * 
     * @param start How the stage starts: its levels, the strength of the strokes, the story of its boss parts.
     * @param listener Told when the stage ended or was quit.
     * @return This scene.
     * @throws IllegalArgumentException If the scene plays a story.
     */
    public PlayScene alone(StageStart start, Runnable listener)
    {
        if (setup.isStory())
        {
            throw new IllegalArgumentException("A stage mode plays a stage alone");
        }
        alone = start;
        told = listener;
        return this;
    }

    /**
     * Make the stage of the stage mode a run of the speedrun (docs/remake/speedrun.md): its clock is drawn over the
     * play, and what its end tells is shown before the scene is left.
     * 
     * @param run The run.
     * @return This scene.
     */
    PlayScene against(Speedrun run)
    {
        speedrun = run;
        return this;
    }

    /**
     * Get the time of the stage of a stage mode, for the listener of its end.
     * 
     * @return The steps played until the stage ended, the loading pictures and the prompts (the pause) left out;
     *         {@link #NOT_ENDED} after a quit, and once the cheat mode was on (it changes the stage and the hero).
     *         While the stage is played, the steps played so far.
     */
    public long getResult()
    {
        return clock.getSteps();
    }

    /**
     * Tell if the run of the speedrun is ended: what its end tells is shown over the last picture of the play.
     * 
     * @return {@code true} from the end of its stage.
     */
    private boolean isRunEnded()
    {
        return speedrun != null && speedrun.isEnded();
    }

    /**
     * Run a step of the end of the speedrun: the play stands still, its sounds go on, and a button leaves the scene.
     * 
     * @param input The actions of the player.
     */
    private void stepRunEnd(ActionFrame input)
    {
        play.getMusic().awaitJingle();
        if (speedrun.step(input))
        {
            leave(told);
        }
    }

    /**
     * Get how the stage played alone starts.
     * 
     * @return The start of the stage mode, else the start of the stage at once in its normal levels.
     */
    private StageStart startAlone()
    {
        return alone != null ? alone : StageStart.of(setup.stage());
    }

    /**
     * Run a step with the actions of each player: the loading picture, else the play and the flow of the story; a stage
     * ended by a victory awaits the first end of its jingle, the play stopped. Nothing runs while the menu asks the
     * question of the continue.
     * 
     * @param actions The actions of each player.
     */
    public void step(List<ActionFrame> actions)
    {
        if (asking)
        {
            return;
        }
        if (loading != null)
        {
            stepLoading(actions.get(0));
        }
        else if (isRunEnded())
        {
            stepRunEnd(actions.get(0));
        }
        else if (play.isEnded() && play.getMusic().isJinglePlaying())
        {
            play.getMusic().awaitJingle();
        }
        else
        {
            stepPlay(actions);
        }
    }

    /**
     * Run a step of the play, count it, then follow the cheat mode, the flow of the story and the passage.
     * 
     * @param actions The actions of each player.
     */
    private void stepPlay(List<ActionFrame> actions)
    {
        if (play.step(actions))
        {
            stage.step();
        }
        if (!leaving)
        {
            clock.step(play);
        }
        if (!stepCheats())
        {
            stepFlow();
        }
        if (stage != null && loading == null)
        {
            stage.stepPassage();
        }
    }

    /**
     * End the stage by the exit taken, or pass to the next stage in the same play
     * ({@link PlayStage#pass(LevelExit, java.util.function.Consumer)}).
     * 
     * @param exit The exit taken, {@code null} after a boss.
     */
    private void end(LevelExit exit)
    {
        if (!stage.pass(exit, this::follow))
        {
            endStage(exit);
        }
        else if (original)
        {
            placeOriginal();
        }
    }

    /**
     * Follow a link to the stage passed to: the stock is taken, the progress written.
     * 
     * @param link The link.
     */
    private void follow(StoryLink link)
    {
        run.take(play.getStock(0));
        run.follow(link);
        StorySaves.keep(services.saves(), setup, run, true);
    }

    /**
     * Get the stage loaded.
     * 
     * @return The stage, {@code null} until entered.
     */
    PlayStage getStage()
    {
        return stage;
    }

    /**
     * Run a step of the loading picture: the stage loaded once the picture is shown, then the button awaited in the
     * original mode, else the picture left as soon as the stage is loaded (owner 2026-12-24), the music of the stage
     * started once the picture is gone.
     * 
     * @param input The actions of the first player.
     */
    private void stepLoading(ActionFrame input)
    {
        final boolean done = loading.step(input);
        if (pending != null && loading.isLoadTime())
        {
            loadPending();
        }
        if (pending == null && !isOriginalTimings())
        {
            loading.leave();
        }
        if (done)
        {
            loading.close();
            loading = null;
            play.getMusic().setSounds(sounds);
        }
    }

    /**
     * Follow the flow of the story after a step: the quit, the end of the stage, the game over, a checkpoint saved.
     */
    private void stepFlow()
    {
        if (play.isQuitWanted())
        {
            quit();
        }
        else if (play.isEnded())
        {
            end(play.getExit());
        }
        else if (play.isGameOver())
        {
            gameOver();
        }
        else if (run != null && play.getProgress().getOrder() != run.getCheckpoint())
        {
            run.setCheckpoint(play.getProgress().getOrder());
            run.take(play.getStock(0));
            StorySaves.keep(services.saves(), setup, run, false);
        }
    }

    /**
     * Follow the cheat mode: the stage of a stage key, the extro after the pose.
     * 
     * @return {@code true} if it loads a stage or leaves the play.
     */
    private boolean stepCheats()
    {
        final String id = play.getCheats().takeStage();
        if (id != null)
        {
            jump(id);
        }
        else if (play.getCheats().isExtro())
        {
            extro();
        }
        return id != null || play.getCheats().isExtro();
    }

    /**
     * Jump to a stage by a key of the cheat mode (game-loop.md, "Cheat mode", "Jump to a stage"): the sword, the
     * amulet, the crystals and the lives are kept; a stage alone becomes the stage of the original story.
     * 
     * @param id The id of the stage in the story.
     */
    private void jump(String id)
    {
        if (run == null)
        {
            load(StageStart.ofStory(services.resources(), id), null);
        }
        else
        {
            run.take(play.getStock(0));
            run.jump(id);
            StorySaves.keep(services.saves(), setup, run, false);
            loadStory();
        }
    }

    /**
     * Play the extro after the pose of the key 5 of the cheat mode, with the ending of the amulet held: the menu
     * shows it, else the play is quit. A stage mode has no extro: its scene is left for the launcher menu.
     */
    private void extro()
    {
        final boolean amulet = play.getStock(0).hasAmulet();
        if (told != null)
        {
            leave(told);
        }
        else if (services.menus() != null)
        {
            final MenuScenes menus = services.menus();
            leave(() -> menus.end(amulet));
        }
        else
        {
            leave(this::quit);
        }
    }

    /**
     * Quit the play: back to the launcher menu from a stage mode, else to the main menu, else the application.
     */
    private void quit()
    {
        if (told != null)
        {
            clock.cancel();
            leave(told);
        }
        else if (services.menus() != null)
        {
            leave(services.menus()::toTitle);
        }
        else if (services.quit() != null)
        {
            services.quit().run();
        }
    }

    /**
     * End the stage by an exit or by the victory over its boss: the stock is kept, the link of the story followed (the
     * link of the victory of the boss part after a boss), the progress written, the next stage loaded. A stage alone
     * starts again; the scene of a stage mode is left, its steps kept.
     * 
     * @param exit The exit taken, {@code null} after a boss.
     */
    private void endStage(LevelExit exit)
    {
        if (run == null)
        {
            endAlone();
            return;
        }
        if (play.isBossVictory())
        {
            run.take(play.getStock(0));
            run.followBossVictory();
        }
        else
        {
            run.take(play.getStock(play.getProgress().getExitPlayer()));
            final StoryLink link = run.chooseLink(exit.level(), this::getLevelOf);
            run.follow(link);
        }
        final boolean ended = run.isEnded();
        final boolean amulet = run.hasAmulet();
        if (ended)
        {
            run.newGame();
        }
        StorySaves.keep(services.saves(), setup, run, true);
        if (ended && services.menus() != null)
        {
            final MenuScenes menus = services.menus();
            leave(run.getStory().ending() ? () -> menus.end(amulet) : menus::toLauncher);
        }
        else
        {
            loadStory();
        }
    }

    /**
     * End a stage played alone: a run of the speedrun that has a time tells it first; the scene of a stage mode is
     * left, its steps kept; else the stage starts again.
     */
    private void endAlone()
    {
        if (speedrun != null && clock.hasTime() && !leaving)
        {
            speedrun.end(clock.getSteps());
        }
        else if (told != null)
        {
            leave(told);
        }
        else
        {
            load(startAlone(), null);
        }
    }

    /**
     * Leave the play for a scene of the menu: the progress is written, then the scene is asked, once.
     * 
     * @param next Asks the scene of the menu.
     */
    private void leave(Runnable next)
    {
        if (!leaving)
        {
            leaving = true;
            if (run != null)
            {
                StorySaves.keep(services.saves(), setup, run, true);
            }
            next.run();
        }
    }

    /**
     * Get the level file of a stage of the story, as the exits name it.
     * 
     * @param id The id of the stage.
     * @return The key of its level file, {@code null} for none.
     */
    private ResourceKey getLevelOf(String id)
    {
        final StoryStage storyStage = run.getStory().getStage(id);
        return storyStage == null ? null : StageFile.load(services.resources(), storyStage.stage()).level();
    }

    /**
     * Go on after a game over: a continue, or a new game. A stage alone gives the tries of a new game back.
     */
    private void gameOver()
    {
        if (run == null)
        {
            for (int player = 0; player < players.size(); player++)
            {
                play.getStock(player).setLives(Stock.LIVES_NEW_GAME);
            }
            play.continueGame();
        }
        else if (services.menus() != null)
        {
            askContinue();
        }
        else if (run.useContinue())
        {
            continueStage();
            StorySaves.keep(services.saves(), setup, run, false);
        }
        else
        {
            StorySaves.keep(services.saves(), setup, run, true);
            loadStory();
        }
    }

    /**
     * Go on in the same stage after a continue is spent: the stock of the continue given to each player, the stage kept
     * as it is, its music from the start (game-loop.md, "Game over and continue").
     */
    private void continueStage()
    {
        for (int player = 0; player < players.size(); player++)
        {
            run.give(play.getStock(player));
            play.getPanel(player).refresh();
        }
        play.continueGame();
    }

    /**
     * Go on after a game over in the menu: the question of the continue when credits are left, else the game over.
     * The question is shown over this scene, silent and black meanwhile. A continue is spent when the player answers
     * YES, and the same stage goes on; a NO, a time out and no credit start a new game (TO BE DEFINED, docs/game.md
     * "Flow of a story"), shown by the game over, then the main menu.
     */
    private void askContinue()
    {
        if (leaving)
        {
            return;
        }
        leaving = true;
        final MenuScenes menus = services.menus();
        if (run.getContinues() > 0)
        {
            asking = true;
            covered = true;
            silence();
            menus.askContinue(run.getContinues(), yes -> answerContinue(menus, yes.booleanValue()));
        }
        else
        {
            answerContinue(menus, false);
        }
    }

    /**
     * Tell what the answer to the continue does to the game and the save.
     * 
     * @param menus The scenes of the menu.
     * @param yes {@code true} to spend a continue and play on, {@code false} to start a new game.
     */
    private void answerContinue(MenuScenes menus, boolean yes)
    {
        asking = false;
        if (yes)
        {
            leaving = false;
            run.useContinue();
            continueStage();
        }
        else
        {
            run.newGame();
        }
        StorySaves.keep(services.saves(), setup, run, true);
        if (yes)
        {
            menus.toPlay();
        }
        else
        {
            menus.gameOver();
        }
    }

    /**
     * Load the stage reached by the game of the story, at its farthest checkpoint.
     */
    private void loadStory()
    {
        final DifficultyFile difficulty = run.getDifficulty();
        load(new StageStart(run.getStage().stage(),
                            difficulty.levels(),
                            difficulty.strength(),
                            run.getCheckpoint(),
                            true,
                            setup.story(),
                            run.hasAmulet()),
             run);
    }

    /**
     * Load a stage: the music stopped, its loading picture, its play and drawing, the stock of the game. A stage with a
     * loading picture is loaded once the picture and its text have faded in, before the button is awaited
     * (game-loop.md, "Load of a stage", step 3.2, owner 2026-12-21): {@link #loadPending()}.
     * 
     * @param start How the stage starts.
     * @param game The game of the story, {@code null} for a stage alone.
     */
    private void load(StageStart start, StoryRun game)
    {
        if (play != null)
        {
            previous = play;
        }
        closePlay();
        loads.start();
        loading = game != null ? PlayLoading.create(services, start, getLoadingSize()) : null;
        if (loading != null)
        {
            pending = new PendingLoad(start, game);
        }
        else
        {
            loadStage(start, game);
            play.getMusic().setSounds(sounds);
        }
    }

    /**
     * Load the stage awaited by the loading picture, once the picture is shown.
     */
    private void loadPending()
    {
        final PendingLoad load = pending;
        pending = null;
        loadStage(load.start(), load.game());
    }

    /**
     * Load the files of a stage: its play and drawing, the stock of the game, the cheat mode of the play before.
     * 
     * @param start How the stage starts.
     * @param game The game of the story, {@code null} for a stage alone.
     */
    private void loadStage(StageStart start, StoryRun game)
    {
        stage = new PlayStage(services, start, players, views, size);
        play = stage.getPlay();
        keepCheats();
        if (original)
        {
            placeOriginal();
        }
        if (game != null)
        {
            for (int player = 0; player < players.size(); player++)
            {
                game.give(play.getStock(player));
                play.getPanel(player).refresh();
            }
        }
        // Its font is in the sheets of the stage, which leave with it.
        debug = services.development() ? new DebugView(services.resources(), stage.getGroup()) : null;
        if (speedrun != null)
        {
            speedrun.open(play, clock, services, stage.getCache());
        }
        stage.startPassage(services, run, sounds, size.height());
        loads.end();
    }

    /**
     * Keep the cheat mode of the play before in the play loaded.
     */
    private void keepCheats()
    {
        if (previous != null)
        {
            play.setCheats(previous.getCheats());
            previous = null;
        }
    }

    /**
     * Close the play of the stage and its drawing, its music stopped: the music and the sounds are off before a load
     * (game-loop.md, "Load of a stage", point 1), so neither the jingle of a victory nor the song of the stage left is
     * heard over the loading picture of the next one.
     */
    private void closePlay()
    {
        if (sounds != null)
        {
            sounds.stop();
        }
        if (loading != null)
        {
            loading.close();
            loading = null;
        }
        pending = null;
        if (speedrun != null)
        {
            speedrun.close();
        }
        if (stage != null)
        {
            stage.close();
            stage = null;
            play = null;
        }
    }

    /**
     * Ask for the logical size of the frame drawn, before the frame is written: the frame of the play, or the one of
     * the loading pictures, given back after a scene shown over the play (the continue) or before it. The frame keeps
     * its size when the platform refuses it or there are no scenes of the menu to switch it.
     * 
     * @param wanted The size asked for.
     */
    private void resizeFrame(ViewSize wanted)
    {
        final MenuScenes menus = services.menus();
        if (menus != null)
        {
            menus.resizeFrame(wanted);
        }
    }

    @Override
    public void enter()
    {
        resizeFrame(size);
        sounds = services.audio().createSounds();
        if (services.touch() != null)
        {
            touch = new PlayTouch(services.touch(), size, services.textures());
        }
        if (setup.isStory())
        {
            run = StorySaves.start(services, setup);
            StorySaves.keep(services.saves(), setup, run, false);
            loadStory();
        }
        else
        {
            load(startAlone(), null);
        }
    }

    /**
     * Stop the sounds and give the pointer back: the scene is left, or covered by the question of the continue.
     */
    private void silence()
    {
        if (services.pointer() != null)
        {
            services.pointer().hold(false);
        }
        if (sounds != null)
        {
            sounds.stop();
        }
    }

    @Override
    public void update(double stepSeconds)
    {
        covered = asking;
        for (int player = 0; player < players.size(); player++)
        {
            final InputState state = players.get(player).getState();
            final ActionFrame input = inputs.get(player);
            state.advance();
            input.clear();
            state.capture(input);
            if (player == 0 && touch != null)
            {
                touch.apply(state, input);
            }
            if (play != null && loading == null && !asking)
            {
                play.getCheats().readPointer(play, player, state, services.pointer());
            }
            else if (services.pointer() != null)
            {
                services.pointer().hold(false);
            }
        }
        step(inputs);
    }

    /**
     * Draw the play with the hints of its stage, the clock of the speedrun, the touch controls and the debug view.
     * 
     * @param alpha The part of the step to draw at.
     */
    private void renderPlay(double alpha)
    {
        stage.render(frame, alpha);
        if (speedrun != null)
        {
            speedrun.render(frame);
        }
        if (touch != null)
        {
            touch.render(frame);
        }
        if (debug != null && !play.isBlack())
        {
            debug.render(frame, play.getSimulation(), play.getHeroes(), play.getFights(), play.getActors(), views);
        }
    }

    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        if (loading != null)
        {
            resizeFrame(getLoadingSize());
            loading.render(frame);
        }
        else if (!covered)
        {
            resizeFrame(size);
            // Nothing moves between two steps once the run is ended.
            renderPlay(isRunEnded() ? 1.0 : alpha);
        }
    }

    @Override
    public void exit()
    {
        silence();
        if (sounds != null)
        {
            sounds.close();
            sounds = null;
        }
        if (touch != null)
        {
            touch.close();
            touch = null;
        }
        closePlay();
    }

    /**
     * The load of a stage awaiting its loading picture.
     * 
     * @param start How the stage starts.
     * @param game The game of the story, {@code null} for a stage alone.
     */
    private record PendingLoad(StageStart start, StoryRun game)
    {
        // Values only
    }
}
