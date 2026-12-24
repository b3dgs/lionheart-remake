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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.FrameEntries;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.FadeCover;
import com.b3dgs.lionheart.view.ScreenFade;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link LauncherScene} headless over the recording backend of the engine: the frame of the menu in high
 * resolution asked at the start and again while refused, the fades, the input ignored during a fade, the panels driven
 * by the actions of the player, the leave, and the frame of the play given back at the end.
 */
final class LauncherSceneTest
{
    /** The frame of the play. */
    private static final ViewSize PLAY = new ViewSize(320, 240);
    /** The frame of the menu in high resolution. */
    private static final ViewSize MENU = new ViewSize(640, 480);

    /** The fixture. */
    private final LauncherFixture fixture = new LauncherFixture();
    /** The state of the player. */
    private final InputState state = new InputState(Actions.createDefaultBindings());
    /** The frame. */
    private final CommandBuffer frame = new CommandBuffer(PLAY.width(), PLAY.height(), Game.COMMAND_CAPACITY);
    /** The sizes asked of the platform. */
    private final List<ViewSize> asked = new ArrayList<>();
    /** The scene under test. */
    private LauncherScene scene;
    /** The frame the platform refuses, {@code null} when it applies every size. */
    private ViewSize refused;

    /**
     * Release the scene.
     */
    @AfterEach
    void close()
    {
        if (scene != null)
        {
            scene.exit();
        }
    }

    /**
     * Create the scene on a platform that applies the sizes asked, but the one refused.
     * 
     * @return The scene, entered.
     */
    private LauncherScene enter()
    {
        final FrameResize resize = wanted ->
        {
            asked.add(wanted);
            final ViewSize applied = wanted.equals(refused) ? PLAY : wanted;
            frame.resize(applied.width(), applied.height());
            return applied;
        };
        scene = new LauncherScene(new MenuContext(frame,
                                                  PLAY,
                                                  state,
                                                  LauncherFixture.RESOURCES,
                                                  new RecordingBackend(),
                                                  resize),
                                  fixture.model());
        scene.enter();
        return scene;
    }

    /**
     * Run steps of the scene.
     * 
     * @param count The number of steps.
     */
    private void steps(int count)
    {
        for (int i = 0; i < count; i++)
        {
            scene.update(0.02);
        }
    }

    /**
     * Press and release a key during a step.
     * 
     * @param key The code of the key.
     */
    private void press(int key)
    {
        state.press(key);
        steps(1);
        state.release(key);
        steps(1);
    }

    /**
     * Draw the scene.
     * 
     * @return The number of entries drawn.
     */
    private int draw()
    {
        frame.clear();
        scene.render(0.0, 0.0);
        return frame.size();
    }

    /**
     * Count the entries of the frame drawn in a layer.
     * 
     * @param layer The layer.
     * @return The number of entries.
     */
    private int count(int layer)
    {
        return FrameEntries.ofLayer(frame, layer).size();
    }

    /**
     * Test the start: the frame of the menu in high resolution is asked, the screen fades up in 15 steps, and the
     * first panel is drawn with the ornaments of the frame, its lines and the logo.
     */
    /**
     * The fade is the black of {@link ScreenFade} drawn last over the doubled frame: 8 / 15 after 7 fields of the fade
     * up, none once shown, 7 / 15 after 7 fields of the fade down.
     */
    @Test
    void testBlackOverTheFrame()
    {
        enter();
        steps(7);
        draw();
        FadeCover.assertBlackLast(frame, 8.0 / ScreenFade.LEVELS);
        assertEquals(MENU.width(), frame.getLogicalWidth());

        steps(ScreenFade.LEVELS);
        draw();
        FadeCover.assertNoBlack(frame);

        scene.leave(asked::clear);
        steps(7);
        draw();
        FadeCover.assertBlackLast(frame, 7.0 / ScreenFade.LEVELS);
    }

