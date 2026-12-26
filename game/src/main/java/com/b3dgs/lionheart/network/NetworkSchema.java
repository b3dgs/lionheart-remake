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

import java.util.List;

import com.b3dgs.lionengine.multiplayer.ReplicationSchema;
import com.b3dgs.lionengine.multiplayer.ReplicationSchemaBuilder;
import com.b3dgs.lionengine.network.ClientConfig;
import com.b3dgs.lionengine.network.ContentHash;
import com.b3dgs.lionengine.network.Delivery;
import com.b3dgs.lionengine.network.MessageType;
import com.b3dgs.lionengine.network.NetAddress;
import com.b3dgs.lionengine.network.ServerConfig;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.PlayerBindings;

/**
 * What the two machines agree on: the kinds of state, the messages, the buttons and the limits of the session. The
 * guest only sends the buttons of the play, so no message can pause, cheat or open anything on the host.
 */
final class NetworkSchema
{
    /** Name of the game on the network. */
    static final String GAME = "lionheart:play";
    /** Name of the player of the host. */
    static final String HOST = "player-1";
    /** Name of the player of the guest. */
    static final String GUEST = "player-2";
    /** Players of a game. */
    static final int PLAYERS = 2;
    /** Seconds without news after which the other machine is given up, a load of a stage left out. */
    static final double TIMEOUT = 10.0;
    /**
     * Seconds a machine has to load a stage, during which it neither reads nor sends: the longest silence that the
     * engine allows, which is the one of the connection.
     */
    static final double LOADING = 60.0;
    /** Steps between two beats of a machine. */
    static final int BEAT_STEPS = 10;
    /** Steps between two states sent. */
    static final int INTERVAL = 1;

    /** Every kind of state, in the order of the wire. */
    static final List<ShownKind> KINDS = List.of(ShownPlay.PLAY,
                                                 ShownPlay.CLOCK,
                                                 ShownPlay.HEARD,
                                                 ShownView.CAMERA,
                                                 ShownHero.LOOK,
                                                 ShownHero.PLACE,
                                                 ShownHero.PANEL,
                                                 ShownActor.LOOK,
                                                 ShownActor.PLACE,
                                                 ShownBoss.COLOURS,
                                                 ShownBoss.WRITTEN,
                                                 ShownMap.CELL);
    /** Every type of object. */
    static final List<String> OBJECTS = List.of(ShownPlay.OBJECT,
                                                ShownView.OBJECT,
                                                ShownHero.OBJECT,
                                                ShownActor.OBJECT,
                                                ShownMap.OBJECT);

    /** Stage to load, from the host. */
    static final MessageType<StageOrder> STAGE = new MessageType<>("lionheart:stage",
                                                                   Delivery.RELIABLE,
                                                                   new StageOrderCodec());
    /** News of the guest. */
    static final MessageType<GuestBeat> BEAT = new MessageType<>("lionheart:beat",
                                                                 Delivery.UNRELIABLE,
                                                                 new GuestBeat.Codec());
    /** News of the host. */
    static final MessageType<HostBeat> HERE = new MessageType<>("lionheart:here",
                                                                Delivery.UNRELIABLE,
                                                                new HostBeat.Codec());

    /**
     * Create the schema of a world.
     * 
     * @return The schema, the same on both machines.
     */
    static ReplicationSchema create()
    {
        final ReplicationSchemaBuilder builder = new ReplicationSchemaBuilder();
        KINDS.forEach(kind -> builder.addTrait(kind.getTrait()));
        OBJECTS.forEach(object -> builder.addObjectType(object, (id, owner) ->
        {
            // The traits hold everything.
        }));
        return builder.setActions(PlayerBindings.PLAYED).build();
    }

    /**
     * Get the configuration of the host.
     * 
     * @param schema The schema.
     * @param kind The kind of game.
     * @param version The version of the game ({@link NetworkVersion}).
     * @return The configuration.
     */
    static ServerConfig getServer(ReplicationSchema schema, GameKind kind, int version)
    {
        return schema.configure(new ServerConfig(kind.getServerName(),
                                                 GAME,
                                                 version).withMaxPlayers(PLAYERS)
                                                         .withTimeout(LOADING)
                                                         .withStepRate(Scale.RATE)
                                                         .withSnapshotInterval(INTERVAL),
                                STAGE,
                                BEAT,
                                HERE);
    }

    /**
     * Get the configuration of the guest.
     * 
     * @param schema The schema.
     * @param address The address of the host.
     * @param version The version of the game ({@link NetworkVersion}).
     * @return The configuration.
     */
    static ClientConfig getClient(ReplicationSchema schema, NetAddress address, int version)
    {
        return schema.configure(new ClientConfig(address, GUEST, GAME, version).withTimeout(LOADING),
                                STAGE,
                                BEAT,
                                HERE);
    }

    /**
     * Add every range to the version of the game.
     * 
     * @param hash The hash.
     */
    static void addTo(ContentHash hash)
    {
        KINDS.forEach(kind -> kind.addTo(hash));
    }

    /**
     * Private constructor.
     */
    private NetworkSchema()
    {
        throw new UnsupportedOperationException();
    }
}
