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

import java.util.List;
import java.util.stream.IntStream;

import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.network.SessionEnd;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.Passage;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryLink;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.stage.StoryStage;

/**
 * What follows the steps of a {@link PlayScene}: the flow of its story or the end of its stage alone, the cheat mode
 * keys that load a stage, the quit, the game over with its continue, and the end of a run whose time counts.
 */
final class PlayFlow
{
    /** The players. */
    private final List<Player> players;
    /** The services of the launcher. */
    private final PlayServices services;
    /** What is played. */
    private final PlaySetup setup;
    /** The stage held by the scene. */
    private final CurrentStage current;
    /** The time of the play. */
    private final SpeedrunClock clock;
    /** The game of the story, {@code null} for a stage alone. */
    private StoryRun run;
    /** {@code true} once the scene asked another one of the menu. */
    private boolean leaving;
    /** {@code true} while the menu asks the question of the continue: the play is not stepped. */
    private boolean asking;
    /** {@code true} from the question of the continue until the play is updated again: nothing is drawn. */
    private boolean covered;
    /** How the stage of a stage mode starts, {@code null} for the start of a stage alone. */
    private StageStart alone;
    /** Told when the stage of a stage mode ends or is quit, {@code null} outside a stage mode. */
    private Runnable told;
    /** The run of a mode whose time counts, {@code null} outside them. */
    private ModeRun modeRun;
    /** The network of the player who hosts, {@code null} for a game on this machine only. */
    private HostLink link;

    /**
     * Create the flow.
     * 
     * @param players The players, by index.
     * @param services The services of the launcher.
     * @param setup What is played.
     * @param current The stage held by the scene.
     * @param clock The time of the play.
     */
    PlayFlow(List<Player> players,
             PlayServices services,
             PlaySetup setup,
             CurrentStage current,
             SpeedrunClock clock)
    {
        super();

        this.players = players;
        this.services = services;
        this.setup = setup;
        this.current = current;
        this.clock = clock;
    }

    /**
     * Load the first stage: that of the saved progress of the story, else the stage alone.
     */
    void enter()
    {
        if (setup.isStory())
        {
            run = StorySaves.start(services, setup, players.size());
            StorySaves.keep(services.saves(), setup, run, false);
            loadStory();
        }
        else
        {
            announce(startAlone(), null);
            current.load(startAlone(), null);
        }
    }

    /**
     * Make the flow that of a stage mode.
     * 
     * @param start How the stage starts.
     * @param listener Told when the stage ended or was quit.
     * @throws IllegalArgumentException If the flow is that of a story.
     */
    void alone(StageStart start, Runnable listener)
    {
        if (setup.isStory())
        {
            throw new IllegalArgumentException("A stage mode plays a stage alone");
        }
        alone = start;
        told = listener;
    }

    /**
     * Make the play the one of the host of a network game.
     * 
     * @param network The network of the host.
     */
    void setLink(HostLink network)
    {
        link = network;
    }

    /**
     * Make the stage of the stage mode a run whose time counts.
     * 
     * @param against The run.
     */
    void setModeRun(ModeRun against)
    {
        modeRun = against;
    }

    /**
     * Get the game of the story.
     * 
     * @return The game, {@code null} for a stage alone.
     */
    StoryRun getRun()
    {
        return run;
    }

    /**
     * Tell if the scene asked another one of the menu.
     * 
     * @return {@code true} once it did.
     */
    boolean isLeaving()
    {
        return leaving;
    }

    /**
     * Tell if the menu asks the question of the continue.
     * 
     * @return {@code true} while it asks.
     */
    boolean isAsking()
    {
        return asking;
    }

    /**
     * Tell if the play is covered by the question of the continue.
     * 
     * @return {@code true} from the question until the play is updated again.
     */
    boolean isCovered()
    {
        return covered;
    }

    /**
     * Follow an update of the scene: the play is covered while the question is asked.
     */
    void update()
    {
        covered = asking;
    }

    /**
     * Tell if the run of the mode is ended: what its end tells is shown over the last picture of the play.
     * 
     * @return {@code true} from the end of its stage.
     */
    boolean isRunEnded()
    {
        return modeRun != null && modeRun.isEnded();
    }

