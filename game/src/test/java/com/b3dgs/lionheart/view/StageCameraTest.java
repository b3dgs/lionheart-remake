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
package com.b3dgs.lionheart.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.core.Scale;

/**
 * Test {@link StageCamera} by docs/reference/specs/camera-display.md, "Camera, horizontal" and "Camera, vertical".
 */
final class StageCameraTest
{
    /** Width of the map, in pixels. */
    private static final int WIDTH = 2000;
    /** Height of the map, in pixels. */
    private static final int HEIGHT = 1000;
    /** One pixel in 16.16. */
    private static final int ONE = 0x10000;
    /** Precision of the positions, in pixels. */
    private static final double PRECISION = 1.0E-6;

    /**
     * Move the camera with the hero at a column and a line.
     * 
     * @param camera The camera.
     * @param x The column of the hero, in pixels.
     * @param y The line of the hero, in pixels.
     * @return The column of the hero after the forced scrolling, in pixels.
     */
    private static int step(StageCamera camera, int x, int y)
    {
        return camera.step(x * ONE, y, false, 0, false) / ONE;
    }

    /**
     * Test the limits: 0, {@code mapW x 16 - 304} and {@code mapH x 16 - 224}, and the start where the hero stands.
     */
    @Test
    void testLimits()
    {
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        assertEquals(WIDTH - StageCamera.RIGHT, camera.getRightLimit());
        assertEquals(HEIGHT - StageCamera.BOTTOM, camera.getLowerLimit());

        camera.start(-5, HEIGHT);
        assertEquals(0, camera.getScreenX());
        assertEquals(HEIGHT - StageCamera.BOTTOM, camera.getScreenY());
        camera.start(WIDTH, -5);
        assertEquals(WIDTH - StageCamera.RIGHT, camera.getScreenX());
        assertEquals(0, camera.getScreenY());
        camera.startAtHero(400, 300);
        assertEquals(400 - StageCamera.START_X, camera.getScreenX());
        assertEquals(300 - StageCamera.START_Y, camera.getScreenY());
    }

    /**
     * Test the left limit of a boss part (camera-display.md, "Limits of the camera": 9136 in 1_e; step 3 of the three
     * cases, "below the left limit: camera = limit"): the start, the dead zone and the forced scrolling stop on it, and
     * a wider view starts where the picture of the original starts at that limit, never left of it.
     */
    @Test
    void testLeftLimit()
    {
        final int limit = 1136;
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        assertEquals(0, camera.getLeftLimit());
        camera.setLeftLimit(limit);
        camera.start(900, 0);
        assertEquals(limit, camera.getScreenX(), "the start kept right of it");

        camera.start(1300, 0);
        step(camera, 1300 + StageCamera.DEAD_LEFT - 1, 400);
        assertEquals(1300 - 1, camera.getScreenX());
        step(camera, 1000, 400);
        assertEquals(limit, camera.getScreenX(), "the camera of the logic put on the limit");

        final PlayerView view = new PlayerView(0, ViewMode.WIDE.size(1920, 1080));
        camera.snap(view, StageCamera.MARGIN_TWO);
        assertEquals(limit + StageCamera.MARGIN_TWO, view.getPixelLeft(1.0), "the view not left of the original");

        camera.setLeftLimit(0);
        camera.start(0, 0);
        camera.place(view, StageCamera.MARGIN_TWO);
        assertEquals(0, view.getPixelLeft(1.0), "without limit a view shows the left of the map");
    }

    /**
     * Test the dead zone: the camera stays while the hero is 134 to 166 pixels right of it, then moves as he does.
     */
    @Test
    void testDeadZone()
    {
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        camera.start(100, 0);

        assertEquals(250, step(camera, 250, 400));
        assertEquals(100, camera.getScreenX());
        step(camera, 266, 400);
        assertEquals(100, camera.getScreenX());
        step(camera, 270, 400);
        assertEquals(270 - StageCamera.DEAD_RIGHT, camera.getScreenX());
        step(camera, 200, 400);
        assertEquals(200 - StageCamera.DEAD_LEFT, camera.getScreenX());
        step(camera, 0, 400);
        assertEquals(0, camera.getScreenX());
    }

    /**
     * Test the vertical camera: {@code heroY - heroCenter} without the window, the dead zone of 4 pixels with it, the
     * limits, then {@code climbOffset} added after them.
     */
    @Test
    void testVertical()
    {
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        camera.start(0, 0);
        step(camera, 150, 400);
        assertEquals(400 - StageCamera.HERO_CENTER, camera.getScreenY());

        camera.step(150 * ONE, 402, false, 0, true);
        assertEquals(400 - StageCamera.HERO_CENTER, camera.getScreenY());
        camera.step(150 * ONE, 410, false, 0, true);
        assertEquals(410 - StageCamera.HERO_CENTER - StageCamera.DEAD_Y, camera.getScreenY());
        camera.step(150 * ONE, 390, false, 0, true);
        assertEquals(390 - StageCamera.HERO_CENTER + StageCamera.DEAD_Y, camera.getScreenY());

        camera.setHeroCenter(144);
        assertEquals(144, camera.getHeroCenter());
        camera.step(150 * ONE, HEIGHT, false, 52, false);
        assertEquals(HEIGHT - StageCamera.BOTTOM + 52, camera.getScreenY());
    }

