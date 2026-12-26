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
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.PlayerBindings;
import com.b3dgs.lionheart.network.GuestBeat;
import com.b3dgs.lionheart.network.HostSession;
import com.b3dgs.lionheart.network.SessionEnd;
import com.b3dgs.lionheart.network.ShownPlay;
import com.b3dgs.lionheart.network.ShownWorld;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.sound.MusicTable;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.Passage;

/**
 * The network of the player who hosts: his scene runs the play as any other, this runs each of its steps inside a step
 * of the server, with the buttons of the guest, and sends what it shows (docs/remake/network.md, "Host"). The play
 * waits while the guest loads or does not answer; once he left, it goes on without him and nothing is open any more.
 */
final class HostLink implements AutoCloseable
{
    /** Index of the player of the guest. */
    static final int GUEST = 1;
    /** Steps the text of the departure is shown. */
    static final int TEXT_STEPS = 200;

    /** The buttons of the host that count beside those of the play: the pause and the quit, none of the cheat mode. */
    private static final List<Action> MENU = List.of(Actions.PAUSE, Actions.BACK);
    /** Those that count with the cheat mode: all, but the key of the sky, which the guest is not told. */
    private static final List<Action> CHEATS = Actions.LIST.stream()
                                                           .filter(action -> action != Actions.SKY
                                                                             && !PlayerBindings.PLAYED.contains(action))
                                                           .toList();

    /** The session, {@code null} once ended. */
    private HostSession session;
    /** The services of the launcher. */
    private final PlayServices services;
    /** What is played. */
    private final NetworkGame game;
    /** The text over the play, {@code null} outside the scene. */
    private NetworkView texts;
    /** The time of the play. */
    private SpeedrunClock clock = SpeedrunClock.create();
    /** The songs, by number. */
    private final List<Track> tracks;
    /** The buttons of the host. */
    private final ActionFrame own = new ActionFrame(Actions.LIST);
    /** The buttons of the guest. */
    private final ActionFrame other = new ActionFrame(Actions.LIST);
    /** The buttons of the players. */
    private final List<ActionFrame> inputs = List.of(own, other);
    /** The world of the stage, {@code null} before the first. */
    private ShownWorld world;
    /** The writer of the stage, {@code null} until it is played. */
    private PlayWriter writer;
    /** The play followed. */
    private StagePlay play;
    /** The play of the last stage, which is there until the next one is loaded, {@code null} for none. */
    private StagePlay last;
    /** The play that goes on without the hero of the guest, {@code null} for none. */
    private StagePlay departed;
    /** {@code true} if the debug view is allowed to both machines, decided at the first stage. */
    private boolean debug;
    /** {@code true} once the guest left. */
    private boolean alone;
    /** {@code true} if the last step waited for the guest. */
    private boolean waiting;
    /** Steps left of the text of the departure. */
    private int told;
    /** {@code true} if the session was stepped in this step of the scene. */
    private boolean stepped;

    /**
     * Create the network of a game.
     * 
     * @param session The session, the guest in it.
     * @param services The services of the launcher.
     * @param game What is played.
     */
    HostLink(HostSession session, PlayServices services, NetworkGame game)
    {
        super();

        this.session = session;
        this.services = services;
        this.game = game;
        tracks = MusicTable.load(services.resources()).getTracks();
    }

    /**
     * Set the time sent, the one of the scene.
     * 
     * @param clock The time of the play.
     */
    void setClock(SpeedrunClock clock)
    {
        this.clock = clock;
    }

    /**
     * Tell if the debug view is allowed to the host and to his guest, which opens the cheat mode of the host
     * ({@link CheatRule}). Decided with the first stage and kept: neither a later word of the guest nor his departure
     * changes it. A guest who lies about it lets the host cheat on his own machine, nothing more.
     * 
     * @return {@code true} if both have it.
     */
    boolean hasDebug()
    {
        return debug;
    }

    /**
     * Tell the guest the stage that is about to be loaded.
     * 
     * @param start How it starts.
     * @param passage How it follows the last one, {@code null} for a loading picture.
     */
    void announce(StageStart start, Passage passage)
    {
        writer = null;
        last = play;
        if (session != null)
        {
            if (world == null)
            {
                debug = services.developer().hasDebug() && session.getBeat().debug();
            }
            world = session.open(game.order(services.resources(), session.getNextEpoch(), start, passage)
                                     .withDebug(debug));
            // Sent now: the load may block this machine from here on.
            session.update(null);
        }
    }

    /**
     * Run a step of the play inside a step of the server.
     * 
     * @param played The play.
     * @param buttons The buttons of the devices of this machine, by player: the first ones count.
     * @return {@code true} if the play moved.
     */
    boolean step(StagePlay played, List<ActionFrame> buttons)
    {
        copy(buttons.get(0));
        told = Math.max(0, told - 1);
        if (session != null && session.isGuestLeft())
        {
            leaveSession();
            alone = true;
            told = TEXT_STEPS;
        }
        follow(played);
        final boolean[] moved = new boolean[1];
        if (session == null)
        {
            other.clear();
            moved[0] = played.step(inputs);
        }
        else
        {
            waiting = !session.isGuestReady() || session.getWait() > 0;
            session.update(() -> moved[0] = run(played));
            stepped = true;
        }
        return moved[0];
    }

