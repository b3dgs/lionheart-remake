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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordedCommand;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.Copper;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.StagePicture;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test of the switch of 5_1 to its airship 5_e at the boss point 7777, in place and without a load (game-loop.md,
 * "Boss sets": "the map and the objects of the airship are already there"; bosses.md, "Metal dragon and airship"): the
 * map and the placement of 5_e replace those of 5_1, the screen goes to {@code screenX mod 16 + 16}, the hero keeps his
 * place on the screen and his height, the cage is 16 to (224 - 3) x 16, the forced scrolling 0.5 pixel per step, the
 * centre of the hero goes from 144 to 176; a death restarts at the start of the airship (requirement B3).
 */
final class World5AirshipTest
{
    /** The airship, played in 5_1 from its boss point. */
    static final ResourceKey AIRSHIP = new ResourceKey("worlds/world-5/levels/5-e/stage.json");
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Most steps before the switch. */
    private static final int SWITCH_STEPS = 400;
    /** Most steps of a death and its restart. */
    private static final int DEATH = 400;
    /** Width of the map of the airship, pixels. */
    private static final int WIDTH = 224 * 16;
    /** Capacity of the commands of a frame. */
    private static final int CAPACITY = 8192;
    /** Steps of the airship watched for its hover. */
    private static final int HOVER_STEPS = 300;
    /** Height of the map of the airship, pixels. */
    private static final int HEIGHT = 103 * 16;

