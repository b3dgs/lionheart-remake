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
package com.b3dgs.lionheart.cinematic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.FontLoader;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.strings.Strings;

/**
 * Test the credits in each language: those of the original kept, the translations of the old remake, the names and the
 * messages the remake adds (docs/remake/credits.md).
 */
final class CreditsLanguageTest
{
    /** Width of the screen of the original. */
    private static final int WIDTH = 320;
    /** The people the remake adds, as their files name them in every language. */
    private static final List<String> PEOPLE = List.of("Pierre-Alexandre",
                                                       "Luciano (DrSocial)",
                                                       "tarr (EnglishAmigaBoard)");

    /** The authors of the messages the remake adds, in order. */
    private static final List<String> AUTHORS = List.of("Henk Nieborg",
                                                        "Erik Simon",
                                                        "Matthias Steinwachs",
                                                        "Pierre-Alexandre");

    /**
     * Get the languages.
     * 
     * @return The languages.
     */
    static Stream<String> languages()
    {
        return Strings.LANGUAGES.stream();
    }

    /**
     * Get the texts of credits.
     * 
     * @param credits The credits.
     * @return The texts, in order.
     */
    private static List<String> texts(Credits credits)
    {
        return credits.entries().stream().map(Credits.Entry::text).toList();
    }

    /**
     * Get the texts the remake adds in a language.
     * 
     * @param name The language.
     * @return The texts, in order.
     */
    private static List<String> additions(String name)
    {
        return CreditsLanguage.load(Extro.RESOURCES, name)
                              .parts()
                              .stream()
                              .filter(CreditsLanguage.Part::isAddition)
                              .flatMap(part -> part.credits().stream())
                              .map(Credits.Entry::text)
                              .toList();
    }

    /**
     * Test that the original stays the same: with the additions taken out and the translations put back, the entries are
     * those of the original, in order; each addition leaves the lines between two entries of the original as they are,
     * its own ones added.
     * 
     * @param name The language.
     */
    @ParameterizedTest
    @MethodSource("languages")
    void testOriginalKept(String name)
    {
        final CreditsLanguage language = CreditsLanguage.load(Extro.RESOURCES, name);
        final List<Credits.Entry> shown = new ArrayList<>(Extro.CREDITS.with(language, false).entries());
        int added = 0;
        int next = 0;
        for (final CreditsLanguage.Part part : language.parts())
        {
            assertTrue(part.at() >= next, "Parts in order");
            assertFalse(part.credits().isEmpty());
            next = part.at() + part.count();
            if (part.isAddition())
            {
                added += part.credits().stream().mapToInt(Credits.Entry::lines).sum();
            }
            else
            {
                final List<Credits.Entry> translated = shown.subList(part.at(), part.at() + part.credits().size());
                assertEquals(part.credits(), translated);
                translated.clear();
                shown.addAll(part.at(), Extro.CREDITS.entries().subList(part.at(), next));
            }
        }
        assertEquals(Extro.CREDITS.entries(), shown);
        assertEquals(Extro.CREDITS.with(language, false).getLines() + added,
                     Extro.CREDITS.with(language, true).getLines());
    }

    /**
     * Test the English credits: nothing of the original replaced, so each entry of the original is there, in order.
     */
    @Test
    void testEnglish()
    {
        final CreditsLanguage english = CreditsLanguage.load(Extro.RESOURCES, Strings.REFERENCE);
        assertEquals(Extro.CREDITS, Extro.CREDITS.with(english, false));
        final List<String> texts = texts(Extro.CREDITS.with(english, true));
        int at = -1;
        for (final String text : texts(Extro.CREDITS))
        {
            at += texts.subList(at + 1, texts.size()).indexOf(text) + 1;
            assertEquals(text, texts.get(at));
        }
    }

    /**
     * Test the additions: the people of the remake at the end of the staff, before the thanks, and the messages after
     * those of the original, before the last line.
     * 
     * @param name The language.
     */
    @ParameterizedTest
    @MethodSource("languages")
    void testAdditions(String name)
    {
        final List<String> texts = texts(Extro.CREDITS.with(CreditsLanguage.load(Extro.RESOURCES, name), true));
        final int cover = texts.indexOf("Dieter Rottermund");
        final int thanks = texts.indexOf("Thanks");
        for (final String person : PEOPLE)
        {
            assertTrue(texts.indexOf(person) > cover && texts.indexOf(person) < thanks, person);
        }
        final int last = texts.indexOf("See you soon in another THALION - game!");
        final List<String> end = texts.subList(last, texts.size());
        int at = 0;
        for (final String author : AUTHORS)
        {
            assertTrue(end.indexOf(author) > at, author);
            at = end.indexOf(author);
        }
    }

    /**
     * Test the translation: the title, the staff and the end.
     */
    @Test
    void testTranslated()
    {
        final List<String> french = texts(Extro.CREDITS.with(CreditsLanguage.load(Extro.RESOURCES, "fr"), false));
        assertEquals(List.of("Félicitations pour avoir", "terminé LIONHEART !", "L'équipe :"), french.subList(0, 3));
        assertTrue(french.contains("illustration de la couverture"));
        assertEquals("F I N", french.getLast());
        final List<String> german = texts(Extro.CREDITS.with(CreditsLanguage.load(Extro.RESOURCES, "de"), false));
        assertEquals("D A S   E N D E", german.getLast());
    }

    /**
     * Test that no line the remake adds is left in English in another language: no sentence of the English messages, no
     * role, no heading.
     * 
     * @param name The language.
     */
    @ParameterizedTest
    @MethodSource("languages")
    void testNothingLeftInEnglish(String name)
    {
        final List<String> texts = additions(name);
        final List<String> english = additions(Strings.REFERENCE).stream()
                                                                 .filter(text -> text.contains(" ")
                                                                                 && !PEOPLE.contains(text)
                                                                                 && !AUTHORS.contains(text))
                                                                 .toList();
        assertFalse(english.isEmpty());
        if (!Strings.REFERENCE.equals(name))
        {
            assertEquals(List.of(), texts.stream().filter(english::contains).toList());
        }
    }

    /**
     * Test that each text fits the screen of the original and has only characters its font draws.
     * 
     * @param name The language.
     */
    @ParameterizedTest
    @MethodSource("languages")
    void testFits(String name)
    {
        final SheetGroup group = new SheetGroup(new ImageCache(Extro.RESOURCES, new RecordingBackend()));
        final FontLoader fonts = new FontLoader(Extro.RESOURCES);
        final BitmapFont large = fonts.load(group, new ResourceKey("panel/fonts/font-large.fnt"));
        final BitmapFont small = fonts.load(group, new ResourceKey("panel/fonts/font-loading.fnt"));
        for (final CreditsLanguage.Part part : CreditsLanguage.load(Extro.RESOURCES, name).parts())
        {
            for (final Credits.Entry entry : part.credits())
            {
                final BitmapFont font = entry.large() ? large : small;
                entry.text().chars().forEach(c -> assertTrue(font.has((char) c), entry.text()));
                assertTrue(entry.x() + font.getWidth(entry.text(), 1) <= WIDTH, entry.text());
            }
        }
        group.release();
    }
}
