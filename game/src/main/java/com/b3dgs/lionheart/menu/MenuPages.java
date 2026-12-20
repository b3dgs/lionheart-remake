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

import com.b3dgs.lionheart.menu.MenuPage.Look;

/**
 * The pages of the menu: the main menu, the options, the continue and the game over, as the original has them
 * (menu.md, "Screens"). The options the remake adds have no page yet: a new kind of menu is to be defined for them.
 */
public final class MenuPages
{
    /** Index of the row of the main menu where the cursor starts: Options (menu.md, "Main menu"). */
    public static final int TITLE_CURSOR = 1;
    /** The vertical places of the rows of the options, bitmap pixels (menu.md, "Options"). */
    private static final int[] OPTIONS_Y =
    {
        140, 175, 210, 254
    };
    /** Index of the row Done in the options. */
    private static final int DONE = 3;
    /** The horizontal place of Done in the options, bitmap pixels. */
    private static final int DONE_X = 292;
    /** The vertical places of the rows of the main menu, bitmap pixels (menu.md, "Text items"). */
    private static final int[] TITLE_Y =
    {
        130, 165, 200
    };
    /** The vertical place of the quit when there is an introduction. */
    private static final int QUIT_Y = 250;
    /** The vertical place of the quit when there is no introduction. */
    private static final int QUIT_WITHOUT_INTRO = 200;
    /** The vertical place of the rows YES and NO of the continue, bitmap pixels. */
    private static final int CONTINUE_Y = 200;
    /** The horizontal places of YES and NO, bitmap pixels. */
    private static final int[] CONTINUE_X =
    {
        208, 400
    };
    /** The vertical place of the question of the continue. */
    private static final int QUESTION_Y = 110;
    /** The vertical place of the counter of the continue. */
    private static final int COUNTER_Y = 130;
    /** The vertical place of the credits of the continue. */
    private static final int CREDITS_Y = 254;
    /** The vertical place of the text of the game over. */
    private static final int GAME_OVER_Y = 175;

    /**
     * Create the helper, never used.
     */
    private MenuPages()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Create the main menu: Start game, Options, Introduction (when the game has one), Quit (when the platform can).
     * The cursor starts on Options, as in the original; a move of the cursor, by a key or the pointer, plays the tune
     * effect (menu.md, "Input").
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The page.
     */
    public static MenuPage title(MenuModel model, MenuNavigator navigator)
    {
        final MenuModel.Actions actions = model.getActions();
        final List<MenuRow> rows = new ArrayList<>();
        rows.add(new MenuRow(() -> model.text("menu.start"), TITLE_Y[0]).onActivate(actions.start()));
        rows.add(link(model, navigator, "menu.options", TITLE_Y[1], () -> options(model, navigator)));
        if (actions.intro() != null)
        {
            rows.add(new MenuRow(() -> model.text("menu.introduction"), TITLE_Y[2]).onActivate(actions.intro()));
        }
        if (actions.quit() != null)
        {
            final int y = actions.intro() == null ? QUIT_WITHOUT_INTRO : QUIT_Y;
            rows.add(new MenuRow(() -> model.text("menu.quit"), y).onActivate(actions.quit()));
        }
        final MenuPage page = new MenuPage(Look.TITLE, null, rows, null);
        page.setCursor(TITLE_CURSOR);
        page.setMoved(model.getSound()::ping);
        return page;
    }

    /**
     * Create the options, as the original has them (menu.md, "Options"): the difficulty, the joystick, the sound test
     * and Done.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The page.
     */
    public static MenuPage options(MenuModel model, MenuNavigator navigator)
    {
        final List<MenuRow> rows = new ArrayList<>();
        rows.add(difficulty(model, OPTIONS_Y[0]));
        final MenuRow joystick = new MenuRow(() -> model.text("menu.joystick"), OPTIONS_Y[1]);
        joystick.value(() -> model.text(model.getOptions().jumpWithUp() ? "menu.joystick-1" : "menu.joystick-2"));
        rows.add(joystick.onChange(direction -> toggleJoystick(model)));
        final MenuRow test = new MenuRow(() -> model.text("menu.soundtest"), OPTIONS_Y[2]);
        test.value(() -> model.text("menu.tune", Integer.valueOf(model.getTune())));
        test.onRepeatedChange(direction -> model.setTune(model.getTune() + direction));
        rows.add(test.onActivate(() -> model.getSound().tune(model.getTune())));
        rows.add(new MenuRow(() -> model.text("menu.done"), OPTIONS_Y[DONE]).at(DONE_X)
                                                                         .onActivate(() -> leave(model, navigator)));
        final MenuPage page = new MenuPage(Look.OPTIONS,
                                           () -> model.text("menu.options-title"),
                                           rows,
                                           () -> leave(model, navigator));
        page.setColumns(MenuLayout.LABEL_X, MenuLayout.VALUE_X);
        page.setMoved(model.getSound()::ping);
        return page;
    }