    /**
     * Test the forced scrolling of the flight (objects-castle-flight.md, "101 Laterne", 3): the speed by step moves by
     * {@code 0x400}, {@code 0x1000} by picture of two steps for a speed by picture twice the one by step; the retreat of
     * -2 pixels by step is reached after 128 steps, 64 pictures.
     */
    @Test
    void testForcedFlight()
    {
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        camera.setFlight(true);
        camera.start(300, 0);
        camera.setForced(true, -2 * ONE);
        for (int i = 1; i <= 128; i++)
        {
            step(camera, 400, 400);
            assertEquals(-i * StageCamera.FLIGHT_FORCE_STEP, camera.getForce());
        }
        step(camera, 400, 400);
        assertEquals(-2 * ONE, camera.getForce(), "the retreat reached");
    }

    /**
     * Test the forced scrolling: the speed reaches the wanted one by {@code 0x1000} each step, the hero is kept 20 to
     * 230 pixels right of the camera, the right limit stops the scrolling for good.
     */
    @Test
    void testForced()
    {
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        camera.start(100, 0);
        camera.setForced(true, ONE);
        for (int i = 1; i <= 16; i++)
        {
            step(camera, 250, 400);
            assertEquals(i * StageCamera.FORCE_STEP, camera.getForce());
        }
        assertEquals(108, camera.getScreenX());
        assertEquals(108 + StageCamera.FORCED_LEFT + 1, step(camera, 0, 400));
        assertEquals(109 + StageCamera.FORCED_RIGHT + 1, step(camera, 1000, 400));

        camera.setForced(true, 4 * ONE);
        camera.start(WIDTH - StageCamera.RIGHT - 6, 0);
        step(camera, WIDTH - 150, 400);
        assertEquals(WIDTH - StageCamera.RIGHT - 2, camera.getScreenX());
        step(camera, WIDTH - 150, 400);
        assertEquals(WIDTH - StageCamera.RIGHT, camera.getScreenX());
        assertEquals(0, camera.getForce());
    }

    /**
     * Test the earthquake: it moves the view, not the camera of the logic.
     */
    @Test
    void testEarthquake()
    {
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        final PlayerView view = new PlayerView(0, ViewMode.ORIGINAL.size(1920, 1080));
        camera.start(500, 300);
        camera.startEarthquake();
        step(camera, 650, 452);
        assertEquals(500, camera.getScreenX());
        assertEquals(300, camera.getScreenY());

        camera.snap(view, StageCamera.MARGIN_ONE);
        final int left = 500 + 2 + StageCamera.MARGIN_ONE;
        final int top = 300 + 3 + StageCamera.TOP;
        assertEquals(left + view.getWidth() / 2.0, Scale.toPixels(view.getCamera().getX()), PRECISION);
        assertEquals(HEIGHT - top - view.getHeight() / 2.0, Scale.toPixels(view.getCamera().getY()), PRECISION);
        assertEquals(0, StageCamera.getOriginX(view));
        assertEquals(0, camera.getOriginY(view));
    }

    /**
     * Test the earthquake in a view taller than the picture of the original stopped at the bottom of the map: the
     * offsets are added to the view already kept inside the map, then kept inside again, as the original adds them
     * to a camera at its limits (camera-display.md, "Camera, vertical", 2), so the view still shakes upwards: 3,
     * -3, -3, 2, 2, -2, -2, 1, 1, -1, -1 pixels of the camera (game-loop.md, "Cheat mode", {@code cheats.mp4}) show
     * as 0, -3, -3, 0, 0, -2, -2, 0, 0, -1, -1 at the bottom; before, the whole shake was lost there.
     */
    @Test
    void testEarthquakeAtBottom()
    {
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        final PlayerView view = new PlayerView(0, ViewMode.BASE.size(1920, 1080));
        camera.start(500, HEIGHT);
        step(camera, 650, HEIGHT);
        camera.place(view, StageCamera.MARGIN_ONE);
        final int still = view.getPixelTop(1.0);
        assertEquals(view.getHeight(), still, "the view at the bottom of the map, its top y upwards");
        camera.startEarthquake();
        final int[] expected =
        {
            0, -3, -3, 0, 0, -2, -2, 0, 0, -1, -1, 0
        };
        final int[] shown = new int[expected.length];
        for (int i = 0; i < shown.length; i++)
        {
            step(camera, 650, HEIGHT);
            camera.place(view, StageCamera.MARGIN_ONE);
            shown[i] = still - view.getPixelTop(1.0);
            assertEquals(HEIGHT - StageCamera.BOTTOM, camera.getScreenY(), "the camera of the logic does not move");
        }
        assertArrayEquals(expected, shown);
    }

