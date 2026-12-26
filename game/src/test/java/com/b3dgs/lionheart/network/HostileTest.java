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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.multiplayer.ReplicatedTrait;
import com.b3dgs.lionengine.multiplayer.ReplicationSchema;
import com.b3dgs.lionengine.multiplayer.ReplicationSchemaBuilder;
import com.b3dgs.lionengine.multiplayer.ServerWorld;
import com.b3dgs.lionengine.multiplayer.TraitCodec;
import com.b3dgs.lionengine.network.ClientConfig;
import com.b3dgs.lionengine.network.ConnectionState;
import com.b3dgs.lionengine.network.MessageCodec;
import com.b3dgs.lionengine.network.MessageType;
import com.b3dgs.lionengine.network.NetAddress;
import com.b3dgs.lionengine.network.NetReader;
import com.b3dgs.lionengine.network.NetWriter;
import com.b3dgs.lionengine.network.NetworkClient;
import com.b3dgs.lionengine.network.NetworkServer;
import com.b3dgs.lionengine.network.ServerConfig;
import com.b3dgs.lionengine.network.Transport;
import com.b3dgs.lionengine.network.UdpTransport;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.PlayerBindings;

/**
 * Test the host and the guest against machines that send anything: random, cut, huge and well formed but false
 * messages. Nothing may stop them, and a false value never reaches the game.
 */
final class HostileTest
{
    /** Address of the network in the memory. */
    private static final NetAddress HOST = NetAddress.parse("100::", UdpTransport.DEFAULT_PORT);
    /** Version played. */
    private static final int VERSION = 77;
    /** Largest datagram. */
    private static final int LARGEST = UdpTransport.DEFAULT_MAX_PAYLOAD;

    /** The network. */
    private final TestNetwork network = new TestNetwork();
    /** The random numbers, the same at each run. */
    private final RandomSource random = new RandomSource(42L);
    /** The host. */
    private HostSession host;

    /**
     * Create the test.
     */
    HostileTest()
    {
        super();
    }

    /**
     * Check that everything is closed.
     */
    @AfterEach
    void check()
    {
        if (host != null)
        {
            host.close();
        }
        assertEquals(0, network.getOpened());
    }

    /**
     * Send random datagrams of any size.
     * 
     * @param from The sender.
     * @param count The number of datagrams.
     * @return The number of bytes.
     */
    private int flood(Transport from, int count)
    {
        int bytes = 0;
        for (int i = 0; i < count; i++)
        {
            final NetWriter writer = new NetWriter(LARGEST);
            final byte[] data = new byte[random.nextInt(LARGEST + 1)];
            for (int j = 0; j < data.length; j++)
            {
                data[j] = (byte) random.nextInt(256);
            }
            if (data.length > 0)
            {
                // The first byte of a packet of the engine is a type: most of the types are tried.
                data[0] = (byte) random.nextInt(32);
            }
            writer.writeBytes(data, 0, data.length);
            from.send(writer, HOST);
            bytes += data.length;
        }
        return bytes;
    }

    /**
     * Count the bytes received.
     * 
     * @param transport The transport.
     * @return The bytes.
     */
    private static int receive(Transport transport)
    {
        final NetReader reader = new NetReader(LARGEST);
        int bytes = 0;
        while (transport.poll(reader) != null)
        {
            bytes += reader.getSize();
        }
        return bytes;
    }

    /**
     * Test random datagrams against a host that waits, then against a game.
     */
    @Test
    void testRandomDatagrams()
    {
        host = new HostSession(network.access(), GameKind.COOP, VERSION);
        final Transport stranger = network.open(5000);
        for (int i = 0; i < 200; i++)
        {
            final int asked = flood(stranger, 20);
            network.step();
            host.update(null);
            assertTrue(receive(stranger) <= asked, "never more than the question");
        }
        assertFalse(host.isGuestHere());
        final GuestSession guest = new GuestSession(network.access(), HOST, VERSION);
        for (int i = 0; i < 300; i++)
        {
            flood(stranger, 5);
            network.step();
            host.update(null);
            guest.update(null);
        }
        assertTrue(host.isGuestHere(), "the guest plays while a stranger floods");
        assertNull(guest.getEnd());
        guest.close();
        stranger.close();
    }

