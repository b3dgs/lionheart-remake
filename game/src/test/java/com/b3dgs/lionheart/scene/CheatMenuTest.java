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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.FrameEntries;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.input.TouchView;
import com.b3dgs.lionheart.panel.GridLayout;
import com.b3dgs.lionheart.panel.GridView;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link CheatMenu} in the scene of a play: how it opens, by tap, click and key, what each button does, and that
 * the play never reads what the menu read.
 */
final class CheatMenuTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the frame. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps for the hero to land. */
    private static final int LAND = 60;
    /** Steps of a flight. */
    private static final int FLIGHT = 10;

    /** The frame. */
    private final CommandBuffer frame = new CommandBuffer(SIZE.width(), SIZE.height(), Game.COMMAND_CAPACITY);
    /** The player. */
    private final List<Player> players = Actions.createPlayers(1);
    /** His input. */
    private final InputState state = players.get(0).getState();
    /** The textures. */
    private final RecordingBackend backend = new RecordingBackend();
    /** The scene, entered. */
    private PlayScene scene;

    /**
     * Create the test.
     */
    CheatMenuTest()
    {
        super();
    }

    /**
     * Enter the scene of the test level and let the hero land.
     * 
     * @param touch The layout of the touch controls, {@code null} for none.
     */
    private void enter(TouchLayout touch)
    {
        final PlayServices services = new PlayServices(RESOURCES,
                                                       backend,
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       AudioSetup.createSilent(RESOURCES),
                                                       () -> {},
                                                       touch,
                                                       false);
        scene = new PlayScene(frame, SIZE, players, services, PlaySetup.TEST);
        scene.enter();
        steps(LAND);
    }

    /**
     * Run steps.
     * 
     * @param count The number of steps.
     */
    private void steps(int count)
    {
        for (int i = 0; i < count; i++)
        {
            scene.update(Scale.STEP_SECONDS);
        }
    }

    /**
     * Press a key for a step, then release it for another.
     * 
     * @param key The key.
     */
    private void press(int key)
    {
        state.press(key);
        steps(1);
        state.release(key);
        steps(1);
    }

    /**
     * Put the first finger on a place for a step, then lift it for another.
     * 
     * @param x The horizontal place.
     * @param y The vertical place.
     */
    private void tap(double x, double y)
    {
        state.setPointer(0, x, y, true);
        state.press(PointerButton.LEFT);
        steps(1);
        state.release(PointerButton.LEFT);
        state.setPointer(0, x, y, false);
        steps(1);
    }

    /**
     * Tap the middle of a button of the menu, or the one that opens it.
     * 
     * @param cell The index of the button.
     */
    private void tap(int cell)
    {
        final GridLayout layout = getMenu().getLayout(getPlay());
        tap(layout.getX(cell) + layout.width() / 2.0, layout.getY(cell) + layout.height() / 2.0);
    }

    /**
     * Tap the pause.
     */
    private void tapPause()
    {
        tap(scene.getTouch().getPauseX(), TouchLayout.PAUSE_Y);
    }

    /**
     * Pause by a tap, open the menu by a tap, and switch the mode on when it is off.
     */
    private void openByTap()
    {
        tapPause();
        assertEquals(Prompt.PAUSE, getPlay().getPrompt());
        tap(0);
        assertTrue(getMenu().isOpen());
        if (!getCheats().isOn())
        {
            tap(CheatItem.MODE.ordinal());
        }
        assertTrue(getCheats().isOn());
    }

    /**
     * Get the play.
     * 
     * @return The play.
     */
    private StagePlay getPlay()
    {
        return scene.getPlay();
    }

    /**
     * Get the cheat mode.
     * 
     * @return The cheat mode.
     */
    private PlayCheats getCheats()
    {
        return getPlay().getCheats();
    }

    /**
     * Get the menu.
     * 
     * @return The menu.
     */
    private CheatMenu getMenu()
    {
        return scene.getControls().getMenu();
    }

    /**
     * Draw the scene and count what is on a layer.
     * 
     * @param layer The layer.
     * @return The number of commands.
     */
    private int draw(int layer)
    {
        frame.clear();
        scene.render(1.0, Scale.STEP_SECONDS);
        return FrameEntries.ofLayer(frame, layer).size();
    }

    /**
     * Test a phone: the pause button, the button of the menu, the switch of the mode, the way back, then the play goes
     * on without a stroke nor a jump from the taps.
     */
    @Test
    void testTouch()
    {
        enter(TouchLayout.DEFAULT);
        assertEquals(0, draw(GridView.LAYER), "no button without a pause");
        final double x = getPlay().getPlace(0).getX();

        openByTap();
        assertTrue(draw(GridView.LAYER) > 0);
        assertEquals(0, draw(TouchView.LAYER), "the menu takes the place of the touch controls");
        tap(CheatItem.BACK.ordinal());
        assertFalse(getMenu().isOpen());
        assertEquals(Prompt.PAUSE, getPlay().getPrompt());
        tapPause();
        assertEquals(Prompt.NONE, getPlay().getPrompt());
        steps(1);
        assertEquals(x, getPlay().getPlace(0).getX());
        scene.exit();
    }

    /**
     * Test that nothing is read until the finger that closed the menu is lifted.
     */
    @Test
    void testHeldFinger()
    {
        enter(TouchLayout.DEFAULT);
        openByTap();
        final GridLayout layout = getMenu().getLayout(getPlay());
        final double x = layout.getX(CheatItem.BACK.ordinal()) + 1.0;
        final double y = layout.getY(CheatItem.BACK.ordinal()) + 1.0;
        state.setPointer(0, x, y, true);
        state.press(PointerButton.LEFT);
        steps(1);
        assertFalse(getMenu().isOpen());
        press(Key.P);
        assertEquals(Prompt.PAUSE, getPlay().getPrompt(), "nothing is read while the finger is held");
        state.release(PointerButton.LEFT);
        state.setPointer(0, x, y, false);
        steps(1);
        press(Key.P);
        assertEquals(Prompt.NONE, getPlay().getPrompt());
        scene.exit();
    }

    /**
     * Test the keys without a button shown, as on the desktop: a click does nothing, Page Down alone opens the menu,
     * the directions stay on its buttons, the stroke chooses; nothing is done by a button while the mode is off.
     */
    @Test
    void testKeys()
    {
        enter(null);
        press(Key.P);
        assertEquals(0, draw(GridView.LAYER), "no button on the desktop");
        tap(0);
        assertFalse(getMenu().isOpen());
        press(Key.PAGE_DOWN);
        assertTrue(getMenu().isOpen());
        press(Key.UP);
        press(Key.LEFT);
        assertEquals(0, getMenu().getChoice());
        press(Key.RIGHT);
        press(Key.RIGHT);
        assertEquals(CheatItem.STAGE.ordinal(), getMenu().getChoice());
        press(Key.CONTROL_RIGHT);
        assertEquals(CheatMenu.Page.CHEATS, getMenu().getPage(), "the mode is off");
        press(Key.LEFT);
        press(Key.ENTER);
        assertTrue(getCheats().isOn());
        for (int i = 0; i < CheatItem.values().length; i++)
        {
            press(Key.DOWN);
        }
        assertEquals(CheatItem.values().length - CheatMenu.COLUMNS, getMenu().getChoice());
        press(Key.RIGHT);
        press(Key.SPACE);
        assertFalse(getMenu().isOpen());
        assertEquals(Prompt.PAUSE, getPlay().getPrompt());
        press(Key.PAGE_DOWN);
        press(Key.ESCAPE);
        assertFalse(getMenu().isOpen());
        assertEquals(Prompt.PAUSE, getPlay().getPrompt(), "no quit asked");
        press(Key.PAGE_DOWN);
        press(Key.P);
        assertEquals(Prompt.NONE, getPlay().getPrompt());
        assertTrue(getCheats().isOn());
        scene.exit();
    }

    /**
     * Test the jump to a stage: the page of the stages, its way back, then the stage loads with the mode on.
     */
    @Test
    void testStage()
    {
        enter(TouchLayout.DEFAULT);
        openByTap();
        tap(CheatItem.STAGE.ordinal());
        assertEquals(CheatMenu.Page.STAGES, getMenu().getPage());
        assertTrue(draw(GridView.LAYER + 1) > 0);
        assertEquals(Actions.STAGE_COUNT + 1, getMenu().getCount(getPlay()));
        tap(Actions.STAGE_COUNT);
        assertEquals(CheatMenu.Page.CHEATS, getMenu().getPage());
        tap(CheatItem.STAGE.ordinal());
        tap(2);
        assertFalse(getMenu().isOpen());
        assertEquals(2, scene.getLoads());
        assertEquals(StageFile.load(RESOURCES, new ResourceKey("worlds/world-1/levels/1-2/stage.json")).level(),
                     getPlay().getStage().getFile().level());
        assertTrue(getCheats().isOn());
        scene.exit();
    }

    /**
     * Test the flight on a phone: the pad moves the hero, by the same pixels each step.
     */
    @Test
    void testFlight()
    {
        enter(TouchLayout.DEFAULT);
        openByTap();
        tap(CheatItem.FLIGHT.ordinal());
        assertEquals(Prompt.NONE, getPlay().getPrompt());
        assertTrue(getCheats().getFlight().isFlying(0));
        final double x = getPlay().getPlace(0).getX();
        final double y = getPlay().getPlace(0).getY();
        final double far = TouchLayout.DEFAULT.pad() / 2.5;
        state.setPointer(0, scene.getTouch().getPadX() + far, scene.getTouch().getPadY() - far, true);
        state.press(PointerButton.LEFT);
        steps(FLIGHT);
        final double moved = Scale.toMeters(CheatFlight.PAD_SPEED * FLIGHT);
        assertEquals(x + moved, getPlay().getPlace(0).getX(), 1.0E-6);
        assertEquals(y + moved, getPlay().getPlace(0).getY(), 1.0E-6);
        scene.exit();
    }

    /**
     * Test the switches, which keep the menu open, then what goes back to the play.
     */
    @Test
    void testCheats()
    {
        enter(TouchLayout.DEFAULT);
        openByTap();
        final Hero hero = PlayCheats.getHero(getPlay(), 0);
        final boolean jump = hero.getStick().isJumpWithUp();
        tap(CheatItem.JUMP.ordinal());
        assertEquals(!jump, hero.getStick().isJumpWithUp());
        tap(CheatItem.MUSIC.ordinal());
        assertTrue(getCheats().isMusicOff());
        tap(CheatItem.SKY.ordinal());
        assertTrue(getCheats().isSkySwitched());
        assertTrue(getMenu().isOpen());
        tap(CheatItem.SOUND.ordinal());
        assertEquals(1, getCheats().getSound());
        assertEquals(Prompt.NONE, getPlay().getPrompt());
        openByTap();
        tap(CheatItem.STEP.ordinal());
        assertTrue(getCheats().isStepping());
        openByTap();
        tap(CheatItem.STEP.ordinal());
        openByTap();
        tap(CheatItem.QUAKE.ordinal());
        assertFalse(getMenu().isOpen());
        openByTap();
        tap(CheatItem.DIE.ordinal());
        assertEquals(Prompt.NONE, getPlay().getPrompt());
        assertTrue(hero.isDying());
        scene.exit();
    }

    /**
     * Test the pose of the victory, then that a page is no cheat.
     */
    @Test
    void testPose()
    {
        enter(TouchLayout.DEFAULT);
        final StagePlay play = getPlay();
        final PlayCheats cheats = getCheats();
        openByTap();
        tap(CheatItem.POSE.ordinal());
        steps(PlayCheats.POSE_STEPS);
        assertTrue(cheats.isExtro());
        assertThrows(IllegalArgumentException.class, () -> cheats.choose(play, CheatItem.BACK));
        scene.exit();
    }

    /**
     * Test that the menu is not offered where the mode cannot be used ({@link CheatRule}).
     */
    @Test
    void testNotAllowed()
    {
        enter(TouchLayout.DEFAULT);
        getCheats().allow(getPlay(), false);
        tapPause();
        assertEquals(Prompt.PAUSE, getPlay().getPrompt());
        assertEquals(0, draw(GridView.LAYER));
        tap(0);
        press(Key.PAGE_DOWN);
        assertFalse(getMenu().isOpen());
        scene.exit();
    }

    /**
     * Test that the longest texts of each language fit the buttons, in the narrowest view.
     * 
     * @param language The language.
     */
    @ParameterizedTest
    @ValueSource(strings = {"en", "fr", "de", "es", "it", "pt"})
    void testTexts(String language)
    {
        final StringTable strings = Strings.load(RESOURCES, language);
        final GridLayout layout = GridLayout.fill(new Viewport(0, 0, 280, 208), CheatMenu.COLUMNS, 6);
        try (GridView view = new GridView(new ImageCache(RESOURCES, backend), RESOURCES, backend))
        {
            for (final CheatItem item : CheatItem.values())
            {
                final String value = item == CheatItem.SOUND ? "79" : strings.get("launcher.off");
                final String text = strings.append(new StringBuilder(), item.getKey(), value).toString();
                assertTrue(view.getWidth(text) <= layout.width() - GridLayout.GAP, text);
            }
            assertTrue(view.getWidth(strings.get("cheat.title")) <= CheatMenu.BUTTON_WIDTH - GridLayout.GAP);
        }
    }
}
