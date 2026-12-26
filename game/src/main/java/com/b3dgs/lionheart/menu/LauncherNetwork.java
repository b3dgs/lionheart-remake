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
package com.b3dgs.lionheart.menu;

import java.util.List;
import java.util.Locale;

import com.b3dgs.lionheart.network.FoundGame;
import com.b3dgs.lionheart.network.GameKind;
import com.b3dgs.lionheart.network.GuestSession;
import com.b3dgs.lionheart.network.HostSession;
import com.b3dgs.lionheart.network.Lobby;
import com.b3dgs.lionheart.network.SessionEnd;
import com.b3dgs.lionheart.save.Saves;

/**
 * What the panels of a network game choose and show: what the host plays, the address typed by the one who joins, and
 * the sessions, open while their panel is shown only (docs/remake/network.md, "Launcher menu"). Nothing of it is kept
 * in the options: the address of another player is not written to a file.
 */
public final class LauncherNetwork
{
    /** The count of the numbers of an address. */
    public static final int NUMBERS = 4;
    /** The count of the values of a number of an address. */
    private static final int VALUES = 256;
    /** The base of the digits typed. */
    private static final int BASE = 10;
    /** The numbers shown first, without an own address to start from. */
    private static final int[] FIRST = {192, 168, 1, 1};
    /** The start of the key of the reason of an end. */
    private static final String END = "launcher.hint.end-";

    /** The model of the menu. */
    private final LauncherModel model;
    /** The saves. */
    private final Saves saves;
    /** The numbers of the address to join. */
    private final int[] numbers = FIRST.clone();
    /** The sessions, {@code null} without a network. */
    private Lobby lobby;
    /** What the host plays. */
    private GameKind kind = GameKind.COOP;
    /** <code>true</code> to play the saved game when there is one. */
    private boolean saved = true;
    /** The save looked for last, {@code null} at first. */
    private String looked;
    /** <code>true</code> if the save looked for last exists. */
    private boolean found;
    /** The own addresses, read once for each game hosted: the system takes a while to tell them. */
    private List<String> own = List.of();
    /** The index of the own address shown. */
    private int shown;
    /** The address asked last. */
    private String asked = "";

    /**
     * Create the choices.
     * 
     * @param model The model of the menu.
     * @param saves The saves.
     */
    LauncherNetwork(LauncherModel model, Saves saves)
    {
        super();

        this.model = model;
        this.saves = saves;
    }

    /**
     * Set the sessions.
     * 
     * @param sessions The sessions, which open nothing before a panel asks for it.
     */
    public void setLobby(Lobby sessions)
    {
        lobby = sessions;
    }

    /**
     * Get the sessions.
     * 
     * @return The sessions, {@code null} without a network.
     */
    public Lobby getLobby()
    {
        return lobby;
    }

    /**
     * Run a step of the sessions: a guest whose host starts leaves the menu for the game.
     * 
     * @param staying {@code true} while the menu is not left.
     */
    void update(boolean staying)
    {
        if (lobby != null)
        {
            lobby.update();
            if (staying && lobby.getGuest() != null && lobby.getGuest().hasOrder())
            {
                model.start();
            }
        }
    }

    /**
     * Open a game which another player can join.
     */
    void host()
    {
        shown = 0;
        looked = null;
        saved = true;
        lobby.host(kind);
        own = lobby.getAddresses();
    }

    /**
     * Search the games of the local network, again when they are shown.
     */
    void search()
    {
        lobby.search();
    }

    /**
     * Start the address to type from the own one: both are nearly always in the same network.
     */
    void prepareAddress()
    {
        own = lobby.getAddresses();
        final String[] parts = own.isEmpty() ? new String[0] : own.get(0).split("\\.");
        for (int i = 0; i < NUMBERS; i++)
        {
            numbers[i] = parts.length == NUMBERS ? Integer.parseInt(parts[i]) : FIRST[i];
        }
    }

    /**
     * Join a game.
     * 
     * @param address The address of the host.
     */
    void join(String address)
    {
        asked = address;
        lobby.join(address);
    }

    /**
     * Join the game of the address typed.
     */
    void joinTyped()
    {
        join(getTyped());
    }

    /**
     * Close what the panels opened and the game did not take.
     */
    void leave()
    {
        if (lobby != null)
        {
            lobby.leave();
        }
    }

    /**
     * Get what the host plays.
     * 
     * @return The kind.
     */
    public GameKind getKind()
    {
        return kind;
    }

    /**
     * Tell if the host plays the co-op.
     * 
     * @return {@code true} if so.
     */
    boolean isCoop()
    {
        return kind == GameKind.COOP;
    }

    /**
     * Change what the host plays.
     */
    void changeKind()
    {
        kind = isCoop() ? GameKind.VERSUS : GameKind.COOP;
        if (lobby.getHost() != null)
        {
            lobby.getHost().setKind(kind);
        }
        model.getSound().ping();
    }

    /**
     * Get the text of a kind.
     * 
     * @param played The kind.
     * @return The text.
     */
    private String getKindText(GameKind played)
    {
        return model.text((played == GameKind.COOP ? GameMode.COOP : GameMode.VERSUS).getKey());
    }

    /**
     * Get the text of what the host plays.
     * 
     * @return The text.
     */
    String getKindText()
    {
        return getKindText(kind);
    }

