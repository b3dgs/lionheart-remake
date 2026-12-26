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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.network.ConditionedTransport;
import com.b3dgs.lionengine.network.LoopbackNetwork;
import com.b3dgs.lionengine.network.NetAddress;
import com.b3dgs.lionengine.network.NetReader;
import com.b3dgs.lionengine.network.NetWriter;
import com.b3dgs.lionengine.network.NetworkConditions;
import com.b3dgs.lionengine.network.NetworkException;
import com.b3dgs.lionengine.network.Transport;
import com.b3dgs.lionengine.network.UdpTransport;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionheart.core.Scale;

/**
 * Network in the memory with its own clock, which only moves when told: delay, loss and silence do not depend on the
 * speed of the machine. It counts the transports open and the messages sent.
 */
public final class TestNetwork
{
    /** Duration of a step, in nanoseconds. */
    private static final long STEP = (long) (Scale.STEP_SECONDS * 1.0e9);

    /** The network. */
    private final LoopbackNetwork network = new LoopbackNetwork();
    /** The transports open. */
    private final List<Transport> opened = new ArrayList<>();
    /** The conditions of the transports opened from now on. */
    private NetworkConditions conditions = NetworkConditions.PERFECT;
    /** The time. */
    private long time = 1L;
    /** Messages sent. */
    private int sent;
    /** Times the permission was asked. */
    private int asked;
    /** <code>true</code> to refuse the ports. */
    private boolean refused;

    /**
     * Create the network.
     */
    public TestNetwork()
    {
        super();
    }

    /**
     * Get the way to the network of a machine.
     * 
     * @return The way.
     */
    public NetworkAccess access()
    {
        return new NetworkAccess(this::open,
                                 () -> open(UdpTransport.EPHEMERAL_PORT),
                                 () -> time,
                                 new HeadlessPlatform(320, 240),
                                 () -> List.of("192.168.1.20"),
                                 () -> asked++);
    }

    /**
     * Open a transport.
     * 
     * @param port The port.
     * @return The transport.
     */
    public Transport open(int port)
    {
        if (refused)
        {
            throw new NetworkException("Refused by the test");
        }
        final Transport transport = new Counted(new ConditionedTransport(network.open(port), conditions, () -> time));
        opened.add(transport);
        return transport;
    }

    /**
     * Set the conditions of the transports opened from now on.
     * 
     * @param conditions The conditions.
     */
    public void setConditions(NetworkConditions conditions)
    {
        this.conditions = conditions;
    }

    /**
     * Refuse the ports.
     */
    public void refuse()
    {
        refused = true;
    }

    /**
     * Move the clock by a step.
     */
    public void step()
    {
        time += STEP;
    }

    /**
     * Get the number of transports open.
     * 
     * @return The number.
     */
    public int getOpened()
    {
        return opened.size();
    }

    /**
     * Get the number of messages sent.
     * 
     * @return The number.
     */
    public int getSent()
    {
        return sent;
    }

    /**
     * Get the times the permission was asked.
     * 
     * @return The times.
     */
    public int getAsked()
    {
        return asked;
    }

    /**
     * Transport that is counted.
     */
    private final class Counted implements Transport
    {
        /** The transport. */
        private final Transport transport;

        /**
         * Create the transport.
         * 
         * @param transport The transport.
         */
        Counted(Transport transport)
        {
            super();
            this.transport = transport;
        }

        @Override
        public void send(NetWriter datagram, NetAddress target)
        {
            sent++;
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
            opened.remove(this);
            transport.close();
        }
    }
}