    /**
     * Run a step of the end of the run: the play stands still, its sounds go on, and a button leaves the scene.
     * 
     * @param inputs The actions of each player.
     */
    void stepRunEnd(List<ActionFrame> inputs)
    {
        current.getPlay().getMusic().awaitJingle();
        if (modeRun.step(inputs))
        {
            tell(SessionEnd.FINISHED);
            leave(told);
        }
    }

    /**
     * Get the stock of each player of the play: each keeps his own to the next stage.
     * 
     * @return The stocks, by index of the player.
     */
    private List<Stock> getStocks()
    {
        final StagePlay play = current.getPlay();
        return IntStream.range(0, play.getPlayerCount()).mapToObj(play::getStock).toList();
    }

    /**
     * Get how the stage played alone starts.
     * 
     * @return The start of the stage mode, else the start of the stage at once in the levels its key names,
     *         the normal ones for its stage file.
     */
    private StageStart startAlone()
    {
        return alone != null ? alone : StageStart.ofLevel(services.resources(), setup.stage());
    }

    /**
     * Follow the flow of the story after a step: the quit, the end of the stage, the game over, a checkpoint saved.
     */
    void stepFlow()
    {
        if (!current.getPlay().isStepped())
        {
            current.getPlay().getMusic().followStill();
        }
        if (current.getPlay().isQuitWanted())
        {
            quit();
        }
        else if (current.getPlay().isEnded())
        {
            end(current.getPlay().getExit());
        }
        else if (current.getPlay().isGameOver())
        {
            gameOver();
        }
        else if (run != null && current.getPlay().getProgress().getOrder() != run.getCheckpoint())
        {
            run.setCheckpoint(current.getPlay().getProgress().getOrder());
            run.take(getStocks());
            StorySaves.keep(services.saves(), setup, run, false);
        }
    }

    /**
     * Follow the cheat mode: the stage of a stage key, the extro after the pose.
     * 
     * @return {@code true} if it loads a stage or leaves the play.
     */
    boolean stepCheats()
    {
        final String id = current.getPlay().getCheats().takeStage();
        if (id != null)
        {
            jump(id);
        }
        else if (current.getPlay().getCheats().isExtro())
        {
            extro();
        }
        return id != null || current.getPlay().getCheats().isExtro();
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
            current.load(StageStart.ofStory(services.resources(), id), null);
        }
        else
        {
            run.take(getStocks());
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
        final boolean amulet = getStocks().stream().anyMatch(Stock::hasAmulet);
        tell(amulet ? SessionEnd.FINISHED_AMULET : SessionEnd.FINISHED);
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
     * Quit the play: back to the launcher menu from a stage mode, else to the menu of the story, else the application.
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
            leave(link == null ? services.menus()::toTitle : services.menus()::toLauncher);
        }
        else if (services.quit() != null)
        {
            services.quit().run();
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
        if (!current.getStage().pass(exit, this::follow))
        {
            endStage(exit);
        }
        else
        {
            current.placeOriginal();
        }
    }

    /**
     * Follow a link to the stage passed to: the stock is taken, the progress written.
     * 
     * @param link The link.
     */
    private void follow(StoryLink link)
    {
        run.take(getStocks());
        run.follow(link);
        StorySaves.keep(services.saves(), setup, run, true);
    }

    /**
     * End the stage by an exit or by the victory over its boss: the stock is kept, the link of the story followed (the
     * link of the victory of the boss part after a boss), the progress written, the next stage loaded by the passage
     * that the link names. A stage alone starts again; the scene of a stage mode is left, its steps kept.
     * 
     * @param exit The exit taken, {@code null} after a boss.
     */
    private void endStage(LevelExit exit)
    {
        if (run == null)
        {
            endAlone(true);
            return;
        }
        run.take(getStocks());
        final StoryLink followed;
        if (current.getPlay().getBossSwitch().isEnded())
        {
            followed = run.followBossVictory();
        }
        else
        {
            followed = run.chooseLink(exit.level(), this::getLevelOf);
            run.follow(followed);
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
            tell(amulet ? SessionEnd.FINISHED_AMULET : SessionEnd.FINISHED);
            leave(run.getStory().ending() ? () -> menus.end(amulet) : menus::toLauncher);
        }
        else
        {
            loadStory(ended ? null : followed.passage());
        }
    }

