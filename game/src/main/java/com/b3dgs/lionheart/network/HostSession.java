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
package com.b3dgs.lionheart.network;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.multiplayer.Host;
import com.b3dgs.lionengine.multiplayer.ReplicationSchema;
import com.b3dgs.lionengine.network.DisconnectReason;
import com.b3dgs.lionengine.network.NetworkException;
import com.b3dgs.lionengine.network.NetworkServer;
import com.b3dgs.lionengine.network.PlayerInfo;
import com.b3dgs.lionengine.network.PlayerListener;
import com.b3dgs.lionengine.network.Transport;
import com.b3dgs.lionengine.network.UdpTransport;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.PlayerBindings;

/**
 * The session on the machine that hosts and plays. The play runs here only, between what the guest sent and what it is
 * shown ({@link #update(Runnable)}). The guest gives its buttons and nothing else; it can neither stop the host nor
 * make it write a file.
 */
public final class HostSession implements AutoCloseable
{
    /** Nobody has joined. */
    private static final int NOBODY = -1;

    /** The host of the engine: the server, and the player of this machine as its first client. */
    private final Host host;
    /** The schema of the worlds. */
    private final ReplicationSchema schema;
    /** The guest, {@link #NOBODY} before it joins and once it left. */
    private int guest = NOBODY;
    /** <code>true</code> once a guest left. */
    private boolean left;
    /** Last news of the guest. */
    private GuestBeat beat = GuestBeat.NONE;
    /** Steps since the last news, or since the guest was told a stage he has not loaded: his news are not enough. */
    private int silent;
    /** <code>true</code> once the guest has loaded the current stage. */
    private boolean ready;
    /** Steps since the last beat. */
    private int beatSteps;
    /** Number of the current stage. */
    private int epoch = NOBODY;
    /** What is shown of the current stage. */
    private ShownWorld shown;
    /** The step to run in the next update. */
    private Runnable task;

    /**
     * Open a game that can be joined on the local network.
     * 
     * @param access The way to the network.
     * @param kind The kind of game.
     * @param version The version of the game ({@link NetworkVersion}).
     * @throws NetworkException If the port cannot be used.
     */
    public HostSession(NetworkAccess access, GameKind kind, int version)
    {
        super();
        schema = NetworkSchema.create();
        final Transport transport = access.opener().apply(UdpTransport.DEFAULT_PORT);
        host = new Host(NetworkSchema.getServer(schema, kind, version),
                        NetworkSchema.HOST,
                        transport,
                        access.clock(),
                        access.platform());
        final NetworkServer server = host.getServer();
        server.addPlayerListener(new Guests());
        server.addMessageListener(NetworkSchema.BEAT, this::hear);
    }

    /**
     * Take news of the guest.
     * 
     * @param sender The sender.
     * @param news The news.
     */
    private void hear(int sender, GuestBeat news)
    {
        if (sender == guest)
        {
            beat = news;
            ready |= news.loaded() == epoch;
            if (!isLoading())
            {
                silent = 0;
            }
        }
    }

    /**
     * Change the kind of game shown in the lists, before the first stage.
     * 
     * @param kind The kind.
     */
    public void setKind(GameKind kind)
    {
        host.getServer().setServerName(kind.getServerName());
    }

    /**
     * Get the number of the next stage.
     * 
     * @return The number, for its order.
     */
    public int getNextEpoch()
    {
        return epoch + 1;
    }

    /**
     * Start a stage: the guest is told to load it and nobody can join any more. To call between two updates.
     * 
     * @param order The stage, of the number {@link #getNextEpoch()}.
     * @return What is shown of it, empty.
     */
    public ShownWorld open(StageOrder order)
    {
        final NetworkServer server = host.getServer();
        server.setJoinable(false);
        epoch = order.epoch();
        ready = false;
        silent = 0;
        shown = new ShownWorld();
        final int own = host.getPlayerId();
        host.attach(shown.getWorld(), schema, new World(), schema);
        shown.open(host.getServerWorld(), stepSeconds -> run());
        host.getServerWorld().setRelevanceFilter((player, object) -> player != own);
        if (isGuestHere())
        {
            server.send(guest, NetworkSchema.STAGE, order);
        }
        return shown;
    }

