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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test that the pause freezes the drawing (owner's playtest, 2026-12-20: "paused on something moving, the drawing
 * goes back and forth by a few pixels"): while the play does not step, every part of a step draws the end of the
 * last step.
 */
final class PlayPauseTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Parts of a step drawn. */
    private static final double[] ALPHAS =
    {
        0.0, 0.25, 0.5, 0.75, 1.0
    };
    /** Steps of the start before the walk: the hero lands. */
    private static final int LAND = 60;
    /** Steps of the walk to the right before the pause. */
    private static final int WALK = 40;
    /** Steps drawn during the pause. */
    private static final int PAUSED = 10;
    /** A part of a step. */
    private static final double PART = 0.25;
    /** Precision of a place, pixels. */
    private static final double PRECISION = 1.0E-6;

    /**
     * Set the actions held in a step.
     *
     * @param input The actions of the step.
     * @param down The actions held, by id.
     * @param before The actions held in the previous step, by id, updated.
     */
    private static void hold(ActionFrame input, boolean[] down, boolean[] before)
    {
        input.clear();
        for (final Action action : Actions.LIST)
        {
            final int i = action.id();
            input.setDigital(action, down[i], down[i] && !before[i], !down[i] && before[i]);
            before[i] = down[i];
        }
    }

    /**
     * Walk to the right, pause while walking: the hero and the view no longer move between the steps.
     */
    @Test
    void testPauseFreezes()
    {
        final ViewSize size = ViewMode.BASE.size(320, 240);
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(RESOURCES, backend);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            new SheetGroup(cache),
                                            new StageStart(StoryPlayTest.STAGE,
                                                           StageStart.NORMAL,
                                                           1.0,
                                                           LevelProgress.NO_ORDER,
                                                           false),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(size, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE));
             PlayDrawing drawing = new PlayDrawing(play, RESOURCES, cache, new SheetGroup(cache), backend, size.height()))
        {
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            final boolean[] down = new boolean[Actions.LIST.size()];
            final boolean[] before = new boolean[Actions.LIST.size()];
            final PlayerView view = play.getView(0);
            for (int step = 0; step < LAND + WALK; step++)
            {
                down[Actions.RIGHT.id()] = step >= LAND;
                hold(inputs.get(0), down, before);
                if (play.step(inputs))
                {
                    drawing.step();
                }
            }
            assertTrue(play.isStepped());
            assertEquals(PART, drawing.getMoving(PART), PRECISION);
            assertNotEquals(drawing.getHeroX(view, 0, 0.0) - view.getPixelLeft(0.0),
                            drawing.getHeroX(view, 0, 1.0) - view.getPixelLeft(1.0),
                            "The hero walks in the level");

            down[Actions.PAUSE.id()] = true;
            hold(inputs.get(0), down, before);
            assertFalse(play.step(inputs));
            assertEquals(Prompt.PAUSE, play.getPrompt());
            down[Actions.PAUSE.id()] = false;
            for (int step = 0; step < PAUSED; step++)
            {
                hold(inputs.get(0), down, before);
                assertFalse(play.step(inputs));
                assertFalse(play.isStepped());
                final double end = drawing.getHeroX(view, 0, 1.0);
                final int left = view.getPixelLeft(1.0);
                for (final double alpha : ALPHAS)
                {
                    final double moving = drawing.getMoving(alpha);
                    assertEquals(1.0, moving, PRECISION);
                    assertEquals(end, drawing.getHeroX(view, 0, moving), PRECISION);
                    assertEquals(left, view.getPixelLeft(moving));
                }
            }
        }
    }
}
