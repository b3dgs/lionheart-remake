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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.memory.MemoryProvider;
import com.b3dgs.lionheart.menu.MenuPage.Look;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.strings.Strings;

/**
 * Test the pages of the menu with their model over the memory provider of the engine: the navigation by the actions
 * of the game, the values written to {@code options.json}, the save chosen, the continue.
 */
final class MenuPagesTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** The storage. */
    private final MemoryProvider storage = new MemoryProvider();
    /** What the pages asked of the game. */
    private final List<String> asked = new ArrayList<>();
    /** The pages opened. */
    private final List<Supplier<MenuPage>> opened = new ArrayList<>();
    /** The tunes played. */
    private final List<Integer> tunes = new ArrayList<>();
    /** The pings played. */
    private final List<String> pings = new ArrayList<>();
    /** The navigator under test. */
    private final MenuNavigator navigator = new MenuNavigator()
    {
        @Override
        public void open(Supplier<MenuPage> page)
        {
            opened.add(page);
        }

        @Override
        public void back()
        {
            asked.add("back");
        }
    };
    /** The saves. */
    private Saves saves = new Saves(storage, new Log((level, message, error) -> asked.add(level + " " + message)));
    /** The model. */
    private MenuModel model = create(true, true, true, true);

    /**
     * Create the model.
     * 
     * @param intro {@code true} if the game has an introduction.
     * @param quit {@code true} if the platform can quit.
     * @param flicker {@code true} if the flicker is offered.
     * @param touch {@code true} if the device has touch controls.
     * @return The model.
     */
    private MenuModel create(boolean intro, boolean quit, boolean flicker, boolean touch)
    {
        saves.loadOptions();
        final MenuModel.Actions actions = new MenuModel.Actions(() -> asked.add("start"),
                                                                intro ? () -> asked.add("intro") : null,
                                                                quit ? () -> asked.add("quit") : null,
                                                                table -> asked.add("language " + table.getLanguage()),
                                                                list -> asked.add("bindings " + list.size()));
        final MenuSound sound = new MenuSound()
        {
            @Override
            public void ping()
            {
                pings.add("ping");
            }

            @Override
            public void tune(int number)
            {
                tunes.add(Integer.valueOf(number));
            }
        };
        return new MenuModel(RESOURCES,
                             saves,
                             Strings.load(RESOURCES, Strings.REFERENCE),
                             new MenuModel.Features(filter -> !OutputFilter.HQ3X.equals(filter), flicker, touch, 1),
                             actions,
                             sound);
    }

    /**
     * Read the options written, as the next start would.
     * 
     * @return The options read from {@code options.json}.
     */
    private Options reload()
    {
        saves.write();
        return new Saves(storage, new Log((level, message, error) ->
        {
            // Silent
        })).loadOptions();
    }

    /**
     * Press a direction on the page: left, right, up or down.
     * 
     * @param page The page.
     * @param direction One of {@code l}, {@code r}, {@code u}, {@code d}.
     */
    private static void press(MenuPage page, char direction)
    {
        page.update(new MenuInput().press(direction == 'l', direction == 'r', direction == 'u', direction == 'd'),
                    0,
                    0);
    }

    /**
     * Confirm on the page.
     * 
     * @param page The page.
     */
    private static void confirm(MenuPage page)
    {
        page.update(new MenuInput().act(true, false), 0, 0);
    }

    /**
     * Test the main menu as in menu.md: Start game, Options, Introduction, Quit at their places, the cursor starting
     * on Options, a choice running its action.
     */
    @Test
    void testTitle()
    {
        final MenuPage page = MenuPages.title(model, navigator);

        assertEquals(Look.TITLE, page.getLook());
        assertNull(page.getHeading());
        assertEquals(List.of("Start game", "Options", "Introduction", "Quit"),
                     page.getRows().stream().map(MenuRow::getLabel).toList());
        assertEquals(List.of(130, 165, 200, 250), page.getRows().stream().map(MenuRow::getY).toList());
        assertEquals(1, page.getCursor());
        confirm(page);
        assertEquals(1, opened.size());
        assertEquals(Look.OPTIONS, opened.get(0).get().getLook());
        press(page, 'u');
        confirm(page);
        press(page, 'd');
        press(page, 'd');
        press(page, 'd');
        press(page, 'd');
        confirm(page);
        assertEquals(List.of("start", "quit"), asked);
    }

    /**
     * Test the tune effect of the main menu and of the options: once per move of the cursor, by a key or as the
     * pointer passes over another row, never when it stays on its row or hits the end of the list (menu.md, "Input",
     * x_x_opt:00722-00772).
     */
    @Test
    void testMovePing()
    {
        final MenuPage page = MenuPages.title(model, navigator);

        press(page, 'u');
        assertEquals(List.of("ping"), pings);
        press(page, 'u');
        assertEquals(1, pings.size());
        page.hover(320.0, page.getRows().get(0).getY() + 1.0);
        assertEquals(1, pings.size());
        page.hover(320.0, page.getRows().get(2).getY() + 1.0);
        assertEquals(2, page.getCursor());
        assertEquals(2, pings.size());
        page.hover(320.0, page.getRows().get(2).getY() + 2.0);
        assertEquals(2, pings.size());

        final MenuPage options = MenuPages.options(model, navigator);
        press(options, 'd');
        assertEquals(3, pings.size());
        options.hover(options.getRows().get(3).getX() + 1.0, options.getRows().get(3).getY() + 1.0);
        assertEquals(3, options.getCursor());
        assertEquals(4, pings.size());
    }

    /**
     * Test the main menu without introduction and without quit.
     */
    @Test
    void testTitleWithout()
    {
        model = create(false, false, false, false);
        final MenuPage page = MenuPages.title(model, navigator);

        assertEquals(List.of("Start game", "Options"), page.getRows().stream().map(MenuRow::getLabel).toList());
        model = create(false, true, false, false);
        assertEquals(200, MenuPages.title(model, navigator).getRows().get(2).getY());
    }

    /**
     * Test the difficulty: left goes down and wraps from the first to the last, right wraps from the last to the
     * first (menu.md, "Options"); the value is written to {@code options.json}.
     */
    @Test
    void testDifficulty()
    {
        final MenuPage page = MenuPages.options(model, navigator);

        assertEquals(Look.OPTIONS, page.getLook());
        assertEquals("OPTIONS", page.getHeading());
        assertEquals("Difficulty", page.getRows().get(0).getLabel());
        assertEquals("Normal", page.getRows().get(0).getValue());
        assertEquals(0, page.getCursor());
        press(page, 'l');
        assertEquals("Beginner", page.getRows().get(0).getValue());
        press(page, 'l');
        assertEquals("Lionhard", page.getRows().get(0).getValue());
        assertEquals("lionhard", reload().difficulty());
        press(page, 'r');
        assertEquals("Beginner", page.getRows().get(0).getValue());
        press(page, 'r');
        press(page, 'r');
        assertEquals("Hard", page.getRows().get(0).getValue());
        assertEquals("hard", reload().difficulty());
        assertEquals(5, pings.size());
    }

    /**
     * Test the options as in menu.md: Difficulty, Joystick, Soundtest and Done at their places and columns, Done
     * writes and goes back, back too.
     */
    @Test
    void testOptionsRows()
    {
        final MenuPage page = MenuPages.options(model, navigator);

        assertEquals(List.of("Difficulty", "Joystick", "Soundtest", "Done"),
                     page.getRows().stream().map(MenuRow::getLabel).toList());
        assertEquals(List.of(140, 175, 210, 254), page.getRows().stream().map(MenuRow::getY).toList());
        assertEquals(292, page.getRows().get(3).getX());
        assertEquals(208, page.getLabelX());
        assertEquals(333, page.getValueX());
        assertNull(page.getRows().get(3).getValue());
        for (int i = 0; i < 5; i++)
        {
            press(page, 'd');
        }
        assertEquals(3, page.getCursor());
        confirm(page);
        assertEquals("back", asked.get(asked.size() - 1));
        page.update(new MenuInput().act(false, true), 0, 0);
        assertEquals(2, asked.stream().filter("back"::equals).count());
    }

    /**
     * Test the joystick: either direction toggles one or two buttons (the stick up jumps or not), written to the
     * options, with the tune effect.
     */
    @Test
    void testJoystick()
    {
        final MenuPage page = MenuPages.options(model, navigator);

        press(page, 'd');
        assertEquals("1 Button", page.getRows().get(1).getValue());
        press(page, 'r');
        assertEquals("2 Buttons", page.getRows().get(1).getValue());
        assertFalse(reload().jumpWithUp());
        press(page, 'l');
        assertEquals("1 Button", page.getRows().get(1).getValue());
        assertTrue(reload().jumpWithUp());
        assertEquals(3, pings.size());
    }

    /**
     * Test the sound test: the number stays between 0 and 8, no effect on a change of the number (only the two moves
     * of the cursor to its row), the tune starts with the confirmation, a held direction repeats.
     */
    @Test
    void testSoundTest()
    {
        final MenuPage page = MenuPages.options(model, navigator);

        press(page, 'd');
        press(page, 'd');
        assertEquals("Soundtest", page.getRows().get(2).getLabel());
        assertEquals("Music 00", page.getRows().get(2).getValue());
        press(page, 'l');
        assertEquals(0, model.getTune());
        assertTrue(page.getRows().get(2).isRepeating());
        for (int i = 0; i < 10; i++)
        {
            press(page, 'r');
        }
        assertEquals("Music 08", page.getRows().get(2).getValue());
        confirm(page);
        assertEquals(List.of(8), tunes);
        assertEquals(List.of("ping", "ping"), pings);
    }

    /**
     * Test the continue: the question, the counter on two digits, the credits of the difficulty (menu.md), YES and NO
     * side by side, the hero.
     */
    @Test
    void testContinuePage()
    {
        final Continue logic = new Continue(6, () -> pings.add("tick"));
        final MenuPage page = MenuPages.continuePage(model, logic);

        assertEquals(Look.CONTINUE, page.getLook());
        assertEquals(List.of("CONTINUE ?", "(20)", "CREDITS: 6"),
                     page.getTexts().stream().map(text -> text.text().get()).toList());
        assertEquals(List.of(110, 130, 254), page.getTexts().stream().map(MenuPage.Text::y).toList());
        assertEquals(List.of(1, 1, 9), page.getTexts().stream().map(MenuPage.Text::color).toList());
        assertEquals(List.of("YES", "NO"), page.getRows().stream().map(MenuRow::getLabel).toList());
        assertEquals(List.of(208, 400), page.getRows().stream().map(MenuRow::getX).toList());
        assertEquals(List.of(200, 200), page.getRows().stream().map(MenuRow::getY).toList());
        assertEquals(0, page.getCursor());
        press(page, 'r');
        assertEquals(1, page.getCursor());
        confirm(page);
        assertEquals(Boolean.FALSE, logic.getAnswer());
        assertEquals("", page.getTexts().get(1).text().get());
        assertEquals("(05)", MenuPages.counter(5));
    }

    /**
     * Test the game over: the text at its place, nothing to choose.
     */
    @Test
    void testGameOver()
    {
        final MenuPage page = MenuPages.gameOver(model);

        assertEquals(Look.GAME_OVER, page.getLook());
        assertEquals(0, page.getRows().size());
        assertEquals("GAME OVER !", page.getTexts().get(0).text().get());
        assertEquals(175, page.getTexts().get(0).y());
    }

    /**
     * Test the model: the tune is kept between 0 and 8, the texts follow the language, a text with a number.
     */
    @Test
    void testModel()
    {
        model.setTune(100);
        assertEquals(MenuModel.TUNES, model.getTune());
        model.setTune(-3);
        assertEquals(0, model.getTune());
        assertEquals("CREDITS: 3", model.text("menu.credits", Integer.valueOf(3)));
        assertNotNull(model.getResources());
        assertNotNull(model.getSaves());
        assertNotNull(model.getFeatures());
        assertNotNull(model.getActions());
        assertNotNull(model.getSound());
        final StringTable table = Strings.load(RESOURCES, "de");
        assertEquals("de", table.getLanguage());
    }
}
