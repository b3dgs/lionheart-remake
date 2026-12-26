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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionheart.network.GameKind;
import com.b3dgs.lionheart.network.Lobby;
import com.b3dgs.lionheart.network.NetworkPermission;
import com.b3dgs.lionheart.network.SessionEnd;
import com.b3dgs.lionheart.network.TestNetwork;
import com.b3dgs.lionheart.save.Progress;

/**
 * Test the panels of the network games: what they open and close, what they say and what they choose
 * (docs/remake/network.md).
 */
final class LauncherNetworkTest
{
    /** The widths of the texts. */
    private static final LauncherLayout.Measure MEASURE = (text, large) -> text.length() * (large ? 12 : 7);
    /** The layout. */
    private static final LauncherLayout LAYOUT = new LauncherLayout(640, 480, true);
    /** The version of the game. */
    private static final int VERSION = 5;

    /** The network. */
    private final TestNetwork wire = new TestNetwork();
    /** The menu. */
    private final LauncherFixture fixture = new LauncherFixture();
    /** The model. */
    private final LauncherModel model = fixture.model();
    /** The choices. */
    private final LauncherNetwork network = model.getNetwork();
    /** The buttons. */
    private final MenuInput input = new MenuInput();
    /** The other machine. */
    private final Lobby other = new Lobby(wire.access(), () -> VERSION);
    /** The page. */
    private LauncherPage page;

    /**
     * Create the test.
     */
    LauncherNetworkTest()
    {
        super();
    }

    /**
     * Choose the network mode and open its panel.
     */
    @BeforeEach
    void open()
    {
        network.setLobby(new Lobby(wire.access(), () -> VERSION));
        while (!model.getMode().isNetwork())
        {
            model.changeMode(1);
        }
        page = new LauncherPage(LauncherPanels.first(model));
        confirm("Start game");
    }

    /**
     * Nothing stays open.
     */
    @AfterEach
    void close()
    {
        network.leave();
        other.close();
        assertEquals(0, wire.getOpened());
    }

    /**
     * Get a row shown.
     * 
     * @param label Its text.
     * @return The row.
     */
    private LauncherRow row(String label)
    {
        return page.getPanel()
                   .getShown()
                   .stream()
                   .filter(row -> label.equals(row.getLabel()))
                   .findFirst()
                   .orElseThrow();
    }

    /**
     * Press the button on a row.
     * 
     * @param label Its text.
     */
    private void confirm(String label)
    {
        final LauncherPlan plan = LAYOUT.plan(page.getPanel(), MEASURE);
        final int index = page.getPanel().getShown().indexOf(row(label));
        page.hover(plan, plan.getCenterX(), plan.getRowY(index - page.getScroll()) + 2.0);
        assertEquals(label, page.getCursorRow().getLabel());
        page.update(input.clear().act(true, false), plan);
        input.clear();
    }

    /**
     * Press the button that goes back.
     */
    private void back()
    {
        page.update(input.clear().act(false, true), LAYOUT.plan(page.getPanel(), MEASURE));
        input.clear();
    }

    /**
     * Run steps of both machines.
     * 
     * @param steps The steps.
     */
    private void step(int steps)
    {
        for (int i = 0; i < steps; i++)
        {
            wire.step();
            network.update(true);
            other.update();
        }
    }

    /**
     * Test that the mode, its panel and the time open and send nothing.
     */
    @Test
    void testNothingOpened()
    {
        assertEquals("Network", page.getPanel().heading().get());
        assertTrue(fixture.asked.isEmpty());
        step(100);
        assertEquals(0, wire.getOpened());
        assertEquals(0, wire.getSent());
        assertEquals(0, wire.getAsked(), "no permission asked before");
        back();
        assertEquals("Two players, each one on his machine", row("Start game").getHint());
    }

    /**
     * Test the panel of the host, from its opening to the start.
     */
    @Test
    void testHost()
    {
        confirm("Host a game");
        step(1);
        assertEquals(1, wire.getOpened());
        assertEquals(1, wire.getAsked());
        assertEquals("Co-op", row("Game mode").getValue());
        assertEquals("Original", row("Story set").getValue());
        assertEquals(TestNetwork.OWN, row("Your address").getValue());
        row("Your address").change(1);
        assertEquals(TestNetwork.OWN, row("Your address").getValue());
        assertEquals("Awaited", row("Player 2").getValue());
        assertEquals("Player 2 joins at your address", row("Start game").getHint());
        assertFalse(row("Start game").isEnabled());

        row("Game mode").change(1);
        assertEquals(GameKind.VERSUS, network.getKind());
        assertEquals(List.of("Game mode", "Your address", "Player 2", "Start game", "Done"),
                     page.getPanel().getShown().stream().map(LauncherRow::getLabel).toList());
        other.search();
        step(50);
        assertEquals(GameKind.VERSUS, other.getSearch().getGames().get(0).kind());
        other.join(TestNetwork.OWN);
        step(50);
        assertEquals("Connected", row("Player 2").getValue());
        assertEquals("Player 2 is here: start the game", row("Start game").getHint());
        confirm("Start game");
        assertEquals(List.of("start"), fixture.asked);

        back();
        step(10);
        assertEquals(0, wire.getOpened());
        assertEquals(SessionEnd.LEFT, other.getEnd());
    }

