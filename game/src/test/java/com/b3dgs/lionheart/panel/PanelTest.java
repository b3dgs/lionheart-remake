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
package com.b3dgs.lionheart.panel;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.StringTableBuilder;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.ViewMode;

/**
 * Test {@link Panel} on the values of hud-text.md: hearts, numbers, amulet, prompts, in the three views.
 */
final class PanelTest
{
    /** The texts. */
    private static final StringTable STRINGS = new StringTableBuilder("en").put(Panel.PAUSE, "PAUSE")
                                                                          .put(Panel.OK_TO, "OK TO")
                                                                          .put(Panel.QUIT, "QUIT?")
                                                                          .build();

    /**
     * Get the pieces of a kind.
     * 
     * @param pieces The pieces.
     * @param kind The kind.
     * @return The pieces of the kind, in order.
     */
    private static List<Piece> of(List<Piece> pieces, PieceKind kind)
    {
        return pieces.stream().filter(piece -> piece.kind() == kind).toList();
    }

    /**
     * Test the hearts for each count of full hearts and of lost ones: full, lost, then empty slots.
     */
    @Test
    void testHeartsAtEachValue()
    {
        for (int max = 0; max <= PanelLayout.SLOTS; max++)
        {
            for (int full = 0; full <= max; full++)
            {
                final Stock stock = new Stock(max, full, 2, 1);
                final int[] types = new Panel(stock, STRINGS).getHearts();
                for (int slot = 0; slot < PanelLayout.SLOTS; slot++)
                {
                    final int expected;
                    if (slot < full)
                    {
                        expected = 0;
                    }
                    else if (slot < max)
                    {
                        expected = 1;
                    }
                    else
                    {
                        expected = 2;
                    }
                    assertEquals(expected, types[slot], "max " + max + " full " + full + " slot " + slot);
                }
            }
        }
    }

    /**
     * Test the new game: 4 full hearts on the top row, empty slots below.
     */
    @Test
    void testNewGame()
    {
        final Panel panel = new Panel(Stock.createNewGame(), STRINGS);

        assertArrayEquals(new int[]
        {
            0, 0, 0, 0, 2, 2, 2, 2
        }, panel.getHearts());
        final List<Piece> hearts = of(panel.getPieces(PanelLayout.of(ViewMode.ORIGINAL, 280)), PieceKind.HEART);
        assertEquals(new Piece(PieceKind.HEART, 0, "", 1, 1), hearts.get(0));
        assertEquals(new Piece(PieceKind.HEART, 0, "", 25, 1), hearts.get(3));
        assertEquals(new Piece(PieceKind.HEART, 2, "", 1, 9), hearts.get(4));
        assertEquals(new Piece(PieceKind.HEART, 2, "", 25, 9), hearts.get(7));
    }

    /**
     * Test the panel of an arena: neither the face nor the lives, the rest as before.
     */
    @Test
    void testNoLives()
    {
        final Panel panel = new Panel(Stock.createNewGame(), STRINGS);
        final PanelLayout layout = PanelLayout.of(ViewMode.ORIGINAL, 280);
        final int all = panel.getPieces(layout).size();
        panel.setLivesVisible(false);

        final List<Piece> pieces = panel.getPieces(layout);
        assertEquals(all - 3, pieces.size());
        assertTrue(of(pieces, PieceKind.FACE).isEmpty());
        assertTrue(of(pieces, PieceKind.LIVES_DIGIT).isEmpty());
        assertEquals(2, of(pieces, PieceKind.CRYSTAL_DIGIT).size());
    }

