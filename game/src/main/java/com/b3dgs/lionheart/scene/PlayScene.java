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
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.ScalingPolicy;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.TouchControls;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.view.OriginalScreen;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The scene of the play, the one the launchers start on: a stage alone (the test level of a development build) or a
 * story in a difficulty from its saved progress. Each stage is a {@link StagePlay}, stepped with the actions of the
 * devices of each player and the touch controls of the first one, drawn by {@link PlayDrawing}, with its sounds and,
 * if asked, the debug view. Each player has his view, side by side. {@link CurrentStage} holds the stage
 * and loads it, {@link PlayFlow} follows its steps.
 * 
 * <p>
 * The flow of a story (game-loop.md, "Events"): a stage loads, shows its loading picture until the fire button, a
 * click or a tap if its rules name one, then plays; an exit ends it, the progress is saved (requirement P2) and the
 * stage of the link of the story loads; a death restarts at the farthest checkpoint; with no try left a continue is
 * spent, the stage going on from its start, or without one the game starts again from the first stage. A stage alone
 * gives its tries back at a game over. The question of the continue of the menu is an overlay of this scene: the play
 * stays alive under it, neither stepped nor drawn, and goes on in the same stage after a YES (game-loop.md, "Game over
 * and continue": a restart without load).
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
public final class PlayScene implements LoadScene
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
    /** The actions of each player in a step. */
    private final List<ActionFrame> inputs = new ArrayList<>();
    /** The debug view, {@code null} when it is not asked. */
    private final PlayDebug debug;
    /** The time of the play since the scene was entered. */
    private final SpeedrunClock clock = SpeedrunClock.create();
    /** The stage held and its loads. */
    private final CurrentStage current;
    /** What follows the steps. */
    private final PlayFlow flow;
    /** The zoom of the picture. */
    private final PlayZoom zoom;
    /** The touch controls, {@code null} for none. */
    private PlayTouch touch;
    /** The run of a mode whose time counts, {@code null} outside them. */
    private ModeRun modeRun;
    /** The network of the player who hosts, {@code null} for a game on this machine only. */
    private HostLink link;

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
        this(frame, size, players, services, setup, original, ScreenPlan.SPLIT);
    }

    /**
     * Create the scene, the players each in a view or all in the same one.
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param players The players, by index, at least one.
     * @param services The services of the launcher.
     * @param setup What is played.
     * @param original {@code true} for the original display.
     * @param plan How the views share the screens.
     * @throws IllegalArgumentException If there is no player.
     */
    PlayScene(CommandBuffer frame,
              ViewSize size,
              List<Player> players,
              PlayServices services,
              PlaySetup setup,
              boolean original,
              ScreenPlan plan)
    {
        super();

        if (players.isEmpty())
        {
            throw new IllegalArgumentException("A play needs a player");
        }
        this.frame = frame;
        this.size = size;
        this.players = List.copyOf(players);
        final boolean zooms = services.menus() != null && !original && players.size() == 1;
        // The touch controls are in the pixels of the frame, as the fingers.
        this.services = zooms && services.touch() == null ? services.withDensity() : services;
        debug = PlayDebug.create(this.services);
        current = new CurrentStage(this.services, this.players, size, original, plan, debug, clock);
        flow = new PlayFlow(this.players, this.services, setup, current, clock);
        zoom = new PlayZoom(current.getViews(), size, zooms);
        for (int player = 0; player < players.size(); player++)
        {
            inputs.add(new ActionFrame(Actions.LIST));
        }
    }

    /**
     * Get the play of the stage.
     * 
     * @return The play, {@code null} before {@link #enter()} and while a loading picture fades in before the load.
     */
    public StagePlay getPlay()
    {
        return current.getPlay();
    }

    /**
     * Get the game of the story.
     * 
     * @return The game, {@code null} for a stage alone.
     */
    StoryRun getRun()
    {
        return flow.getRun();
    }

    /**
     * Tell once that a stage was loaded since the last call: the time the load took is not caught up by the loop
     * ({@link Startup}), so the fades of the loading picture are seen from their first step.
     * 
     * @return {@code true} if a stage was loaded since the last call.
     */
    @Override
    public boolean takeLoaded()
    {
        return current.takeLoaded();
    }

    /**
     * Tell if the loading picture is shown.
     * 
     * @return {@code true} while it shows.
     */
    public boolean isLoading()
    {
        return current.isLoading();
    }

    /**
     * Get the loads of a stage since the scene was entered.
     * 
     * @return The count, 1 after {@link #enter()}.
     */
    public int getLoads()
    {
        return current.getLoads();
    }

    /**
     * Get the sounds of the play.
     * 
     * @return The sounds, {@code null} outside the scene.
     */
    Sounds getSounds()
    {
        return current.getSounds();
    }

    /**
     * Get the debug view.
     * 
     * @return The debug view, {@code null} when it is not asked.
     */
    PlayDebug getDebug()
    {
        return debug;
    }

    /**
     * Get the touch controls.
     * 
     * @return The controls, {@code null} if the launcher has no touch.
     */
    TouchControls getTouch()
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
        flow.alone(start, listener);
        return this;
    }

    /**
     * Make the stage of the stage mode a run whose time counts (docs/remake/speedrun.md, docs/remake/battle.md): its
     * clock is drawn over the play, and what its end tells is shown before the scene is left.
     * 
     * @param run The run.
     * @return This scene.
     */
    PlayScene against(ModeRun run)
    {
        modeRun = run;
        flow.setModeRun(run);
        current.setModeRun(run);
        return this;
    }

    /**
     * Make the scene the one of the player who hosts a network game: the last player is the guest, whose buttons come
     * from the session.
     * 
     * @param network The network, whose session has the guest in it; the scene ends it when it is left.
     * @return This scene.
     */
    PlayScene host(HostLink network)
    {
        link = network;
        link.setClock(clock);
        flow.setLink(link);
        current.setDebugged(link::hasDebug);
        return this;
    }

    /**
     * Get the network of the player who hosts.
     * 
     * @return The network, {@code null} for a game on this machine only.
     */
    HostLink getLink()
    {
        return link;
    }

    /**
     * Get the run of the stage mode.
     * 
     * @return The run, {@code null} for a mode without.
     */
    ModeRun getModeRun()
    {
        return modeRun;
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
     * Run a step with the actions of each player: the loading picture, else the play and the flow of the story; a stage
     * ended by a victory awaits the first end of its jingle, the play stopped. Nothing runs while the menu asks the
     * question of the continue.
     * 
     * @param actions The actions of each player.
     */
    public void step(List<ActionFrame> actions)
    {
        if (flow.isAsking())
        {
            return;
        }
        if (current.isLoading())
        {
            current.stepLoading(actions.get(0));
        }
        else if (current.isFading())
        {
            current.stepFade();
        }
        else if (flow.isRunEnded())
        {
            flow.stepRunEnd(actions);
        }
        else if (current.getPlay().isEnded() && current.getPlay().getMusic().isJinglePlaying())
        {
            current.getPlay().getMusic().awaitJingle();
        }
        else
        {
            stepPlay(actions);
        }
        if (link != null)
        {
            link.idle(current.getPlay(), current.isReleased(), flow.isRunEnded());
        }
    }

    /**
     * Run a step of the play, count it, then follow the cheat mode, the flow of the story and the passage.
     * 
     * @param actions The actions of each player.
     */
    private void stepPlay(List<ActionFrame> actions)
    {
        final StagePlay play = current.getPlay();
        zoom.step(play, actions.get(0));
        if (link == null ? play.step(actions) : link.step(play, actions))
        {
            current.getStage().step();
        }
        zoom.fit(play);
        if (!flow.isLeaving() && (link == null || !link.isWaiting()))
        {
            clock.step(play);
        }
        if (!flow.stepCheats())
        {
            flow.stepFlow();
        }
        if (current.getStage() != null && !current.isLoading())
        {
            current.getStage().stepPassage();
        }
    }

    /**
     * Get the stage loaded.
     * 
     * @return The stage, {@code null} until entered.
     */
    PlayStage getStage()
    {
        return current.getStage();
    }

    /**
     * Ask for the logical size of the frame drawn, before the frame is written: the frame of the play, or the one of
     * the loading pictures, given back after a scene shown over the play (the continue) or before it. The frame keeps
     * its size when the platform refuses it or there are no scenes of the menu to switch it.
     * 
     * @param wanted The size asked for.
     * @return {@code true} if the frame has this size, or cannot be asked.
     */
    private boolean resizeFrame(ViewSize wanted)
    {
        final MenuScenes menus = services.menus();
        return menus == null || menus.resizeFrame(wanted).equals(wanted);
    }

    /**
     * Give the frame the size of the view of the play, zoomed or not, with its borders; a size refused by the platform,
     * a window smaller than the frame, is not asked again. The touch controls keep to the edges of the frame.
     * 
     * @param seconds The time since the last frame, seconds, for the slide of the zoom.
     */
    private void resizePlay(double seconds)
    {
        zoom.slide(current.getPlay(), seconds);
        if (!resizeFrame(zoom.getFrame()))
        {
            zoom.refuse(current.getPlay());
            resizeFrame(zoom.getFrame());
        }
        services.setDensity(zoom.getDensity());
        if (touch != null)
        {
            touch.getControls().resize(zoom.getFrame().width(), zoom.getFrame().height());
        }
    }

    /**
     * Tell if the play is drawn.
     * 
     * @return {@code true} if it is, {@code false} under a loading picture or another scene.
     */
    boolean isShown()
    {
        return !current.isLoading() && !flow.isCovered();
    }

    /**
     * Tell if the play drawn is zoomed ({@link PlayZoom}): the frame then has to cover the window.
     * 
     * @return {@code true} if it is, {@code false} if the play is not drawn.
     */
    boolean isZoomed()
    {
        return zoom.isZoomed() && isShown();
    }

    /**
     * Set how the window shows the picture without zoom, before a frame is drawn
     * ({@link PlayZoom#present(ScalingPolicy, int, int, int)}).
     * 
     * @param policy The scaling of the picture without zoom, {@code null} if the window does not stretch the frame.
     * @param width The width of the window, pixels.
     * @param height The height of the window, pixels.
     * @param most The most pixels of the frame for one of the picture.
     */
    void present(ScalingPolicy policy, int width, int height, int most)
    {
        zoom.present(policy, width, height, services.hasDensity() ? most : 1);
    }

    @Override
    public void enter()
    {
        resizeFrame(size);
        current.openSounds();
        if (services.touch() != null)
        {
            touch = new PlayTouch(services.touch(), size, services.textures(), services.safeArea());
        }
        if (link != null)
        {
            link.open();
        }
        // What the others pressed in the menus, which read the first player only.
        players.stream().skip(1).forEach(player -> player.getState().advance());
        flow.enter();
    }

    @Override
    public void update(double stepSeconds)
    {
        flow.update();
        // The buttons of a guest come from the network.
        final int here = link == null ? players.size() : 1;
        for (int player = 0; player < here; player++)
        {
            final InputState state = players.get(player).getState();
            final ActionFrame input = inputs.get(player);
            state.advance();
            state.capture(input);
            if (player == 0 && touch != null)
            {
                touch.apply(state, input);
            }
            final StagePlay play = current.getPlay();
            if (play != null && !current.isLoading() && !flow.isAsking())
            {
                play.getCheats().getFlight().readPointer(play, player, state, services.pointer());
            }
            else if (services.pointer() != null)
            {
                services.pointer().hold(false);
            }
        }
        readTap();
        if (debug != null)
        {
            debug.step(players.get(0).getState());
        }
        step(inputs);
    }

    /**
     * Take a click or a tap anywhere of the first player as the button of the loading picture, over which the touch
     * controls are not drawn.
     */
    private void readTap()
    {
        if (current.isLoading() && players.get(0).getState().getPressedCode() == PointerButton.LEFT)
        {
            inputs.get(0).setDigital(Actions.ATTACK, true, true, false);
        }
    }

    /**
     * Draw the play with the hints of its stage, the clock of its run, the touch controls and the debug view.
     * 
     * @param alpha The part of the step to draw at.
     */
    private void renderPlay(double alpha)
    {
        final PlayStage stage = current.getStage();
        stage.render(frame, alpha);
        if (modeRun != null)
        {
            modeRun.render(frame);
        }
        if (touch != null)
        {
            touch.render(frame);
        }
        if (debug != null)
        {
            debug.render(frame, stage, alpha);
        }
        current.renderFade(frame);
        if (link != null)
        {
            link.render(frame);
        }
    }

    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        if (current.isLoading())
        {
            resizeFrame(MenuScenes.getSceneSize(size));
            services.setDensity(1);
            current.renderLoading(frame);
        }
        else if (!flow.isCovered())
        {
            resizePlay(unscaledDeltaSeconds);
            // Nothing moves between two steps once the run is ended, nor behind the black between two stages.
            renderPlay(flow.isRunEnded() || current.isFading() ? 1.0 : alpha);
        }
    }

    @Override
    public void exit()
    {
        if (link != null)
        {
            link.close();
        }
        current.silence();
        current.closeSounds();
        if (touch != null)
        {
            touch.close();
            touch = null;
        }
        current.close();
    }
}
