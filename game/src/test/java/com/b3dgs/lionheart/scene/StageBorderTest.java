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

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the borders of all the stages: the hero who walks or jumps against the first or the last column
 * stays in the map (requirements section 7, "Collision from the tile", first line), whether the cells of the column are
 * walls or not.
 */
final class StageBorderTest
{
    /** The folder of the resources. */
    private static final Path FOLDER = Path.of("src", "main", "resources");
    /** The folder of the stages with a level of their own, the one of the slopes for the tests of the hero left out. */
    private static final String LEVELS = "levels";
    /** The stage of the slopes. */
    private static final String SLOPES = "worlds/test/";
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Steps before the hero moves. */
    private static final int LAND = 20;
    /** Steps of the way to the border and against it. */
    private static final int WALK = 250;
    /** Period of the jumps, steps. */
    private static final int JUMP = 50;
    /** Steps of a jump with the button held. */
    private static final int JUMP_HELD = 10;
    /** Columns from the border to the place he starts from. */
    private static final double AWAY = 4.5;
    /** Rows searched for a ground. */
    private static final int ROWS = 400;
    /** Middle of the hero stopped by a side: the column of the border and the half of his body, m. */
    private static final double BORDER = 1.25;
    /** Tolerance, m. */
    private static final double EPSILON = 1.0E-6;

    /**
     * Get all the stages, both sides, on foot and by jumps.
     *
     * @return The stage file, the way and whether he jumps.
     * @throws IOException If the folder cannot be read.
     */
    static List<Arguments> stages() throws IOException
    {
        final List<Arguments> all = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(FOLDER.resolve("worlds")))
        {
            paths.filter(path -> path.endsWith("stage.json") && path.toString().contains(LEVELS))
                 .map(path -> FOLDER.relativize(path).toString().replace('\\', '/'))
                 .filter(file -> !file.startsWith(SLOPES))
                 .sorted()
                 .forEach(file ->
                 {
                     all.add(Arguments.of(file, Integer.valueOf(-1), Boolean.FALSE));
                     all.add(Arguments.of(file, Integer.valueOf(-1), Boolean.TRUE));
                     all.add(Arguments.of(file, Integer.valueOf(1), Boolean.FALSE));
                     all.add(Arguments.of(file, Integer.valueOf(1), Boolean.TRUE));
                 });
        }
        return all;
    }

    /**
     * Test the way against a border, from the highest ground near it: the hero is never past it.
     *
     * @param stage The stage file.
     * @param way The side: -1 for the left, 1 for the right.
     * @param jumps {@code true} to jump on the way.
     */
    @ParameterizedTest
    @MethodSource("stages")
    void testBorder(String stage, int way, boolean jumps)
    {
        try (StagePlay play = new StagePlay(RESOURCES,
                                            new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                                            StageStart.of(new ResourceKey(stage)),
                                            Actions.createPlayers(1),
                                            PlayTouch.split(new ViewSize(320, 240), 1),
                                            Strings.load(RESOURCES, Strings.REFERENCE)))
        {
            final double width = Scale.toMeters(play.getStage().getWidthPixels());
            final double x = way < 0 ? AWAY : width - AWAY;
            final ActorGround ground = play.getActors().getGround();
            if (!ground.find(x, Scale.toMeters(play.getStage().getHeightPixels()) - 1.0, ROWS))
            {
                return;
            }
            play.place(0, x, ground.getHeight());
            final ActionFrame input = new ActionFrame(Actions.LIST);
            final List<ActionFrame> inputs = List.of(input);
            for (int i = 0; i < LAND; i++)
            {
                play.step(inputs);
            }
            for (int i = 0; i < WALK && play.getRestarts(0) == 0 && !hero(play).isDying(); i++)
            {
                input.clear();
                input.setDigital(way < 0 ? Actions.LEFT : Actions.RIGHT, true, i == 0, false);
                final int held = i % JUMP;
                input.setDigital(Actions.JUMP, jumps && held < JUMP_HELD, jumps && held == 0, held == JUMP_HELD);
                play.step(inputs);
                final double middle = play.getPlace(0).getX();
                final double limit = Scale.toMeters(play.getStage().getWidthPixels()) - BORDER;
                assertTrue(middle > BORDER - EPSILON && middle < limit + EPSILON, () -> "out of the map at " + middle);
            }
        }
    }

    /**
     * Get the hero.
     *
     * @param play The play.
     * @return The hero.
     */
    private static Hero hero(StagePlay play)
    {
        return play.getHeroes().get(play.getHero(0));
    }
}
