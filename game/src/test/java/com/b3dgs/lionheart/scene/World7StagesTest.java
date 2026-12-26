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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.device.DeviceRegistry;
import com.b3dgs.lionheart.actor.stream.StreamRegistry;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the stage 7-1 and its rising water (docs/reference/formats/copper.md, "Water";
 * docs/reference/specs/camera-display.md, "Level, each step"; objects-castle-flight.md, "62 WaterSpeed" to "64
 * SuperFish"; game-loop.md, "Start and restart", points 7 and 8): its actors with their type files, the line that rises
 * by 50 x 536 / 65536 pixel per step from {@code mapH x 16 - 48}, a marker that raises it, a hero drowned by it, the
 * restart that sets it back with every record.
 */
final class World7StagesTest
{
    /** The stage file of 7-1. */
    private static final ResourceKey STAGE = new ResourceKey("worlds/world-7/levels/7-1/stage.json");
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Height of the map of 7-1: 160 rows. */
    private static final int MAP_HEIGHT = 2560;
    /** Rest line at each start. */
    private static final int REST = MAP_HEIGHT - 48;
    /** Speed of the rise at each start. */
    private static final int CLIMB = 50;
    /** The marker of record 24: x 496, y 864, p -80. */
    private static final int MARKER_Y = 864;
    /** The left of the marker of record 24, meters. */
    private static final double MARKER_X = 31.0;
    /** Effect of the drowning (hero.md, "4. Water and lava"). */
    private static final int SOUND_WATER = 13;

    /**
     * Create the play of 7-1.
     *
     * @param levels The version of the levels.
     * @return The play.
     */
    private static StagePlay play(String levels)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(STAGE, levels, 1.0, LevelProgress.NO_ORDER, false),
                             Actions.createPlayers(1),
                             PlayTouch.split(SIZE, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Run steps without input.
     *
     * @param play The play.
     * @param count The steps.
     */
    private static void step(StagePlay play, int count)
    {
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        for (int i = 0; i < count; i++)
        {
            play.step(inputs);
        }
    }

    /**
     * Test a difficulty of 7-1 (normal for beginner and normal, hard for hard and lionhard): every actor of its set has
     * its type file and its behaviour, its 36 markers, 7 stone heads, 3 leapers and 4 generators; its water of the
     * theme rises from the start; the hero plays 200 steps without ending it.
     *
     * @param levels The version of the levels.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "normal", "hard"
    })
    void testStage(String levels)
    {
        try (StagePlay play = play(levels))
        {
            assertEquals(levels, play.getStage().getDifficulty().levels());
            assertEquals(play.getStage().getFile().actors().size(), play.getActors().getSet().getEnemies().size());
            for (final ActorKind kind : play.getActors().getSet().getEnemies().values())
            {
                assertNotNull(kind.getFactory().create(), kind::toString);
            }
            final Map<Integer, Integer> counts = new HashMap<>();
            for (final Placed placed : PlacementFile.load(RESOURCES, play.getStage().getPlacement()).records())
            {
                counts.merge(Integer.valueOf(placed.getType()), Integer.valueOf(1), Integer::sum);
            }
            assertEquals(Integer.valueOf(36), counts.get(Integer.valueOf(StreamRegistry.STREAM_MARKER)));
            assertEquals(Integer.valueOf(7), counts.get(Integer.valueOf(StreamRegistry.SPITTING_HEAD)));
            assertEquals(Integer.valueOf(3), counts.get(Integer.valueOf(StreamRegistry.LEAPER)));
            assertEquals(Integer.valueOf(4), counts.get(Integer.valueOf(DeviceRegistry.GENERATOR)));
            assertEquals(CLIMB, play.getStage().getParts().water().climb());
            final WaterLine water = WaterLine.get(play.getActors());
            assertEquals(MAP_HEIGHT, play.getStage().getHeightPixels());
            assertTrue(water.isRising());
            assertEquals(REST, water.getRest());
            step(play, 200);
            assertFalse(play.isEnded());
            assertTrue(water.getRest() < REST);
        }
    }

    /**
     * Test the line after N steps from the start: {@code waterLine} lowered by 50 x 536 in 16.16 at each step, the line
     * of the wave given to the heroes and the actors.
     */
    @Test
    void testRise()
    {
        try (StagePlay play = play(StageStart.NORMAL))
        {
            final WaterLine water = WaterLine.get(play.getActors());
            final int steps = 100;
            step(play, steps);
            assertEquals((REST << WaterLine.FRACTION) - steps * CLIMB * WaterLine.CLIMB_BY_SPEED, water.getRestFixed());
            assertEquals(REST - 41, water.getRest(), "0.409 pixel per step");
            assertEquals(Scale.toMetersY(water.getRealLine(), MAP_HEIGHT), water.getLine(), 1.0E-9);
            assertEquals(steps * WaterLine.WAVE_SPEED % WaterLine.SINE_ENTRIES, water.getCounter());
        }
    }

    /**
     * Test a marker of the stream in the play: the hero at the height of the marker of record 24 (p -80) makes the
     * rest line jump up to its y + 80 once it is created in the view, then the water rises from there.
     */
    @Test
    void testMarker()
    {
        try (StagePlay play = play(StageStart.NORMAL))
        {
            final WaterLine water = WaterLine.get(play.getActors());
            step(play, 1);
            play.place(0, MARKER_X + 1.0, Scale.toMetersY(MARKER_Y - 8, MAP_HEIGHT));
            // The records inside the view are created at a start only: the actors start again around the hero
            play.getActors().getSpawn().restart(true);
            int steps = 0;
            while (water.getRest() > MARKER_Y + 80 && steps < 5)
            {
                step(play, 1);
                steps++;
            }
            assertTrue(water.getRest() <= MARKER_Y + 80, () -> "jumped: " + water.getRest());
            assertTrue(water.getRest() >= MARKER_Y + 80 - 1, () -> "jumped: " + water.getRest());
            assertEquals(CLIMB, water.getClimb());
        }
    }

    /**
     * Test a hero drowned by the rising water: standing at the start, his feet about 130 pixels over the bottom of the
     * map, the line passes 64 pixels over them after 357 steps; the effect 13, a death, and the restart sets the line back to its rest line
     * and its speed to 50.
     */
    @Test
    void testDrowned()
    {
        try (StagePlay play = play(StageStart.NORMAL))
        {
            final WaterLine water = WaterLine.get(play.getActors());
            final Hero hero = play.getHeroes().get(play.getHero(0));
            int steps = 0;
            boolean heard = false;
            while (!hero.isEaten() && steps < 1000)
            {
                step(play, 1);
                heard |= play.getLog().isHeard(SOUND_WATER);
                steps++;
            }
            assertTrue(hero.isEaten(), "drowned");
            assertTrue(heard, "the effect 13");
            final double feet = play.getPlace(0).getY() - play.getPlace(0).getHeight() / 2.0;
            assertTrue(feet <= water.getLine() - Scale.toMeters(64.0) + 1.0E-9, "64 pixels under the line");
            final int risen = steps;
            assertTrue(risen > 300, () -> "the water rose to him: " + risen);
            int more = 0;
            while (play.getRestarts(0) == 0 && more < 1000)
            {
                step(play, 1);
                more++;
            }
            assertEquals(1, play.getRestarts(0));
            assertEquals(REST, water.getRest(), "back at its rest line");
            assertEquals(CLIMB, water.getClimb());
            assertFalse(hero.isEaten());
        }
    }
}