    /**
     * Test where the picture of the original lies in a larger view: the shift of the view, the same when the view is
     * kept inside the map, so that the layers stop with the view.
     */
    @Test
    void testOrigin()
    {
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        final PlayerView view = new PlayerView(0, ViewMode.BASE.size(1920, 1080));
        final int shiftX = StageCamera.getShiftX(view);
        final int shiftY = StageCamera.getShiftY(view, StageCamera.HERO_CENTER);
        assertEquals(21, shiftX);
        assertEquals(23, shiftY);

        camera.start(500, 300);
        camera.snap(view, StageCamera.MARGIN_TWO);
        assertEquals(shiftX, StageCamera.getOriginX(view));
        assertEquals(shiftY, camera.getOriginY(view));

        camera.start(0, 0);
        camera.place(view, StageCamera.MARGIN_ONE);
        assertEquals(0, view.getPixelLeft(1.0));
        assertEquals(shiftX, StageCamera.getOriginX(view));
        assertEquals(shiftY, camera.getOriginY(view));
    }

    /**
     * Test {@code climbOffset} (camera-display.md, "Camera, vertical", 3; hero.md, "Climb"): 52 hanging, so the feet
     * stay where they were when he catches a rope by the hands; {@code 52 - min(climbCount, 52)} climbing up (52 at
     * the start, 0 at 52 and after) and down (1 at 51, 52 at 0); 0 standing, on a rope or not.
     */
    @Test
    void testClimbOffset()
    {
        assertEquals(0, StageCamera.getClimbOffset(false, false, false, 0), "standing");
        assertEquals(0, StageCamera.getClimbOffset(false, true, false, 55), "on a rope");
        assertEquals(52, StageCamera.getClimbOffset(false, false, true, 0), "hanging");
        assertEquals(52, StageCamera.getClimbOffset(true, false, true, -1), "climbing up, before the first step");
        assertEquals(52, StageCamera.getClimbOffset(true, false, true, 0), "climbing up, start");
        assertEquals(27, StageCamera.getClimbOffset(true, false, true, 25));
        assertEquals(0, StageCamera.getClimbOffset(true, false, true, 55), "climbing up, end");
        assertEquals(1, StageCamera.getClimbOffset(true, true, false, 51), "climbing down, start");
        assertEquals(52, StageCamera.getClimbOffset(true, true, false, 0), "climbing down, end");
    }

    /**
     * Test the camera when the hero catches a rope while falling: {@code heroY} jumps from his feet to his hands, 52
     * pixels higher, and {@code climbOffset} keeps the camera where it was.
     */
    @Test
    void testCatchRope()
    {
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        camera.start(0, 300);
        camera.step(StageCamera.DEAD_LEFT * ONE, 300 + StageCamera.HERO_CENTER, false, 0, false);
        assertEquals(300, camera.getScreenY());
        final int hands = 300 + StageCamera.HERO_CENTER - StageCamera.CLIMB_OFFSET;
        camera.step(StageCamera.DEAD_LEFT * ONE,
                    hands,
                    false,
                    StageCamera.getClimbOffset(false, false, true, 0),
                    false);
        assertEquals(300, camera.getScreenY(), "the view does not move");
    }

    /**
     * Test the camera of the flight without forced scrolling (camera-display.md, "Camera, horizontal", B): it moves 1
     * pixel a step towards the place {@code old x 100 / 250 + 40} of the hero, out of a dead zone of 2 pixels.
     */
    @Test
    void testFlightFree()
    {
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        camera.setFlight(true);
        assertTrue(camera.isFlight());
        camera.start(500, 0);
        final int place = 500 + 500 * 100 / 250 + 40;
        step(camera, place + 2, 400);
        assertEquals(500, camera.getScreenX(), "in the dead zone");
        step(camera, place + 3, 400);
        assertEquals(501, camera.getScreenX(), "1 pixel right");
        step(camera, 501 + 501 * 100 / 250 + 40 - 3, 400);
        assertEquals(500, camera.getScreenX(), "1 pixel left");
        for (int i = 0; i < 10; i++)
        {
            step(camera, 0, 400);
        }
        assertEquals(490, camera.getScreenX(), "never more than 1 pixel a step");
    }

    /**
     * Test the vertical camera of the flight (camera-display.md, "Camera, vertical", world 6):
     * {@code (heroY - heroCenter + drop) x 85 / 100}, never above the map.
     */
    @Test
    void testFlightVertical()
    {
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        camera.setFlight(true);
        camera.start(0, 0);
        step(camera, 150, 400);
        assertEquals((400 - StageCamera.HERO_CENTER) * 85 / 100, camera.getScreenY());
        camera.setDrop(20);
        step(camera, 150, 400);
        assertEquals((400 - StageCamera.HERO_CENTER + 20) * 85 / 100, camera.getScreenY());
        camera.setDrop(0);
        step(camera, 150, 100);
        assertEquals(0, camera.getScreenY(), "unsigned: never above the map");
    }
}
