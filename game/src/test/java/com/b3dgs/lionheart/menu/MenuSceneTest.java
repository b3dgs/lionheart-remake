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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.FrameEntries;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.FadeCover;
import com.b3dgs.lionheart.view.ScreenFade;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link MenuScene} headless over the recording backend of the engine: the fades of 15 fields around each page,
 * the input ignored during a fade, the pages opened and left by the actions, the end of a screen, the continue and the
 * game over.
 */
final class MenuSceneTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** The size of the frame. */
    private static final ViewSize SIZE = new ViewSize(426, 240);
    /** The state of the player. */
    private final InputState state = new InputState(Actions.createDefaultBindings());
    /** The frame. */
    private final CommandBuffer frame = new CommandBuffer(SIZE.width(), SIZE.height(), Game.COMMAND_CAPACITY);
    /** What the game was asked. */
    private final List<String> asked = new ArrayList<>();
    /** The scene under test. */
    private MenuScene scene;
    /** The model of the pages. */
    private MenuModel model;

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
     * Create the context.
     * 
     * @return The context.
     */
    private MenuContext context()
    {
        return new MenuContext(frame, SIZE, state, RESOURCES, new RecordingBackend());
    }

    /**
     * Create the model.
     * 
     * @return The model.
     */
    private MenuModel model()
    {
        final Saves saves = new Saves(new MemoryProvider(), new Log((level, message, error) -> asked.add(String.valueOf(message))));
        saves.loadOptions();
        return new MenuModel(RESOURCES,
                             saves,
                             Strings.load(RESOURCES, Strings.REFERENCE),
                             new MenuModel.Features(filter -> true, true, false, 1),
                             new MenuModel.Actions(() -> asked.add("start"), null, () -> asked.add("quit"), null, null),
                             new SilentMenuSound());
    }

    /**
     * Create the scene of the main menu and enter it.
     */
    private void title()
    {
        model = model();
        scene = new MenuScene(context(), navigator -> MenuPages.title(model, navigator));
        scene.enter();
    }

    /**
     * Run steps.
     * 
     * @param steps The number of steps.
     */
    private void run(int steps)
    {
        for (int i = 0; i < steps; i++)
        {
            scene.update(Scale.STEP_SECONDS);
        }
    }

    /**
     * Press a key for a step, then release it.
     * 
     * @param key The key.
     */
    private void tap(int key)
    {
        state.press(key);
        run(1);
        state.release(key);
        run(1);
    }

    /**
     * Count the entries of the frame in a layer.
     * 
     * @param layer The layer.
     * @return The number of entries.
     */
    private int count(int layer)
    {
        return FrameEntries.ofLayer(frame, layer).size();
    }

    /**
     * Test the first page: black, a fade up of 15 fields, then shown with the frame, the logo and the texts.
     */
    /**
     * The fade is the black of {@link ScreenFade} drawn last over the doubled frame: 8 / 15 after 7 fields of the fade
     * up, none once shown, 7 / 15 after 7 fields of the fade down.
     */
    @Test
    void testBlackOverTheFrame()
    {
        title();
        run(7);
        frame.clear();
        scene.render(0.0, 0.0);
        FadeCover.assertBlackLast(frame, 8.0 / ScreenFade.LEVELS);

        run(ScreenFade.LEVELS);
        frame.clear();
        scene.render(0.0, 0.0);
        FadeCover.assertNoBlack(frame);

        scene.leave(() -> asked.add("left"));
        run(7);
        frame.clear();
        scene.render(0.0, 0.0);
        FadeCover.assertBlackLast(frame, 7.0 / ScreenFade.LEVELS);
    }

    @Test
    void testFadeUp()
    {
        title();

        assertEquals(ScreenFade.State.UP, scene.getFade().getState());
        run(ScreenFade.LEVELS - 1);
        assertEquals(ScreenFade.State.UP, scene.getFade().getState());
        run(1);
        assertEquals(ScreenFade.State.SHOWN, scene.getFade().getState());
        frame.clear();
        scene.render(1.0, Scale.STEP_SECONDS);
        assertEquals(1, count(MenuScreen.LAYER_BACKGROUND));
        assertEquals(1, count(MenuScreen.LAYER_PICTURE));
        assertTrue(count(MenuScreen.LAYER_TEXT) >= "Start gameOptionsQuit".replace(" ", "").length());
    }

    /**
     * Test the input ignored during a fade, the page opened by a confirmation with the fade down, the change in the
     * dark, the fade up, and back to the first page.
     */
    @Test
    void testPages()
    {
        title();
        tap(Key.SPACE);
        assertEquals(ScreenFade.State.UP, scene.getFade().getState());
        run(ScreenFade.LEVELS);

        state.press(Key.SPACE);
        run(1);
        state.release(Key.SPACE);
        assertEquals(ScreenFade.State.DOWN, scene.getFade().getState());
        tap(Key.DOWN);
        run(ScreenFade.LEVELS);
        assertNotNull(scene.getPage());
        assertEquals("OPTIONS", scene.getPage().getHeading());
        assertEquals(ScreenFade.State.UP, scene.getFade().getState());
        run(ScreenFade.LEVELS);
        assertEquals(ScreenFade.State.SHOWN, scene.getFade().getState());
        assertEquals(0, scene.getPage().getCursor());

        tap(Key.ESCAPE);
        run(ScreenFade.LEVELS + ScreenFade.LEVELS);
        assertEquals(ScreenFade.State.SHOWN, scene.getFade().getState());
        assertNull(scene.getPage().getHeading());
        assertEquals(1, scene.getPage().getCursor());
    }

    /**
     * Test a choice that leaves the scene: the screen fades down, then the action runs once.
     */
    @Test
    void testLeave()
    {
        title();
        run(ScreenFade.LEVELS);

        tap(Key.UP);
        tap(Key.SPACE);
        assertEquals(List.of("start"), asked);
        asked.clear();
        scene.leave(() -> asked.add("left"));
        run(ScreenFade.LEVELS - 2);
        assertEquals(List.of(), asked);
        scene.leave(() -> asked.add("never"));
        run(5);
        assertEquals(List.of("left"), asked);
        assertNull(scene.getPage());
        frame.clear();
        scene.render(1.0, Scale.STEP_SECONDS);
        assertEquals(0, frame.size());
    }

    /**
     * Test a click on a row of the first page and the pointer moved over another one.
     */
    @Test
    void testPointer()
    {
        title();
        run(ScreenFade.LEVELS);

        final double y = new MenuFrame(SIZE.width(), SIZE.height(), false).getTop() + 130 / 2 + 5;
        state.setPointer(0, SIZE.width() / 2.0, y, true);
        run(1);
        assertEquals(0, scene.getPage().getCursor());
        state.press(PointerButton.LEFT);
        run(1);
        state.release(PointerButton.LEFT);
        run(ScreenFade.LEVELS);
        assertEquals(List.of("start"), asked);
    }

    /**
     * Test the game over: the text, left by the confirmation after the fade down.
     */
    @Test
    void testGameOver()
    {
        model = model();
        scene = new MenuScene(context(), navigator -> MenuPages.gameOver(model)).withExit(() -> asked.add("menu"));
        scene.enter();
        run(ScreenFade.LEVELS);
        frame.clear();
        scene.render(1.0, Scale.STEP_SECONDS);
        assertEquals(1, count(MenuScreen.LAYER_BACKGROUND));
        assertEquals(1, count(MenuScreen.LAYER_PICTURE));
        assertTrue(frame.size() > 3);

        tap(Key.CONTROL_LEFT);
        assertEquals(List.of(), asked);
        run(ScreenFade.LEVELS);
        assertEquals(List.of("menu"), asked);
    }

    /**
     * Test the continue with a YES: the hero kneels, then stands up; the answer is told 69 fields after it and the 15
     * of the fade down (menu.md: 85 fields with the last one).
     */
    @Test
    void testContinueYes()
    {
        model = model();
        final List<Boolean> answers = new ArrayList<>();
        scene = MenuScene.continueScene(context(), model, 3, answers::add);
        scene.enter();
        run(ScreenFade.LEVELS);
        frame.clear();
        scene.render(1.0, Scale.STEP_SECONDS);
        assertEquals(1, count(MenuScreen.LAYER_PICTURE));
        assertEquals("CREDITS: 3", scene.getPage().getTexts().get(2).text().get());

        state.press(Key.SPACE);
        run(1);
        state.release(Key.SPACE);
        run(Continue.PICTURE_FIELDS * 3 + Continue.HOLD_FIELDS - 1);
        assertEquals(List.of(), answers);
        run(ScreenFade.LEVELS + 1);
        assertEquals(List.of(Boolean.TRUE), answers);
    }

    /**
     * Test the continue left to its time out: the answer is NO at the field 1052 of the loop.
     */
    @Test
    void testContinueTimeOut()
    {
        model = model();
        final List<Boolean> answers = new ArrayList<>();
        scene = MenuScene.continueScene(context(), model, 1, answers::add);
        scene.enter();
        run(ScreenFade.LEVELS + 1052 - 1);
        assertEquals(List.of(), answers);
        run(1);
        assertTrue(answers.isEmpty());
        run(Continue.PICTURE_FIELDS * 5 + Continue.HOLD_FIELDS + ScreenFade.LEVELS + 1);
        assertEquals(List.of(Boolean.FALSE), answers);
    }

    /**
     * Test the continue with the cursor moved to NO by the right direction, then a confirmation.
     */
    @Test
    void testContinueNo()
    {
        model = model();
        final List<Boolean> answers = new ArrayList<>();
        scene = MenuScene.continueScene(context(), model, 2, answers::add);
        scene.enter();
        run(ScreenFade.LEVELS);

        tap(Key.RIGHT);
        assertEquals(1, scene.getPage().getCursor());
        tap(Key.SPACE);
        run(Continue.PICTURE_FIELDS * 5 + Continue.HOLD_FIELDS + ScreenFade.LEVELS);
        assertEquals(List.of(Boolean.FALSE), answers);
    }
}
