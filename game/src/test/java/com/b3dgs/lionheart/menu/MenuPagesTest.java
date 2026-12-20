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
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.memory.MemoryProvider;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.MenuPage.Look;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewMode;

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
     * Test the options: the pages to open, the rows with the touch controls and without, Done writes and goes back.
     */
    @Test
    void testOptionsRows()
    {
        MenuPage page = MenuPages.options(model, navigator);

        assertEquals(List.of("Difficulty", "Story", "Picture", "Sound", "Controls", "Touch", "Language", "Done"),
                     page.getRows().stream().map(MenuRow::getLabel).toList());
        assertEquals(List.of(134, 158, 182, 206, 230, 254, 278, 302), page.getRows().stream().map(MenuRow::getY).toList());
        for (int i = 1; i < 7; i++)
        {
            press(page, 'd');
            confirm(page);
        }
        assertEquals(6, opened.size());
        final List<String> headings = opened.stream().map(page2 -> page2.get().getHeading()).toList();
        assertEquals(List.of("STORY", "PICTURE", "SOUND", "CONTROLS", "TOUCH", "LANGUAGE"), headings);

        model = create(true, true, true, false);
        page = MenuPages.options(model, navigator);
        assertEquals(List.of("Difficulty", "Story", "Picture", "Sound", "Controls", "Language", "Done"),
                     page.getRows().stream().map(MenuRow::getLabel).toList());
        for (int i = 0; i < 6; i++)
        {
            press(page, 'd');
        }
        confirm(page);
        assertEquals("back", asked.get(asked.size() - 1));
        page.update(new MenuInput().act(false, true), 0, 0);
        assertEquals(2, asked.stream().filter("back"::equals).count());
    }

    /**
     * Test the page of the story: the save of the story in the difficulty, one per story and difficulty, and the new
     * game.
     */
    @Test
    void testStory()
    {
        final MenuPage page = MenuPages.story(model, navigator);

        assertEquals("STORY", page.getHeading());
        assertEquals("Lionheart Remake", page.getRows().get(0).getValue());
        assertEquals("None", page.getRows().get(1).getValue());
        saves.setProgress("lionheart", "normal", new Progress("2-1", -1, 4, 4, 3, 6, 0, 1, 0L, false));
        saves.write();
        assertEquals("Stage 2-1", page.getRows().get(1).getValue(), asked.toString());
        MenuPages.changeDifficulty(model, 1);
        assertEquals("None", page.getRows().get(1).getValue());
        MenuPages.changeDifficulty(model, -1);
        assertEquals("Stage 2-1", page.getRows().get(1).getValue());

        assertFalse(model.isStartOver());
        assertEquals("Off", page.getRows().get(2).getValue());
        press(page, 'd');
        press(page, 'r');
        assertTrue(model.isStartOver());
        assertEquals("On", page.getRows().get(2).getValue());
        assertEquals(4, MenuModel.STORIES.size() + 3);
        assertEquals(List.of("beginner", "normal", "hard", "lionhard"), model.getDifficulties());
        assertEquals("Hard", model.getDifficultyText("hard"));
    }

    /**
     * Test the language: the options keep it, the texts are read again and the game is told.
     */
    @Test
    void testLanguage()
    {
        final MenuPage page = MenuPages.language(model, navigator);

        assertEquals("LANGUAGE", page.getHeading());
        assertEquals(List.of("System", "English", "Français", "Español", "Deutsch", "Português", "Italiano", "Done"),
                     page.getRows().stream().map(MenuRow::getLabel).toList());
        assertEquals("<", page.getRows().get(0).getValue());
        press(page, 'd');
        press(page, 'd');
        confirm(page);
        assertEquals("fr", model.getOptions().language());
        assertEquals("fr", reload().language());
        assertEquals("OUI", model.text("menu.yes"));
        assertEquals("<", page.getRows().get(2).getValue());
        assertEquals("", page.getRows().get(0).getValue());
        assertEquals(List.of("language fr"), asked);
        assertEquals("Langue", model.text("menu.language"));
        confirm(page);
        press(page, 'u');
        press(page, 'u');
        confirm(page);
        assertEquals(Options.SYSTEM_LANGUAGE, model.getOptions().language());
        assertEquals("fr", Strings.load(RESOURCES, "fr").getLanguage());
    }

    /**
     * Test the picture: the view, the flicker offered at 50 Hz, the 25 pictures, the filters the renderer supports, the
     * scaling by whole multiples; each value is written to {@code options.json}.
     */
    @Test
    void testPicture()
    {
        final MenuPage page = SettingsPages.picture(model, navigator);

        assertEquals("PICTURE", page.getHeading());
        assertEquals(List.of("View", "Flicker", "25 pictures", "Filter", "Whole scale", "Done"),
                     page.getRows().stream().map(MenuRow::getLabel).toList());
        assertEquals("Wide", page.getRows().get(0).getValue());
        press(page, 'r');
        assertEquals("Base", page.getRows().get(0).getValue());
        press(page, 'r');
        assertEquals(ViewMode.ORIGINAL, model.getOptions().view());
        press(page, 'r');
        assertEquals(ViewMode.WIDE, model.getOptions().view());
        press(page, 'l');
        assertEquals("Original", page.getRows().get(0).getValue());

        press(page, 'd');
        assertEquals("Off", page.getRows().get(1).getValue());
        press(page, 'r');
        assertTrue(model.getOptions().originalFlicker());
        press(page, 'd');
        press(page, 'r');
        assertTrue(model.getOptions().originalHalfRate());
        press(page, 'd');
        assertEquals("Off", page.getRows().get(3).getValue());
        press(page, 'r');
        assertEquals("BILINEAR", page.getRows().get(3).getValue());
        press(page, 'r');
        press(page, 'r');
        assertEquals("CRT", page.getRows().get(3).getValue());
        press(page, 'r');
        assertEquals(OutputFilter.NONE.id(), model.getOptions().filter());
        press(page, 'l');
        assertEquals(OutputFilter.CRT.id(), model.getOptions().filter());
        press(page, 'd');
        press(page, 'r');
        assertTrue(model.getOptions().wholeScaling());
        assertNotNull(page.getTexts().get(0).text().get());
        assertEquals("Next start", page.getTexts().get(0).text().get());

        final Options written = reload();
        assertEquals(ViewMode.ORIGINAL, written.view());
        assertTrue(written.originalFlicker());
        assertTrue(written.originalHalfRate());
        assertEquals(OutputFilter.CRT.id(), written.filter());
        assertTrue(written.wholeScaling());
    }

    /**
     * Test the picture where the flicker is not offered: no row for it.
     */
    @Test
    void testPictureWithoutFlicker()
    {
        model = create(true, true, false, false);

        assertEquals(List.of("View", "25 pictures", "Filter", "Whole scale", "Done"),
                     SettingsPages.picture(model, navigator).getRows().stream().map(MenuRow::getLabel).toList());
    }

    /**
     * Test the sound: the volumes by tenths held and repeated, the sound test of menu.md from 0 to 8 played by the
     * confirmation.
     */
    @Test
    void testSound()
    {
        final MenuPage page = SettingsPages.sound(model, navigator);

        assertEquals("SOUND", page.getHeading());
        assertEquals("10", page.getRows().get(0).getValue());
        press(page, 'r');
        assertEquals("10", page.getRows().get(0).getValue());
        press(page, 'l');
        press(page, 'l');
        assertEquals("8", page.getRows().get(0).getValue());
        assertEquals(0.8, model.getOptions().musicVolume(), 1.0E-9);
        for (int i = 0; i < 12; i++)
        {
            press(page, 'l');
        }
        assertEquals("0", page.getRows().get(0).getValue());
        press(page, 'd');
        press(page, 'l');
        assertEquals("9", page.getRows().get(1).getValue());
        assertEquals(0.9, reload().effectsVolume(), 1.0E-9);
        assertEquals(0.0, reload().musicVolume(), 1.0E-9);

        press(page, 'd');
        assertEquals("Soundtest", page.getRows().get(2).getLabel());
        assertEquals("Music 00", page.getRows().get(2).getValue());
        press(page, 'l');
        assertEquals(0, model.getTune());
        for (int i = 0; i < 10; i++)
        {
            press(page, 'r');
        }
        assertEquals("Music 08", page.getRows().get(2).getValue());
        confirm(page);
        assertEquals(List.of(8), tunes);
        assertEquals(List.of(), pings);
    }

    /**
     * Test the touch controls: the side and the size, written to the options.
     */
    @Test
    void testTouch()
    {
        final MenuPage page = SettingsPages.touch(model, navigator);

        assertEquals("TOUCH", page.getHeading());
        assertEquals("Right", page.getRows().get(0).getValue());
        press(page, 'r');
        assertEquals("Left", page.getRows().get(0).getValue());
        press(page, 'd');
        assertEquals("Medium", page.getRows().get(1).getValue());
        press(page, 'r');
        assertEquals("Large", page.getRows().get(1).getValue());
        press(page, 'r');
        assertEquals("Small", page.getRows().get(1).getValue());
        press(page, 'l');
        assertEquals("Large", page.getRows().get(1).getValue());
        final Options written = reload();
        assertTrue(written.touchLeftHanded());
        assertEquals(2, written.touchSize());
    }

    /**
     * Test the controls: the next key pressed is the key of the action, the bindings of the player are written and
     * told to the players, the defaults come back.
     */
    @Test
    void testControls()
    {
        final MenuPage page = ControlsPage.create(model, navigator);

        assertEquals("CONTROLS", page.getHeading());
        assertEquals(List.of("Left", "Right", "Up", "Down", "Jump", "Attack", "Pause", "Default keys", "Done"),
                     page.getRows().stream().map(MenuRow::getLabel).toList());
        assertEquals("LEFT", page.getRows().get(0).getValue());
        for (int i = 0; i < 4; i++)
        {
            press(page, 'd');
        }
        assertEquals("SPACE", page.getRows().get(4).getValue());
        confirm(page);
        assertTrue(page.isCapturing());
        assertEquals("Press a key", page.getRows().get(4).getValue());
        page.update(new MenuInput().code(Key.Q), 0, 0);
        assertFalse(page.isCapturing());
        assertEquals("Q", page.getRows().get(4).getValue());
        assertEquals(List.of("bindings 1"), asked);

        final Bindings written = reload().getBindings(0);
        assertEquals(Key.Q, written.getCodes(Actions.JUMP)[0]);
        assertEquals("LEFT DPAD_LEFT", ControlsPage.names(written, Actions.LEFT));
        assertEquals("CONTROL-LEFT", ControlsPage.display(written, Actions.ATTACK));

        press(page, 'd');
        press(page, 'd');
        press(page, 'd');
        confirm(page);
        assertEquals("SPACE", page.getRows().get(4).getValue());
        assertEquals(2, asked.size());
    }

    /**
     * Test the rebinding: the codes of the same device are replaced, a code taken from another action is removed from
     * it, the other devices are kept.
     */
    @Test
    void testRebind()
    {
        final Bindings defaults = Actions.createDefaultBindings();

        final Bindings jump = ControlsPage.rebind(defaults, Actions.JUMP, Key.Q);
        assertEquals("Q A", ControlsPage.names(jump, Actions.JUMP));
        assertEquals("LEFT DPAD_LEFT", ControlsPage.names(jump, Actions.LEFT));
        assertEquals("CONTROL_LEFT X", ControlsPage.names(jump, Actions.ATTACK));

        final Bindings stolen = ControlsPage.rebind(defaults, Actions.JUMP, Key.CONTROL_LEFT);
        assertEquals("CONTROL_LEFT A", ControlsPage.names(stolen, Actions.JUMP));
        assertEquals("X", ControlsPage.names(stolen, Actions.ATTACK));
        assertEquals("ESCAPE BACK", ControlsPage.names(stolen, Actions.BACK));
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
     * Test the places of the rows: up to 8 rows are 24 pixels apart from 134, more are 22 apart from 130.
     */
    @Test
    void testRowPlaces()
    {
        assertEquals(134, MenuModel.rowY(0, 8));
        assertEquals(158, MenuModel.rowY(1, 8));
        assertEquals(130, MenuModel.rowY(0, 9));
        assertEquals(306, MenuModel.rowY(8, 9));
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