    /**
     * Tell if the co-op of the present story and difficulty has a save, the one of the co-op of this machine.
     * 
     * @return {@code true} if so.
     */
    boolean hasSave()
    {
        final String story = model.getStory() + Saves.SHARED;
        final String difficulty = model.getOptions().difficulty();
        final String wanted = story + "/" + difficulty;
        if (!wanted.equals(looked))
        {
            looked = wanted;
            found = saves.loadProgress(story, difficulty).isPresent();
        }
        return isCoop() && found;
    }

    /**
     * Tell if the host resumes the saved game.
     * 
     * @return {@code true} if so, <code>false</code> for a new game.
     */
    public boolean isSaved()
    {
        return saved && hasSave();
    }

    /**
     * Choose between a new game and the saved one.
     */
    void toggleSaved()
    {
        saved = !saved;
        model.getSound().ping();
    }

    /**
     * Get the own address shown, to give to the other player.
     * 
     * @return The address, a dash without one.
     */
    String getAddress()
    {
        return own.isEmpty() ? "-" : own.get(Math.floorMod(shown, own.size()));
    }

    /**
     * Show another own address: a machine has one for each of its networks.
     * 
     * @param direction The direction.
     */
    void changeAddress(int direction)
    {
        shown += direction;
        model.getSound().ping();
    }

    /**
     * Tell if the other player has joined.
     * 
     * @return {@code true} if so.
     */
    boolean isGuestHere()
    {
        final HostSession host = lobby.getHost();
        return host != null && host.isGuestHere();
    }

    /**
     * Get the state of the other player.
     * 
     * @return The text.
     */
    String getGuestText()
    {
        return model.text(isGuestHere() ? "launcher.player-2.here" : "launcher.player-2.awaited");
    }

    /**
     * Get a game found.
     * 
     * @param index The index of the game.
     * @return The game, {@code null} without one.
     */
    FoundGame getFound(int index)
    {
        final List<FoundGame> games = lobby.getSearch() == null ? List.of() : lobby.getSearch().getGames();
        return index < games.size() ? games.get(index) : null;
    }

    /**
     * Get the text of a game found: what is played, or why it cannot be joined.
     * 
     * @param game The game.
     * @return The text.
     */
    String getFoundText(FoundGame game)
    {
        final String text;
        if (game.end() != null)
        {
            text = model.text("launcher.found." + getName(game.end()));
        }
        else
        {
            text = game.kind() == null ? "" : getKindText(game.kind());
        }
        return text;
    }

    /**
     * Get the text of the search.
     * 
     * @return The text.
     */
    String getSearchText()
    {
        final String text;
        if (lobby.getSearch() != null && lobby.getSearch().isSearching())
        {
            text = model.text("launcher.found.searching");
        }
        else
        {
            text = getFound(0) == null ? model.text("launcher.found.none") : "";
        }
        return text;
    }

    /**
     * Get a number of the address to join.
     * 
     * @param index The index of the number.
     * @return The number, from 0 to 255.
     */
    int getNumber(int index)
    {
        return numbers[index];
    }

    /**
     * Add to a number of the address to join, round from 255 to 0.
     * 
     * @param index The index of the number.
     * @param change What is added.
     */
    void addNumber(int index, int change)
    {
        numbers[index] = Math.floorMod(numbers[index] + change, VALUES);
        model.getSound().ping();
    }

    /**
     * Type a digit of a number of the address to join: a number above 255 starts again with the digit.
     * 
     * @param index The index of the number.
     * @param digit The digit, {@link MenuInput#ERASE} to remove the last one.
     */
    void typeDigit(int index, int digit)
    {
        final int typed;
        if (digit == MenuInput.ERASE)
        {
            typed = numbers[index] / BASE;
        }
        else
        {
            typed = numbers[index] * BASE + digit;
        }
        numbers[index] = typed < VALUES ? typed : digit;
        model.getSound().ping();
    }

    /**
     * Get the address typed.
     * 
     * @return The address.
     */
    String getTyped()
    {
        return String.format(Locale.ROOT,
                             "%d.%d.%d.%d",
                             Integer.valueOf(numbers[0]),
                             Integer.valueOf(numbers[1]),
                             Integer.valueOf(numbers[2]),
                             Integer.valueOf(numbers[NUMBERS - 1]));
    }

    /**
     * Get the address asked last.
     * 
     * @return The address.
     */
    String getAsked()
    {
        return asked;
    }

    /**
     * Get the state of the host asked last.
     * 
     * @return The text.
     */
    String getHostText()
    {
        final GuestSession guest = lobby.getGuest();
        final String key;
        if (guest == null)
        {
            key = "launcher.player-1.none";
        }
        else
        {
            key = guest.isJoined() ? "launcher.player-1.here" : "launcher.player-1.asked";
        }
        return model.text(key);
    }

    /**
     * Get the reason why the last session ended.
     * 
     * @param other The key of the text without an end.
     * @return The text.
     */
    String getEndText(String other)
    {
        final SessionEnd end = lobby == null ? null : lobby.getEnd();
        return model.text(end == null || end.isTold() ? other : END + getName(end));
    }

    /**
     * Get the name of an end in the keys of the texts.
     * 
     * @param end The end.
     * @return The name.
     */
    private static String getName(SessionEnd end)
    {
        return end.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
