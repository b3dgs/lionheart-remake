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
package com.b3dgs.lionheart.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.graphics.BitmapFont;
import com.b3dgs.lionengine.graphics.FontLoader;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.BindingsBuilder;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.LauncherKeys;
import com.b3dgs.lionheart.panel.HintView;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StageHint;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the texts of the hints of the training: the buttons of the player in place of the placeholders, their lines in
 * each language, their drawing in each view.
 */
final class TrainingTextsTest
{
    /** The keys of a first start. */
    private static final Bindings DEFAULT = Actions.createDefaultBindings();
    /** The hint of the jump. */
    private static final StageHint JUMP = new StageHint(0.0, 1.0, "training.jump", List.of(Actions.JUMP));
    /** The views of the game: original, base, wide. */
    private static final List<ViewSize> VIEWS = List.of(new ViewSize(280, 208),
                                                        new ViewSize(320, 240),
                                                        new ViewSize(426, 240));
    /** White. */
    private static final int WHITE = 0xFFFFFF;
    /** Mask of the colour. */
    private static final int RGB = 0xFFFFFF;

    /**
     * Create the texts in English.
     * 
     * @param bindings The bindings.
     * @param jumpWithUp {@code true} if up jumps.
     * @param touch {@code true} for a touch device.
     * @return The first line of the hint of the jump.
     */
    private static String jump(Bindings bindings, boolean jumpWithUp, boolean touch)
    {
        final StringTable strings = Strings.load(TrainingWalk.RESOURCES, Strings.REFERENCE);
        return new TrainingTexts(strings, bindings, jumpWithUp, touch).get(JUMP).split("\n")[0];
    }

    /**
     * Test the names: the key of the bindings, the one the player gave, up with the option "1 button", the names of
     * the actions on a touch device and for an action without key.
     */
    @Test
    void testButtons()
    {
        assertEquals("Press SPACE to jump.", jump(DEFAULT, false, false));
        assertEquals("Press SPACE / UP to jump.", jump(DEFAULT, true, false));
        assertEquals("Press J / UP to jump.", jump(LauncherKeys.bind(DEFAULT, Actions.JUMP, Key.J), true, false));
        assertEquals("Press SPACE / W to jump.", jump(LauncherKeys.bind(DEFAULT, Actions.UP, Key.W), true, false));
        assertEquals("Press Jump to jump.", jump(DEFAULT, false, true));
        assertEquals("Press Jump / Up to jump.", jump(DEFAULT, true, true));
        assertEquals("Press Jump to jump.", jump(new BindingsBuilder().bind(Actions.UP, Key.UP).build(), false, false));
    }

    /**
     * Test the hints of the stage in every language, with the keys of a first start and on a touch device: a text for
     * each, every placeholder replaced, two lines at most in the base view, no line wider than any view.
     */
    @Test
    void testLines()
    {
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(TrainingWalk.RESOURCES, backend);
        final BitmapFont font = new FontLoader(TrainingWalk.RESOURCES).load(new SheetGroup(cache),
                                                                          new ResourceKey("panel/fonts/font-loading.fnt"));
        final List<StageHint> hints = StageFile.load(TrainingWalk.RESOURCES, TrainingWalk.getStage()).hints();
        assertFalse(hints.isEmpty());
        try (HintView view = new HintView(cache, TrainingWalk.RESOURCES, backend))
        {
            for (final String language : Strings.LANGUAGES)
            {
                final StringTable strings = Strings.load(TrainingWalk.RESOURCES, language);
                for (final StageHint hint : hints)
                {
                    for (final boolean touch : new boolean[] { false, true })
                    {
                        final String text = new TrainingTexts(strings, DEFAULT, true, touch).get(hint);
                        final String message = language + " " + text;
                        assertFalse(text.contains("{"), message);
                        assertTrue(view.getLines(text, 320).size() <= 2, message);
                        for (final ViewSize size : VIEWS)
                        {
                            for (final String line : view.getLines(text, size.width()))
                            {
                                assertTrue(font.getWidth(line, 1) <= HintView.getLineWidth(size.width()), message);
                            }
                        }
                    }
                }
            }
            assertEquals(List.of("one two", "three"), view.getLines("one two three", 80), "cut between two words");
            assertEquals(List.of("incomprehensible"), view.getLines("incomprehensible", 40), "a word stays whole");
        }
    }

    /**
     * Test the drawing of each hint in each view: it changes the lower half of the view only, inside its margins, and
     * its text is white; nothing is drawn out of the hints.
     * 
     * @throws IOException If a picture cannot be written.
     */
    @Test
    void testDrawing() throws IOException
    {
        for (final ViewSize size : VIEWS)
        {
            try (DrawnStage stage = new DrawnStage(TrainingWalk.getStage(), size, services -> services))
            {
                for (final StageHint hint : stage.getPlay().getStage().getFile().hints())
                {
                    final double x = (hint.from() + hint.to()) / 2.0;
                    stage.getPlay().place(0, x, 20.0);
                    stage.step(70);
                    final int[] with = stage.draw(1.0);
                    stage.write(with, "training-" + size.width() + "-" + hint.text().substring(9) + ".png");
                    assertInside(size, stage.drawWithoutHints(1.0), with, hint.text());
                }
                stage.getPlay().place(0, 85.0, 17.0);
                stage.step(1);
                assertEquals(0, compare(size, stage.drawWithoutHints(1.0), stage.draw(1.0)).length);
            }
        }
    }

    /**
     * Check that a hint is drawn inside the margins of the lower half of a view.
     * 
     * @param size The size of the view.
     * @param without The picture without the hint.
     * @param with The picture with the hint.
     * @param message The message.
     */
    private static void assertInside(ViewSize size, int[] without, int[] with, String message)
    {
        final int[] changed = compare(size, without, with);
        assertTrue(changed.length > 0, message);
        boolean white = false;
        for (final int index : changed)
        {
            final int x = index % size.width();
            final int y = index / size.width();
            assertTrue(x >= HintView.MARGIN && x < size.width() - HintView.MARGIN, message);
            assertTrue(y >= size.height() / 2 && y < size.height() - HintView.BOTTOM, message);
            white |= (with[index] & RGB) == WHITE;
        }
        assertTrue(white, message);
    }

    /**
     * Compare two pictures.
     * 
     * @param size Their size.
     * @param first The first.
     * @param second The second.
     * @return The indices of the pixels that differ.
     */
    private static int[] compare(ViewSize size, int[] first, int[] second)
    {
        return IntStream.range(0, size.width() * size.height()).filter(i -> first[i] != second[i]).toArray();
    }
}