    @Test
    void testEnter()
    {
        enter();

        assertEquals(List.of(MENU), asked);
        assertTrue(scene.getScreen().getLayout().isFull());
        assertEquals(ScreenFade.State.UP, scene.getFade().getState());
        assertNotNull(scene.getModel());
        assertTrue(scene.getPage().getPanel().logo());
        steps(ScreenFade.LEVELS);
        assertEquals(ScreenFade.State.SHOWN, scene.getFade().getState());
        assertEquals(List.of(MENU), asked, "applied: not asked again");
        final int entries = draw();
        assertTrue(entries > 8 + 16 + 1, "8 ornaments, 8 lines of 2 pixels, the logo, the texts: " + entries);
        assertEquals(9, count(MenuScreen.LAYER_PICTURE));
        assertEquals(16, count(MenuScreen.LAYER_BACKGROUND));
    }

    /**
     * Test the input: ignored during the fade, then the actions of the player move the cursor, change a value, open
     * a panel and come back, each change kept in the options and the options written at the way back.
     */
    @Test
    void testInput()
    {
        enter();
        press(Key.DOWN);
        assertEquals(0, scene.getPage().getCursor(), "ignored during the fade");
        steps(ScreenFade.LEVELS);

        press(Key.RIGHT);
        assertEquals("training", fixture.options().mode());
        press(Key.RIGHT);
        assertEquals("random", fixture.options().mode());
        press(Key.RIGHT);
        assertEquals("speedrun", fixture.options().mode());
        press(Key.DOWN);
        assertEquals(1, scene.getPage().getCursor());
        assertTrue(fixture.pings.size() >= 3, "a ping per change and per move");

        for (int i = 0; i < 4; i++)
        {
            press(Key.DOWN);
        }
        assertEquals("Options", scene.getPage().getCursorRow().getLabel());
        press(Key.SPACE);
        assertEquals(1, scene.getPage().getDepth());
        assertEquals("Options", scene.getPage().getPanel().heading().get());
        assertFalse(fixture.storage.has(Saves.OPTIONS_KEY));
        press(Key.ESCAPE);
        assertEquals(0, scene.getPage().getDepth());
        assertTrue(fixture.storage.has(Saves.OPTIONS_KEY), "written at the way back");
    }

    /**
     * Test the pointer: resting on a row when the panel appears, it leaves the cursor on the first row; the cursor
     * follows it once it moves, and a pointer that comes on the frame takes the cursor at its next move only.
     */
    @Test
    void testPointer()
    {
        enter();
        final LauncherPlan plan = scene.getScreen().plan(scene.getPage().getPanel());
        final double x = plan.getLabelX() + 2.0;
        state.setPointer(0, x, plan.getRowY(2) + 2.0, true);
        steps(ScreenFade.LEVELS + 2);
        assertEquals(0, scene.getPage().getCursor(), "a pointer at rest does not take the cursor");

        state.setPointer(0, x + 1.0, plan.getRowY(2) + 2.0, true);
        steps(1);
        assertEquals(2, scene.getPage().getCursor(), "the cursor follows the pointer that moves");

        state.setPointer(0, x, plan.getRowY(1) + 2.0, false);
        steps(1);
        assertEquals(2, scene.getPage().getCursor(), "out of the frame");
        state.setPointer(0, x, plan.getRowY(1) + 2.0, true);
        steps(1);
        assertEquals(2, scene.getPage().getCursor(), "back on the frame, not moved yet");
        state.setPointer(0, x + 1.0, plan.getRowY(1) + 2.0, true);
        steps(1);
        assertEquals(1, scene.getPage().getCursor());
    }

    /**
     * Test a tap shorter than a step on a row, as a finger gives on a slow display: the pointer is out of the frame
     * again when the step is read, and the row acts all the same.
     */
    @Test
    void testShortTap()
    {
        enter();
        steps(ScreenFade.LEVELS + 1);
        final LauncherPlan plan = scene.getScreen().plan(scene.getPage().getPanel());
        final List<LauncherRow> rows = scene.getPage().getPanel().getShown();
        int options = 0;
        while (!"Options".equals(rows.get(options).getLabel()))
        {
            options++;
        }

        state.setPointer(0, plan.getCenterX(), plan.getRowY(options) + 2.0, true);
        state.press(PointerButton.LEFT);
        state.release(PointerButton.LEFT);
        state.setPointer(0, plan.getCenterX(), plan.getRowY(options) + 2.0, false);
        steps(1);

        assertEquals(1, scene.getPage().getDepth());
        assertEquals("Options", scene.getPage().getPanel().heading().get());
    }