    /**
     * Test the numbers at each value: two digits, "00" for 0.
     */
    @Test
    void testCrystalsAndLivesAtEachValue()
    {
        final Stock stock = Stock.createNewGame();
        final Panel panel = new Panel(stock, STRINGS);
        final PanelLayout layout = PanelLayout.of(ViewMode.ORIGINAL, 280);
        for (int value = 0; value <= Panel.MAX_NUMBER; value++)
        {
            stock.setCrystals(value);
            stock.setLives(value);
            panel.refresh();
            final List<Piece> pieces = panel.getPieces(layout);
            final List<Piece> crystals = of(pieces, PieceKind.CRYSTAL_DIGIT);
            final List<Piece> lives = of(pieces, PieceKind.LIVES_DIGIT);

            assertEquals(value / 10, crystals.get(0).value());
            assertEquals(value % 10, crystals.get(1).value());
            assertEquals(73, crystals.get(0).x());
            assertEquals(81, crystals.get(1).x());
            assertEquals(value / 10, lives.get(0).value());
            assertEquals(value % 10, lives.get(1).value());
            assertEquals(263, lives.get(0).x());
            assertEquals(271, lives.get(1).x());
        }
    }

    /**
     * Test that the panel shows what was refreshed: the hearts after a hit, not the stock set back at a death, and
     * never changes the stock.
     */
    @Test
    void testRefreshOnEvents()
    {
        final Stock stock = Stock.createNewGame();
        final Panel panel = new Panel(stock, STRINGS);
        final Simulation simulation = new Simulation(Simulation.DEFAULT_SEED, Actions.createPlayers(1));
        simulation.getEvents().addListener(panel);
        simulation.getWorld().addSystem(step ->
        {
            stock.setHitPoints(0);
            simulation.getEvents().hit(1L, 2L, 1);
        }, Slots.FIGHT);

        simulation.step(Scale.STEP_SECONDS);
        assertArrayEquals(new int[]
        {
            1, 1, 1, 1, 2, 2, 2, 2
        }, panel.getHearts());

        stock.setHitPoints(stock.getHearts());
        stock.setCrystals(7);
        assertArrayEquals(new int[]
        {
            1, 1, 1, 1, 2, 2, 2, 2
        }, panel.getHearts());
        assertEquals(0, of(panel.getPieces(PanelLayout.of(ViewMode.BASE, 320)), PieceKind.CRYSTAL_DIGIT).get(1).value());

        panel.refresh();
        assertEquals(7, of(panel.getPieces(PanelLayout.of(ViewMode.BASE, 320)), PieceKind.CRYSTAL_DIGIT).get(1).value());
        assertEquals(4, stock.getHitPoints());
        assertEquals(7, stock.getCrystals());
    }

    /**
     * Test the amulet, shown at once when picked up.
     */
    @Test
    void testAmulet()
    {
        final Stock stock = Stock.createNewGame();
        final Panel panel = new Panel(stock, STRINGS);
        final PanelLayout layout = PanelLayout.of(ViewMode.ORIGINAL, 280);
        assertTrue(of(panel.getPieces(layout), PieceKind.AMULET).isEmpty());

        stock.setAmulet(true);
        final Simulation simulation = new Simulation(Simulation.DEFAULT_SEED, Actions.createPlayers(1));
        simulation.getEvents().addListener(panel);
        simulation.getWorld().addSystem(step -> simulation.getEvents().pickup(0, 3L, 5), Slots.PICKUPS);
        simulation.step(Scale.STEP_SECONDS);

        assertEquals(new Piece(PieceKind.AMULET, 0, "", 201, 1), of(panel.getPieces(layout), PieceKind.AMULET).get(0));
    }

    /**
     * Test the sword of the option of the remake: hidden by default, its level at once when a sword is picked up, right
     * of the crystals.
     */
    @Test
    void testSword()
    {
        final Stock stock = Stock.createNewGame();
        final Panel panel = new Panel(stock, STRINGS);
        final PanelLayout layout = PanelLayout.of(ViewMode.WIDE, 426);
        assertTrue(of(panel.getPieces(layout), PieceKind.SWORD).isEmpty());

        panel.setSwordVisible(true);
        assertEquals(List.of(new Piece(PieceKind.SWORD, 1, "", 90, 0)), of(panel.getPieces(layout), PieceKind.SWORD));
        assertTrue(PanelLayout.SWORD_X > PanelLayout.CRYSTAL_TENS_X + 2 * PanelLayout.DIGIT_WIDTH, "after the digits");

        stock.setSword(3);
        final Simulation simulation = new Simulation(Simulation.DEFAULT_SEED, Actions.createPlayers(1));
        simulation.getEvents().addListener(panel);
        simulation.getWorld().addSystem(step -> simulation.getEvents().pickup(0, 3L, 54), Slots.PICKUPS);
        assertEquals(1, of(panel.getPieces(layout), PieceKind.SWORD).get(0).value());
        simulation.step(Scale.STEP_SECONDS);
        assertEquals(3, of(panel.getPieces(layout), PieceKind.SWORD).get(0).value());
        panel.setSwordVisible(false);
        assertTrue(of(panel.getPieces(layout), PieceKind.SWORD).isEmpty());
    }

