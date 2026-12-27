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
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.AsyncLoading;
import com.b3dgs.lionengine.AsyncState;
import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.network.NetAddress;
import com.b3dgs.lionengine.network.NetworkException;
import com.b3dgs.lionengine.network.UdpTransport;
import com.b3dgs.lionheart.network.NetworkPermission.Answer;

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
    /** The end of its computation, delivered in a step. */
    private final Inbox inbox = new LobbyInbox();
    /** The version, <code>null</code> before the first use and after a failure: computed again at the next use. */
    private AsyncHandle<Integer> version;
    /** What to open once the version is known and the player let the network be used, <code>null</code> for nothing. */
    private IntConsumer awaited;
    /** The kind of the hosted game. */
    private GameKind kind = GameKind.COOP;
    /** The hosted game. */
    private HostSession host;
    /** The search. */
    private GameSearch search;
    /** The joined game. */
    private GuestSession guest;
    /** <code>true</code> if the debug view is allowed to this game. */
    private boolean debug;
    /** Why the last session is over, <code>null</code> for none. */
    private SessionEnd end;

    /**
     * Create a closed lobby.
     * 
     * @param access The way to the network.
     * @param computer Computes the version of the game ({@link NetworkVersion}), called once at the first use
     *            by a worker of the platform, so that the menu goes on.
     */
    public Lobby(NetworkAccess access, IntSupplier computer)
    {
        super();
        this.access = access;
        this.computer = computer;
    }

    /**
     * Open something as soon as possible: the version of the game is computed at the first use, and the player is asked
     * for the network where the system wants it.
     * 
     * @param opener Opens it, given the version.
     */
    private void prepare(IntConsumer opener)
    {
        leave();
        end = null;
        awaited = opener;
        if (version == null)
        {
            version = AsyncLoading.submit(access.platform().getWorkerPool(),
                                          inbox,
                                          computer::getAsInt,
                                          computed -> computed);
        }
        access.permission().ask();
        open();
    }

    /**
     * Open what is awaited once nothing lacks for it. A failure is told by {@link #getEnd()}.
     */
    private void open()
    {
        inbox.deliverAll();
        final Answer answer = access.permission().getAnswer();
        if (awaited == null || answer == Answer.AWAITED)
        {
            return;
        }
        if (answer == Answer.REFUSED)
        {
            awaited = null;
            end = SessionEnd.DENIED;
        }
        else if (version.getState() == AsyncState.FAILED)
        {
            access.log().log(LogLevel.WARNING, "The version of the game cannot be computed", version.getFailure());
            version = null;
            awaited = null;
            end = SessionEnd.UNAVAILABLE;
        }
        else if (version.getState() != AsyncState.PENDING)
        {
            final IntConsumer opener = awaited;
            awaited = null;
            try
            {
                opener.accept(version.get().intValue());
            }
            catch (final NetworkException exception)
            {
                access.log().log(LogLevel.WARNING, "The network cannot be used", exception);
                end = SessionEnd.UNAVAILABLE;
            }
        }
    }

    /**
     * Check if something is about to open.
     * 
     * @return <code>true</code> while the version is computed or the player asked for the network.
     */
    public boolean isPreparing()
    {
        return awaited != null;
    }

    /**
     * Host a game. A failure is told by {@link #getEnd()}.
     * 
     * @param played The kind of game.
     */
    public void host(GameKind played)
    {
        kind = played;
        prepare(number -> host = new HostSession(access, kind, number));
    }

    /**
     * Change the kind of the game hosted.
     * 
     * @param played The kind of game.
     */
    public void setKind(GameKind played)
    {
        kind = played;
        if (host != null)
        {
            host.setKind(played);
        }
    }

    /**
     * Search the games of the local network. A failure is told by {@link #getEnd()}.
     */
    public void search()
    {
        if (search == null)
        {
            prepare(number -> search = new GameSearch(access, number));
        }
        else
        {
            search.restart();
        }
    }

    /**
     * Join a game. A failure is told by {@link #getEnd()}.
     * 
     * @param address The address of its host, numbers only: no name is looked up.
     */
    public void join(String address)
    {
        prepare(number ->
        {
            guest = new GuestSession(access, NetAddress.parse(address, UdpTransport.DEFAULT_PORT), number);
            guest.setDebug(debug);
        });
    }

    /**
     * Set if the debug view is allowed to this game, which each host joined is told.
     * 
     * @param debug <code>true</code> if it is.
     */
    public void setDebug(boolean debug)
    {
        this.debug = debug;
    }

    /**
     * Open what waited and keep what is open alive. To call at each step.
     */
    public void update()
    {
        open();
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
     * Close what is open or about to: nothing listens nor sends any more.
     */
    public void leave()
    {
        awaited = null;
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
