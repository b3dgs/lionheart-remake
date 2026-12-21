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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.ecs.TraitStorage;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.render.Viewport;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.core.Scale;

/**
 * Test {@link PlayerView}: a camera per view, and the place of the hero in each view (requirement V3).
 */
final class PlayerViewTest
{
    /** Precision of a place in pixels. */
    private static final double PRECISION = 1.0E-9;
    /** {@code heroCenter} of the ride (camera-display.md, "State"). */
    private static final int RIDE = 144;
    /** Final {@code heroCenter} of the stages of the first boss and of the ship (camera-display.md). */
    private static final int BOSS = 176;

    /**
     * Assert the place of the hero in a view: the same proportions as in the original.
     * 
     * @param frame The frame of the view.
     */
    private static void assertAnchor(ViewSize frame)
    {
        final PlayerView view = new PlayerView(0, frame);

        assertEquals(PlayerView.HERO_X / (double) PlayerView.ORIGINAL_WIDTH,
                     view.getAnchorX() / frame.width(),
                     PRECISION);
        for (final int center : new int[]
        {
            PlayerView.HERO_Y, RIDE, BOSS
        })
        {
            assertEquals(center / (double) PlayerView.ORIGINAL_HEIGHT,
                         view.getAnchorY(center) / frame.height(),
                         PRECISION);
        }
    }

    /**
     * Test the place of the hero in the original view: 150 across, 152 down when a stage is loaded.
     */
    @Test
    void testOriginal()
    {
        final PlayerView view = new PlayerView(0, ViewMode.ORIGINAL.size(1920, 1080));

        assertEquals(150.0, view.getAnchorX(), PRECISION);
        assertEquals(152.0, view.getAnchorY(PlayerView.HERO_Y), PRECISION);
        assertEquals(PlayerView.ORIGINAL_WIDTH, view.getWidth());
        assertEquals(PlayerView.ORIGINAL_HEIGHT, view.getHeight());
    }

    /**
     * Test the place of the hero in the taller and wider views: 150 of 280 across, the feet at the same proportion of
     * the height.
     */
    @Test
    void testProportions()
    {
        final PlayerView base = new PlayerView(0, ViewMode.BASE.size(1920, 1080));
        assertEquals(150.0 * 320.0 / 280.0, base.getAnchorX(), PRECISION);
        assertEquals(152.0 * 240.0 / 208.0, base.getAnchorY(PlayerView.HERO_Y), PRECISION);

        for (final ViewMode mode : ViewMode.values())
        {
            assertAnchor(mode.size(1920, 1080));
            assertAnchor(mode.size(1280, 800));
            assertAnchor(mode.size(1080, 2400));
        }
    }

    /**
     * Test the camera of a view: one meter is 16 pixels, an object is drawn between its last two steps, y upwards.
     */
    @Test
    void testCamera()
    {
        final ViewSize frame = new ViewSize(320, 240);
        final PlayerView view = new PlayerView(1, frame);
        final World world = new World();
        final TraitStorage<Transformable> transformables = world.register(Transformable.TYPE);
        final long id = world.create();
        final Transformable object = transformables.add(id);
        object.setPosition(1.0, 2.0);
        object.setPreviousPosition(0.0, 2.0);
        world.flush();

        assertEquals(1, view.getPlayer());
        assertSame(view.getCamera(), view.getView().getCamera());
        assertEquals(Scale.PIXELS_PER_METER, view.getCamera().getPixelsPerMeter(), PRECISION);
        assertEquals(160.0 + 8.0, view.getScreenX(object, 0.5), PRECISION);
        assertEquals(120.0 - 32.0, view.getScreenY(object, 0.5), PRECISION);
        assertEquals(120.0 - 32.0, view.getScreenY(2.0, 0.5), PRECISION, "a line of the level, as an object on it");
    }

    /**
     * Test the whole column and line of a view between two steps: a sprite at a whole place of the level, rounded, is
     * drawn where its tiles are, whatever the part of the step (the tiles were one column off for a part of 0.5 to 1
     * of the fraction of the camera).
     */
    @Test
    void testPixelEdges()
    {
        final PlayerView view = new PlayerView(0, new ViewSize(426, 240));
        final World world = new World();
        final TraitStorage<Transformable> transformables = world.register(Transformable.TYPE);
        final long id = world.create();
        final Transformable object = transformables.add(id);
        final double x = Scale.toMeters(1000.0);
        final double y = Scale.toMeters(300.0);
        object.setPosition(x, y);
        object.setPreviousPosition(x, y);
        world.flush();
        view.getCamera().setPosition(Scale.toMeters(990.0), Scale.toMeters(310.0));
        view.getCamera().capture();
        view.getCamera().setPosition(Scale.toMeters(993.0), Scale.toMeters(305.0));
        for (int i = 0; i <= 20; i++)
        {
            final double alpha = i / 20.0;
            assertEquals(1000L - view.getPixelLeft(alpha), Math.round(view.getScreenX(object, alpha)), "alpha " + alpha);
            assertEquals(view.getPixelTop(alpha) - 300L, Math.round(view.getScreenY(object, alpha)), "alpha " + alpha);
        }
        assertEquals(993 - 213, view.getPixelLeft(1.0));
        assertEquals(305 + 120, view.getPixelTop(1.0));
    }