    /**
     * Test the prompts: the text replaces the hearts, flashes white then black every 11 steps, and the end draws the
     * hearts.
     */
    @Test
    void testPrompts()
    {
        final Stock stock = Stock.createNewGame();
        final Panel panel = new Panel(stock, STRINGS);
        final PanelLayout layout = PanelLayout.of(ViewMode.ORIGINAL, 280);

        panel.setPrompt(Prompt.PAUSE);
        assertTrue(of(panel.getPieces(layout), PieceKind.HEART).isEmpty());
        assertEquals(List.of(new Piece(PieceKind.TEXT, 0, "PAUSE", 3, 3)), of(panel.getPieces(layout), PieceKind.TEXT));
        assertTrue(panel.isFlashWhite());
        for (int i = 0; i < Panel.FLASH_STEPS; i++)
        {
            assertTrue(panel.isFlashWhite());
            panel.step();
        }
        assertFalse(panel.isFlashWhite());
        for (int i = 0; i < Panel.FLASH_STEPS; i++)
        {
            panel.step();
        }
        assertTrue(panel.isFlashWhite());

        panel.setPrompt(Prompt.QUIT);
        assertEquals(List.of(new Piece(PieceKind.TEXT, 0, "OK TO", 3, 3), new Piece(PieceKind.TEXT, 0, "QUIT?", 3, 10)),
                     of(panel.getPieces(layout), PieceKind.TEXT));

        stock.setHitPoints(2);
        panel.setPrompt(Prompt.NONE);
        assertEquals(8, of(panel.getPieces(layout), PieceKind.HEART).size());
        assertEquals(1, of(panel.getPieces(layout), PieceKind.HEART).get(2).value());
    }

    /**
     * Test the three views: the hearts and crystals stay at the left, the amulet, the face and the lives follow the
     * right edge of a wider view, and the same layout is used by the clamped width of the screen.
     */
    @Test
    void testThreeViews()
    {
        final Stock stock = Stock.createNewGame();
        stock.setAmulet(true);
        final Panel panel = new Panel(stock, STRINGS);
        final int[][] faces =
        {
            {
                245, 201, 263
            },
            {
                285, 241, 303
            },
            {
                391, 347, 409
            }
        };
        final ViewMode[] modes = ViewMode.values();
        final int[] widths =
        {
            280, 320, 426
        };
        for (int i = 0; i < modes.length; i++)
        {
            final PanelLayout layout = PanelLayout.of(modes[i], widths[i]);
            final List<Piece> pieces = panel.getPieces(layout);

            assertEquals(faces[i][0], of(pieces, PieceKind.FACE).get(0).x());
            assertEquals(faces[i][1], of(pieces, PieceKind.AMULET).get(0).x());
            assertEquals(faces[i][2], of(pieces, PieceKind.LIVES_DIGIT).get(0).x());
            assertEquals(1, of(pieces, PieceKind.HEART).get(0).x());
            assertEquals(57, of(pieces, PieceKind.CRYSTAL_ICON).get(0).x());
            assertTrue(of(pieces, PieceKind.LIVES_DIGIT).get(1).x() + 8 <= widths[i]);
        }
        assertEquals(PanelLayout.of(ViewMode.WIDE, 426).getFaceX(), PanelLayout.of(ViewMode.WIDE, 1000).getFaceX());
    }
}