    /**
     * Test the start of the mode: the options are written, the game is asked to start; the scene left by the game
     * fades down in 15 steps, runs what follows once, then draws nothing and ignores the input.
     */
    @Test
    void testLeave()
    {
        enter();
        steps(ScreenFade.LEVELS);
        for (int i = 0; i < 3; i++)
        {
            press(Key.DOWN);
        }
        assertEquals("Start game", scene.getPage().getCursorRow().getLabel());
        press(Key.SPACE);
        assertEquals(List.of("start"), fixture.asked);

        final List<String> followed = new ArrayList<>();
        scene.leave(() -> followed.add("next"));
        scene.leave(() -> followed.add("again"));
        assertEquals(ScreenFade.State.DOWN, scene.getFade().getState());
        press(Key.DOWN);
        assertEquals("Start game", scene.getPage().getCursorRow().getLabel(), "ignored during the fade");
        assertTrue(followed.isEmpty());
        steps(ScreenFade.LEVELS);
        assertEquals(List.of("next"), followed);
        assertTrue(scene.isLeft());
        assertEquals(0, draw());
        press(Key.SPACE);
        assertEquals(1, fixture.asked.size());

        scene.exit();
        assertEquals(PLAY, asked.get(asked.size() - 1), "the frame of the play is given back");
    }

    /**
     * Test a platform that refuses the frame of the menu, larger than its screen: the texts are drawn alone in the
     * frame of the play, and the frame is asked again at each step.
     */
    @Test
    void testFrameRefused()
    {
        refused = MENU;
        enter();

        assertFalse(scene.getScreen().getLayout().isFull());
        steps(3);
        assertEquals(List.of(MENU, MENU, MENU, MENU), asked, "at the entry, then at each step");
        assertFalse(scene.getScreen().getLayout().isFull());
        assertTrue(draw() > 0);
        assertEquals(0, count(MenuScreen.LAYER_PICTURE), "no ornament in the frame of the play");
        assertEquals(0, count(MenuScreen.LAYER_BACKGROUND));
    }

    /**
     * Test a window that grows while the menu is shown: the frame refused until then is applied, the menu is drawn in
     * full at the panel and the cursor it had, and the frame is not asked any more.
     */
    @Test
    void testFrameAskedAgain()
    {
        refused = MENU;
        enter();
        steps(ScreenFade.LEVELS);
        press(Key.DOWN);
        assertFalse(scene.getScreen().getLayout().isFull());
        final int before = asked.size();

        refused = null;
        steps(1);
        assertTrue(scene.getScreen().getLayout().isFull());
        assertEquals(1, scene.getPage().getCursor(), "the cursor stays");
        steps(5);
        assertEquals(before + 1, asked.size(), "not asked once applied");
        draw();
        assertEquals(9, count(MenuScreen.LAYER_PICTURE), "the eight ornaments and the logo");
        assertEquals(16, count(MenuScreen.LAYER_BACKGROUND), "the eight lines and their shades");
    }

    /**
     * Test the frame of the play given back at the end when the view changed it meanwhile.
     */
    @Test
    void testPlayFrameAtTheEnd()
    {
        final ViewSize[] play =
        {
            PLAY
        };
        final FrameResize resize = wanted ->
        {
            asked.add(wanted);
            return wanted;
        };
        scene = new LauncherScene(new MenuContext(frame,
                                                  PLAY,
                                                  state,
                                                  LauncherFixture.RESOURCES,
                                                  new RecordingBackend(),
                                                  resize),
                                  fixture.model(),
                                  () -> play[0]);
        scene.enter();
        play[0] = new ViewSize(426, 240);
        scene.exit();

        assertEquals(List.of(MENU, new ViewSize(426, 240)), asked);
    }
}
