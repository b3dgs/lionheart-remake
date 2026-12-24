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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.ActorBehaviour;
import com.b3dgs.lionheart.actor.ActorUnits;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.scroller.MountFireBall;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the flight of 6_1 in the three views (owner, 2026-12-24): a wider view scrolls from the first steps as the view
 * of the original, and the fire balls of the dragon live until they leave its frame.
 */
final class World6ViewsTest
{
    /** The first stage of the flight. */
    private static final ResourceKey FLIGHT = new ResourceKey("worlds/world-6/levels/6-1/stage.json");
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Width of the screen of the test, 16:9. */
    private static final int SCREEN_WIDTH = 1920;
    /** Height of the screen of the test. */
    private static final int SCREEN_HEIGHT = 1080;
    /** Steps of the start checked: the screen moves half a pixel a step. */
    private static final int START_STEPS = 200;
    /** Steps of the fire balls checked. */
    private static final int BALL_STEPS = 600;
    /** Columns of the original from the left of the screen beyond which a fire ball is removed. */
    private static final int BALL_RIGHT = 280;
    /** Most move of a fire ball beyond the edge before its removal, pixels: its 6 and the forced scrolling. */
    private static final int BALL_MOVE = 7;

    /**
     * Create a play.
     * 
     * @param mode The view.
     * @return The play.
     */
    private static StagePlay create(ViewMode mode)
    {
        final ViewSize size = mode.size(SCREEN_WIDTH, SCREEN_HEIGHT);
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             StageStart.of(FLIGHT),
                             Actions.createPlayers(1),
                             PlayTouch.split(size, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Run one step without input.
     * 
     * @param play The play.
     */
    private static void step(StagePlay play)
    {
        play.step(List.of(new ActionFrame(Actions.LIST)));
    }

    /**
     * Find the fire balls of the dragon and the other objects.
     * 
     * @param actors The actors.
     * @param balls The places of the fire balls by object, filled: x and y upwards, whole pixels.
     * @param others The hit points of the other objects, filled.
     */
    private static void find(Actors actors, Map<Long, int[]> balls, Map<Long, Integer> others)
    {
        for (int i = 0; i < actors.getCount(); i++)
        {
            final long id = actors.getOrdered(i);
            if (actors.exists(id))
            {
                final ActorBehaviour behaviour = actors.get(id).getBehaviour();
                if (behaviour instanceof MountFireBall)
                {
                    final Transformable place = actors.getTransformable(id);
                    balls.put(Long.valueOf(id),
                              new int[]
                              {
                                  ActorUnits.x(place.getX()), (int) Math.round(Scale.toPixels(place.getY()))
                              });
                }
                else
                {
                    others.put(Long.valueOf(id), Integer.valueOf(actors.get(id).getHitPoints()));
                }
            }
        }
    }

    /**
     * Tell whether no object was struck in a step: none lost hit points nor ended, none was created.
     * 
     * @param before The hit points of the objects before the step.
     * @param after The hit points of the objects after the step.
     * @return {@code true} if nothing was struck.
     */
    private static boolean isUntouched(Map<Long, Integer> before, Map<Long, Integer> after)
    {
        return before.equals(after);
    }

    /**
     * Test the start of 6_1 in each view: the view moves with the camera of the logic from the first steps, never left
     * of the first column the original shows, the margin: in the flight no view starts left of the picture of the
     * original, its added columns go ahead. In the wide view it stood still for 116 steps, its left kept at the left of
     * the map.
     * 
     * @param mode The view.
     */
    @ParameterizedTest
    @EnumSource(ViewMode.class)
    void testScrollFromStart(ViewMode mode)
    {
        try (StagePlay play = create(mode))
        {
            final PlayerView view = play.getView(0);
            final int screen = play.getCamera(0).getScreenX();
            final int left = view.getPixelLeft(1.0);
            final List<Integer> lefts = new ArrayList<>();
            for (int i = 0; i < START_STEPS; i++)
            {
                step(play);
                final int moved = play.getCamera(0).getScreenX() - screen;
                assertEquals(left + moved, view.getPixelLeft(1.0), "the view at " + i);
                lefts.add(Integer.valueOf(view.getPixelLeft(1.0)));
            }
            assertEquals(StageCamera.MARGIN_ONE, left, "the left of the original");
            assertTrue(lefts.get(START_STEPS / 4).intValue() > left, "moved in the first second: " + lefts);
            assertEquals(START_STEPS / 2, lefts.get(START_STEPS - 1).intValue() - left, 1, "half a pixel a step");
        }
    }

    /**
     * Test the fire balls of the dragon in each view: in the view of the original mode a fire ball is removed beyond
     * 280 columns right of the left of the screen, as the original; in the base and the wide views once beyond the
     * right of the window of the logic, the widest view of 426 columns, not before (docs/remake/views.md, "Decisions",
     * 1 and 3). A fire ball that strikes an enemy is removed at its next step: the steps after a
     * step where an object loses hit points, ends or is created are not counted, nor a fire ball out of the view
     * vertically, removed by its distance as every object.
     * 
     * @param mode The view.
     */
    @ParameterizedTest
    @EnumSource(ViewMode.class)
    void testFireBallsToEdge(ViewMode mode)
    {
        try (StagePlay play = create(mode))
        {
            final Actors actors = play.getActors();
            final PlayerView view = play.getView(0);
            Map<Long, int[]> before = new HashMap<>();
            Map<Long, Integer> others = new HashMap<>();
            find(actors, before, others);
            int limit = 0;
            int top = 0;
            int checked = 0;
            boolean untouchedBefore = true;
            for (int i = 0; i < BALL_STEPS; i++)
            {
                if (view.isOriginal())
                {
                    limit = play.getCamera(0).getScreenX() + BALL_RIGHT;
                }
                else
                {
                    limit = play.getCamera(0).getWindowLeft(play.getStage().getMargin()) + StageCamera.WINDOW.width();
                }
                top = view.getPixelTop(1.0);
                step(play);
                final Map<Long, int[]> now = new HashMap<>();
                final Map<Long, Integer> after = new HashMap<>();
                find(actors, now, after);
                final boolean untouched = isUntouched(others, after);
                if (untouched && untouchedBefore)
                {
                    for (final Map.Entry<Long, int[]> ball : before.entrySet())
                    {
                        final int y = ball.getValue()[1];
                        if (!now.containsKey(ball.getKey()) && y <= top && y >= top - view.getHeight())
                        {
                            final int x = ball.getValue()[0];
                            assertTrue(x > limit && x <= limit + BALL_MOVE,
                                       "removed once beyond the edge: " + x + " for " + limit + " at " + i);
                            checked++;
                        }
                    }
                }
                before = now;
                others = after;
                untouchedBefore = untouched;
            }
            assertTrue(checked >= 2, "fire balls checked: " + checked);
        }
    }
}