    /**
     * Test an object at rest with a fraction while the camera moves (owner's playtest, 2026-12-20: "pixel shift when
     * drawing the world objects while the hero moves"): it is drawn at the whole part of its place, as the original
     * does with {@code geg_x} (objects.md, "Object: one slot"), on the same tiles at every part of the step.
     */
    @Test
    void testFractionAtRest()
    {
        final PlayerView view = new PlayerView(0, new ViewSize(426, 240));
        final World world = new World();
        final TraitStorage<Transformable> transformables = world.register(Transformable.TYPE);
        final long id = world.create();
        final Transformable object = transformables.add(id);
        final double x = Scale.toMeters(1000.5);
        final double y = Scale.toMeters(300.25);
        object.setPosition(x, y);
        object.setPreviousPosition(x, y);
        world.flush();
        view.getCamera().setPosition(Scale.toMeters(990.0), Scale.toMeters(310.0));
        view.getCamera().capture();
        view.getCamera().setPosition(Scale.toMeters(993.0), Scale.toMeters(305.0));
        for (int i = 0; i <= 20; i++)
        {
            final double alpha = i / 20.0;
            assertEquals(1000L - view.getPixelLeft(alpha), Math.round(view.getScreenX(object, alpha)), "alpha " + alpha);
            assertEquals(view.getPixelTop(alpha) - 301L, Math.round(view.getScreenY(object, alpha)), "alpha " + alpha);
        }
    }

    /**
     * Test the whole column and line of a place: without the fraction, y downwards as the original, and a place a
     * little under a whole pixel after its conversion from meters is on it.
     */
    @Test
    void testWhole()
    {
        assertEquals(12.0, PlayerView.getColumn(12.75), PRECISION);
        assertEquals(12.0, PlayerView.getColumn(12.0), PRECISION);
        assertEquals(13.0, PlayerView.getColumn(12.999_999_9), PRECISION);
        assertEquals(-13.0, PlayerView.getColumn(-12.5), PRECISION);
        assertEquals(13.0, PlayerView.getLine(12.25), PRECISION, "the line y downwards rounded down is above");
        assertEquals(12.0, PlayerView.getLine(12.0), PRECISION);
        assertEquals(12.0, PlayerView.getLine(12.000_000_1), PRECISION);
    }

    /**
     * Test a view on a part of the frame: the right half of a split screen.
     */
    @Test
    void testViewport()
    {
        final Viewport right = new Viewport(213, 0, 213, 240);
        final PlayerView view = new PlayerView(1, right);

        assertEquals(213, view.getWidth());
        assertEquals(240, view.getHeight());
        assertEquals(right, view.getView().getViewport());
        assertEquals(Scale.PIXELS_PER_METER, view.getCamera().getPixelsPerMeter(), PRECISION);
    }

    /**
     * Test the guard columns of a view: the picture is drawn in the viewport widened by them, the camera and the width
     * of the view unchanged (lionengine ADR-0452).
     */
    @Test
    void testGuard()
    {
        final Viewport right = new Viewport(213, 0, 213, 240);
        final PlayerView view = new PlayerView(1, right);
        assertSame(right, view.getDrawnViewport());
        assertEquals(213, view.getDrawnWidth());

        view.setGuard(0, 6);
        assertEquals(0, view.getGuardLeft());
        assertEquals(6, view.getGuardRight());
        assertEquals(new Viewport(213, 0, 219, 240), view.getDrawnViewport());
        assertSame(view.getDrawnViewport(), view.getDrawnViewport());
        assertEquals(219, view.getDrawnWidth());
        assertEquals(213, view.getWidth());
        assertEquals(213, view.getCamera().getFrameWidth());

        view.setGuard(6, 6);
        assertEquals(new Viewport(207, 0, 225, 240), view.getDrawnViewport());
        view.getView().setViewport(new Viewport(19, 0, 213, 240));
        assertEquals(new Viewport(13, 0, 225, 240), view.getDrawnViewport());
        assertThrows(IllegalArgumentException.class, () -> view.setGuard(-1, 0));
    }
}
