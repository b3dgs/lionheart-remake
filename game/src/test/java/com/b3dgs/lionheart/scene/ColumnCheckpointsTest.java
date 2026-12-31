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
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.level.LevelArea;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.HeroLook;
import com.b3dgs.lionheart.actor.HeroSight;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.stage.StageProgress;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test how the progress of a stage counts its checkpoints ({@link StageProgress}): in the flight by the column of the
 * hero at any height, elsewhere by his body (docs/reference/specs/objects-common.md, "Type 12: revive point",
 * "Conditions", 1).
 */
final class ColumnCheckpointsTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Height of the feet of the hero over the area of a checkpoint, m. */
    private static final double ABOVE = 3.0;
    /** One pixel, m. */
    private static final double PIXEL = Scale.toMeters(1);
    /** Checkpoints of 6-1. */
    private static final int FLIGHT_COUNT = 15;

    /**
     * Create the play of a stage.
     * 
     * @param stage The stage file.
     * @return The play.
     */
    private static StagePlay play(String stage)
    {
        return new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             new StageStart(new ResourceKey(stage),
                                            StageStart.NORMAL,
                                            1.0,
                                            LevelProgress.NO_ORDER,
                                            false),
                             Actions.createPlayers(1),
                             PlayTouch.split(SIZE, 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
    }

    /**
     * Get the checkpoints of the level played.
     * 
     * @param play The play.
     * @return The checkpoints, by order.
     */
    private static List<LevelCheckpoint> checkpoints(StagePlay play)
    {
        final List<LevelCheckpoint> checkpoints = new ArrayList<>();
        for (final LevelLayer layer : play.getStage().getLevel().layers())
        {
            if (layer instanceof final ObjectLayer objects)
            {
                checkpoints.addAll(objects.checkpoints());
            }
        }
        checkpoints.sort(Comparator.comparingInt(LevelCheckpoint::order));
        return checkpoints;
    }

    /**
     * Put the hero at a place and update the progress of the play.
     * 
     * @param play The play.
     * @param x The x of the hero, m.
     * @param feet The feet of the hero, m.
     * @return The order of the farthest checkpoint.
     */
    private static int update(StagePlay play, double x, double feet)
    {
        play.getPlace(0).setPosition(x, feet);
        play.getProgress().update(Scale.STEP_SECONDS);
        return play.getProgress().getOrder();
    }

    /**
     * Test the flight of 6-1: the hero over each checkpoint, above its area, counts it from the column of its object, the
     * left of the area, not a pixel before; its restart is the one of the checkpoint, and he may go back.
     */
    @Test
    void testFlight()
    {
        try (StagePlay play = play("worlds/world-6/levels/6-1/stage.json"))
        {
            final List<LevelCheckpoint> checkpoints = checkpoints(play);
            assertEquals(FLIGHT_COUNT, checkpoints.size());
            int before = LevelProgress.NO_ORDER;
            for (final LevelCheckpoint checkpoint : checkpoints)
            {
                final LevelArea area = checkpoint.area();
                final double x = area.x();
                final double feet = area.y() + area.height() + ABOVE;
                assertEquals(before, update(play, x - PIXEL, feet), checkpoint.name());
                assertEquals(before, update(play, x - PIXEL, area.y()), checkpoint.name());
                assertEquals(checkpoint.order(), update(play, x, feet), checkpoint.name());
                assertEquals(checkpoint.restartX(), play.getProgress().getRestartX());
                before = checkpoint.order();
            }
            assertEquals(before, update(play, checkpoints.get(0).area().x(), 0.0), "the farthest counts");
        }
    }

    /**
     * Test that a dying hero over a checkpoint of the flight leaves its object alone, as the progress does.
     */
    @Test
    void testDying()
    {
        try (StagePlay play = play("worlds/world-6/levels/6-1/stage.json"))
        {
            final HeroLook look = HeroSight.get(play.getActors()).getLook();
            assertTrue(look.isReaching(play.getHero(0)));
            play.getFights().kill(0);
            assertFalse(look.isReaching(play.getHero(0)));
        }
    }

    /**
     * Test a stage on foot, 1-1: above the area of a checkpoint the hero counts none, in it he does.
     */
    @Test
    void testFoot()
    {
        try (StagePlay play = play("worlds/world-1/levels/1-1/stage.json"))
        {
            for (final LevelCheckpoint checkpoint : checkpoints(play))
            {
                final LevelArea area = checkpoint.area();
                final double x = area.x() + area.width() / 2.0;
                final int before = play.getProgress().getOrder();
                assertEquals(before, update(play, x, area.y() + area.height() + ABOVE), checkpoint.name());
                assertEquals(Math.max(before, checkpoint.order()), update(play, x, area.y()), checkpoint.name());
            }
        }
    }
}
