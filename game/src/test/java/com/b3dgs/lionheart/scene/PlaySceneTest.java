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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderCommand;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.FrameEntries;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.debug.DebugFamily;
import com.b3dgs.lionheart.debug.DebugView;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.input.TouchView;
import com.b3dgs.lionheart.panel.PanelView;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.StagePicture;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link PlayScene}: the play of the test level stepped by the devices and the touches of the first player, drawn
 * with the stage, the hero, the actors, the panel, the touch controls and the debug view of a development build.
 */
final class PlaySceneTest
{
    /** Size of the frame. */
    private static final ViewSize SIZE = new ViewSize(320, 240);

    /** Quits seen. */
    private int quits;

    /**
     * Create a scene, entered.
     * 
     * @param players The players.
     * @param touch The touch layout, {@code null} for none.
     * @param development {@code true} for a development build.
     * @param frame The frame.
     * @return The scene.
     */
    private PlayScene create(List<Player> players, TouchLayout touch, boolean development, CommandBuffer frame)
    {
        return create(players, touch, development, frame, SIZE);
    }

    /**
     * Create a scene in a frame of a size, entered.
     * 
     * @param players The players.
     * @param touch The touch layout, {@code null} for none.
     * @param development {@code true} for a development build.
     * @param frame The frame.
     * @param size The size of the frame.
     * @return The scene.
     */
    private PlayScene create(List<Player> players,
                             TouchLayout touch,
                             boolean development,
                             CommandBuffer frame,
                             ViewSize size)
    {
        final Resources resources = Game.createResources();
        final PlayServices services = new PlayServices(resources,
                                                       new RecordingBackend(),
                                                       Strings.load(resources, Strings.REFERENCE),
                                                       AudioSetup.createSilent(resources),
                                                       () -> quits++,
                                                       touch,
                                                       development);
        final PlayScene scene = new PlayScene(frame, size, players, services, PlaySetup.TEST);
        scene.enter();
        return scene;
    }

    /**
     * Count the commands of a layer.
     * 
     * @param frame The frame.
     * @param layer The layer.
     * @return The number of commands.
     */
    private static int count(CommandBuffer frame, int layer)
    {
        return FrameEntries.ofLayer(frame, layer).size();
    }

    /**
     * Test the drawing: the stage, the hero, the actor, the panel, the touch controls and the debug view.
     */
    @Test
    void testRender()
    {
        final CommandBuffer frame = new CommandBuffer(SIZE.width(), SIZE.height(), Game.COMMAND_CAPACITY);
        final PlayScene scene = create(Actions.createPlayers(1), TouchLayout.DEFAULT, true, frame);
        scene.getDebug().getSwitches().toggle(DebugFamily.STATE);
        for (int i = 0; i < 10; i++)
        {
            scene.update(Scale.STEP_SECONDS);
        }
        scene.render(1.0, Scale.STEP_SECONDS);

        assertTrue(count(frame, StagePicture.LAYER_SKY) > 0);
        assertTrue(count(frame, StagePicture.LAYER_TILES) > 0);
        assertEquals(1, count(frame, StagePicture.LAYER_HERO));
        assertEquals(1, count(frame, StagePicture.LAYER_OBJECTS));
        assertTrue(count(frame, PanelView.LAYER) > 0);
        assertTrue(count(frame, TouchView.LAYER) > 0);
        assertTrue(count(frame, DebugView.LAYER) > 0);
        assertNotNull(scene.getTouch());
        scene.exit();
        scene.exit();
    }

    /**
     * Test a release build without touch: no touch controls, no debug view; a pushed hero blinks by steps.
     */
    @Test
    void testRelease()
    {
        final CommandBuffer frame = new CommandBuffer(SIZE.width(), SIZE.height(), Game.COMMAND_CAPACITY);
        final PlayScene scene = create(Actions.createPlayers(1), null, false, frame);
        scene.update(Scale.STEP_SECONDS);
        final Hero hero = scene.getPlay().getHeroes().get(scene.getPlay().getHero(0));

        hero.setPushed(PlayDrawing.BLINK * 2);
        assertTrue(PlayDrawing.isHidden(hero, true));
        scene.render(1.0, Scale.STEP_SECONDS);
        assertEquals(0, count(frame, StagePicture.LAYER_HERO));
        assertEquals(0, count(frame, TouchView.LAYER));
        assertEquals(0, count(frame, DebugView.LAYER));
        assertNull(scene.getTouch());

        hero.setPushed(PlayDrawing.BLINK * 2 + 1);
        assertFalse(PlayDrawing.isHidden(hero, true));
        hero.setPushed(0);
        assertFalse(PlayDrawing.isHidden(hero, true));
        hero.setPushed(PlayDrawing.BLINK * 2);
        assertFalse(PlayDrawing.isHidden(hero, false), "never where the rules say so, flying or not");
        hero.setPushed(0);
        scene.exit();
    }

