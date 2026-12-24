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

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.camera.Camera;
import com.b3dgs.lionengine.camera.CameraView;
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
        assertEquals(StageCamera.MARGIN_TWO, view.getPixelLeft(1.0), "without limit from the margin of the original");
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
        assertEquals(0, camera.getOriginX(view));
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
        assertEquals(shiftX, camera.getOriginX(view));
        assertEquals(shiftY, camera.getOriginY(view));

        camera.start(0, 0);
        camera.place(view, StageCamera.MARGIN_ONE);
        assertEquals(StageCamera.MARGIN_ONE, view.getPixelLeft(1.0));
        assertEquals(shiftX, camera.getOriginX(view));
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

    /**
     * Get the column of the map at the left of a view after its last place.
     * 
     * @param view The view.
     * @return The column, pixels from the left of the map.
     */
    private static int left(PlayerView view)
    {
        return view.getPixelLeft(1.0);
    }

    /**
     * Get the line of the map at the top of a view after its last place.
     * 
     * @param view The view.
     * @param height The height of the map, pixels.
     * @return The line, pixels from the top of the map.
     */
    private static int top(PlayerView view, int height)
    {
        return height - view.getPixelTop(1.0);
    }

    /**
     * Create the camera of a window of the logic.
     * 
     * @return The camera, of the size {@link StageCamera#WINDOW}.
     */
    private static Camera window()
    {
        return new Camera(StageCamera.WINDOW.width(),
                          StageCamera.WINDOW.height(),
                          Scale.toMeters(StageCamera.WINDOW.width()));
    }

    /**
     * Test the clamp of the views (docs/remake/views.md, "Left, top and right clamp of the view"): a larger view starts
     * at the earliest at the column of the margin and the line {@value StageCamera#TOP}, the first ones the original
     * shows, and ends at the latest at the last column the original shows; the view of the original is placed as
     * before, from {@code screenX + margin} and {@code screenY + 16}; a map narrower than the view from its margin is
     * kept inside the map only (7-2, 432 columns, in the view of 426).
     */
    @Test
    void testClamp()
    {
        for (final ViewMode mode : List.of(ViewMode.BASE, ViewMode.WIDE))
        {
            final PlayerView view = new PlayerView(0, mode.size(1280, 720));
            for (final int margin : new int[]
            {
                StageCamera.MARGIN_ONE, StageCamera.MARGIN_TWO
            })
            {
                final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
                camera.start(0, 0);
                camera.place(view, margin);
                assertEquals(margin, left(view), mode + " no blank column at the left");
                assertEquals(StageCamera.TOP, top(view, HEIGHT), mode + " no line above the original");
                camera.start(WIDTH, HEIGHT);
                camera.place(view, margin);
                assertEquals(camera.getRightLimit() + margin + PlayerView.ORIGINAL_WIDTH,
                             left(view) + view.getWidth(),
                             mode + " the last column the original shows");
                assertEquals(HEIGHT, top(view, HEIGHT) + view.getHeight(), mode + " the bottom of the map");
            }
        }
        final PlayerView original = new PlayerView(0, ViewMode.ORIGINAL.size(1280, 720));
        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        for (int x = 0; x <= camera.getRightLimit(); x += 37)
        {
            camera.start(x, x % camera.getLowerLimit());
            camera.place(original, StageCamera.MARGIN_ONE);
            assertEquals(x + StageCamera.MARGIN_ONE, left(original), "the original unchanged");
            assertEquals(camera.getScreenY() + StageCamera.TOP, top(original, HEIGHT), "the original unchanged");
        }
        final StageCamera small = new StageCamera(432, HEIGHT);
        final PlayerView wide = new PlayerView(0, ViewMode.WIDE.size(1280, 720));
        small.start(0, 0);
        small.place(wide, StageCamera.MARGIN_TWO);
        assertEquals(0, left(wide), "a map too narrow kept inside the map");
        small.start(500, 0);
        small.place(wide, StageCamera.MARGIN_TWO);
        assertEquals(432 - wide.getWidth(), left(wide), "a map too narrow kept inside the map");
    }

    /**
     * Test the window of the logic (docs/remake/views.md, "Decisions", 1): the view of {@link StageCamera#WINDOW}
     * placed by the camera of the logic whatever the view drawn, the earthquake included; every view drawn lies inside
     * it, in the flight, at the sides of the map, with a left limit, a climb and an earthquake.
     */
    @Test
    void testWindowHoldsTheViews()
    {
        final Random random = new Random(7L);
        final List<PlayerView> views = List.of(new PlayerView(0, ViewMode.ORIGINAL.size(1280, 720)),
                                               new PlayerView(0, ViewMode.BASE.size(1280, 720)),
                                               new PlayerView(0, ViewMode.WIDE.size(1600, 1000)),
                                               new PlayerView(0, ViewMode.WIDE.size(1280, 720)));
        final Camera window = window();
        final CameraView area = new CameraView();
        for (int i = 0; i < 4000; i++)
        {
            final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
            final int margin = random.nextBoolean() ? StageCamera.MARGIN_ONE : StageCamera.MARGIN_TWO;
            camera.setFlight(random.nextInt(4) == 0);
            camera.setLeftLimit(random.nextInt(3) == 0 ? random.nextInt(WIDTH / 2) : 0);
            camera.start(random.nextInt(WIDTH + 200) - 100, random.nextInt(HEIGHT + 200) - 100);
            if (random.nextBoolean())
            {
                camera.startEarthquake();
            }
            final int x = random.nextInt(WIDTH);
            for (int j = random.nextInt(14); j >= 0; j--)
            {
                camera.step(x * ONE, random.nextInt(HEIGHT), false, random.nextInt(53), false);
            }
            camera.placeWindow(window, margin);
            area.sample(window, 1.0);
            final int windowLeft = (int) Math.round(Scale.toPixels(area.getLeft()));
            final int windowTop = HEIGHT - (int) Math.round(Scale.toPixels(area.getBottom() + area.getHeight()));
            assertEquals(StageCamera.WINDOW.width(), Math.round(Scale.toPixels(area.getWidth())));
            assertEquals(StageCamera.WINDOW.height(), Math.round(Scale.toPixels(area.getHeight())));
            for (final PlayerView view : views)
            {
                camera.place(view, margin);
                final String at = i + " " + view.getWidth() + " at " + camera.getScreenX() + ", " + camera.getScreenY();
                assertTrue(left(view) >= windowLeft, at);
                assertTrue(left(view) + view.getWidth() <= windowLeft + StageCamera.WINDOW.width(), at);
                assertTrue(top(view, HEIGHT) >= windowTop, at);
                assertTrue(top(view, HEIGHT) + view.getHeight() <= windowTop + StageCamera.WINDOW.height(), at);
            }
        }
    }

    /**
     * Test the window of a map narrower than the window from its margin (7-2, 432 columns): kept inside the map, the
     * views drawn inside it with the margin of the creation, 16 pixels.
     */
    @Test
    void testWindowOfANarrowMap()
    {
        final Camera window = window();
        final CameraView area = new CameraView();
        final PlayerView base = new PlayerView(0, ViewMode.BASE.size(1280, 720));
        for (int x = 0; x <= 432 - StageCamera.RIGHT; x++)
        {
            final StageCamera camera = new StageCamera(432, HEIGHT);
            camera.start(x, 0);
            camera.placeWindow(window, StageCamera.MARGIN_TWO);
            camera.place(base, StageCamera.MARGIN_TWO);
            area.sample(window, 1.0);
            final int windowLeft = (int) Math.round(Scale.toPixels(area.getLeft()));
            assertTrue(left(base) >= windowLeft - 16, "at " + x);
            assertTrue(left(base) + base.getWidth() <= windowLeft + StageCamera.WINDOW.width() + 16, "at " + x);
        }
    }

    /**
     * Test the forced scrolling by the edges of the view drawn (docs/remake/views.md, "Decisions", 2): the hero is held
     * {@value StageCamera#FORCED_LEFT} right of the left edge of the view, and as far from its right edge as
     * {@value StageCamera#FORCED_RIGHT} is from the right of the picture of the original; the view of the original keeps
     * 20 and 230 from {@code screenX}; at the left of the map the left edge is where the view stops.
     */
    @Test
    void testForcedByViewEdges()
    {
        final PlayerView original = new PlayerView(0, ViewMode.ORIGINAL.size(1280, 720));
        final PlayerView wide = new PlayerView(0, ViewMode.WIDE.size(1280, 720));
        final int shift = StageCamera.getShiftX(wide);
        final int ahead = wide.getWidth() - PlayerView.ORIGINAL_WIDTH - shift;
        assertEquals(78, shift);
        assertEquals(68, ahead);

        final StageCamera camera = new StageCamera(WIDTH, HEIGHT);
        camera.setForced(true, ONE);
        camera.start(500, 0);
        camera.place(original, StageCamera.MARGIN_ONE);
        int screen = camera.getScreenX();
        assertEquals(screen + 1 + StageCamera.FORCED_LEFT, step(camera, 0, 400), "the original unchanged");
        screen = camera.getScreenX();
        assertEquals(screen + 1 + StageCamera.FORCED_RIGHT, step(camera, WIDTH, 400), "the original unchanged");

        camera.place(wide, StageCamera.MARGIN_ONE);
        screen = camera.getScreenX();
        assertEquals(screen + 1 + StageCamera.FORCED_LEFT - shift, step(camera, 0, 400), "the left edge");
        screen = camera.getScreenX();
        assertEquals(screen + 1 + StageCamera.FORCED_RIGHT + ahead, step(camera, WIDTH, 400), "the right edge");

        camera.start(10, 0);
        camera.place(wide, StageCamera.MARGIN_ONE);
        assertEquals(StageCamera.MARGIN_ONE, left(wide));
        final int held = step(camera, 0, 400);
        assertEquals(left(wide) - StageCamera.MARGIN_ONE + StageCamera.FORCED_LEFT,
                     held,
                     "the left edge of the view stopped at the left of the map");
    }
}