    /**
     * Create the play of the airship alone: 5_1 from its boss point.
     *
     * @return The play.
     */
    private static StagePlay create()
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             StageStart.of(AIRSHIP),
                             Actions.createPlayers(1),
                             PlayTouch.split(new ViewSize(320, 240), 1),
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
     * Run steps until the switch, keeping the place of the hero on the screen and his feet before it.
     *
     * @param play The play.
     * @param before The {@code heroX - screenX} and the feet in pixels of the step before the switch.
     * @return The screen x of the step before the switch.
     */
    private static int untilSwitch(StagePlay play, double[] before)
    {
        int screen = 0;
        int steps = 0;
        while (!play.getBossSwitch().isSwitched() && steps < SWITCH_STEPS)
        {
            screen = play.getCamera(0).getScreenX();
            before[0] = Scale.toPixels(play.getPlace(0).getX()) - screen;
            before[1] = feet(play);
            step(play, 1);
            steps++;
        }
        assertTrue(steps < SWITCH_STEPS, "switched at the boss point 7777");
        return screen;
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
     * Test the switch: the map, the placement, the screen, the hero, the shots and the centre of the hero of 5_e.
     */
    @Test
    void testSwitch()
    {
        try (StagePlay play = create())
        {
            assertEquals(0, play.getStage().getVersion());
            final double[] before = new double[2];
            final int screen = untilSwitch(play, before);
            final BossSwitch boss = play.getBossSwitch();
            assertTrue(boss.hasOwnMap());
            assertEquals(1, play.getStage().getVersion());
            assertEquals(WIDTH, play.getStage().getWidthPixels());
            assertEquals(HEIGHT, play.getStage().getHeightPixels());
            assertEquals(WIDTH, play.getCamera(0).getMapWidth());
            assertEquals(HEIGHT, play.getCamera(0).getMapHeight());
            final int now = play.getCamera(0).getScreenX();
            assertEquals(Math.floorMod(screen, 16) + 16, now, 1.0, "screen x mod 16 + 16, then 0.5 per step");
            final double heroX = Scale.toPixels(play.getPlace(0).getX()) - now;
            assertEquals(before[0], heroX, 4.0, "the hero keeps his place on the screen");
            assertEquals(before[1], feet(play), 5.0, "and his height over the bottom of the map");
            assertEquals(0x8000, ShotField.get(play.getActors()).getForceX(), "force of the guard of 5_e");
            assertTrue(ShotField.get(play.getActors()).isBoss());
            assertEquals(Copper.HERO_LINE, boss.getHeroLine(Copper.HERO_LINE));
            assertNotNull(play.getActors().getSpawn().find(61), "the helmsman, record 61 of 5_e");
            assertEquals(76, play.getActors().getSpawn().find(61).getType());
            assertEquals(StageCamera.RIDE_CENTER, play.getCamera(0).getHeroCenter(), 1.0, "from 144");
            step(play, 40);
            assertEquals(176, play.getCamera(0).getHeroCenter(), "to 176 by 1 per step");
        }
    }

    /**
     * Test the cage of the airship: {@code heroX} from 16 to (224 - 3) x 16.
     */
    @Test
    void testCage()
    {
        try (StagePlay play = create())
        {
            untilSwitch(play, new double[2]);
            final Transformable place = play.getPlace(0);
            place.setPosition(0.0, place.getY());
            step(play, 1);
            assertTrue(Scale.toPixels(play.getPlace(0).getX()) >= 16 + 16, "kept in the cage, then by the screen");
            assertEquals(16, play.getBossSwitch().getCageLeft());
            assertEquals(WIDTH - 3 * 16, play.getBossSwitch().getCageRight());
            place.setPosition(Scale.toMeters(WIDTH), place.getY());
            step(play, 1);
            assertTrue(Scale.toPixels(play.getPlace(0).getX()) <= WIDTH - 3 * 16 + 16);
        }
    }

    /**
     * Requirement B3: a death on the airship restarts at its start, in the map of the airship, not at its far end.
     */
    @Test
    void testRestart()
    {
        try (StagePlay play = create())
        {
            final double[] before = new double[2];
            untilSwitch(play, before);
            final double feet = feet(play);
            final Hero hero = play.getHeroes().get(play.getHero(0));
            play.getPlace(0).setPosition(Scale.toMeters(3000), play.getPlace(0).getY());
            hero.die(play.getPlace(0));
            int steps = 0;
            while (play.getRestarts(0) == 0 && steps < DEATH)
            {
                step(play, 1);
                steps++;
            }
            assertEquals(1, play.getRestarts(0));
            assertTrue(play.getBossSwitch().isSwitched());
            assertEquals(WIDTH, play.getStage().getWidthPixels(), "still the airship");
            assertEquals(9.0 * 16 + 16, Scale.toPixels(play.getPlace(0).getX()), 1.0, "its start");
            assertEquals(feet, feet(play), 1.0);
            assertEquals(0, play.getCamera(0).getScreenX());
            assertFalse(hero.isDying());
        }
    }

    /**
     * Test that the drawing follows the map of the airship from the step of the switch on.
     */
    @Test
    void testDrawing()
    {
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(RESOURCES, backend);
        final ViewSize size = new ViewSize(320, 240);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            new SheetGroup(cache),
                                            StageStart.of(AIRSHIP),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(size, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE));
             PlayDrawing drawing = new PlayDrawing(play, RESOURCES, cache, new SheetGroup(cache), backend, size.height()))
        {
            final CommandBuffer commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            assertEquals(560 * 16, drawing.getPicture(0).getCopper().getMapWidth());
            int steps = 0;
            while (!play.getBossSwitch().isSwitched() && steps < SWITCH_STEPS)
            {
                play.step(inputs);
                drawing.step();
                steps++;
            }
            drawing.render(commands, 0.0);
            assertEquals(WIDTH, drawing.getPicture(0).getCopper().getMapWidth());
        }
    }

    /**
     * Test the hover of the airship (camera-display.md, "What is shown"): nothing before the switch, then the tiles are
     * drawn 0 to 7 lines higher, a line per step at most; the hero on his mount stays at his place.
     */
    @Test
    void testHover()
    {
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(RESOURCES, backend);
        final ViewSize size = new ViewSize(320, 240);
        try (StagePlay play = new StagePlay(RESOURCES,
                                            new SheetGroup(cache),
                                            StageStart.of(AIRSHIP),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(size, 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE));
             PlayDrawing drawing = new PlayDrawing(play, RESOURCES, cache, new SheetGroup(cache), backend, size.height()))
        {
            final CommandBuffer commands = new CommandBuffer(size.width(), size.height(), CAPACITY);
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            int before = 0;
            int highest = 0;
            for (int step = 0; step < SWITCH_STEPS + HOVER_STEPS; step++)
            {
                play.step(inputs);
                drawing.step();
                commands.clear();
                drawing.render(commands, 1.0);
                backend.present(commands);
                final int lift = getLift(backend, play);
                if (play.getBossSwitch().isSwitched())
                {
                    assertTrue(play.getLook(0).carried);
                    assertTrue(lift >= 0 && Math.abs(lift - before) <= 1, "a line per step");
                    before = lift;
                    highest = Math.max(highest, lift);
                }
                else
                {
                    assertEquals(0, Math.max(0, lift), "the ride does not hover");
                }
            }
            assertTrue(highest >= 3 && highest <= 7, "highest " + highest);
        }
    }

    /**
     * Get the lines the tiles drawn are higher than their place: those of most squares of the layer.
     *
     * @param backend The recorded frame.
     * @param play The play.
     * @return The lines, -1 if no tile is drawn.
     */
    private static int getLift(RecordingBackend backend, StagePlay play)
    {
        final int top = play.getStage().getHeightPixels() - play.getView(0).getPixelTop(1.0);
        final int[] lifts = new int[16];
        int most = -1;
        for (final RecordedCommand command : backend.getLastFrame())
        {
            if (command.getLayer() == StagePicture.LAYER_TILES
                && command.getSourceWidth() == lifts.length
                && command.getSourceHeight() == lifts.length)
            {
                final int lift = Math.floorMod(-top - Math.round(command.getY()), lifts.length);
                lifts[lift]++;
                if (most < 0 || lifts[lift] > lifts[most])
                {
                    most = lift;
                }
            }
        }
        return most;
    }
}
