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

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderStage;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.LoadingPicture;
import com.b3dgs.lionheart.panel.PanelView;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.OriginalScreen;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StagePicture;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the original display (requirement V1, desktop argument {@code --original}): the frame of 320 x 240, the loading
 * picture drawn whole in it, the play drawn only in its picture of 280 x 208 at the place of the Amiga (hardware x
 * {@code $98} = 152 with two playfields, {@code $94} = 148 with one, line {@code $30} = 48, in the screen of the
 * loading pictures from {@code $81} = 129 and line 48; copper.md, "Screen"; hud-text.md, "Scope"), the camera and the
 * rules on a view of 280 x 208.
 */
final class OriginalDisplayTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The frame of the original display. */
    private static final ViewSize SIZE = Game.frameOriginal();
    /** The stage 1_1, two playfields. */
    private static final ResourceKey STAGE_1_1 = new ResourceKey("worlds/world-1/levels/1-1/stage.json");
    /** The stage 2_1, one playfield. */
    private static final ResourceKey STAGE_2_1 = new ResourceKey("worlds/world-2/levels/2-1/stage.json");
    /** Steps of the loading picture at most. */
    private static final int LOADING = 500;
    /** Steps of the play before the drawing. */
    private static final int STEPS = 20;

    /** The scene of the test, left after it. */
    private PlayScene scene;
    /** The input of the player. */
    private final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));

    /**
     * Dispose the scene.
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
     * Create the services of the scene.
     * 
     * @param saves The saves, {@code null} for none.
     * @return The services.
     */
    private static PlayServices services(Saves saves)
    {
        return new PlayServices(RESOURCES,
                                new RecordingBackend(),
                                Strings.load(RESOURCES, Strings.REFERENCE),
                                AudioSetup.createSilent(RESOURCES),
                                null,
                                null,
                                false,
                                saves);
    }

    /**
     * Create the scene of a stage alone in the original display, entered and stepped until it is shown.
     * 
     * @param stage The stage file.
     * @param frame The frame.
     */
    private void play(ResourceKey stage, CommandBuffer frame)
    {
        scene = new PlayScene(frame,
                              SIZE,
                              Actions.createPlayers(1),
                              services(null),
                              new PlaySetup(stage, null, null),
                              true);
        scene.enter();
        int steps = 0;
        while ((scene.getPlay().isBlack() || steps < STEPS) && steps < LOADING)
        {
            inputs.get(0).clear();
            scene.step(inputs);
            steps++;
        }
        assertFalse(scene.getPlay().isBlack());
    }

    /**
     * Tell if a rectangle is inside another.
     * 
     * @param inner The inner rectangle: left, top, right, bottom.
     * @param outer The outer rectangle.
     * @return {@code true} if inside.
     */
    private static boolean inside(double[] inner, Viewport outer)
    {
        return inner[0] >= outer.x()
               && inner[1] >= outer.y()
               && inner[2] <= outer.x() + outer.width()
               && inner[3] <= outer.y() + outer.height();
    }

    /**
     * Get the part of an entry that can be seen: its rectangle cut by its viewport.
     * 
     * @param frame The frame.
     * @param entry The entry.
     * @return The left, top, right and bottom, empty when the right is not past the left.
     */
    private static double[] seen(CommandBuffer frame, int entry)
    {
        final double x = frame.getX(entry) - frame.getPivotX(entry) * frame.getSourceWidth(entry);
        final double y = frame.getY(entry) - frame.getPivotY(entry) * frame.getSourceHeight(entry);
        final double width = Math.abs(frame.getSourceWidth(entry) * (double) frame.getScaleX(entry));
        final double height = Math.abs(frame.getSourceHeight(entry) * (double) frame.getScaleY(entry));
        final int clipX = frame.getViewportX(entry);
        final int clipY = frame.getViewportY(entry);
        return new double[]
        {
            Math.max(x, clipX),
            Math.max(y, clipY),
            Math.min(x + width, clipX + (double) frame.getViewportWidth(entry)),
            Math.min(y + height, clipY + (double) frame.getViewportHeight(entry))
        };
    }

    /**
     * Check that nothing is drawn outside of the picture of the play and its guard columns, that the guard columns are
     * masked in black after the picture (lionengine ADR-0452), and count the commands of the layers.
     * 
     * @param frame The frame.
     * @param window The picture of the play.
     */
    private static void assertInside(CommandBuffer frame, Viewport window)
    {
        final Viewport picture = new Viewport(window.x() - PlayDrawing.GUARD,
                                              window.y(),
                                              window.width() + 2 * PlayDrawing.GUARD,
                                              window.height());
        final List<Viewport> masks = new ArrayList<>();
        int tiles = 0;
        int hero = 0;
        int panel = 0;
        for (int i = 0; i < frame.size(); i++)
        {
            final int entry = frame.getEntry(i);
            final double[] seen = seen(frame, entry);
            if (seen[2] > seen[0] && seen[3] > seen[1])
            {
                final int rank = i;
                assertTrue(inside(seen, picture),
                           () -> "Command " + rank + " of the layer " + frame.getLayer(entry) + " outside");
            }
            final int layer = frame.getLayer(entry);
            if (layer == PlayDrawing.LAYER_MASK)
            {
                final int x = (int) seen[0];
                final int y = (int) seen[1];
                masks.add(new Viewport(x, y, (int) seen[2] - x, (int) seen[3] - y));
            }
            tiles += layer == StagePicture.LAYER_TILES ? 1 : 0;
            hero += layer == StagePicture.LAYER_HERO ? 1 : 0;
            panel += layer == PanelView.LAYER ? 1 : 0;
        }
        final int guard = PlayDrawing.GUARD;
        assertEquals(List.of(new Viewport(window.x() - guard, window.y(), guard, window.height()),
                             new Viewport(window.x() + window.width(), window.y(), guard, window.height())),
                     masks);
        assertTrue(tiles > 0);
        assertEquals(1, hero);
        assertTrue(panel > 0);
        final RenderStage stage = new RenderStage();
        // The stages give their viewport in columns of the target, the guard band of the frame on its left.
        final int band = frame.getGuardBand().getColumns();
        for (int i = 0; i < frame.getStageCount(); i++)
        {
            frame.readStage(i, stage);
            final double[] clip =
            {
                stage.getViewportX() - (double) band,
                stage.getViewportY(),
                stage.getViewportX() - (double) band + stage.getViewportWidth(),
                stage.getViewportY() + (double) stage.getViewportHeight()
            };
            assertTrue(inside(clip, picture), () -> "Stage outside");
        }
    }

    /**
     * Test the play of a stage with two playfields (1_1): its view of 280 x 208 at the left 23 = 152 - 129 and the top
     * 0 = 48 - 48 of the frame of 320 x 240, the camera on 280 x 208 pixels, nothing drawn outside it and its guard.
     */
    @Test
    void testPlayTwoPlayfields()
    {
        final CommandBuffer frame = new CommandBuffer(SIZE.width(), SIZE.height(), Game.COMMAND_CAPACITY);
        play(STAGE_1_1, frame);
        assertTrue(scene.getPlay().getStage().getParts().hasTwoPlayfields());

        scene.render(1.0, Scale.STEP_SECONDS);

        final PlayerView view = scene.getPlay().getView(0);
        final Viewport picture = new Viewport(23, 0, 280, 208);
        assertEquals(picture, view.getView().getViewport());
        assertEquals(280, view.getWidth());
        assertEquals(208, view.getHeight());
        assertInside(frame, picture);
    }

    /**
     * Test the play of a stage with one playfield (2_1): its view of 280 x 208 at the left 19 = 148 - 129, nothing
     * drawn outside it and its guard.
     */
    @Test
    void testPlayOnePlayfield()
    {
        final CommandBuffer frame = new CommandBuffer(SIZE.width(), SIZE.height(), Game.COMMAND_CAPACITY);
        play(STAGE_2_1, frame);
        assertFalse(scene.getPlay().getStage().getParts().hasTwoPlayfields());

        scene.render(1.0, Scale.STEP_SECONDS);

        final PlayerView view = scene.getPlay().getView(0);
        final Viewport picture = new Viewport(19, 0, 280, 208);
        assertEquals(picture, view.getView().getViewport());
        assertEquals(280, view.getWidth());
        assertEquals(208, view.getHeight());
        assertInside(frame, picture);
    }

    /**
     * Test the loading picture of the story in the original display: drawn whole in the frame of 320 x 240, from its
     * left to its right, not cut by the picture of the play; then the play of 1_1 at its place.
     */
    @Test
    void testLoadingWhole()
    {
        final CommandBuffer frame = new CommandBuffer(SIZE.width(), SIZE.height(), Game.COMMAND_CAPACITY);
        final Saves saves = new Saves(new MemoryProvider(), new Log((level, message, error) ->
        {
            // Silent
        }));
        scene = (PlayScene) services(saves).createPlay(frame, SIZE, Actions.createPlayers(1), true);
        scene.enter();
        assertTrue(scene.isLoading());

        scene.render(1.0, Scale.STEP_SECONDS);

        int pictures = 0;
        for (int i = 0; i < frame.size(); i++)
        {
            final int entry = frame.getEntry(i);
            if (frame.getLayer(entry) == LoadingPicture.LAYER)
            {
                pictures++;
                assertEquals(0.0F, frame.getX(entry));
                assertEquals(LoadingPicture.WINDOW_WIDTH, frame.getSourceWidth(entry));
                assertTrue(frame.getY(entry) >= 0.0F);
                assertTrue(frame.getY(entry) + frame.getSourceHeight(entry) <= SIZE.height());
                assertEquals(0, frame.getViewportX(entry));
                assertEquals(0, frame.getViewportY(entry));
                assertEquals(SIZE.width(), frame.getViewportWidth(entry));
                assertEquals(SIZE.height(), frame.getViewportHeight(entry));
            }
        }
        assertEquals(1, pictures);

        int steps = 0;
        while ((scene.isLoading() || scene.getPlay().isBlack()) && steps < LOADING)
        {
            inputs.get(0).clear();
            inputs.get(0).setDigital(Actions.ATTACK, steps % 2 == 0, steps % 2 == 0, false);
            scene.step(inputs);
            steps++;
        }
        assertFalse(scene.isLoading());
        assertEquals(new Viewport(23, 0, 280, 208), scene.getPlay().getView(0).getView().getViewport());
    }

    /**
     * Test the numbers of the screen: the frame is the base view, the left of the picture by its playfields.
     */
    @Test
    void testScreen()
    {
        assertEquals(OriginalScreen.FRAME, new ViewSize(320, 240));
        assertEquals(23, OriginalScreen.getLeftTwo());
        assertEquals(19, OriginalScreen.getLeftOne());
        assertEquals(0, OriginalScreen.getTop());
        assertEquals(new Viewport(23, 0, 140, 208), OriginalScreen.getViewport(OriginalScreen.getLeftTwo(), 0, 2));
        assertEquals(new Viewport(163, 0, 140, 208), OriginalScreen.getViewport(OriginalScreen.getLeftTwo(), 1, 2));
    }
}
