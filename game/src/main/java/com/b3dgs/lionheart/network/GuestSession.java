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

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.multiplayer.ClientWorld;
import com.b3dgs.lionengine.multiplayer.ReplicationSchema;
import com.b3dgs.lionengine.network.ConnectionListener;
import com.b3dgs.lionengine.network.ConnectionState;
import com.b3dgs.lionengine.network.DisconnectReason;
import com.b3dgs.lionengine.network.NetAddress;
import com.b3dgs.lionengine.network.NetworkClient;
import com.b3dgs.lionengine.network.NetworkException;
import com.b3dgs.lionengine.network.RejectReason;
import com.b3dgs.lionengine.network.UdpTransport;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;

/**
 * The session on the machine that joins. It sends its buttons and shows what the host decides; it runs no rule of the
 * play. A host that breaks the rules of the messages is left.
 */
public final class GuestSession implements AutoCloseable
{
    /** The most objects a host shows at once: far over those of a stage (docs/remake/network.md, "Trust"). */
    static final int MOST_OBJECTS = 2048;

    /** The client of the engine. */
    private final NetworkClient client;
    /** The schema of the worlds. */
    private final ReplicationSchema schema;
    /** The buttons sent. */
    private final InputState input = new InputState(Actions.createDefaultBindings());
    /** The side of the engine of the current stage, <code>null</code> between two stages. */
    private ClientWorld world;
    /** What is shown of the current stage, <code>null</code> between two stages. */
    private ShownWorld shown;
    /** Stage to load, <code>null</code> without any. */
    private StageOrder order;
    /** What the beats say. */
    private GuestBeat beat = GuestBeat.NONE;
    /** Steps since the last beat. */
    private int beatSteps;
    /** <code>true</code> from the order of a stage to its first state. */
    private boolean loading;
    /** The log. */
    private final Log log;
    /** Tick of the last state received. */
    private int tick;
    /** Steps since the last news of the host: its states in a stage, else its beats. */
    private int silent;
    /** <code>true</code> once in the game. */
    private boolean joined;
    /** Why the session is over, <code>null</code> before. */
    private SessionEnd end;

    /**
     * Ask to join a game.
     * 
     * @param access The way to the network.
     * @param address The address of the host.
     * @param version The version of the game ({@link NetworkVersion}).
     * @throws NetworkException If the network cannot be used.
     */
    public GuestSession(NetworkAccess access, NetAddress address, int version)
    {
        super();
        log = access.log();
        schema = NetworkSchema.create();
        client = new NetworkClient(NetworkSchema.getClient(schema, address, version),
                                   access.opener().apply(UdpTransport.EPHEMERAL_PORT),
                                   access.clock());
        client.addConnectionListener(new Connection());
        client.addMessageListener(NetworkSchema.STAGE, (sender, wanted) -> take(wanted));
        client.addMessageListener(NetworkSchema.HERE, (sender, news) -> hear());
        client.connect();
    }

    /**
     * Keep the order of a stage: the host loads it too, and says nothing meanwhile.
     * 
     * @param wanted The order.
     */
    private void take(StageOrder wanted)
    {
        order = wanted;
        loading = true;
        silent = 0;
    }

    /**
     * Take news of the host, which count outside a stage only: in it, one that sends no state is silent.
     */
    private void hear()
    {
        if (world == null)
        {
            silent = 0;
        }
    }

    /**
     * Set the options of the joystick, which the host applies to the hero of the guest.
     * 
     * @param jumpWithUp <code>true</code> to jump with up.
     * @param assistedJump <code>true</code> for the assisted jump.
     */
    public void setOptions(boolean jumpWithUp, boolean assistedJump)
    {
        beat = new GuestBeat(beat.loaded(), jumpWithUp, assistedJump, beat.debug());
    }

    /**
     * Set if the debug view is allowed to this game, which the host is told from the first news on.
     * 
     * @param debug <code>true</code> if it is.
     */
    public void setDebug(boolean debug)
    {
        beat = new GuestBeat(beat.loaded(), beat.jumpWithUp(), beat.assistedJump(), debug);
    }

    /**
     * Receive and send. To call at each step of the game, whatever it shows.
     * 
     * @param buttons The buttons, <code>null</code> for none.
     */
    public void update(ActionFrame buttons)
    {
        if (buttons == null)
        {
            input.advance(new ActionFrame(Actions.LIST));
        }
        else
        {
            input.advance(buttons);
        }
        beatSteps++;
        if (client.getState() == ConnectionState.CONNECTED && beatSteps >= NetworkSchema.BEAT_STEPS)
        {
            beatSteps = 0;
            client.send(NetworkSchema.BEAT, beat);
        }
        silent++;
        if (world == null)
        {
            client.update();
        }
        else
        {
            updateWorld();
        }
        if (end == null && Silence.isOver(silent, loading))
        {
            end = joined ? SessionEnd.LOST : SessionEnd.NO_ANSWER;
            client.disconnect();
        }
    }