    /**
     * Leave the options: they are written, the main menu comes back.
     * 
     * @param model The model.
     * @param navigator The navigator.
     */
    static void leave(MenuModel model, MenuNavigator navigator)
    {
        model.write();
        navigator.back();
    }

    /**
     * Toggle the joystick, one or two buttons (menu.md, "What the values change in the game"): one value,
     * {@code jumpWithUp}:
     * the stick up jumps (one button) or only the jump button does (two buttons).
     * 
     * @param model The model.
     */
    static void toggleJoystick(MenuModel model)
    {
        model.setOptions(model.getOptions().change().jumpWithUp(!model.getOptions().jumpWithUp()).build());
        model.getSound().ping();
    }

    /**
     * Create the row of the difficulty, changed by left and right.
     * 
     * @param model The model.
     * @param y The vertical place, bitmap pixels.
     * @return The row.
     */
    private static MenuRow difficulty(MenuModel model, int y)
    {
        final MenuRow row = new MenuRow(() -> model.text("menu.difficulty"), y);
        row.value(() -> model.getDifficultyText(model.getOptions().difficulty()));
        return row.onChange(direction -> changeDifficulty(model, direction));
    }

    /**
     * Create a row that opens a page.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @param key The key of the text of the row.
     * @param y The vertical place, bitmap pixels.
     * @param page Creates the page.
     * @return The row.
     */
    private static MenuRow link(MenuModel model, MenuNavigator navigator, String key, int y, Supplier<MenuPage> page)
    {
        return new MenuRow(() -> model.text(key), y).onActivate(() -> navigator.open(page));
    }

    /**
     * Change the difficulty: the next one or the one before, as a ring (menu.md: -1 wraps from 0 to the last, +1 from
     * the last to 0).
     * 
     * @param model The model.
     * @param direction -1 or +1.
     */
    static void changeDifficulty(MenuModel model, int direction)
    {
        final List<String> difficulties = model.getDifficulties();
        final int current = Math.max(0, difficulties.indexOf(model.getOptions().difficulty()));
        final String next = difficulties.get(Math.floorMod(current + direction, difficulties.size()));
        model.setOptions(model.getOptions().change().difficulty(next).build());
        model.getSound().ping();
    }

    /**
     * Create the continue: the question, the counter, the credits, YES and NO side by side, and the hero (menu.md,
     * "Continue").
     * 
     * @param model The model.
     * @param logic The logic of the screen.
     * @return The page.
     */
    public static MenuPage continuePage(MenuModel model, Continue logic)
    {
        final List<MenuRow> rows = new ArrayList<>();
        rows.add(new MenuRow(() -> model.text("menu.yes"), CONTINUE_Y).at(CONTINUE_X[0])
                                                                      .onActivate(() -> logic.answer(true)));
        rows.add(new MenuRow(() -> model.text("menu.no"), CONTINUE_Y).at(CONTINUE_X[1])
                                                                     .onActivate(() -> logic.answer(false)));
        final MenuPage page = new MenuPage(Look.CONTINUE, null, rows, null);
        page.setHorizontal(true);
        page.addText(() -> model.text("menu.continue-question"), QUESTION_Y, 1);
        page.addText(() -> counter(logic.getCounter()), COUNTER_Y, 1);
        page.addText(() -> model.text("menu.credits", Integer.valueOf(logic.getCredits())),
                     CREDITS_Y,
                     MenuScreen.COLOR_BLUE);
        logic.attach(page);
        return page;
    }

    /**
     * Get the counter as drawn.
     * 
     * @param counter The counter, from 0 to 20, or negative when it is erased.
     * @return The counter on two digits between parentheses, nothing when it is erased.
     */
    static String counter(int counter)
    {
        return counter < 0 ? "" : String.format("(%02d)", Integer.valueOf(counter));
    }

    /**
     * Create the game over: the text and nothing to choose (menu.md, "Game over").
     * 
     * @param model The model.
     * @return The page.
     */
    public static MenuPage gameOver(MenuModel model)
    {
        final MenuPage page = new MenuPage(Look.GAME_OVER, null, List.of(), null);
        page.addText(() -> model.text("menu.game-over"), GAME_OVER_Y, 1);
        return page;
    }
}