    /**
     * Run the step of the play.
     */
    private void run()
    {
        if (task != null)
        {
            final Runnable next = task;
            task = null;
            next.run();
        }
    }

    /**
     * Receive, run a step, then send. To call at each step of the game, whatever it shows.
     * 
     * @param step The step of the play, <code>null</code> to only keep the session.
     */
    public void update(Runnable step)
    {
        task = step;
        silent++;
        if (isGuestHere())
        {
            follow();
        }
        host.update(Scale.STEP_SECONDS);
        task = null;
    }

    /**
     * Tell the guest that the host is there, and give him up when he is silent for too long or does not load his stage:
     * one who only keeps his connection would hold the play without end.
     */
    private void follow()
    {
        final NetworkServer server = host.getServer();
        beatSteps++;
        if (Silence.isOver(silent, isLoading()))
        {
            server.kick(guest, SessionEnd.LEFT.name());
        }
        else if (beatSteps >= NetworkSchema.BEAT_STEPS)
        {
            beatSteps = 0;
            server.send(guest, NetworkSchema.HERE, new HostBeat(epoch));
        }
    }

    /**
     * Check if the guest has a stage to load.
     * 
     * @return <code>true</code> from the order of the stage to the first news of it.
     */
    private boolean isLoading()
    {
        return shown != null && !ready;
    }

    /**
     * Read the buttons of the guest, in the step of the play.
     * 
     * @param frame The buttons, neutral without a guest or when it is silent.
     */
    public void readGuest(ActionFrame frame)
    {
        frame.clear();
        if (isGuestHere())
        {
            final InputState input = host.getServerWorld().inputOf(guest);
            for (final Action action : PlayerBindings.PLAYED)
            {
                frame.setDigital(action, input.isDown(action), input.wasPressed(action), input.wasReleased(action));
            }
        }
    }

    /**
     * Check if a guest is there.
     * 
     * @return <code>true</code> from its join to its departure.
     */
    public boolean isGuestHere()
    {
        return guest != NOBODY;
    }

    /**
     * Check if a guest left.
     * 
     * @return <code>true</code> if so, until another one joins.
     */
    public boolean isGuestLeft()
    {
        return left;
    }

    /**
     * Check if the guest has loaded the current stage.
     * 
     * @return <code>true</code> if so.
     */
    public boolean isGuestReady()
    {
        return isGuestHere() && shown != null && ready;
    }

    /**
     * Get the last news of the guest.
     * 
     * @return The news.
     */
    public GuestBeat getBeat()
    {
        return beat;
    }

    /**
     * Get the seconds left to a silent guest before it is given up.
     * 
     * @return The seconds, 0 while news arrive and while he loads a stage.
     */
    public int getWait()
    {
        return isGuestReady() ? Silence.getWait(silent) : 0;
    }

    /**
     * Get the bytes sent to the guest in a second.
     * 
     * @return The bytes per second, 0 without a guest.
     */
    public double getSentBytes()
    {
        return isGuestHere() ? host.getServer().getStats(guest).getSentBytesPerSecond() : 0.0;
    }

    /**
     * End the game and tell the guest how. The session is closed.
     * 
     * @param end The end, told when the guest plays its own ({@link SessionEnd#isTold()}).
     */
    public void end(SessionEnd end)
    {
        if (isGuestHere() && end.isTold())
        {
            host.getServer().kick(guest, end.name());
        }
        close();
    }

    @Override
    public void close()
    {
        host.close();
    }

    /**
     * Listener of the guest who joins and leaves.
     */
    private final class Guests implements PlayerListener
    {
        /**
         * Create the listener.
         */
        Guests()
        {
            super();
        }

        @Override
        public void onPlayerJoined(PlayerInfo player)
        {
            if (!player.isHost())
            {
                guest = player.getId();
                left = false;
                beat = GuestBeat.NONE;
                ready = false;
                silent = 0;
            }
        }

        @Override
        public void onPlayerLeft(PlayerInfo player, DisconnectReason reason, String text)
        {
            if (player.getId() == guest)
            {
                guest = NOBODY;
                left = true;
            }
        }
    }
}