    /**
     * End a stage played alone: a run that has a time tells it first; the scene of a stage mode is left, its steps
     * kept; else the stage starts again.
     * 
     * @param won {@code true} at the end of the stage, {@code false} at the defeat in an arena.
     */
    private void endAlone(boolean won)
    {
        if (modeRun != null && clock.hasTime() && !leaving)
        {
            modeRun.end(clock.getSteps(), won);
        }
        else if (told != null)
        {
            tell(SessionEnd.FINISHED);
            leave(told);
        }
        else
        {
            current.load(startAlone(), null);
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
     * Go on after a game over: a continue, or a new game. An arena is lost (docs/remake/battle.md,
     * "Defeat"); another stage alone gives the tries of a new game back.
     */
    private void gameOver()
    {
        if (run == null && current.getPlay().getArena() != null)
        {
            endAlone(false);
        }
        else if (run == null)
        {
            for (int player = 0; player < players.size(); player++)
            {
                current.getPlay().getStock(player).setLives(Stock.LIVES_NEW_GAME);
            }
            current.getPlay().continueGame();
        }
        else if (services.menus() != null)
        {
            askContinue();
        }
        else if (useContinue())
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
     * Spend a continue: the most hearts, the sword and the amulet are those of the game over, whose pickups stay taken
     * (game-loop.md, "What is kept").
     * 
     * @return {@code true} if a continue is spent, {@code false} for a new game.
     */
    private boolean useContinue()
    {
        run.take(getStocks());
        return run.useContinue();
    }

    /**
     * Go on in the same stage after a continue is spent: the stock of the continue given to each player, the stage kept
     * as it is, its music from the start (game-loop.md, "Game over and continue").
     */
    private void continueStage()
    {
        for (int player = 0; player < players.size(); player++)
        {
            run.give(player, current.getPlay().getStock(player));
            current.getPlay().getPanel(player).refresh();
        }
        current.getPlay().continueGame();
    }

    /**
     * Go on after a game over in the menu: the question of the continue when credits are left, else the game over.
     * The question is shown over this scene, silent and black meanwhile. A continue is spent when the player answers
     * YES, and the same stage goes on; a NO, a time out and no credit start a new game (TO BE DEFINED, docs/game.md
     * "Flow of a story"), shown by the game over, then the menu of the story.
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
            current.silence();
            menus.askContinue(run.getContinues(),
                              yes -> answerContinue(menus, yes.booleanValue()),
                              this::keepLink);
        }
        else
        {
            answerContinue(menus, false);
        }
    }

    /**
     * Keep the guest of a network game while the question is shown.
     */
    private void keepLink()
    {
        if (link != null)
        {
            link.ask(current.getPlay());
        }
    }

    /**
     * Tell the guest of a network game why it ends; the menu that follows leads to the launcher menu.
     * 
     * @param end The reason.
     */
    private void tell(SessionEnd end)
    {
        if (link != null)
        {
            link.end(end);
            services.menus().returnToLauncher();
        }
    }

    /**
     * Tell the guest of a network game the stage about to be loaded.
     * 
     * @param start How it starts.
     * @param passage How it follows the last one, {@code null} for a loading picture.
     */
    private void announce(StageStart start, Passage passage)
    {
        if (link != null)
        {
            link.announce(start, passage);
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
            useContinue();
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
            tell(SessionEnd.GAME_OVER);
            menus.gameOver();
        }
    }

    /**
     * Load the stage reached by the game of the story, at its farthest checkpoint.
     */
    private void loadStory()
    {
        loadStory(null);
    }

    /**
     * Load the stage reached by the game of the story, at its farthest checkpoint, by the passage of a link.
     * 
     * @param passage The passage, {@code null} for the one of the original.
     */
    private void loadStory(Passage passage)
    {
        final DifficultyFile difficulty = run.getDifficulty();
        final StageStart start = new StageStart(run.getStage().stage(),
                                                difficulty.levels(),
                                                difficulty.strength(),
                                                run.getCheckpoint(),
                                                link == null,
                                                setup.story(),
                                                run.isAtReturn());
        announce(start, passage);
        current.load(start, run, passage);
    }
}
