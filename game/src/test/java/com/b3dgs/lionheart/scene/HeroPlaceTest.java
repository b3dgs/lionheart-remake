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

import java.util.ArrayList;
import java.util.List;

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
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the place of a hero at a start and at a checkpoint (docs/reference/specs/game-loop.md, "Start and restart",
 * point 10, and "Start position and checkpoints"): {@code heroY} is {@code y + 2} of the record, then the ground found
 * {@code heroX + 8} down over 21 rows, so the hero stands at once and never starts by falling.
 */
final class HeroPlaceTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);

    /**
     * Create a play.
     * 
     * @param stage The stage folder, such as {@code world-1/levels/1-1}.
     * @param levels The version of the levels.
     * @param checkpoint The order of the farthest checkpoint, {@link LevelProgress#NO_ORDER} for the start.
     * @return The play.
     */
    private static StagePlay play(String stage, String levels, int checkpoint)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(new ResourceKey("worlds/" + stage + "/stage.json"),
                                            levels,
                                            1.0,
                                            checkpoint,
                                            false),
                             Actions.createPlayers(1),
                             PlayTouch.split(SIZE, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Test the line drawn: on an object the next whole line upwards, as the object is drawn, else the nearest one.
     */
    @Test
    void testDrawnLine()
    {
        for (final double part : new double[] {0.0, 0.125, 0.375, 0.5, 0.875})
        {
            final double middle = Scale.toMeters(100.0 + part) + 1.5;
            assertEquals(Math.round(100.0 + part), HeroPlace.getDrawnLine(middle, 3.0, false));
            assertEquals(part > 0.0 ? 101 : 100, HeroPlace.getDrawnLine(middle, 3.0, true));
        }
    }

    /**
     * Get the line of the feet of the hero.
     * 
     * @param play The play.
     * @return The line, pixels from the top of the map.
     */
    private static double getLine(StagePlay play)
    {
        return play.getStage().getHeightPixels()
               - Scale.toPixels(play.getPlace(0).getY() - play.getPlace(0).getHeight() / 2.0);
    }

    /**
     * Test the start of each stage, normal and hard: the line of the ground under the entry, which the hero keeps
     * without input (no fall). 1_1 hard: {@code y + 2} is 1090, the ground is the top of its row, 1088 ("heroY can also
     * go up"). 1_2: {@code y + 2} is 610, under the end of the slope of row 37: the search starts at row 38 and finds
     * the flat ground of row 42, 672. 7_2 starts from the screen 0, 0 ({@code heroY} 152) on the ground 296 pixels
     * lower. 5_1 stands on {@code fakeGround} of the ride, 80 pixels over the bottom of its map of 320. The flight (6_1)
     * keeps the feet of its entry, where its dragon is created.
     * 
     * @param stage The stage folder.
     * @param levels The version of the levels.
     * @param line The line of the feet, pixels from the top of the map.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "world-1/levels/1-1, normal, 1088", "world-1/levels/1-1, hard, 1088", "world-1/levels/1-2, normal, 672",
        "world-1/levels/1-3, normal, 1184", "world-2/levels/2-1, normal, 256", "world-2/levels/2-2, hard, 272",
        "world-3/levels/3-3, normal, 608", "world-4/levels/4-1, normal, 752", "world-5/levels/5-1, normal, 240",
        "world-6/levels/6-1, normal, 152", "world-7/levels/7-1, normal, 2464", "world-7/levels/7-2, normal, 448",
        "world-8/levels/8-1, normal, 880"
    })
    void testStart(String stage, String levels, int line)
    {
        try (StagePlay play = play(stage, levels, LevelProgress.NO_ORDER))
        {
            assertEquals(line, getLine(play), 1.0E-9);
            final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
            for (int i = 0; i < 20; i++)
            {
                play.step(inputs);
            }
            if (!stage.startsWith("world-6"))
            {
                assertEquals(line, getLine(play), 1.0E-9);
                assertFalse(play.getHeroes().get(play.getHero(0)).isInAir());
            }
        }
    }

    /**
     * Test the checkpoints of 1_1: each record is 64 pixels over the ground, so the hero stands 62 pixels under
     * {@code y + 2}; the record 76 (x 1264, y 912) puts {@code heroX} at 1258 and finds, at the column of 1266, the flat
     * ground {@code 0x20} of row 61, line 976.
     */
    @Test
    void testCheckpoints()
    {
        final int[] lines = {976, 1088, 1008, 1008, 976, 1088, 736};
        for (int order = 0; order < lines.length; order++)
        {
            try (StagePlay play = play("world-1/levels/1-1", StageStart.NORMAL, order))
            {
                final double restart = play.getStage().getHeightPixels()
                                       - Scale.toPixels(play.getProgress().getRestartY());
                assertEquals(lines[order] - 62.0, restart, 1.0E-9);
                assertEquals(lines[order], getLine(play), 1.0E-9, "order " + order);
            }
        }
        try (StagePlay play = play("world-1/levels/1-1", StageStart.NORMAL, 0))
        {
            assertEquals(1274.0, Scale.toPixels(play.getPlace(0).getX()), 1.0E-9);
        }
    }
}
