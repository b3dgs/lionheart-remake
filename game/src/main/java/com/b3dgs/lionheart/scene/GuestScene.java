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

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.PlayerBindings;
import com.b3dgs.lionheart.network.GameKind;
import com.b3dgs.lionheart.network.GuestSession;
import com.b3dgs.lionheart.network.SessionEnd;
import com.b3dgs.lionheart.network.ShownPlay;
import com.b3dgs.lionheart.network.StageOrder;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.sound.MusicTable;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.Passage;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryRun;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The game of the player who joined a network game (docs/remake/network.md, "Guest"): each stage that the host tells is
 * loaded from the files of this machine, then shows what the host sends ({@link PlayMirror}); only the buttons go to
 * the host. Nothing is saved.
 */
final class GuestScene implements LoadScene
{
    /** The frame. */
    private final CommandBuffer frame;
    /** The size of the frame. */
    private final ViewSize size;
    /** The player of this machine. */
    private final Player player;
    /** The services of the launcher. */
    private final PlayServices services;
    /** The session. */
    private final GuestSession session;
    /** Told the end of the game when it is no end of a story. */
    private final GuestEnd listener;
    /** The buttons of the devices. */
    private final ActionFrame read = new ActionFrame(Actions.LIST);
    /** The buttons sent. */
    private final ActionFrame sent = new ActionFrame(Actions.LIST);
    /** The buttons of the question of the quit. */
    private final ActionFrame asked = new ActionFrame(Actions.LIST);
    /** The time of the host. */
    private final SpeedrunClock clock = SpeedrunClock.create();
    /** The songs, by number. */
    private final List<Track> tracks;
    /** The question of the quit. */
    private final PlayPrompts prompts = new PlayPrompts();
    /** The stages, {@code null} before the first order. */
    private CurrentStage current;
    /** The order of the stage. */
    private StageOrder order;
    /** What is played. */
    private NetworkGame game;
    /** The play of the last stage, which is there until the next one is loaded, {@code null} for none. */
    private StagePlay last;
    /** The mirror of the stage, {@code null} until it is loaded. */
    private PlayMirror mirror;
    /** The run of a duel, {@code null} for the co-op. */
    private ModeRun modeRun;
    /** The text over the picture, {@code null} outside the scene. */
    private NetworkView texts;
    /** The touch controls, {@code null} without a touch screen. */
    private PlayTouch touch;
    /** {@code true} once the scene asked for the next one. */
    private boolean leaving;

    /**
     * Create the scene.
     * 
     * @param frame The frame to draw in.
     * @param size The logical size of the frame.
     * @param player The player of this machine.
     * @param services The services of the launcher.
     * @param session The session, joined; the scene closes it when it is left.
     * @param listener Told the end of the game, to leave the scene.
     */
    GuestScene(CommandBuffer frame,
               ViewSize size,
               Player player,
               PlayServices services,
               GuestSession session,
               GuestEnd listener)
    {
        super();

        this.frame = frame;
        this.size = size;
        this.player = player;
        this.services = services;
        this.session = session;
        this.listener = listener;
        tracks = MusicTable.load(services.resources()).getTracks();
        session.setOptions(services.jumpWithUp(), services.assistedJump());
    }

    /**
     * Get the play shown.
     * 
     * @return The play, {@code null} until loaded.
     */
    StagePlay getPlay()
    {
        return current == null ? null : current.getPlay();
    }

    /**
     * Get the session.
     * 
     * @return The session.
     */
    GuestSession getSession()
    {
        return session;
    }

    /**
     * Tell if a loading picture is shown.
     * 
     * @return {@code true} if so.
     */
    boolean isLoading()
    {
        return current != null && current.isLoading();
    }

    @Override
    public boolean takeLoaded()
    {
        return current != null && current.takeLoaded();
    }

