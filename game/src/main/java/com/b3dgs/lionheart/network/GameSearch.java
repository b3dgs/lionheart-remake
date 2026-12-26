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
import java.util.function.Supplier;

import com.b3dgs.lionengine.network.ClientConfig;
import com.b3dgs.lionengine.network.Discovery;
import com.b3dgs.lionengine.network.NetAddress;
import com.b3dgs.lionengine.network.NetworkException;
import com.b3dgs.lionengine.network.ServerInfo;
import com.b3dgs.lionengine.network.UdpTransport;

/**
 * Search of the games of the local network: a question to every machine of it when the player asks for it, no server of
 * ours. The answers are bounded by the engine; only {@link #MOST} of them are kept.
 */
public final class GameSearch implements AutoCloseable
{
    /** Games listed at most. */
    public static final int MOST = 4;
    /** The most networks of this machine searched, besides the general broadcast. */
    private static final int NETWORKS = 8;
    /** The broadcast addresses of the networks of this machine. */
    private final Supplier<List<String>> broadcasts;

    /** The search of the engine. */
    private final Discovery discovery;
    /** What a host must answer to be joined. */
    private final ClientConfig wanted;

    /**
     * Start a search.
     * 
     * @param access The way to the network.
     * @param version The version of the game ({@link NetworkVersion}).
     * @throws NetworkException If the network cannot be used.
     */
    public GameSearch(NetworkAccess access, int version)
    {
        super();
        wanted = NetworkSchema.getClient(NetworkSchema.create(),
                                         NetAddress.parse("127.0.0.1", UdpTransport.DEFAULT_PORT),
                                         version);
        broadcasts = access.broadcasts();
        discovery = new Discovery(access.searcher().get(), access.clock());
        restart();
    }

    /**
     * Search again.
     */
    public void restart()
    {
        discovery.start();
        discovery.broadcast(UdpTransport.DEFAULT_PORT);
        broadcasts.get()
                  .stream()
                  .distinct()
                  .limit(NETWORKS)
                  .forEach(address -> discovery.query(NetAddress.parse(address, UdpTransport.DEFAULT_PORT)));
    }

    /**
     * Ask and listen. To call at each step.
     */
    public void update()
    {
        discovery.update();
    }

    /**
     * Check if the search goes on.
     * 
     * @return <code>true</code> until its end.
     */
    public boolean isSearching()
    {
        return discovery.isSearching();
    }

    /**
     * Get the games found, those of other programs left out.
     * 
     * @return The games, in the order of their answers.
     */
    public List<FoundGame> getGames()
    {
        final List<FoundGame> games = new ArrayList<>();
        for (final ServerInfo server : discovery.getServers())
        {
            if (games.size() < MOST && NetworkSchema.GAME.equals(server.getGameId()))
            {
                games.add(new FoundGame(server.getAddress().getHost(),
                                        GameKind.of(server.getServerName()),
                                        getEnd(server)));
            }
        }
        return games;
    }

    /**
     * Get what refuses a join.
     * 
     * @param server The host.
     * @return The end, <code>null</code> when it can be joined.
     */
    private SessionEnd getEnd(ServerInfo server)
    {
        final SessionEnd end;
        if (!server.isCompatible(wanted))
        {
            end = SessionEnd.VERSION;
        }
        else if (!server.isJoinable() || server.getPlayerCount() >= server.getMaxPlayers())
        {
            end = SessionEnd.FULL;
        }
        else
        {
            end = null;
        }
        return end;
    }

    @Override
    public void close()
    {
        discovery.close();
    }
}
