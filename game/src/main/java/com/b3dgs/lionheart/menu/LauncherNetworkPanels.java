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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.b3dgs.lionheart.network.FoundGame;
import com.b3dgs.lionheart.network.GameSearch;

/**
 * The panels of a network game (docs/remake/network.md, "Launcher menu"): one player hosts and plays, the other one
 * joins a game found on the local network or the address he was given. What a panel opens is closed when he goes back.
 */
final class LauncherNetworkPanels
{
    /** Key of the row that goes back. */
    private static final String DONE = "menu.done";
    /** Key of the row and of the panel of the host. */
    private static final String HOST = "launcher.host";
    /** Key of the row and of the panel of the one who joins. */
    private static final String JOIN = "launcher.join";
    /** Key of the row and of the panel of the address typed. */
    private static final String ADDRESS = "launcher.address";
    /** Key of what the games found are. */
    private static final String FOUND = "launcher.hint.found";
    /** What the button adds to a number of an address. */
    private static final int LEAP = 10;

    /**
     * Private constructor.
     */
    private LauncherNetworkPanels()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Create the panel that asks who hosts.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The panel.
     */
    static LauncherPanel choice(LauncherModel model, LauncherNavigator navigator)
    {
        final LauncherNetwork network = model.getNetwork();
        final Runnable host = () ->
        {
            network.host();
            navigator.open(() -> host(model, navigator), network::leave);
        };
        final Runnable join = () ->
        {
            network.search();
            navigator.open(() -> join(model, navigator), network::leave);
        };
        final List<LauncherRow> rows = new ArrayList<>();
        rows.add(row(model, HOST).onActivate(host).hint(() -> model.text("launcher.hint.host")));
        rows.add(row(model, JOIN).onActivate(join).hint(() -> model.text("launcher.hint.join")));
        return new LauncherPanel(() -> model.text(GameMode.NETWORK.getKey()), rows, List.of(done(model, navigator)));
    }

    /**
     * Create the panel of the host: what is played, the address to give and the state of the other player.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The panel.
     */
    static LauncherPanel host(LauncherModel model, LauncherNavigator navigator)
    {
        final LauncherNetwork network = model.getNetwork();
        final Supplier<String> state = () -> network.getEndText(network.isGuestHere() ? "launcher.hint.ready"
                                                                                      : "launcher.hint.address");
        final List<LauncherRow> rows = new ArrayList<>();
        rows.add(row(model, "launcher.mode").value(network::getKindText)
                                            .onChange(direction -> network.changeKind())
                                            .hint(state));
        rows.add(row(model, "launcher.story").value(model::getStoryText)
                                             .onChange(model::changeStory)
                                             .shownWhen(network::isCoop)
                                             .hint(state));
        rows.add(row(model, "menu.difficulty").value(model::getDifficultyText)
                                              .onChange(model::changeDifficulty)
                                              .shownWhen(network::isCoop)
                                              .hint(state));
        final Supplier<String> game = () -> model.text(network.isSaved() ? "launcher.game.saved" : "launcher.game.new");
        rows.add(row(model, "launcher.game").value(game)
                                            .onChange(direction -> network.toggleSaved())
                                            .shownWhen(network::hasSave)
                                            .hint(state));
        rows.add(row(model, "launcher.own-address").value(network::getAddress)
                                                   .onChange(network::changeAddress)
                                                   .hint(state));
        rows.add(row(model, "launcher.player-2").value(network::getGuestText));
        final LauncherRow start = row(model, "menu.start").onActivate(model::start)
                                                          .enabledWhen(network::isGuestHere)
                                                          .hint(state);
        return new LauncherPanel(() -> model.text(HOST), rows, List.of(start, done(model, navigator).hint(state)));
    }

