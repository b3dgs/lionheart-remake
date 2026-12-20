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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import com.b3dgs.lionheart.menu.MenuPage.Look;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.strings.Strings;

/**
 * The pages of the menu: the main menu, the options, the choice of the story and of its save, the language, the
 * continue and the game over (menu.md, "Screens"). The pages of the picture, the sound, the controls and the touch
 * controls are in {@link SettingsPages} and {@link ControlsPage}.
 */
public final class MenuPages
{
    /** Index of the row of the main menu where the cursor starts: Options (menu.md, "Main menu"). */
    public static final int TITLE_CURSOR = 1;
    /** The key of the text of the story. */
    static final String STORY = "menu.story";
    /** The key of the text of the language. */
    static final String LANGUAGE = "menu.language";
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
    /** The rows of the page of the story. */
    private static final int STORY_ROWS = 4;
    /** The mark of the language chosen. */
    private static final String MARK = "<";

    /**
     * Create the helper, never used.
     */
    private MenuPages()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Create a row that leaves the page.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @param y The vertical place, bitmap pixels.
     * @return The row "Done".
     */
    static MenuRow done(MenuModel model, MenuNavigator navigator, int y)
    {
        return new MenuRow(() -> model.text("menu.done"), y).onActivate(() -> leave(model, navigator));
    }

    /**
     * Leave a page of the options: the options are written, the page before comes back.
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
     * Create a page of the options.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @param heading The key of the text of its heading, drawn in capitals.
     * @param rows The rows.
     * @return The page.
     */
    static MenuPage settings(MenuModel model, MenuNavigator navigator, String heading, List<MenuRow> rows)
    {
        final MenuPage page = new MenuPage(Look.OPTIONS,
                                           () -> model.text(heading).toUpperCase(Locale.ROOT),
                                           rows,
                                           () -> leave(model, navigator));
        page.setColumns(MenuLayout.WIDE_LABEL_X, MenuLayout.WIDE_VALUE_X);
        return page;
    }

    /**
     * Create the main menu: Start game, Options, Introduction (when the game has one), Quit (when the platform can).
     * The cursor starts on Options, as in the original.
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
        return page;
    }

    /**
     * Create the options: the difficulty, then a page for the story, the picture, the sound, the controls, the touch
     * controls (on a device that has them) and the language.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The page.
     */
    public static MenuPage options(MenuModel model, MenuNavigator navigator)
    {
        final boolean touch = model.getFeatures().touch();
        final Map<String, Supplier<MenuPage>> pages = new LinkedHashMap<>();
        pages.put(STORY, () -> story(model, navigator));
        pages.put("menu.picture", () -> picture(model, navigator));
        pages.put("menu.sound", () -> sound(model, navigator));
        pages.put("menu.controls", () -> controls(model, navigator));
        if (touch)
        {
            pages.put("menu.touch", () -> touch(model, navigator));
        }
        pages.put(LANGUAGE, () -> language(model, navigator));
        final int count = pages.size() + 2;
        final List<MenuRow> rows = new ArrayList<>();
        rows.add(difficulty(model, MenuModel.rowY(0, count)));
        for (final Map.Entry<String, Supplier<MenuPage>> page : pages.entrySet())
        {
            rows.add(link(model, navigator, page.getKey(), MenuModel.rowY(rows.size(), count), page.getValue()));
        }
        rows.add(done(model, navigator, MenuModel.rowY(count - 1, count)));
        final MenuPage page = new MenuPage(Look.OPTIONS,
                                           () -> model.text("menu.options-title"),
                                           rows,
                                           () -> leave(model, navigator));
        page.setColumns(MenuLayout.OPTIONS_LABEL_X, MenuLayout.VALUE_X);
        return page;
    }

    /**
     * Create the page of the picture, see {@link SettingsPages#picture(MenuModel, MenuNavigator)}.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The page.
     */
    private static MenuPage picture(MenuModel model, MenuNavigator navigator)
    {
        return SettingsPages.picture(model, navigator);
    }

    /**
     * Create the page of the sound, see {@link SettingsPages#sound(MenuModel, MenuNavigator)}.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The page.
     */
    private static MenuPage sound(MenuModel model, MenuNavigator navigator)
    {
        return SettingsPages.sound(model, navigator);
    }

