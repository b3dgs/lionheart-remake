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
import java.util.function.BooleanSupplier;

import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.Passage;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.view.OriginalScreen;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The stage a {@link PlayScene} holds and its loads: the loading picture, the {@link PlayStage} with its
 * {@link StagePlay}, what is opened and closed with it (the debug view, the clock of the run, the passage) and the
 * sounds of the play.
 */
final class CurrentStage
{
    /** The services of the launcher. */
    private final PlayServices services;
    /** The players. */
    private final List<Player> players;
    /** The size of the frame. */
    private final ViewSize size;
    /** {@code true} for the original display. */
    private final boolean original;
    /** How the views share the screens. */
    private final ScreenPlan plan;
    /** The views of the players. */
    private final List<PlayerView> views;
    /** The debug view, {@code null} when it is not asked. */
    private final PlayDebug debug;
    /** The time of the play. */
    private final SpeedrunClock clock;
    /** The loads of a stage since the scene was entered. */
    private final PlayLoads loads = PlayLoads.create();
    /** The stage loaded, {@code null} until entered. */
    private PlayStage stage;
    /** The play of the stage, {@code null} until entered. */
    private StagePlay play;
    /** The sounds, {@code null} outside the scene. */
    private Sounds sounds;
    /** The loading picture shown, {@code null} when none. */
    private PlayLoading loading;
    /** The black between two stages, {@code null} when none. */
    private StageFade fade;
    /** The load awaiting its loading picture or the black, {@code null} for none. */
    private PendingLoad pending;
    /** The play closed by a load, its cheat mode kept in the next one, {@code null} for none. */
    private StagePlay previous;
    /** Tells if the debug view is allowed to every machine of the play. */
    private BooleanSupplier debugged;
    /** The run of a mode whose time counts, {@code null} outside them. */
    private ModeRun modeRun;

    /**
     * Create the holder, without a stage.
     * 
     * @param services The services of the launcher.
     * @param players The players, by index.
     * @param size The size of the frame.
     * @param original {@code true} for the original display.
     * @param plan How the views share the screens.
     * @param debug The debug view, {@code null} for none.
     * @param clock The time of the play.
     */
    CurrentStage(PlayServices services,
                 List<Player> players,
                 ViewSize size,
                 boolean original,
                 ScreenPlan plan,
                 PlayDebug debug,
                 SpeedrunClock clock)
    {
        super();

        this.services = services;
        this.players = players;
        this.size = size;
        this.original = original;
        this.plan = plan;
        this.debug = debug;
        this.clock = clock;
        debugged = services.developer()::hasDebug;
        views = plan.createViews(size, players.size(), original);
    }

    /**
     * Place the views of the original display at the left of the picture of the loaded stage: it depends on its
     * playfields (copper.md, "Screen").
     */
    void placeOriginal()
    {
        if (!original)
        {
            return;
        }
        final int left = play.getStage().getParts().hasTwoPlayfields() ? OriginalScreen.getLeftTwo()
                                                                   : OriginalScreen.getLeftOne();
        for (int player = 0; player < views.size(); player++)
        {
            views.get(player).getView().setViewport(plan.getOriginal(left, player, views.size()));
        }
    }