    /**
     * Create the panel of the one who joins: the games found and the way to type an address.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The panel.
     */
    static LauncherPanel join(LauncherModel model, LauncherNavigator navigator)
    {
        final LauncherNetwork network = model.getNetwork();
        final Supplier<String> state = () -> network.getEndText(FOUND);
        final List<LauncherRow> rows = new ArrayList<>();
        for (int i = 0; i < GameSearch.MOST; i++)
        {
            rows.add(found(model, navigator, i));
        }
        rows.add(row(model, "launcher.search").value(network::getSearchText).onActivate(network::search).hint(state));
        final Runnable type = () ->
        {
            network.prepareAddress();
            navigator.open(() -> address(model, navigator));
        };
        final LauncherRow typed = row(model, ADDRESS).onActivate(type).hint(state);
        return new LauncherPanel(() -> model.text(JOIN), rows, List.of(typed, done(model, navigator).hint(state)));
    }

    /**
     * Create the row of a game found.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @param index The index of the game.
     * @return The row.
     */
    private static LauncherRow found(LauncherModel model, LauncherNavigator navigator, int index)
    {
        final LauncherNetwork network = model.getNetwork();
        final Supplier<FoundGame> game = () -> network.getFound(index);
        final Runnable join = () ->
        {
            network.join(game.get().address());
            openWait(model, navigator);
        };
        final LauncherRow row = new LauncherRow(() -> game.get() == null ? "" : game.get().address());
        return row.value(() -> network.getFoundText(game.get()))
                  .onActivate(join)
                  .shownWhen(() -> game.get() != null)
                  .enabledWhen(() -> game.get() != null && game.get().end() == null)
                  .hint(() -> network.getEndText(FOUND));
    }

    /**
     * Create the panel of the address typed, one row for each of its numbers.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The panel.
     */
    static LauncherPanel address(LauncherModel model, LauncherNavigator navigator)
    {
        final LauncherNetwork network = model.getNetwork();
        final List<LauncherRow> rows = new ArrayList<>();
        for (int i = 0; i < LauncherNetwork.NUMBERS; i++)
        {
            rows.add(number(model, i));
        }
        final Runnable connect = () ->
        {
            network.joinTyped();
            openWait(model, navigator);
        };
        final LauncherRow row = row(model, "launcher.connect").onActivate(connect).hint(network::getTyped);
        return new LauncherPanel(() -> model.text(ADDRESS), rows, List.of(row, done(model, navigator)));
    }

    /**
     * Create the row of a number of the address typed.
     * 
     * @param model The model.
     * @param index The index of the number.
     * @return The row.
     */
    private static LauncherRow number(LauncherModel model, int index)
    {
        final LauncherNetwork network = model.getNetwork();
        final LauncherRow row = new LauncherRow(() -> model.text("launcher.number", Integer.valueOf(index + 1)));
        return row.value(() -> String.valueOf(network.getNumber(index)))
                  .onRepeatedChange(direction -> network.addNumber(index, direction))
                  .onActivate(() -> network.addNumber(index, LEAP))
                  .onDigit(digit -> network.typeDigit(index, digit))
                  .hint(() -> model.text("launcher.hint.number"));
    }

    /**
     * Open the panel shown until the host starts. Going back leaves the host and searches again.
     * 
     * @param model The model.
     * @param navigator The navigator.
     */
    private static void openWait(LauncherModel model, LauncherNavigator navigator)
    {
        navigator.open(() -> wait(model, navigator), model.getNetwork()::search);
    }

    /**
     * Create the panel shown until the host starts.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The panel.
     */
    static LauncherPanel wait(LauncherModel model, LauncherNavigator navigator)
    {
        final LauncherNetwork network = model.getNetwork();
        final Supplier<String> state = () -> network.getEndText("launcher.hint.wait");
        final List<LauncherRow> rows = new ArrayList<>();
        rows.add(row(model, "launcher.host-address").value(network::getAsked));
        rows.add(row(model, "launcher.player-1").value(network::getHostText));
        return new LauncherPanel(() -> model.text(JOIN), rows, List.of(done(model, navigator).hint(state)));
    }

    /**
     * Create a row whose text is a key.
     * 
     * @param model The model.
     * @param key The key.
     * @return The row.
     */
    private static LauncherRow row(LauncherModel model, String key)
    {
        return new LauncherRow(() -> model.text(key));
    }

    /**
     * Create the row that goes back.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The row.
     */
    private static LauncherRow done(LauncherModel model, LauncherNavigator navigator)
    {
        return row(model, DONE).onActivate(navigator::back);
    }
}
