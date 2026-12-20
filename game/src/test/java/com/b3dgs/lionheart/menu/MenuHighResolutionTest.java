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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.memory.MemoryProvider;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the menu in high resolution (docs/game.md, "Menu in high resolution"): each screen asks for a frame twice the
 * frame of the play, draws the bitmap of 640 x 344 at its own pixels there, the pictures and the texts at the
 * positions of menu.md ("Pictures and their positions", "Text items") offset by the centring of the bitmap, gives the
 * frame of the play back when it ends, and draws as before, at half size, when the larger frame is refused.
 */
final class MenuHighResolutionTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** The frame of the play, base view. */
    private static final ViewSize PLAY = new ViewSize(320, 240);
    /** The frame of the menu in high resolution. */
    private static final ViewSize MENU = new ViewSize(640, 480);
    /** Top of the bitmap in the frame of the menu: (480 - 344) / 2. */
    private static final int TOP = 68;
    /** Lines of a glyph of the large font without accent. */
    private static final int GLYPH_LINES = 22;
    /** Width of the frame picture. */
    private static final int BACKGROUND = 240;
    /** Width of the crown. */
    private static final int EMBLEM = 96;
    /** Width of the logo. */
    private static final int TITLE = 192;
    /** Width of a picture of the hero. */
    private static final int HERO = 64;
    /** Precision of a place. */
    private static final double EPSILON = 1.0E-6;

    /** The state of the player. */
    private final InputState state = new InputState(Actions.createDefaultBindings());
    /** The frame, of the play size until the menu resizes it. */
    private final CommandBuffer frame = new CommandBuffer(PLAY.width(), PLAY.height(), Game.COMMAND_CAPACITY);
    /** The sizes asked for. */
    private final List<ViewSize> asked = new ArrayList<>();
    /** The scene under test. */
    private MenuScene scene;

    /**
     * Release the scene.
     */
    @AfterEach
    void close()
    {
        if (scene != null)
        {
            scene.dispose();
        }
    }

    /**
     * Create the context whose platform accepts every size, or refuses every size but the frame of the play.
     * 
     * @param accept {@code true} to accept the size asked for.
     * @return The context.
     */
    private MenuContext context(boolean accept)
    {
        final FrameResize resize = wanted ->
        {
            asked.add(wanted);
            final ViewSize applied = accept ? wanted : PLAY;
            frame.resize(applied.width(), applied.height());
            return applied;
        };
        return new MenuContext(frame, PLAY, state, RESOURCES, new RecordingBackend(), resize);
    }

    /**
     * Create the model.
     * 
     * @return The model.
     */
    private static MenuModel model()
    {
        final Saves saves = new Saves(new MemoryProvider(), new Log((level, message, error) ->
        {
            // Silent
        }));
        saves.loadOptions();
        return new MenuModel(RESOURCES,
                             saves,
                             Strings.load(RESOURCES, Strings.REFERENCE),
                             new MenuModel.Features(filter -> true, true, false, 1),
                             new MenuModel.Actions(() ->
                             {
                                 // Start
                             }, null, () ->
                             {
                                 // Quit
                             }, null, null),
                             MenuSound.SILENT);
    }

    /**
     * Enter the scene, run the fade up and draw a frame.
     * 
     * @param created The scene.
     */
    private void show(MenuScene created)
    {
        scene = created;
        scene.enter();
        for (int i = 0; i < MenuFade.STEPS; i++)
        {
            scene.update(Scale.STEP_SECONDS);
        }
        frame.clear();
        scene.render(1.0, Scale.STEP_SECONDS);
    }

    /**
     * Find the only entry of a picture.
     * 
     * @param layer The layer.
     * @param width The width of the picture, its pixels.
     * @return The entry.
     */
    private int entry(int layer, int width)
    {
        int found = -1;
        for (int i = 0; i < frame.size(); i++)
        {
            final int entry = frame.getEntry(i);
            if (frame.getLayer(entry) == layer && frame.getSourceWidth(entry) == width)
            {
                assertEquals(-1, found, "One entry in layer " + layer);
                found = entry;
            }
        }
        assertTrue(found >= 0, "An entry in layer " + layer);
        return found;
    }

    /**
     * Check a picture of the frame.
     * 
     * @param layer The layer of the picture.
     * @param width The width of the picture, its pixels.
     * @param x The expected left, frame pixels.
     * @param y The expected top, frame pixels.
     * @param scale The expected scale.
     */
    private void assertPicture(int layer, int width, double x, double y, double scale)
    {
        final int entry = entry(layer, width);
        assertEquals(x, frame.getX(entry), EPSILON);
        assertEquals(y, frame.getY(entry), EPSILON);
        assertEquals(scale, frame.getScaleX(entry), EPSILON);
        assertEquals(scale, frame.getScaleY(entry), EPSILON);
    }

    /**
     * Get the tops of the glyphs of the large font without accent: the tops of the boxes of the texts.
     * 
     * @return The tops, frame pixels.
     */
    private SortedSet<Integer> textTops()
    {
        final SortedSet<Integer> tops = new TreeSet<>();
        for (int i = 0; i < frame.size(); i++)
        {
            final int entry = frame.getEntry(i);
            if (frame.getLayer(entry) == MenuScreen.LAYER_TEXT)
            {
                if (frame.getSourceHeight(entry) == GLYPH_LINES)
                {
                    assertEquals(1.0, frame.getScaleX(entry), EPSILON);
                    tops.add(Integer.valueOf(Math.round(frame.getY(entry))));
                }
            }
        }
        return tops;
    }

    /**
     * Get the left of the first glyph of a line of text at or right of a place.
     * 
     * @param top The top of the line, frame pixels.
     * @param from The smallest left, frame pixels.
     * @return The left, frame pixels.
     */
    private int textLeft(int top, int from)
    {
        int left = Integer.MAX_VALUE;
        for (int i = 0; i < frame.size(); i++)
        {
            final int entry = frame.getEntry(i);
            final int x = Math.round(frame.getX(entry));
            if (frame.getLayer(entry) == MenuScreen.LAYER_TEXT
                && frame.getSourceHeight(entry) == GLYPH_LINES
                && Math.round(frame.getY(entry)) == top
                && x >= from)
            {
                left = Math.min(left, x);
            }
        }
        return left;
    }

    /**
     * Create the set of the tops of texts at places of the bitmap.
     * 
     * @param y The places, bitmap pixels.
     * @return The tops, frame pixels of the menu in high resolution.
     */
    private static SortedSet<Integer> tops(int... y)
    {
        final SortedSet<Integer> tops = new TreeSet<>();
        for (final int value : y)
        {
            tops.add(Integer.valueOf(TOP + value));
        }
        return tops;
    }

    /**
     * Test the main menu: the frame twice the play asked for, the frame picture doubled at (80, 62), the logo at its
     * own pixels at (224, 44), the rows at their lines (Quit on the line of Introduction when there is none), and the
     * frame of the play given back at the end.
     */
    @Test
    void testTitle()
    {
        final MenuModel model = model();
        show(new MenuScene(context(true), navigator -> MenuPages.title(model, navigator)));

        assertEquals(List.of(MENU), asked);
        assertPicture(MenuScreen.LAYER_BACKGROUND, BACKGROUND, 80, TOP + 62, 2);
        assertPicture(MenuScreen.LAYER_PICTURE, TITLE, 224, TOP + 44, 1);
        assertEquals(tops(130, 165, 200), textTops(), "Start game, Options, Quit without introduction");

        scene.exit();
        assertEquals(List.of(MENU, PLAY), asked);
    }

    /**
     * Test the options: the crown doubled at (224, 10), the heading and the rows at their lines, the labels at 208,
     * the values at 333 and Done at 292.
     */
    @Test
    void testOptions()
    {
        final MenuModel model = model();
        show(new MenuScene(context(true), navigator -> MenuPages.options(model, navigator)));

        assertPicture(MenuScreen.LAYER_BACKGROUND, BACKGROUND, 80, TOP + 62, 2);
        assertPicture(MenuScreen.LAYER_PICTURE, EMBLEM, 224, TOP + 10, 2);
        assertEquals(tops(108, 140, 175, 210, 254), textTops());
        for (final int y : new int[]
        {
            140, 175, 210
        })
        {
            assertEquals(208, textLeft(TOP + y, 0));
            assertEquals(333, textLeft(TOP + y, 333));
        }
        assertEquals(292, textLeft(TOP + 254, 0));
    }

    /**
     * Test the continue: the hero at 2 x 2 per sprite pixel at (272, 124), YES at 208 and NO at 400 on line 200, the
     * question, the counter and the credits at their lines.
     */
    @Test
    void testContinue()
    {
        show(MenuScene.continueScene(context(true), model(), 3, answer ->
        {
            // Not answered
        }));

        assertPicture(MenuScreen.LAYER_PICTURE, EMBLEM, 224, TOP + 10, 2);
        assertPicture(MenuScreen.LAYER_PICTURE + 1, HERO, 272, TOP + 124, 2);
        assertEquals(tops(110, 130, 200, 254), textTops());
        assertEquals(208, textLeft(TOP + 200, 0));
        assertEquals(400, textLeft(TOP + 200, 300));
    }

    /**
     * Test the game over: the frame, the crown and the text on line 175.
     */
    @Test
    void testGameOver()
    {
        final MenuModel model = model();
        show(new MenuScene(context(true), navigator -> MenuPages.gameOver(model)).withExit(() ->
        {
            // Not left
        }));

        assertPicture(MenuScreen.LAYER_BACKGROUND, BACKGROUND, 80, TOP + 62, 2);
        assertPicture(MenuScreen.LAYER_PICTURE, EMBLEM, 224, TOP + 10, 2);
        assertEquals(tops(175), textTops());
    }

    /**
     * Test the fallback: the larger frame refused, the bitmap is drawn at half its size in the frame of the play, as
     * before the switch.
     */
    @Test
    void testFallback()
    {
        final MenuModel model = model();
        show(new MenuScene(context(false), navigator -> MenuPages.title(model, navigator)));

        final int top = (PLAY.height() - MenuLayout.BITMAP_HEIGHT / 2) / 2;
        assertPicture(MenuScreen.LAYER_BACKGROUND, BACKGROUND, 40, top + 31, 1);
        assertPicture(MenuScreen.LAYER_PICTURE, TITLE, 112, top + 22, 0.5);
        assertTrue(textTops().isEmpty(), "The texts use the font at half size");

        scene.exit();
        assertEquals(List.of(MENU, PLAY), asked);
    }

    /**
     * Test the frame of the menu: doubled from the play in each view, at the bitmap's own pixels only when the size
     * applied is twice the play, and the pointer converted back to the bitmap.
     */
    @Test
    void testFrame()
    {
        assertEquals(MENU, MenuFrame.doubled(PLAY));
        assertEquals(new ViewSize(852, 480), MenuFrame.doubled(new ViewSize(426, 240)));
        assertTrue(MenuFrame.of(MENU, PLAY).full());
        assertFalse(MenuFrame.of(PLAY, PLAY).full());
        assertFalse(MenuFrame.of(new ViewSize(640, 400), PLAY).full());

        final MenuFrame wide = MenuFrame.of(new ViewSize(852, 480), new ViewSize(426, 240));
        assertEquals(106, wide.getLeft());
        assertEquals(TOP, wide.getTop());
        assertEquals(106.0 + 80.0, wide.getPictureX(80), EPSILON);
        assertEquals(80.0, wide.toBitmapX(106.0 + 80.0), EPSILON);
        assertEquals(62.0, wide.toBitmapY(TOP + 62.0), EPSILON);
        assertEquals(2.0, wide.getLowScale(), EPSILON);
        assertEquals(1.0, wide.getHighScale(), EPSILON);
    }
}