    /**
     * Receive the states of the host. The engine throws when a state is refused by its wire form
     * ({@link ShownCodec}), and its world cannot be read any more: the guest leaves the stage and the host. He leaves
     * them too when the host shows more objects than a stage has, which would fill his memory.
     */
    private void updateWorld()
    {
        try
        {
            world.update(Scale.STEP_SECONDS);
        }
        catch (final IllegalStateException exception)
        {
            refuse(exception);
            return;
        }
        if (shown.count() > MOST_OBJECTS)
        {
            refuse(new IllegalStateException("Too many objects: " + shown.count()));
        }
        else if (world.getSnapshotTick() != tick)
        {
            tick = world.getSnapshotTick();
            silent = 0;
            loading &= order != null || !isShown();
        }
    }

    /**
     * Take the stage the host tells to load.
     * 
     * @return The last stage told, <code>null</code> without a new one.
     */
    public StageOrder takeOrder()
    {
        final StageOrder taken = order;
        order = null;
        return taken;
    }

    /**
     * Check if a stage waits to be loaded.
     * 
     * @return <code>true</code> if so.
     */
    public boolean hasOrder()
    {
        return order != null;
    }

    /**
     * Open a loaded stage: the host is told and its states are read from now on.
     * 
     * @param loaded The stage.
     * @return What the host shows, empty until its first state arrives.
     */
    public ShownWorld open(StageOrder loaded)
    {
        leaveStage();
        shown = new ShownWorld();
        world = new ClientWorld(shown.getWorld(), client, schema, loaded.epoch());
        world.setInputSource(input);
        shown.open(world::register);
        tick = ClientWorld.NO_SNAPSHOT;
        silent = 0;
        beat = new GuestBeat(loaded.epoch(), beat.jumpWithUp(), beat.assistedJump(), beat.debug());
        beatSteps = NetworkSchema.BEAT_STEPS;
        return shown;
    }

    /**
     * Stop to read the states of the stage, before another one is loaded.
     */
    public void leaveStage()
    {
        if (world != null)
        {
            world.close();
            world = null;
            shown = null;
        }
    }

    /**
     * Check if a state of the stage has arrived.
     * 
     * @return <code>true</code> if the stage can be shown.
     */
    public boolean isShown()
    {
        return shown != null && world.getSnapshotTick() != ClientWorld.NO_SNAPSHOT && shown.count(ShownPlay.PLAY) > 0;
    }

    /**
     * Get the seconds left to a silent host before it is given up.
     * 
     * @return The seconds, 0 while states arrive and while a stage is loaded, by this machine or by the host.
     */
    public int getWait()
    {
        return world == null || loading || end != null ? 0 : Silence.getWait(silent);
    }

    /**
     * Check if the host accepted the guest.
     * 
     * @return <code>true</code> if so.
     */
    public boolean isJoined()
    {
        return joined;
    }

    /**
     * Get why the session is over.
     * 
     * @return The end, <code>null</code> while it goes on.
     */
    public SessionEnd getEnd()
    {
        return end;
    }

    /**
     * Get the bytes sent to the host in a second.
     * 
     * @return The bytes per second.
     */
    public double getSentBytes()
    {
        return client.getStats().getSentBytesPerSecond();
    }

    /**
     * Get the time of a message to the host and back.
     * 
     * @return The time in seconds.
     */
    public double getRoundTrip()
    {
        return client.getStats().getRoundTrip();
    }

    /**
     * Leave a host whose state cannot be shown, and the stage with it.
     * 
     * @param cause What is wrong with it.
     */
    public void refuse(RuntimeException cause)
    {
        log.log(LogLevel.WARNING, "The host of the network game is left", cause);
        leaveStage();
        refuse();
    }

    /**
     * Leave a host whose message makes no sense.
     */
    public void refuse()
    {
        client.disconnect(DisconnectReason.PROTOCOL_ERROR);
        if (end == null)
        {
            end = SessionEnd.BROKEN;
        }
    }

    @Override
    public void close()
    {
        leaveStage();
        client.close();
    }

    /**
     * Listener of the connection. The texts of the host are never kept.
     */
    private final class Connection implements ConnectionListener
    {
        /**
         * Create the listener.
         */
        Connection()
        {
            super();
        }

        @Override
        public void onConnected()
        {
            joined = true;
            beatSteps = NetworkSchema.BEAT_STEPS;
        }

        @Override
        public void onRejected(RejectReason reason, String text)
        {
            end = SessionEnd.of(reason);
        }

        @Override
        public void onDisconnected(DisconnectReason reason, String text)
        {
            if (end == null)
            {
                end = SessionEnd.of(reason, text, joined);
            }
        }
    }
}