    /**
     * Get the views of the players.
     * 
     * @return The views, by player.
     */
    List<PlayerView> getViews()
    {
        return views;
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
     * Get the play of the stage.
     * 
     * @return The play, {@code null} before the first load and while a loading picture fades in before the load.
     */
    StagePlay getPlay()
    {
        return play;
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
     * Create the sounds of the play, at the entry of the scene.
     */
    void openSounds()
    {
        sounds = services.audio().createSounds();
    }

    /**
     * Close the sounds of the play, at the exit of the scene.
     */
    void closeSounds()
    {
        if (sounds != null)
        {
            sounds.close();
            sounds = null;
        }
    }

    /**
     * Set who tells if the debug view is allowed to both machines of a network game, which opens the cheat mode.
     * 
     * @param told Tells it at each load.
     */
    void setDebugged(BooleanSupplier told)
    {
        debugged = told;
    }

    /**
     * Give the loads the run whose time counts, opened with each stage and closed with it.
     * 
     * @param run The run.
     */
    void setModeRun(ModeRun run)
    {
        modeRun = run;
    }

    /**
     * Tell once that a stage was loaded since the last call.
     * 
     * @return {@code true} if a stage was loaded since the last call.
     */
    boolean takeLoaded()
    {
        return loads.take();
    }

    /**
     * Get the loads of a stage.
     * 
     * @return The count.
     */
    int getLoads()
    {
        return loads.getCount();
    }

    /**
     * Tell if the loading picture is shown.
     * 
     * @return {@code true} while it shows.
     */
    boolean isLoading()
    {
        return loading != null;
    }

    /**
     * Tell if the stage loaded may be shown to the guest of a network game.
     * 
     * @return {@code true} without a loading picture, or once the player let the stage start.
     */
    boolean isReleased()
    {
        return loading == null || loading.isReleased();
    }

    /**
     * Draw the loading picture.
     * 
     * @param frame The frame.
     */
    void renderLoading(CommandBuffer frame)
    {
        loading.render(frame);
    }

    /**
     * Run a step of the loading picture: the stage loaded once the picture is shown, then the button awaited in every
     * view, as the original, the music of the stage started once the picture is gone.
     * 
     * @param input The actions of the first player.
     */
    void stepLoading(ActionFrame input)
    {
        final boolean done = loading.step(input);
        if (pending != null && loading.isLoadTime())
        {
            loadPending();
        }
        if (done)
        {
            loading.close();
            loading = null;
            play.getMusic().setSounds(sounds);
        }
    }

    /**
     * Load a stage: the music stopped, its loading picture, its play and drawing, the stock of the game. A stage with a
     * loading picture is loaded once the picture and its text have faded in, before the button is awaited
     * (game-loop.md, "Load of a stage", step 3.2, owner 2026-12-21): {@link #loadPending()}.
     * 
     * @param start How the stage starts.
     * @param game The game of the story, {@code null} for a stage alone.
     */
    void load(StageStart start, StoryRun game)
    {
        leave();
        loads.start();
        prepareMusic(start);
        loading = game != null ? PlayLoading.create(services, start, MenuScenes.getSceneSize(size)) : null;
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
     * Load the next stage of a story by the passage its link names, without loading picture nor black step
     * (docs/remake/passage.md, "Cut and fade"): at once for a {@link Passage#CUT}, once the picture of the stage left
     * is black for a {@link Passage#FADE}; as any other load for the other passages.
     * 
     * @param start How the stage starts.
     * @param game The game of the story.
     * @param passage The passage, {@code null} if the link names none.
     */
    void load(StageStart start, StoryRun game, Passage passage)
    {
        if (passage == Passage.FADE)
        {
            prepareMusic(start);
            pending = new PendingLoad(start, game);
            fade = new StageFade(services.textures());
        }
        else
        {
            loadNow(start, game, passage == Passage.CUT);
        }
    }

    /**
     * Ask a worker for the music of a stage while its loading picture or the black is shown.
     * 
     * @param start How the stage starts.
     */
    private void prepareMusic(StageStart start)
    {
        if (sounds != null)
        {
            final StageFile file = StageFile.load(services.resources(), start.stage());
            prepareMusic(PlaySetup.getMusic(file));
        }
    }

    /**
     * Ask a worker for a music played later.
     * 
     * @param track The music, {@code null} for none.
     */
    private void prepareMusic(Track track)
    {
        if (sounds != null && track != null)
        {
            sounds.prepare(track, services.getWorkers().pool());
        }
    }

    /**
     * Load the next stage of a story in this step.
     * 
     * @param start How the stage starts.
     * @param game The game of the story.
     * @param shown {@code true} to show it at once, {@code false} to load it as any other.
     */
    private void loadNow(StageStart start, StoryRun game, boolean shown)
    {
        if (shown)
        {
            loadShown(start, game);
        }
        else
        {
            load(start, game);
        }
    }

    /**
     * Load a stage and show it from its first step, its music started.
     * 
     * @param start How the stage starts.
     * @param game The game of the story.
     */
    private void loadShown(StageStart start, StoryRun game)
    {
        leave();
        loads.start();
        loadStage(start, game);
        play.getWaits().showAtOnce();
        play.getMusic().setSounds(sounds);
    }

    /**
     * Close the stage played, its cheat mode kept for the next one.
     */
    private void leave()
    {
        if (play != null)
        {
            previous = play;
        }
        closeStage();
    }

    /**
     * Tell if the black between two stages is shown: the play stands still.
     * 
     * @return {@code true} from the end of the first stage until the picture of the next one is whole.
     */
    boolean isFading()
    {
        return fade != null;
    }

    /**
     * Draw the black between two stages, if it is shown.
     * 
     * @param frame The frame.
     */
    void renderFade(CommandBuffer frame)
    {
        if (fade != null)
        {
            fade.render(frame);
        }
    }

    /**
     * Run a step of the black between two stages: the next stage is loaded once the picture is covered, then played
     * once the black has lifted.
     */
    void stepFade()
    {
        if (!fade.step())
        {
            return;
        }
        if (pending != null)
        {
            final PendingLoad load = pending;
            loadShown(load.start(), load.game());
            fade.lift();
        }
        else
        {
            fade.close();
            fade = null;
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
        stage = new PlayStage(services, start, players, views, size, plan.getOwn());
        play = stage.getPlay();
        keepCheats();
        placeOriginal();
        if (game != null)
        {
            for (int player = 0; player < players.size(); player++)
            {
                game.give(player, play.getStock(player));
                play.getPanel(player).refresh();
            }
        }
        if (debug != null)
        {
            debug.open(stage);
        }
        if (modeRun != null)
        {
            modeRun.open(play, clock, services, stage.getCache());
        }
        prepareMusic(play.getBossSwitch().getFightMusic());
        stage.startPassage(services, game, sounds, PlayStage.getFrameHeight(views, size));
        loads.end();
    }

    /**
     * Keep the cheat mode of the play before in the play loaded, where the mode played has it ({@link CheatRule}).
     */
    private void keepCheats()
    {
        if (previous != null)
        {
            play.setCheats(previous.getCheats());
            previous = null;
        }
        final boolean allowed = CheatRule.isAllowed(players.size(), modeRun != null, debugged.getAsBoolean());
        play.getCheats().allow(play, allowed);
    }

    /**
     * Stop the sounds and give the pointer back: the scene is left, or covered by the question of the continue.
     */
    void silence()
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

    /**
     * Close the play of the stage and its drawing, its music stopped: the music and the sounds are off before a load
     * (game-loop.md, "Load of a stage", point 1), so neither the jingle of a victory nor the song of the stage left is
     * heard over the loading picture of the next one.
     */
    void close()
    {
        closeStage();
        if (fade != null)
        {
            fade.close();
            fade = null;
        }
    }

    /**
     * Close the play of the stage and its drawing, the black between two stages kept.
     */
    private void closeStage()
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
        if (modeRun != null)
        {
            modeRun.close();
        }
        if (debug != null)
        {
            debug.close();
        }
        if (stage != null)
        {
            stage.close();
            stage = null;
            play = null;
        }
    }

    /**
     * The load of a stage awaiting its loading picture or the black.
     * 
     * @param start How the stage starts.
     * @param game The game of the story, {@code null} for a stage alone.
     */
    private record PendingLoad(StageStart start, StoryRun game)
    {
        // Values only
    }
}
