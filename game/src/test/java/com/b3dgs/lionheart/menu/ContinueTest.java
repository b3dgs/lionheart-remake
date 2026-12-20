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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.MenuPage.Look;

/**
 * Test {@link Continue} with the numbers of menu.md, "Continue": the first second has 52 fields, the next ones 50, the
 * time out comes at field 1052 and answers NO, the hero shows his pictures 6 fields each, 51 more fields go by.
 */
final class ContinueTest
{
    /** Ticks of the sound. */
    private int ticks;
    /** The input, nothing pressed. */
    private final MenuInput input = new MenuInput();
    /** The logic under test. */
    private final Continue logic = new Continue(6, () -> ticks++);

    /**
     * Create the page of the question, attached to the logic.
     * 
     * @return The page.
     */
    private MenuPage attach()
    {
        final List<MenuRow> rows = List.of(new MenuRow(() -> "YES", 200).at(208).onActivate(() -> logic.answer(true)),
                                           new MenuRow(() -> "NO", 200).at(400).onActivate(() -> logic.answer(false)));
        final MenuPage page = new MenuPage(Look.CONTINUE, null, rows, null);
        page.setHorizontal(true);
        logic.attach(page);
        return page;
    }

    /**
     * Run fields.
     * 
     * @param fields The number of fields.
     */
    private void run(int fields)
    {
        for (int i = 0; i < fields; i++)
        {
            logic.step(input);
        }
    }

    /**
     * Test the counter: 20 at the start, 19 at field 52, 00 from field 1002, the time out at field 1052 with the sound
     * at each second and on the answer.
     */
    @Test
    void testCounter()
    {
        attach();
        assertEquals(6, logic.getCredits());
        assertEquals(Continue.COUNTDOWN, logic.getCounter());
        assertEquals(Continue.KNEELING, logic.getHero());
        run(Continue.FIRST_SECOND - 1);
        assertEquals(20, logic.getCounter());
        run(1);
        assertEquals(19, logic.getCounter());
        assertEquals(1, ticks);
        run(Continue.SECOND - 1);
        assertEquals(19, logic.getCounter());
        run(1);
        assertEquals(18, logic.getCounter());
        run(1002 - 102);
        assertEquals(0, logic.getCounter());
        run(49);
        assertEquals(0, logic.getCounter());
        assertNull(logic.getAnswer());
        run(1);
        assertEquals(Boolean.FALSE, logic.getAnswer());
        assertEquals(-1, logic.getCounter());
        assertEquals(22, ticks);
    }

    /**
     * Test the tune effect of a move of the cursor and of the answer (menu.md, "Continue": the cursor moved as in the
     * menus, then drawn again with the effect on the answer).
     */
    @Test
    void testMoveSound()
    {
        final MenuPage page = attach();
        page.update(new MenuInput().press(false, true, false, false), 0, 0);
        assertEquals(1, page.getCursor());
        assertEquals(1, ticks);
        page.update(new MenuInput().press(false, true, false, false), 0, 0);
        assertEquals(1, ticks);
        logic.answer(false);
        assertEquals(2, ticks);
        logic.answer(true);
        assertEquals(2, ticks);
    }

    /**
     * Test a YES: the counter erased, the cursor on YES, the pictures 2, 1, 0 of 6 fields, the screen ready to fade
     * down 69 fields after the answer (18 + 51).
     */
    @Test
    void testYes()
    {
        final MenuPage page = attach();
        page.setCursor(1);
        logic.answer(true);

        assertEquals(Boolean.TRUE, logic.getAnswer());
        assertEquals(-1, logic.getCounter());
        assertEquals(0, page.getCursor());
        assertEquals(2, logic.getHero());
        run(5);
        assertEquals(2, logic.getHero());
        run(1);
        assertEquals(1, logic.getHero());
        run(6);
        assertEquals(0, logic.getHero());
        run(6);
        assertEquals(0, logic.getHero());
        assertFalse(logic.isFinished());
        run(Continue.HOLD_FIELDS - 1);
        assertFalse(logic.isFinished());
        run(1);
        assertTrue(logic.isFinished());
        assertEquals(69, 3 * Continue.PICTURE_FIELDS + Continue.HOLD_FIELDS);
    }

    /**
     * Test a NO: the pictures 2, 3, 4, 5, 6, the last held, ready after 81 fields (30 + 51); a second answer changes
     * nothing.
     */
    @Test
    void testNo()
    {
        final MenuPage page = attach();
        logic.answer(false);
        logic.answer(true);

        assertEquals(Boolean.FALSE, logic.getAnswer());
        assertEquals(1, page.getCursor());
        final int[] heroes = new int[5];
        for (int i = 0; i < heroes.length; i++)
        {
            heroes[i] = logic.getHero();
            run(Continue.PICTURE_FIELDS);
        }
        assertEquals(List.of(2, 3, 4, 5, 6), List.of(heroes[0], heroes[1], heroes[2], heroes[3], heroes[4]));
        assertEquals(6, logic.getHero());
        run(Continue.HOLD_FIELDS - 1);
        assertFalse(logic.isFinished());
        run(1);
        assertTrue(logic.isFinished());
    }

    /**
     * Test the release wait of a cursor move: while a direction is held after the move, the counter does not count.
     */
    @Test
    void testReleaseWait()
    {
        final MenuPage page = attach();
        final MenuInput move = new MenuInput();
        page.update(move.press(false, true, false, false), 0, 0);
        assertEquals(1, page.getCursor());
        input.hold(Actions.RIGHT, 5);
        run(100);
        assertEquals(20, logic.getCounter());
        input.clear();
        run(Continue.FIRST_SECOND);
        assertEquals(19, logic.getCounter());
    }
}
