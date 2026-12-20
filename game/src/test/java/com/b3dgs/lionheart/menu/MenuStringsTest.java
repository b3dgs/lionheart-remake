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

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.render.OutputFilter;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.memory.MemoryProvider;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.strings.Strings;

/**
 * Test that the texts of the pages of the menu fit their place in the six languages: the text of a row that has a value
 * fits before its value (the columns of its page), a value fits before the right end of the frame, a heading and the other texts at most 250 (as {@code StringsTest}).
 */
final class MenuStringsTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** The widest value of a page with the columns of the new pages, pixels of the original bitmap. */
    private static final int WIDE = MenuLayout.RIGHT - MenuLayout.WIDE_VALUE_X;
    /** The gap between the text of a row and its value, pixels of the original bitmap. */
    private static final int GAP = 8;
    /** The widest centred text, pixels of the original bitmap. */
    private static final int CENTRED = 250;

    /**
     * Read the advances of the large font of the original.
     * 
     * @return The advance of each character.
     * @throws IOException If the font cannot be read.
     */
    private static Map<Integer, Integer> advances() throws IOException
    {
        final Map<Integer, Integer> advances = new HashMap<>();
        try (InputStream input = MenuStringsTest.class.getResourceAsStream("/panel/fonts/font-large.fnt"))
        {
            final Matcher matcher = Pattern.compile("char id=(\\d+) .*xadvance=(\\d+)")
                                           .matcher(new String(input.readAllBytes(), StandardCharsets.UTF_8));
            while (matcher.find())
            {
                advances.put(Integer.valueOf(matcher.group(1)), Integer.valueOf(matcher.group(2)));
            }
        }
        return advances;
    }

    /**
     * Get the width of a text in the large font.
     * 
     * @param font The advances.
     * @param text The text.
     * @return The width, or a large number when a character has no glyph.
     */
    private static int width(Map<Integer, Integer> font, String text)
    {
        int sum = 0;
        for (final int c : text.codePoints().toArray())
        {
            final Integer advance = font.get(Integer.valueOf(c));
            sum += advance == null ? 1000 : advance.intValue();
        }
        return sum;
    }

    /**
     * Create the pages of a language.
     * 
     * @param language The language.
     * @return The pages, one of each kind.
     */
    private static List<MenuPage> pages(String language)
    {
        final Saves saves = new Saves(new MemoryProvider(), new Log((level, message, error) ->
        {
            // Silent
        }));
        saves.loadOptions();
        final StringTable strings = Strings.load(RESOURCES, language);
        final MenuModel model = new MenuModel(RESOURCES,
                                              saves,
                                              strings,
                                              new MenuModel.Features(filter -> true, true, true, 1),
                                              new MenuModel.Actions(() -> { }, () -> { }, () -> { }, null, null),
                                              MenuSound.SILENT);
        final MenuNavigator navigator = new MenuNavigator()
        {
            @Override
            public void open(java.util.function.Supplier<MenuPage> page)
            {
                // Nothing to open.
            }

            @Override
            public void back()
            {
                // Nothing to leave.
            }
        };
        model.setOptions(model.getOptions().change().filter(OutputFilter.BILINEAR.id()).build());
        final List<MenuPage> pages = new ArrayList<>();
        pages.add(MenuPages.title(model, navigator));
        pages.add(MenuPages.options(model, navigator));
        pages.add(MenuPages.story(model, navigator));
        pages.add(MenuPages.language(model, navigator));
        pages.add(SettingsPages.picture(model, navigator));
        pages.add(SettingsPages.sound(model, navigator));
        pages.add(SettingsPages.touch(model, navigator));
        final MenuPage controls = ControlsPage.create(model, navigator);
        pages.add(controls);
        pages.add(MenuPages.continuePage(model, new Continue(6, () -> { })));
        pages.add(MenuPages.gameOver(model));
        return pages;
    }

    /**
     * Test that every text of every page fits its place in every language.
     * 
     * @throws IOException If the font cannot be read.
     */
    @Test
    void testTextsFitTheirPlace() throws IOException
    {
        final Map<Integer, Integer> font = advances();
        final Function<String, Integer> measure = text -> Integer.valueOf(width(font, text));
        final List<String> problems = new ArrayList<>();
        for (final String language : Strings.LANGUAGES)
        {
            for (final MenuPage page : pages(language))
            {
                if (page.getHeading() != null && measure.apply(page.getHeading()).intValue() > CENTRED)
                {
                    problems.add(language + " heading " + page.getHeading());
                }
                for (final MenuPage.Text text : page.getTexts())
                {
                    if (measure.apply(text.text().get()).intValue() > CENTRED)
                    {
                        problems.add(language + " text " + text.text().get());
                    }
                }
                final int label = page.getValueX() - page.getLabelX() - GAP;
                final int value = MenuLayout.RIGHT - page.getValueX();
                for (final MenuRow row : page.getRows())
                {
                    final boolean valued = row.getValue() != null;
                    if (measure.apply(row.getLabel()).intValue() > (valued ? label : CENTRED))
                    {
                        problems.add(language + " label " + row.getLabel() + " " + measure.apply(row.getLabel()));
                    }
                    if (valued && measure.apply(row.getValue()).intValue() > value)
                    {
                        problems.add(language + " value " + row.getValue());
                    }
                }
            }
        }
        assertEquals(List.of(), problems);
    }

    /**
     * Test the texts of the values that the page shows only at some moment: the states of the options, the number of
     * the stage, the key to press.
     * 
     * @throws IOException If the font cannot be read.
     */
    @Test
    void testValuesFit() throws IOException
    {
        final Map<Integer, Integer> font = advances();
        final List<String> problems = new ArrayList<>();
        for (final String language : Strings.LANGUAGES)
        {
            final StringTable table = Strings.load(RESOURCES, language);
            for (final String key : List.of("menu.view-wide",
                                            "menu.view-base",
                                            "menu.view-original",
                                            "menu.on",
                                            "menu.off",
                                            "menu.hand-left",
                                            "menu.hand-right",
                                            "menu.size-small",
                                            "menu.size-medium",
                                            "menu.size-large",
                                            "menu.save-none",
                                            "menu.press-key",
                                            "menu.language-system"))
            {
                if (width(font, table.get(key)) > WIDE)
                {
                    problems.add(language + " " + key);
                }
            }
            if (width(font, table.get("menu.save-stage").replace("{0}", "7-2")) > WIDE
                || width(font, table.get("menu.tune").replace("{0}", "8")) > WIDE)
            {
                problems.add(language + " save or tune");
            }
            if (width(font, ControlsPage.name(Key.CONTROL_LEFT).replace('_', '-')) > WIDE)
            {
                problems.add("names of the keys");
            }
        }
        assertEquals(List.of(), problems);
    }
}