    /**
     * Load the stage of an order, refused when this machine does not have it or when the last one is not loaded yet: a
     * host awaits his guest.
     * 
     * @param next The order.
     */
    private void obey(StageOrder next)
    {
        final boolean awaited = order == null || mirror != null && next.epoch() > order.epoch();
        final StageStart start = awaited ? readStart(next) : null;
        if (start == null)
        {
            session.refuse();
            return;
        }
        order = next;
        mirror = null;
        last = current.getPlay();
        final Passage passage = last == null ? null : NetworkGame.readPassage(next);
        current.load(start, modeRun == null ? createRun() : null, passage);
    }

    /**
     * Read how the stage of an order starts, in the game of the first one.
     * 
     * @param next The order.
     * @return The start, {@code null} if this machine does not have it or if it is of another game.
     */
    private StageStart readStart(StageOrder next)
    {
        final NetworkGame wanted = NetworkGame.read(services.resources(), next);
        if (wanted == null || game != null && !wanted.equals(game))
        {
            return null;
        }
        if (game == null)
        {
            create(wanted);
        }
        return game.readStart(services.resources(), next);
    }

    /**
     * Create the holder of the stages of a game.
     * 
     * @param wanted The game.
     */
    private void create(NetworkGame wanted)
    {
        game = wanted;
        final boolean duel = wanted.kind() == GameKind.VERSUS;
        current = new CurrentStage(services,
                                   List.of(player, player),
                                   size,
                                   false,
                                   duel ? ScreenPlan.SHARED : ScreenPlan.GUEST,
                                   null,
                                   clock);
        current.setDebugged(() -> order.debug());
        current.openSounds();
        if (duel)
        {
            modeRun = Versus.of(services, wanted);
            current.setModeRun(modeRun);
        }
    }

    /**
     * Create the run of the story that a loading picture needs; it is never saved.
     * 
     * @return The run.
     */
    private StoryRun createRun()
    {
        return new StoryRun(StoryFile.load(services.resources(), game.story()),
                            DifficultyFile.load(services.resources(), game.difficulty()),
                            NetworkGame.PLAYERS);
    }

    /**
     * Read the devices of this machine.
     */
    private void readDevices()
    {
        final InputState state = player.getState();
        state.advance();
        state.capture(read);
        if (touch != null)
        {
            touch.apply(state, read);
        }
        asked.clear();
        final boolean open = prompts.getPrompt() == Prompt.QUIT;
        copy(asked, Actions.BACK);
        if (open)
        {
            copy(asked, Actions.ATTACK);
            copy(asked, Actions.JUMP);
        }
        prompts.update(asked);
        sent.clear();
        if (!open && prompts.getPrompt() == Prompt.NONE)
        {
            PlayerBindings.PLAYED.forEach(action -> copy(sent, action));
        }
    }

    /**
     * Copy a button read.
     * 
     * @param target The buttons written.
     * @param action The button.
     */
    private void copy(ActionFrame target, Action action)
    {
        target.setDigital(action, read.isDown(action), read.wasPressed(action), read.wasReleased(action));
    }

    @Override
    public void enter()
    {
        services.menus().resizeFrame(size);
        texts = new NetworkView(services);
        if (services.touch() != null)
        {
            touch = new PlayTouch(services.touch(), size, services.textures(), services.safeArea());
        }
    }

    @Override
    public void update(double stepSeconds)
    {
        if (leaving)
        {
            return;
        }
        readDevices();
        session.update(sent);
        if (session.hasOrder())
        {
            obey(session.takeOrder());
        }
        if (modeRun != null && modeRun.isEnded())
        {
            stepEnd();
        }
        else if (session.getEnd() != null)
        {
            leave(session.getEnd());
        }
        else if (prompts.isQuitWanted())
        {
            leave(null);
        }
        else if (current != null)
        {
            stepStage();
        }
    }