    /**
     * Test the choice of the saved co-op, offered when there is one.
     */
    @Test
    void testSaved()
    {
        assertFalse(network.isSaved());
        fixture.saves.setProgress("desert-coop", model.getOptions().difficulty(), new Progress("two", 1, 3, 4, 3, 6, 12, 2, 2500L, true));
        fixture.saves.write();
        confirm("Host a game");
        assertFalse(network.hasSave());
        while (!"Desert".equals(row("Story set").getValue()))
        {
            row("Story set").change(1);
        }
        assertEquals("Saved", row("Game").getValue());
        assertTrue(network.isSaved());
        row("Game").change(1);
        assertEquals("New", row("Game").getValue());
        assertFalse(network.isSaved());
        row("Game mode").change(1);
        assertFalse(network.hasSave(), "the duel has no save");
    }

    /**
     * Test the games found and the way to the one joined, then back.
     */
    @Test
    void testFound()
    {
        other.host(GameKind.VERSUS);
        confirm("Join a game");
        assertEquals("Searching", row("Search again").getValue());
        step(50);
        final LauncherRow game = page.getPanel().getShown().get(0);
        assertEquals("Versus", game.getValue());
        confirm(game.getLabel());
        assertEquals("Asked", row("Player 1").getValue());
        step(50);
        assertEquals("Connected", row("Player 1").getValue());
        assertEquals("Player 1 starts the game", row("Done").getHint());
        assertTrue(other.getHost().isGuestHere());
        confirm("Done");
        assertNotNull(network.getLobby().getSearch(), "back on the games found");
        assertNull(network.getLobby().getGuest());
        step(50);
        assertFalse(other.getHost().isGuestHere());
        back();
        assertEquals(1, wire.getOpened());
        assertNull(network.getLobby().getSearch());
    }

    /**
     * Test what the panels say of a game of another version, then of nothing found.
     */
    @Test
    void testVersion()
    {
        try (Lobby old = new Lobby(wire.access(), () -> VERSION - 1))
        {
            old.host(GameKind.COOP);
            confirm("Join a game");
            for (int i = 0; i < 50; i++)
            {
                old.update();
                step(1);
            }
            final LauncherRow game = page.getPanel().getShown().get(0);
            assertEquals("Other version", game.getValue());
            assertFalse(game.isEnabled());
            confirm("Type an address");
            confirm("Connect");
            for (int i = 0; i < 50; i++)
            {
                old.update();
                step(1);
            }
            assertEquals("Not connected", row("Player 1").getValue());
            assertEquals("The other game has another version", row("Done").getHint());
        }
        back();
        back();
        confirm("Search again");
        step(500);
        assertEquals("None found", row("Search again").getValue());
    }

    /**
     * Test the address typed, with the digits, the directions and the button, then no answer.
     */
    @Test
    void testAddress()
    {
        confirm("Join a game");
        confirm("Type an address");
        assertEquals("192", row("Number 1").getValue());
        assertEquals("20", row("Number 4").getValue());
        row("Number 4").change(1);
        assertEquals("21", row("Number 4").getValue());
        confirm("Number 4");
        assertEquals("31", row("Number 4").getValue());
        final LauncherPlan plan = LAYOUT.plan(page.getPanel(), MEASURE);
        for (final int code : new int[]
        {
            Key.BACKSPACE, Key.BACKSPACE, Key.DIGIT_0 + 2, Key.NUMPAD_0 + 5, Key.DIGIT_0 + 5
        })
        {
            page.update(input.clear().code(code), plan);
        }
        assertEquals("255", row("Number 4").getValue());
        page.update(input.clear().code(Key.DIGIT_0 + 7), plan);
        assertEquals("7", row("Number 4").getValue(), "above 255, the digit alone");
        page.update(input.clear().code(Key.A), plan);
        assertEquals("7", row("Number 4").getValue());
        final int y = plan.getRowY(3) + 2;
        page.update(input.clear().click(plan.getValueX(), y), plan);
        assertEquals("6", row("Number 4").getValue());
        page.update(input.clear().click(plan.getValueTextX() + 30.0, y), plan);
        assertEquals("7", row("Number 4").getValue());
        page.update(input.clear().click(plan.getLabelX(), y), plan);
        assertEquals("17", row("Number 4").getValue());
        assertEquals("192.168.1.17", row("Connect").getHint());
        confirm("Connect");
        assertEquals("192.168.1.17", row("Address").getValue());
        step(1000);
        assertEquals("No game answers at this address", row("Done").getHint());
    }

    /**
     * Test a network which cannot be used.
     */
    @Test
    void testUnavailable()
    {
        wire.refuse();
        confirm("Host a game");
        step(1);
        assertEquals("The network cannot be used", row("Start game").getHint());
        row("Game mode").change(1);
        back();
        confirm("Join a game");
        assertEquals("The network cannot be used", row("Search again").getHint());
        assertEquals("None found", row("Search again").getValue());
    }

    /**
     * Test the player who answers the system about the local network after the panel is open, then who refuses.
     */
    @Test
    void testPermission()
    {
        wire.setAnswer(NetworkPermission.Answer.AWAITED);
        confirm("Join a game");
        step(500);
        assertEquals("Searching", row("Search again").getValue());
        assertEquals(0, wire.getOpened());
        wire.setAnswer(NetworkPermission.Answer.REFUSED);
        step(1);
        assertEquals("None found", row("Search again").getValue());
        assertEquals("Allow the local network in the settings", row("Search again").getHint());
        wire.setAnswer(NetworkPermission.Answer.GRANTED);
        confirm("Search again");
        assertEquals("Searching", row("Search again").getValue());
        assertEquals(1, wire.getOpened());
        wire.setAnswer(NetworkPermission.Answer.AWAITED);
        network.join("192.168.1.17");
        assertEquals("Asked", network.getHostText());
    }
}
