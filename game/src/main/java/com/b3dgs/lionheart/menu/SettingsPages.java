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
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleUnaryOperator;

import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.view.Filters;
import com.b3dgs.lionheart.view.ViewMode;

/**
 * The pages of the settings that are not in the original: the picture (requirements V1, V4, V5 and V7), the sound with
 * the sound test, and the touch controls. Each value is written to the options when it changes.
 */
public final class SettingsPages
{
    /** The views in the order of the menu. */
    private static final List<ViewMode> VIEWS = List.of(ViewMode.WIDE, ViewMode.BASE, ViewMode.ORIGINAL);
    /** The keys of the texts of the sizes of the touch controls. */
    private static final List<String> SIZES = List.of("menu.size-small", "menu.size-medium", "menu.size-large");
    /** The vertical place of the note that tells a change applies at the next start, bitmap pixels. */
    private static final int NOTE_Y = 290;
    /** Step of a volume. */
    private static final double VOLUME_STEP = 0.1;
    /** Levels of a volume, from 0 to 10. */
    private static final int LEVELS = 10;
    /** Separator of the namespace of an id of a filter. */
    private static final char NAMESPACE = ':';
    /** The rows of the page of the sound. */
    private static final int SOUND_ROWS = 4;
    /** The rows of the page of the touch controls. */
    private static final int TOUCH_ROWS = 3;
    /** The key of the text "off". */
    private static final String OFF = "menu.off";

    /**
     * Create the helper, never used.
     */
    private SettingsPages()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Get the text of an option that is on or off.
     * 
     * @param model The model.
     * @param on The value.
     * @return The text.
     */
    static String onOff(MenuModel model, boolean on)
    {
        return model.text(on ? "menu.on" : OFF);
    }

    /**
     * Create the page of the picture: the view, the flicker of the original (at 50 Hz or a multiple), the 25 pictures
     * of the original, the filter and the scaling by whole multiples. The view, the filter and the scaling apply at the
     * next start, as the frame and the window are made at the start (docs/decisions/0003-views-and-borders.md).
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The page.
     */
    public static MenuPage picture(MenuModel model, MenuNavigator navigator)
    {
        final int count = model.getFeatures().flicker() ? 6 : 5;
        final List<MenuRow> rows = new ArrayList<>();
        rows.add(view(model, MenuModel.rowY(0, count)));
        if (model.getFeatures().flicker())
        {
            rows.add(toggle(model,
                            "menu.flicker",
                            MenuModel.rowY(rows.size(), count),
                            () -> model.getOptions().originalFlicker(),
                            on -> model.setOptions(model.getOptions().change().originalFlicker(on).build())));
        }
        rows.add(toggle(model,
                        "menu.half-rate",
                        MenuModel.rowY(rows.size(), count),
                        () -> model.getOptions().originalHalfRate(),
                        on -> model.setOptions(model.getOptions().change().originalHalfRate(on).build())));
        rows.add(filter(model, MenuModel.rowY(rows.size(), count)));
        rows.add(toggle(model,
                        "menu.whole-scaling",
                        MenuModel.rowY(rows.size(), count),
                        () -> model.getOptions().wholeScaling(),
                        on -> model.setOptions(model.getOptions().change().wholeScaling(on).build())));
        rows.add(MenuPages.done(model, navigator, MenuModel.rowY(rows.size(), count)));
        final MenuPage page = MenuPages.settings(model, navigator, "menu.picture", rows);
        page.addText(() -> model.text("menu.restart"), NOTE_Y, MenuScreen.COLOR_GREY);
        return page;
    }

    /**
     * Create the row of the view.
     * 
     * @param model The model.
     * @param y The vertical place, bitmap pixels.
     * @return The row.
     */
    private static MenuRow view(MenuModel model, int y)
    {
        final MenuRow row = new MenuRow(() -> model.text("menu.view"), y);
        row.value(() -> model.text("menu.view-" + model.getOptions().view().name().toLowerCase(Locale.ROOT)));
        return row.onChange(direction -> changeView(model, direction));
    }

    /**
     * Create the row of the filter.
     * 
     * @param model The model.
     * @param y The vertical place, bitmap pixels.
     * @return The row.
     */
    private static MenuRow filter(MenuModel model, int y)
    {
        final MenuRow row = new MenuRow(() -> model.text("menu.filter"), y);
        row.value(() -> filterName(model, model.getOptions().filter()));
        return row.onChange(direction -> changeFilter(model, direction));
    }

    /**
     * Create a row of an option that is on or off.
     * 
     * @param model The model.
     * @param key The key of the text of the row.
     * @param y The vertical place, bitmap pixels.
     * @param get Gives the value.
     * @param set Takes the value.
     * @return The row.
     */
    private static MenuRow toggle(MenuModel model, String key, int y, BooleanSupplier get, Consumer<Boolean> set)
    {
        final MenuRow row = new MenuRow(() -> model.text(key), y);
        row.value(() -> onOff(model, get.getAsBoolean()));
        return row.onChange(direction -> set.accept(Boolean.valueOf(!get.getAsBoolean())));
    }

    /**
     * Change the view: the next or the one before, as a ring.
     * 
     * @param model The model.
     * @param direction -1 or +1.
     */
    private static void changeView(MenuModel model, int direction)
    {
        final int current = VIEWS.indexOf(model.getOptions().view());
        final ViewMode next = VIEWS.get(Math.floorMod(current + direction, VIEWS.size()));
        model.setOptions(model.getOptions().change().view(next).build());
    }