    /**
     * Step the stage: its loading picture, the black between two stages or the mirror.
     */
    private void stepStage()
    {
        if (current.isLoading())
        {
            read.clear();
            read.setDigital(Actions.JUMP, session.isShown(), session.isShown(), false);
            current.stepLoading(read);
        }
        else if (current.isFading())
        {
            current.stepFade();
        }
        final StagePlay play = current.getPlay();
        if (play != null && play != last && mirror == null)
        {
            mirror = new PlayMirror(current.getStage(), session.open(order), tracks, clock);
        }
        if (mirror != null && !current.isLoading() && session.isShown())
        {
            stepMirror(play);
        }
    }

    /**
     * Show the present step of the host. What he sent is applied here and nowhere else: a value that this stage cannot
     * show, whatever it is, ends the session and never the game.
     * 
     * @param play The play.
     */
    private void stepMirror(StagePlay play)
    {
        final boolean moved;
        try
        {
            moved = mirror.step(current.getSounds().getEffects(), prompts.getPrompt() == Prompt.QUIT);
        }
        catch (final IllegalStateException | IllegalArgumentException | IndexOutOfBoundsException exception)
        {
            mirror = null;
            session.refuse(exception);
            return;
        }
        if (moved)
        {
            current.getStage().step();
        }
        else
        {
            play.getMusic().followStill();
        }
        if (modeRun != null && mirror.getDoing() == ShownPlay.TOLD)
        {
            modeRun.end(Math.max(0L, clock.getSteps()), play.getArena().getWinner() != PlayArena.NOBODY);
        }
    }

    /**
     * Step the text of the end of a duel until a button is pressed.
     */
    private void stepEnd()
    {
        current.getSounds().step();
        current.getPlay().getMusic().followStill();
        if (modeRun.step(List.of(read)))
        {
            leave(SessionEnd.FINISHED);
        }
    }

    /**
     * Leave the scene.
     * 
     * @param end Why the game ends, {@code null} for a quit of this player.
     */
    private void leave(SessionEnd end)
    {
        leaving = true;
        listener.end(end, game);
    }

    /**
     * Get the text shown.
     * 
     * @return The text, {@code null} for none.
     */
    private String getText()
    {
        final String text;
        if (session.getWait() > 0)
        {
            text = NetworkView.getWait(services, 0, session.getWait());
        }
        else if (mirror == null || !session.isShown())
        {
            text = NetworkView.getWait(services, 0, 0);
        }
        else if (mirror.getDoing() == ShownPlay.ASKED)
        {
            text = services.strings().get(NetworkView.CHOICE);
        }
        else
        {
            text = null;
        }
        return text;
    }

    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        if (isLoading())
        {
            services.menus().resizeFrame(MenuScenes.getSceneSize(size));
            current.renderLoading(frame);
        }
        else
        {
            services.menus().resizeFrame(size);
            renderPlay(alpha);
        }
        if (modeRun == null || !modeRun.isEnded())
        {
            texts.render(frame, getText());
        }
        if (touch != null)
        {
            touch.render(frame);
        }
    }

    /**
     * Draw the play.
     * 
     * @param alpha The part of the step to draw at.
     */
    private void renderPlay(double alpha)
    {
        if (current != null && current.getStage() != null)
        {
            final boolean still = current.isFading() || modeRun != null && modeRun.isEnded();
            current.getStage().render(frame, still ? 1.0 : alpha);
            if (modeRun != null)
            {
                modeRun.render(frame);
            }
            current.renderFade(frame);
        }
    }

    @Override
    public void exit()
    {
        session.close();
        if (current != null)
        {
            current.silence();
            current.closeSounds();
            current.close();
        }
        texts.close();
        if (touch != null)
        {
            touch.close();
            touch = null;
        }
    }

    /**
     * Told the end of the game of the guest.
     */
    interface GuestEnd
    {
        /**
         * Leave the scene.
         * 
         * @param end Why the game ends, {@code null} for a quit of this player.
         * @param game What was played, {@code null} if nothing was.
         */
        void end(SessionEnd end, NetworkGame game);
    }
}