    /**
     * Test that a question of a search, sent again and again, never gets more bytes than it has.
     */
    @Test
    void testNoAmplification()
    {
        host = new HostSession(network.access(), GameKind.COOP, VERSION);
        final Transport stranger = network.open(5001);
        final Transport ear = network.open(5002);
        final NetWriter[] question = new NetWriter[1];
        final Transport spy = new Spy(stranger, datagram -> question[0] = datagram);
        final NetworkAccess access = network.access();
        final GameSearch search = new GameSearch(new NetworkAccess(access.opener(),
                                                                   () -> spy,
                                                                   access.clock(),
                                                                   access.platform(),
                                                                   access.addresses(),
                                                                   access.broadcasts(),
                                                                   access.permission(),
                                                                   access.log()),
                                                 VERSION);
        search.update();
        assertNotNull(question[0]);
        for (int i = 0; i < 100; i++)
        {
            ear.send(question[0], HOST);
            network.step();
            host.update(null);
        }
        assertTrue(receive(ear) <= question[0].getSize() * 100);
        ear.close();
        search.close();
    }

    /**
     * Test a guest accepted by the host whose news are false.
     */
    @Test
    void testFalseGuest()
    {
        for (int turn = 0; turn < 20; turn++)
        {
            host = new HostSession(network.access(), GameKind.COOP, VERSION);
            final ReplicationSchema schema = NetworkSchema.create();
            final MessageType<GuestBeat> beat = new MessageType<>(NetworkSchema.BEAT.id(),
                                                                  NetworkSchema.BEAT.delivery(),
                                                                  new Garbage<>());
            final ClientConfig config = schema.configure(new ClientConfig(HOST,
                                                                          "evil \u202Ename",
                                                                          NetworkSchema.GAME,
                                                                          VERSION),
                                                         NetworkSchema.STAGE,
                                                         beat,
                                                         NetworkSchema.HERE);
            final NetworkClient evil = new NetworkClient(config, network.open(0), network.access().clock());
            evil.connect();
            for (int i = 0; i < 100; i++)
            {
                network.step();
                host.update(null);
                evil.update();
                if (evil.getState() == ConnectionState.CONNECTED)
                {
                    evil.send(beat, GuestBeat.NONE);
                }
            }
            assertFalse(host.isGuestReady());
            assertEquals(-1, Math.min(-1, host.getBeat().loaded()));
            evil.close();
            host.close();
        }
        host = null;
    }

    /**
     * Test a host whose stages are false.
     */
    @Test
    void testFalseStage()
    {
        for (int turn = 0; turn < 20; turn++)
        {
            final ReplicationSchema schema = NetworkSchema.create();
            final MessageType<StageOrder> stage = new MessageType<>(NetworkSchema.STAGE.id(),
                                                                    NetworkSchema.STAGE.delivery(),
                                                                    new Garbage<>());
            final NetworkServer evil = new NetworkServer(configure(schema, stage),
                                                         network.open(UdpTransport.DEFAULT_PORT),
                                                         network.access().clock());
            final GuestSession guest = new GuestSession(network.access(), HOST, VERSION);
            for (int i = 0; i < 100; i++)
            {
                network.step();
                evil.update();
                guest.update(null);
                if (evil.getPlayers().size() > 0)
                {
                    evil.sendToAll(stage, SessionTest.order(0));
                }
            }
            final StageOrder order = guest.takeOrder();
            assertTrue(order == null || order.stage() >= 0 && order.stage() <= 255);
            guest.close();
            evil.close();
        }
    }

    /**
     * Configure a false host.
     * 
     * @param schema The schema.
     * @param stage The message of the stages.
     * @return The configuration.
     */
    private static ServerConfig configure(ReplicationSchema schema, MessageType<StageOrder> stage)
    {
        return schema.configure(new ServerConfig(GameKind.COOP.getServerName(),
                                                 NetworkSchema.GAME,
                                                 VERSION).withStepRate(Scale.RATE).withSnapshotInterval(1),
                                stage,
                                NetworkSchema.BEAT,
                                NetworkSchema.HERE);
    }

    /**
     * Test a host who shows more and more objects: the guest leaves him before they fill his memory.
     */
    @Test
    void testManyObjects()
    {
        final ReplicationSchema schema = NetworkSchema.create();
        final NetworkServer evil = new NetworkServer(configure(schema, NetworkSchema.STAGE),
                                                     network.open(UdpTransport.DEFAULT_PORT),
                                                     network.access().clock());
        final ServerWorld server = new ServerWorld(new World(), evil, schema);
        final TraitStorage<Shown> cells = server.register(ShownMap.CELL.getTrait());
        final GuestSession guest = new GuestSession(network.access(), HOST, VERSION);
        final ShownWorld shown = guest.open(SessionTest.order(0));
        int most = 0;
        for (int i = 0; i < 1000 && guest.getEnd() == null; i++)
        {
            network.step();
            for (int cell = 0; cell < 20; cell++)
            {
                cells.add(server.create(ShownMap.OBJECT, 0));
            }
            server.update(Scale.STEP_SECONDS);
            guest.update(null);
            most = Math.max(most, shown.count());
        }
        assertEquals(SessionEnd.BROKEN, guest.getEnd());
        assertTrue(most > GuestSession.MOST_OBJECTS / 2, "refused too early");
        assertTrue(most < GuestSession.MOST_OBJECTS * 2);
        guest.close();
        server.close();
        evil.close();
    }