    /**
     * Run a step of the play in the step of the server.
     * 
     * @param played The play.
     * @return {@code true} if it moved.
     */
    private boolean run(StagePlay played)
    {
        session.readGuest(other);
        applyBeat(played, session.getBeat());
        final boolean moved;
        // The first step places what is drawn, the water among others.
        if (waiting && played.getSteps() > 0)
        {
            played.hold(inputs);
            moved = false;
        }
        else
        {
            moved = played.step(inputs);
        }
        writer.write(played.getPrompt() == Prompt.NONE ? ShownPlay.RUNS : ShownPlay.PAUSED);
        return moved;
    }

    /**
     * Give the hero of the guest the options that the guest told.
     * 
     * @param played The play.
     * @param beat What the guest told last.
     */
    private static void applyBeat(StagePlay played, GuestBeat beat)
    {
        final Hero hero = played.getHeroes().get(played.getHero(GUEST));
        hero.getAssist().setEnabled(beat.assistedJump());
        hero.getStick().setJumpWithUp(beat.jumpWithUp());
    }

    /**
     * Keep the session while the play is not stepped: a load, a black, the text of the end, a question.
     * 
     * @param played The play, {@code null} before the load.
     * @param released {@code true} once the player let the stage start.
     * @param ended {@code true} while the text of the end is shown.
     */
    void idle(StagePlay played, boolean released, boolean ended)
    {
        keep(played, released, ended ? ShownPlay.TOLD : ShownPlay.WAITS);
    }

    /**
     * Keep the session while the host answers the question of the continue over the play.
     * 
     * @param played The play.
     */
    void ask(StagePlay played)
    {
        keep(played, true, ShownPlay.ASKED);
    }

    /**
     * Keep the session in a step where the play is not stepped.
     * 
     * @param played The play, {@code null} before the load.
     * @param released {@code true} once the player let the stage start.
     * @param doing What the host does: {@link ShownPlay#WAITS}, {@link ShownPlay#ASKED}...
     */
    private void keep(StagePlay played, boolean released, int doing)
    {
        if (session != null && !stepped)
        {
            if (played != null && played != last && released)
            {
                follow(played);
                writer.write(doing);
            }
            session.update(null);
        }
        stepped = false;
    }

    /**
     * Follow the play of the stage announced, once it is there.
     * 
     * @param played The present play: the one of the last stage until the next one is loaded.
     */
    private void follow(StagePlay played)
    {
        if (alone && departed != played)
        {
            departed = played;
            played.getTeam().depart(GUEST);
        }
        play = played;
        if (session != null && writer == null)
        {
            writer = new PlayWriter(played, world, tracks, clock);
        }
    }

    /**
     * Copy the buttons of the host that count.
     * 
     * @param buttons The buttons of his devices.
     */
    private void copy(ActionFrame buttons)
    {
        own.clear();
        for (final Action action : PlayerBindings.PLAYED)
        {
            copy(buttons, action);
        }
        for (final Action action : debug ? CHEATS : MENU)
        {
            copy(buttons, action);
        }
    }

    /**
     * Copy a button.
     * 
     * @param buttons The buttons of the devices.
     * @param action The button.
     */
    private void copy(ActionFrame buttons, Action action)
    {
        own.setDigital(action, buttons.isDown(action), buttons.wasPressed(action), buttons.wasReleased(action));
    }

    /**
     * Get the text shown over the play.
     * 
     * @return The text, {@code null} for none.
     */
    String getText()
    {
        final String text;
        if (told > 0)
        {
            text = services.strings().get(NetworkView.GONE);
        }
        else if (session != null && waiting)
        {
            text = NetworkView.getWait(services, GUEST, session.getWait());
        }
        else
        {
            text = null;
        }
        return text;
    }

    /**
     * End the game: the guest is told why.
     * 
     * @param end The reason.
     */
    void end(SessionEnd end)
    {
        if (session != null)
        {
            session.end(end);
            session = null;
        }
    }

    /**
     * Open the text when the scene is entered.
     */
    void open()
    {
        texts = new NetworkView(services);
    }

    /**
     * Draw the text over the play.
     * 
     * @param frame The frame.
     */
    void render(CommandBuffer frame)
    {
        texts.render(frame, getText());
    }

    @Override
    public void close()
    {
        end(SessionEnd.LEFT);
        if (texts != null)
        {
            texts.close();
            texts = null;
        }
    }

    /**
     * Close the session of a guest who left.
     */
    private void leaveSession()
    {
        session.close();
        session = null;
        writer = null;
        waiting = false;
    }

    /**
     * Tell if the play waits for the guest.
     * 
     * @return {@code true} while he loads the stage or does not answer.
     */
    boolean isWaiting()
    {
        return waiting;
    }

    /**
     * Get the session.
     * 
     * @return The session, {@code null} once ended.
     */
    HostSession getSession()
    {
        return session;
    }
}