    /**
     * Test the devices of the first player: a key held moves his hero; the touch of the stroke strikes; back then the
     * stroke quit.
     */
    @Test
    void testDevices()
    {
        final CommandBuffer frame = new CommandBuffer(SIZE.width(), SIZE.height(), Game.COMMAND_CAPACITY);
        final List<Player> players = Actions.createPlayers(1);
        final PlayScene scene = create(players, TouchLayout.DEFAULT, false, frame);
        final InputState state = players.get(0).getState();

        state.press(Key.RIGHT);
        for (int i = 0; i < 20; i++)
        {
            scene.update(Scale.STEP_SECONDS);
        }
        state.release(Key.RIGHT);
        assertTrue(Scale.toPixels(scene.getPlay().getPlace(0).getX()) > 110.0);

        final TouchLayout layout = TouchLayout.DEFAULT;
        state.setPointer(0, layout.getStrokeX(SIZE.width()), layout.getStrokeY(SIZE.height()), true);
        state.press(PointerButton.LEFT);
        scene.update(Scale.STEP_SECONDS);
        assertTrue(scene.getTouch().isHeld(Actions.ATTACK));
        state.setPointer(0, 0.0, 0.0, false);
        state.release(PointerButton.LEFT);
        scene.update(Scale.STEP_SECONDS);

        state.press(Key.ESCAPE);
        scene.update(Scale.STEP_SECONDS);
        state.release(Key.ESCAPE);
        state.press(Key.CONTROL_RIGHT);
        scene.update(Scale.STEP_SECONDS);
        assertEquals(1, quits);
        scene.exit();
    }

    /**
     * Test that a scene needs a player.
     */
    @Test
    void testNoPlayer()
    {
        final CommandBuffer frame = new CommandBuffer(SIZE.width(), SIZE.height(), Game.COMMAND_CAPACITY);
        assertThrows(IllegalArgumentException.class, () -> create(List.of(), null, false, frame));
    }

    /**
     * Test the debug view in each view, the original (280 x 208), the base (320 x 240) and a wide one (426 x 240), with
     * one and two players: each text inside the view of its player, below the panel, none cut by an edge.
     * 
     * @param mode The view.
     */
    @ParameterizedTest
    @EnumSource(ViewMode.class)
    void testDebugInEachView(ViewMode mode)
    {
        final ViewSize size = mode.size(1920, 1080);
        for (int players = 1; players <= 2; players++)
        {
            final CommandBuffer frame = new CommandBuffer(size.width(), size.height(), Game.COMMAND_CAPACITY);
            final PlayScene scene = create(Actions.createPlayers(players), null, true, frame, size);
            scene.getDebug().getSwitches().toggle(DebugFamily.STATE);
            for (int i = 0; i < 10; i++)
            {
                scene.update(Scale.STEP_SECONDS);
            }
            scene.render(1.0, Scale.STEP_SECONDS);
            final List<RenderCommand> texts = FrameEntries.ofLayer(frame, DebugView.LAYER);
            assertTrue(texts.size() > players, "the lines of each hero");
            for (final RenderCommand text : texts)
            {
                final String where = mode + " " + players + " at " + text.getX() + ", " + text.getY();
                final int width = size.width() / players;
                final int left = (int) text.getX() / width * width;
                assertTrue(text.getX() >= left && text.getX() + text.getSourceWidth() <= left + width, where);
                assertTrue(text.getY() >= 0.0F && text.getY() + text.getSourceHeight() <= size.height(), where);
            }
            scene.exit();
        }
    }
}