    /**
     * Test a host whose states are out of their ranges, or cut.
     */
    @Test
    void testFalseStates()
    {
        for (int turn = 0; turn < 40; turn++)
        {
            final ReplicationSchemaBuilder builder = new ReplicationSchemaBuilder();
            final List<ReplicatedTrait<Shown>> traits = NetworkSchema.KINDS.stream()
                                                                           .map(ShownKind::getTrait)
                                                                           .map(this::falsify)
                                                                           .toList();
            traits.forEach(builder::addTrait);
            NetworkSchema.OBJECTS.forEach(object -> builder.addObjectType(object, (id, owner) ->
            {
                // Nothing to add.
            }));
            final ReplicationSchema schema = builder.setActions(PlayerBindings.PLAYED).build();
            final NetworkServer evil = new NetworkServer(configure(schema, NetworkSchema.STAGE),
                                                         network.open(UdpTransport.DEFAULT_PORT),
                                                         network.access().clock());
            final World world = new World();
            final ServerWorld server = new ServerWorld(world, evil, schema);
            final List<TraitStorage<Shown>> storages = traits.stream().map(server::register).toList();
            final GuestSession guest = new GuestSession(network.access(), HOST, VERSION);
            guest.open(SessionTest.order(0));
            for (int i = 0; i < 60; i++)
            {
                network.step();
                final long object = server.create(ShownPlay.OBJECT, 0);
                storages.forEach(storage -> storage.add(object));
                server.update(Scale.STEP_SECONDS);
                guest.update(null);
            }
            assertFalse(guest.isShown(), "nothing of it is shown");
            assertEquals(SessionEnd.BROKEN, guest.getEnd());
            guest.close();
            server.close();
            evil.close();
        }
    }

    /**
     * Make a trait whose wire form is false.
     * 
     * @param trait The trait.
     * @return The false trait, of the same identifier.
     */
    private ReplicatedTrait<Shown> falsify(ReplicatedTrait<Shown> trait)
    {
        return new ReplicatedTrait<>(trait.id(), trait.type(), new TraitCodec<Shown>()
        {
            @Override
            public void write(Shown shown, NetWriter writer)
            {
                writeGarbage(writer);
            }

            @Override
            public void read(NetReader reader, Shown shown)
            {
                // Never read by the host.
            }
        });
    }

    /**
     * Write some numbers.
     * 
     * @param writer The writer.
     */
    private void writeGarbage(NetWriter writer)
    {
        final int count = random.nextInt(24);
        for (int i = 0; i < count && writer.getRemaining() > Integer.BYTES + 1; i++)
        {
            writer.writeVarInt(random.nextBoolean() ? (int) random.nextLong() : random.nextInt(4));
        }
    }

    /**
     * Wire form that writes anything.
     * 
     * @param <T> The type of message.
     */
    private final class Garbage<T> implements MessageCodec<T>
    {
        /**
         * Create the wire form.
         */
        Garbage()
        {
            super();
        }

        @Override
        public void write(NetWriter writer, T message)
        {
            writeGarbage(writer);
        }

        @Override
        public T read(NetReader reader)
        {
            reader.fail();
            return null;
        }
    }

    /**
     * Transport that shows what it sends.
     * 
     * @param transport The transport.
     * @param listener The listener of the datagrams sent.
     */
    private record Spy(Transport transport, Consumer<NetWriter> listener) implements Transport
    {
        @Override
        public void send(NetWriter datagram, NetAddress target)
        {
            final byte[] bytes = new byte[datagram.getSize()];
            datagram.copyTo(bytes, 0);
            final NetWriter copy = new NetWriter(LARGEST);
            copy.writeBytes(bytes, 0, bytes.length);
            listener.accept(copy);
            transport.send(datagram, target);
        }

        @Override
        public NetAddress poll(NetReader into)
        {
            return transport.poll(into);
        }

        @Override
        public NetAddress getLocalAddress()
        {
            return transport.getLocalAddress();
        }

        @Override
        public int getMaxPayload()
        {
            return transport.getMaxPayload();
        }

        @Override
        public int getOversizedDrops()
        {
            return transport.getOversizedDrops();
        }

        @Override
        public int getSendFailures()
        {
            return transport.getSendFailures();
        }

        @Override
        public void close()
        {
            transport.close();
        }
    }
}
