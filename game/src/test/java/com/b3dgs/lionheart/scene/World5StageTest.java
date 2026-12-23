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

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The ride of 5_1 played headless (docs/reference/specs/hero.md, "Ride, world 5"; camera-display.md, "Camera,
 * horizontal", A; game-loop.md, "Load of a stage" and "Start and restart"; requirement B4).
 */
final class World5StageTest
{
    /** The stage of the ride. */
    private static final ResourceKey RIDE = new ResourceKey("worlds/world-5/levels/5-1/stage.json");
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the frame. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps for the hero to land on the mount and the forced speed to be reached. */
    private static final int LAND = 60;
    /** Most steps of a death and its restart. */
    private static final int DEATH = 400;
    /** Precision, pixels. */
    private static final double PIXEL = 1.0E-6;

    /**
     * Create the play of the ride.
     * 
     * @return The play.
     */
    private static StagePlay create()
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(RIDE, StageStart.NORMAL, 1.0, LevelProgress.NO_ORDER, false),
                             Actions.createPlayers(1),
                             PlayTouch.split(SIZE, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Run steps without action.
     * 
     * @param play The play.
     * @param steps The steps.
     */
    private static void step(StagePlay play, int steps)
    {
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        for (int i = 0; i < steps; i++)
        {
            play.step(inputs);
        }
    }

    /**
     * Get the feet of the hero, pixels from the bottom of the map.
     * 
     * @param play The play.
     * @return The feet.
     */
    private static double feet(StagePlay play)
    {
        return Scale.toPixels(play.getPlace(0).getY() - play.getPlace(0).getHeight() / 2.0);
    }

    /**
     * The hero lands on the mount, 80 pixels over the bottom of the map, and the forced scrolling carries him and the
     * camera by 3 pixels per step; the wanted {@code heroY - screenY} is 144.
     */
    @Test
    void testRide()
    {
        try (StagePlay play = create())
        {
            step(play, LAND);
            final Hero hero = play.getHeroes().get(play.getHero(0));
            assertTrue(hero.isRiding());
            assertEquals(Scale.toPixels(Heroes.RIDE_GROUND), feet(play), PIXEL);
            final StageCamera camera = play.getCamera(0);
            assertTrue(camera.isForced());
            assertEquals(StageCamera.RIDE_CENTER, camera.getHeroCenter());
            final int screen = camera.getScreenX();
            final double x = Scale.toPixels(play.getPlace(0).getX());
            step(play, 10);
            assertEquals(screen + 30, camera.getScreenX());
            assertEquals(x + 30.0, Scale.toPixels(play.getPlace(0).getX()), 1.0);
        }
    }

    /**
     * A death on the ride restarts it with the forced scrolling (game-loop.md, "Start and restart", point 3).
     */
    @Test
    void testRestart()
    {
        try (StagePlay play = create())
        {
            step(play, LAND);
            final Hero hero = play.getHeroes().get(play.getHero(0));
            hero.die(play.getPlace(0));
            int steps = 0;
            while (hero.isDying() && steps < DEATH)
            {
                step(play, 1);
                steps++;
            }
            assertFalse(hero.isDying());
            step(play, LAND);
            assertTrue(play.getCamera(0).isForced());
            assertTrue(hero.isRiding());
        }
    }

    /**
     * Requirement B4: a continue on the ride shows the same part of the map as its start, the ground of the ride in
     * view (the original set a map of 20 rows over the 103 of the ride).
     */
    @Test
    void testContinue()
    {
        try (StagePlay play = create())
        {
            step(play, LAND);
            final int startY = play.getCamera(0).getScreenY();
            final int startX = play.getCamera(0).getScreenX();
            play.getSimulation().getStock(0).setLives(-1);
            final Hero hero = play.getHeroes().get(play.getHero(0));
            hero.die(play.getPlace(0));
            int steps = 0;
            while (!play.isGameOver() && steps < DEATH)
            {
                step(play, 1);
                steps++;
            }
            assertTrue(play.isGameOver());
            play.getSimulation().getStock(0).setLives(2);
            play.continueGame();
            step(play, LAND);
            assertEquals(startY, play.getCamera(0).getScreenY());
            assertEquals(startX, play.getCamera(0).getScreenX());
            assertTrue(hero.isRiding());
        }
    }
}