    /**
     * Create the page of the touch controls, see {@link SettingsPages#touch(MenuModel, MenuNavigator)}.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The page.
     */
    private static MenuPage touch(MenuModel model, MenuNavigator navigator)
    {
        return SettingsPages.touch(model, navigator);
    }

    /**
     * Create the page of the controls, see {@link ControlsPage#create(MenuModel, MenuNavigator)}.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The page.
     */
    private static MenuPage controls(MenuModel model, MenuNavigator navigator)
    {
        return ControlsPage.create(model, navigator);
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
     * Create the page of the story and its save: the story, what the save of the story in the difficulty holds, and
     * whether the next start forgets it (one save per story and difficulty, requirement P2).
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The page.
     */
    public static MenuPage story(MenuModel model, MenuNavigator navigator)
    {
        final List<MenuRow> rows = new ArrayList<>();
        final MenuRow story = new MenuRow(() -> model.text(STORY), MenuModel.rowY(0, STORY_ROWS));
        story.value(() -> model.text(Strings.TITLE));
        rows.add(story.onChange(direction -> changeStory(model, direction)));
        final MenuRow save = new MenuRow(() -> model.text("menu.save"), MenuModel.rowY(1, STORY_ROWS));
        rows.add(save.value(() -> saveText(model)));
        final MenuRow over = new MenuRow(() -> model.text("menu.start-over"), MenuModel.rowY(2, STORY_ROWS));
        over.value(() -> SettingsPages.onOff(model, model.isStartOver()));
        rows.add(over.onChange(direction -> model.setStartOver(!model.isStartOver())));
        rows.add(done(model, navigator, MenuModel.rowY(STORY_ROWS - 1, STORY_ROWS)));
        return settings(model, navigator, STORY, rows);
    }

    /**
     * Change the story: the next one or the one before. The difficulty stays if the story has it.
     * 
     * @param model The model.
     * @param direction -1 or +1.
     */
    private static void changeStory(MenuModel model, int direction)
    {
        final List<String> stories = MenuModel.STORIES;
        final int current = Math.max(0, stories.indexOf(model.getOptions().story()));
        final String next = stories.get(Math.floorMod(current + direction, stories.size()));
        model.setOptions(model.getOptions().change().story(next).build());
        if (!model.getDifficulties().contains(model.getOptions().difficulty()))
        {
            model.setOptions(model.getOptions().change().difficulty(model.getDifficulties().get(0)).build());
        }
    }

    /**
     * Get what the save holds as the player reads it.
     * 
     * @param model The model.
     * @return The stage reached, or that there is no save.
     */
    static String saveText(MenuModel model)
    {
        final Optional<Progress> progress = model.getProgress();
        if (progress.isEmpty())
        {
            return model.text("menu.save-none");
        }
        return model.text("menu.save-stage", progress.get().stage());
    }

    /**
     * Create the page of the language: the one of the system, then each language in its own name.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The page.
     */
    public static MenuPage language(MenuModel model, MenuNavigator navigator)
    {
        final List<String> languages = new ArrayList<>();
        languages.add(Options.SYSTEM_LANGUAGE);
        languages.addAll(Strings.LANGUAGES);
        final int count = languages.size() + 1;
        final List<MenuRow> rows = new ArrayList<>();
        for (int i = 0; i < languages.size(); i++)
        {
            rows.add(languageRow(model, languages.get(i), MenuModel.rowY(i, count)));
        }
        rows.add(done(model, navigator, MenuModel.rowY(languages.size(), count)));
        return settings(model, navigator, LANGUAGE, rows);
    }

    /**
     * Create the row of a language.
     * 
     * @param model The model.
     * @param language The language: a code, or the one of the system.
     * @param y The vertical place, bitmap pixels.
     * @return The row.
     */
    private static MenuRow languageRow(MenuModel model, String language, int y)
    {
        final boolean system = Options.SYSTEM_LANGUAGE.equals(language);
        final MenuRow row = new MenuRow(() -> model.text(system ? "menu.language-system" : "language." + language), y);
        row.value(() -> model.getOptions().language().equals(language) ? MARK : "");
        return row.onActivate(() -> model.setLanguage(language, Locale.getDefault().getLanguage()));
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