    /**
     * Get the name of a filter.
     * 
     * @param model The model.
     * @param id The id of the filter.
     * @return Its name, the text "off" for none.
     */
    private static String filterName(MenuModel model, String id)
    {
        if (OutputFilter.NONE.id().equals(id))
        {
            return model.text(OFF);
        }
        return id.substring(id.indexOf(NAMESPACE) + 1).toUpperCase(Locale.ROOT);
    }

    /**
     * Change the filter: the next or the one before among those the renderer supports, as a ring.
     * 
     * @param model The model.
     * @param direction -1 or +1.
     */
    private static void changeFilter(MenuModel model, int direction)
    {
        final List<OutputFilter> filters = Filters.offered(model.getFeatures().supported());
        int current = 0;
        for (int i = 0; i < filters.size(); i++)
        {
            if (filters.get(i).id().equals(model.getOptions().filter()))
            {
                current = i;
            }
        }
        final OutputFilter next = filters.get(Math.floorMod(current + direction, filters.size()));
        model.setOptions(model.getOptions().change().filter(next.id()).build());
    }

    /**
     * Create the page of the sound: the volumes of the music and of the effects, the sound test.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The page.
     */
    public static MenuPage sound(MenuModel model, MenuNavigator navigator)
    {
        final List<MenuRow> rows = new ArrayList<>();
        final MenuRow music = new MenuRow(() -> model.text("menu.music"), MenuModel.rowY(0, SOUND_ROWS));
        music.value(() -> percent(model.getOptions().musicVolume()));
        rows.add(music.onRepeatedChange(direction -> setMusic(model, direction)));
        final MenuRow effects = new MenuRow(() -> model.text("menu.effects"), MenuModel.rowY(1, SOUND_ROWS));
        effects.value(() -> percent(model.getOptions().effectsVolume()));
        rows.add(effects.onRepeatedChange(direction -> setEffects(model, direction)));
        final MenuRow test = new MenuRow(() -> model.text("menu.soundtest"), MenuModel.rowY(2, SOUND_ROWS));
        test.value(() -> model.text("menu.tune", Integer.valueOf(model.getTune())));
        test.onRepeatedChange(direction -> model.setTune(model.getTune() + direction));
        rows.add(test.onActivate(() -> model.getSound().tune(model.getTune())));
        rows.add(MenuPages.done(model, navigator, MenuModel.rowY(SOUND_ROWS - 1, SOUND_ROWS)));
        return MenuPages.settings(model, navigator, "menu.sound", rows);
    }

    /**
     * Move the volume of the music.
     * 
     * @param model The model.
     * @param direction -1 or +1.
     */
    private static void setMusic(MenuModel model, int direction)
    {
        final double volume = volume(model.getOptions().musicVolume(), direction);
        model.setOptions(model.getOptions().change().musicVolume(volume).build());
    }

    /**
     * Move the volume of the effects.
     * 
     * @param model The model.
     * @param direction -1 or +1.
     */
    private static void setEffects(MenuModel model, int direction)
    {
        final double volume = volume(model.getOptions().effectsVolume(), direction);
        model.setOptions(model.getOptions().change().effectsVolume(volume).build());
    }

    /**
     * Move a volume by a step, within 0 and 1.
     * 
     * @param volume The volume now.
     * @param direction -1 or +1.
     * @return The volume, a multiple of the step.
     */
    static double volume(double volume, int direction)
    {
        final DoubleUnaryOperator clamp = value -> Math.clamp(value, 0.0, 1.0);
        return clamp.applyAsDouble((Math.round(volume / VOLUME_STEP) + direction) * VOLUME_STEP);
    }

    /**
     * Get a volume as its level, from 0 to 10.
     * 
     * @param volume The volume.
     * @return The text.
     */
    private static String percent(double volume)
    {
        return String.valueOf(Math.round(volume * LEVELS));
    }

    /**
     * Create the page of the touch controls: the side of the pad and the size of the pad and the buttons.
     * 
     * @param model The model.
     * @param navigator The navigator.
     * @return The page.
     */
    public static MenuPage touch(MenuModel model, MenuNavigator navigator)
    {
        final List<MenuRow> rows = new ArrayList<>();
        final MenuRow hand = new MenuRow(() -> model.text("menu.hand"), MenuModel.rowY(0, TOUCH_ROWS));
        hand.value(() -> model.text(model.getOptions().touchLeftHanded() ? "menu.hand-left" : "menu.hand-right"));
        rows.add(hand.onChange(direction -> setHand(model)));
        final MenuRow size = new MenuRow(() -> model.text("menu.size"), MenuModel.rowY(1, TOUCH_ROWS));
        size.value(() -> model.text(SIZES.get(model.getOptions().touchSize())));
        rows.add(size.onChange(direction -> setSize(model, direction)));
        rows.add(MenuPages.done(model, navigator, MenuModel.rowY(TOUCH_ROWS - 1, TOUCH_ROWS)));
        return MenuPages.settings(model, navigator, "menu.touch", rows);
    }

    /**
     * Change the side of the touch controls.
     * 
     * @param model The model.
     */
    private static void setHand(MenuModel model)
    {
        model.setOptions(model.getOptions().change().touchLeftHanded(!model.getOptions().touchLeftHanded()).build());
    }

    /**
     * Change the size of the touch controls, as a ring.
     * 
     * @param model The model.
     * @param direction -1 or +1.
     */
    private static void setSize(MenuModel model, int direction)
    {
        final int size = Math.floorMod(model.getOptions().touchSize() + direction, Options.TOUCH_SIZES);
        model.setOptions(model.getOptions().change().touchSize(size).build());
    }
}
