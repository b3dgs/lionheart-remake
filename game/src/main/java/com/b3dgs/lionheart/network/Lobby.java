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
import java.util.function.IntSupplier;

import com.b3dgs.lionengine.network.NetAddress;
import com.b3dgs.lionengine.network.NetworkException;
import com.b3dgs.lionengine.network.UdpTransport;

/**
 * What the launcher does with the network before a game: host one, search those of the local network, join one. Nothing
 * is open before one of the three is asked, one of them at most is open, and {@link #leave()} closes it. A game that
 * begins takes its session with it ({@link #takeHost()}, {@link #takeGuest()}).
 */
public final class Lobby implements AutoCloseable
{
    /** The way to the network. */
    private final NetworkAccess access;
    /** Computes the version of the game, once. */
    private final IntSupplier computer;
    /** The version, <code>null</code> before the first use. */
    private Integer version;
    /** The hosted game. */
    private HostSession host;
    /** The search. */
    private GameSearch search;
    /** The joined game. */
    private GuestSession guest;
    /** Why the last session is over, <code>null</code> for none. */
    private SessionEnd end;

    /**
     * Create a closed lobby.
     * 
     * @param access The way to the network.
     * @param computer Computes the version of the game ({@link NetworkVersion}), called once at the first use.
     */
    public Lobby(NetworkAccess access, IntSupplier computer)
    {
        super();
        this.access = access;
        this.computer = computer;
    }

    /**
     * Prepare the network for the first use: the version of the game, and the question to the player where the system
     * wants one.
     * 
     * @return The version.
     */
    private int prepare()
    {
        leave();
        end = null;
        access.permission().run();
        if (version == null)
        {
            version = Integer.valueOf(computer.getAsInt());
        }
        return version.intValue();
    }

    /**
     * Host a game. A failure is told by {@link #getEnd()}.
     * 
     * @param kind The kind of game.
     */
    public void host(GameKind kind)
    {
        final int played = prepare();
        try
        {
            host = new HostSession(access, kind, played);
        }
        catch (final NetworkException exception)
        {
            end = SessionEnd.UNAVAILABLE;
        }
    }

    /**
     * Search the games of the local network. A failure is told by {@link #getEnd()}.
     */
    public void search()
    {
        if (search != null)
        {
            search.restart();
            return;
        }
        final int played = prepare();
        try
        {
            search = new GameSearch(access, played);
        }
        catch (final NetworkException exception)
        {
            end = SessionEnd.UNAVAILABLE;
        }
    }

    /**
     * Join a game. A failure is told by {@link #getEnd()}.
     * 
     * @param address The address of its host, numbers only: no name is looked up.
     */
    public void join(String address)
    {
        final int played = prepare();
        try
        {
            guest = new GuestSession(access, NetAddress.parse(address, UdpTransport.DEFAULT_PORT), played);
        }
        catch (final NetworkException exception)
        {
            end = SessionEnd.UNAVAILABLE;
        }
    }

    /**
     * Keep what is open alive. To call at each step.
     */
    public void update()
    {
        if (host != null)
        {
            host.update(null);
        }
        if (search != null)
        {
            search.update();
        }
        if (guest != null)
        {
            guest.update(null);
            if (guest.getEnd() != null)
            {
                end = guest.getEnd();
                guest.close();
                guest = null;
            }
        }
    }

    /**
     * Get the addresses to give to the other player.
     * 
     * @return The addresses of this machine.
     */
    public List<String> getAddresses()
    {
        return access.addresses().get();
    }

    /**
     * Get the hosted game.
     * 
     * @return The session, <code>null</code> without.
     */
    public HostSession getHost()
    {
        return host;
    }

    /**
     * Get the search.
     * 
     * @return The search, <code>null</code> without.
     */
    public GameSearch getSearch()
    {
        return search;
    }

    /**
     * Get the joined game.
     * 
     * @return The session, <code>null</code> without.
     */
    public GuestSession getGuest()
    {
        return guest;
    }

    /**
     * Get why the last session is over or could not start.
     * 
     * @return The end, <code>null</code> for none.
     */
    public SessionEnd getEnd()
    {
        return end;
    }

    /**
     * Set why the last game is over, to tell it.
     * 
     * @param end The end, <code>null</code> for none.
     */
    public void setEnd(SessionEnd end)
    {
        this.end = end;
    }

    /**
     * Take the hosted game, which the caller closes.
     * 
     * @return The session, <code>null</code> without.
     */
    public HostSession takeHost()
    {
        final HostSession taken = host;
        host = null;
        return taken;
    }

    /**
     * Take the joined game, which the caller closes.
     * 
     * @return The session, <code>null</code> without.
     */
    public GuestSession takeGuest()
    {
        final GuestSession taken = guest;
        guest = null;
        return taken;
    }

    /**
     * Close what is open: nothing listens nor sends any more.
     */
    public void leave()
    {
        if (host != null)
        {
            host.close();
            host = null;
        }
        if (search != null)
        {
            search.close();
            search = null;
        }
        if (guest != null)
        {
            guest.close();
            guest = null;
        }
    }

    @Override
    public void close()
    {
        leave();
    }
}
