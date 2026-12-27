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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.StagePicture;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the slide of the colours after a passage without interruption and to the other theme of a part of a stage
 * (requirement T4, docs/remake/themes.md, "Slide between two themes"), on pictures: at the start those of the theme
 * left, in the middle the mean, at the end those of the next theme.
 */
final class ThemeSlideTest
{
    /** Steps of a slide. */
    private static final int STEPS = 100;
    /** Most steps to the seam. */
    private static final int ROUTE = 900;
    /** Most steps of a death and its restart. */
    private static final int DEATH = 1000;
    /** Largest difference of a component by the rounding of the mixes and of the half opacity of the water. */
    private static final int ROUNDING = 2;
    /** Precision of a part. */
    private static final double EPSILON = 1.0E-9;
    /** The other theme of a part of the first stage, where the hero of the route walks. */
    private static final String CHANGE = """
              },
              "themeChange": {"theme": "%s", "from": 10, "to": 20}
            }""";

    /** The kind of the ambience of 1-1. */
    private static final String LEAVES = "\"kind\": \"leaves\"";
    /** A kind with something in any picture: no tree is near the seam, so no leaf either. */
    private static final String SNOW = "\"kind\": \"snow\"";

    /**
     * Get the picture of the stage played.
     * 
     * @param test The play.
     * @return The picture.
     */
    private static StagePicture picture(PassagePlay test)
    {
        return test.getScene().getStage().getDrawing().getPicture(0);
    }

    /**
     * Draw the pictures of a passage.
     * 
     * @param size The size of the view.
     * @param resources The resources, with the themes of both stages.
     * @return The pictures at the seam, half a slide after it and a slide after it.
     */
    private static List<PixelBuffer> drawPassage(ViewSize size, Resources resources)
    {
        try (PassagePlay test = new PassagePlay(size, resources))
        {
            test.cross(ROUTE);
            assertTrue(test.isCrossed());
            assertEquals(1.0, picture(test).getChange());
            final PixelBuffer start = test.draw(1.0);
            for (int i = 0; i < STEPS / 2; i++)
            {
                test.step();
            }
            assertEquals(0.5, picture(test).getChange(), EPSILON);
            final PixelBuffer middle = test.draw(1.0);
            for (int i = 0; i < STEPS / 2; i++)
            {
                test.step();
            }
            assertEquals(0.0, picture(test).getChange());
            return List.of(start, middle, test.draw(1.0));
        }
    }

    /**
     * Check a picture against the mean of two others.
     * 
     * @param first The first one.
     * @param second The second one.
     * @param actual The picture.
     */
    private static void assertMean(PixelBuffer first, PixelBuffer second, PixelBuffer actual)
    {
        int moved = 0;
        for (int i = 0; i < actual.getWidth() * actual.getHeight(); i++)
        {
            final int x = i % actual.getWidth();
            final int y = i / actual.getWidth();
            for (int shift = 0; shift <= 16; shift += 8)
            {
                final int from = first.getPixel(x, y) >> shift & 0xFF;
                final int to = second.getPixel(x, y) >> shift & 0xFF;
                final int component = actual.getPixel(x, y) >> shift & 0xFF;
                assertEquals((from + to) / 2.0, component, ROUNDING, () -> x + " " + y);
                moved += from == to ? 0 : 1;
            }
        }
        final int count = moved;
        assertTrue(count > actual.getWidth() * actual.getHeight(), () -> count + " components");
    }

    /**
     * Test the slide after the passage, in the widest view and in the base one: the picture of the seam is the one of
     * two stages of the first theme, the one after a slide that of two stages of the second theme, the one in the
     * middle their mean, pixel by pixel. The leaves of the first theme are left out: they fade over the mean.
     */
    @Test
    void testPassage()
    {
        for (final ViewSize size : List.of(PassagePlay.WIDE, new ViewSize(320, 240)))
        {
            final List<PixelBuffer> slide = drawPassage(size, new ChangedFiles().withoutLeaves().toResources());
            final List<PixelBuffer> before = drawPassage(size,
                                                         new ChangedFiles().withoutLeaves()
                                                                           .with(ChangedFiles.MEET_2,
                                                                                 ChangedFiles.DUSK,
                                                                                 ChangedFiles.SWAMP)
                                                                           .toResources());
            final List<PixelBuffer> after = drawPassage(size,
                                                        new ChangedFiles().with(ChangedFiles.MEET_1,
                                                                                ChangedFiles.SWAMP,
                                                                                ChangedFiles.DUSK)
                                                                          .toResources());
            assertArrayEquals(before.get(0).copyPixels(), slide.get(0).copyPixels());
            assertMean(before.get(1), after.get(1), slide.get(1));
            assertArrayEquals(after.get(2).copyPixels(), slide.get(2).copyPixels());
        }
    }

    /**
     * Test the ambience in a passage: at the seam to a theme without one, the picture is the one of two stages of the
     * first theme, whose ambience goes on without a jump, and nothing of it is left after the slide. It snows in place
     * of the leaves, which come from the trees only: none is near the seam.
     */
    @Test
    void testAmbience()
    {
        final List<PixelBuffer> slide = drawPassage(PassagePlay.WIDE,
                                                    new ChangedFiles().with(new ResourceKey(ChangedFiles.SWAMP), LEAVES, SNOW)
                                                                      .toResources());
        final List<PixelBuffer> same = drawPassage(PassagePlay.WIDE,
                                                   new ChangedFiles().with(new ResourceKey(ChangedFiles.SWAMP), LEAVES, SNOW)
                                                                     .with(ChangedFiles.MEET_2,
                                                                           ChangedFiles.DUSK,
                                                                           ChangedFiles.SWAMP)
                                                                     .toResources());
        final List<PixelBuffer> dry = drawPassage(PassagePlay.WIDE, new ChangedFiles().withoutLeaves().toResources());
        assertArrayEquals(same.get(0).copyPixels(), slide.get(0).copyPixels());
        assertFalse(Arrays.equals(dry.get(0).copyPixels(), slide.get(0).copyPixels()), "snow at the seam");
        assertArrayEquals(dry.get(2).copyPixels(), slide.get(2).copyPixels());
    }

    /**
     * Test a slide to a theme with another light and snow: what the stage left gave to the renderer is held until the
     * end, then released one handle a step, and the snow is given one piece a step; the picture after it is that of two stages of the second theme but the
     * snow, which came later.
     */
    @Test
    void testPictures()
    {
        final Resources cold = new ChangedFiles().with(ChangedFiles.MEET_2, ChangedFiles.DUSK, ChangedFiles.COLD)
                                                 .toResources();
        try (PassagePlay test = new PassagePlay(PassagePlay.WIDE, cold))
        {
            final int first = test.getTextures().getAlive();
            test.cross(ROUTE);
            final int alive = test.getTextures().getAlive();
            int given = 0;
            int released = 0;
            for (int i = 0; i < STEPS; i++)
            {
                test.step();
                test.draw(0.5);
                assertTrue(test.getTextures().getGiven() <= 1);
                assertTrue(test.getTextures().getReleased() <= 1);
                given += test.getTextures().getGiven();
                released += test.getTextures().getReleased();
            }
            assertEquals(0.0, picture(test).getChange());
            assertEquals(4, given, "the snow, one piece a step: its picture, its index map, a field by depth");
            assertEquals(alive + given - released, test.getTextures().getAlive());
            assertTrue(test.getTextures().getAlive() > first, "the pictures of the first theme are still there");
            boolean more = true;
            for (int i = 0; i < STEPS && more; i++)
            {
                test.step();
                more = test.getTextures().getReleased() == 1;
            }
            assertFalse(more, "everything is released");
        }
    }

    /**
     * Test a play left in the middle of a slide: nothing stays with the renderer.
     */
    @Test
    void testClosed()
    {
        final Resources cold = new ChangedFiles().with(ChangedFiles.MEET_2, ChangedFiles.DUSK, ChangedFiles.COLD)
                                                 .toResources();
        final int[] left = new int[2];
        for (int i = 0; i < left.length; i++)
        {
            final PassagePlay test = new PassagePlay(PassagePlay.WIDE, cold);
            test.cross(i * ROUTE);
            for (int j = 0; j < STEPS / 2; j++)
            {
                test.step();
            }
            assertEquals(i * 0.5, picture(test).getChange(), EPSILON);
            test.close();
            left[i] = test.getTextures().getAlive();
        }
        assertEquals(left[0], left[1]);
    }

    /**
     * Test a restart in the middle of a slide: its colours are at once those of the second stage.
     */
    @Test
    void testRestart()
    {
        try (PassagePlay test = new PassagePlay(PassagePlay.WIDE))
        {
            final StagePlay play = test.getPlay();
            test.cross(ROUTE);
            final Hero hero = play.getHeroes().get(play.getHero(0));
            assertTrue(hero.die(play.getPlace(0)));
            double part = 0.0;
            for (int i = 0; i < DEATH && play.getRestarts(0) == 0; i++)
            {
                part = picture(test).getChange();
                test.step();
            }
            assertEquals(1, play.getRestarts(0));
            assertTrue(part > 0.0, "the slide was not ended");
            assertEquals(0.0, picture(test).getChange());
            test.hold(Actions.RIGHT, false);
            test.step();
            assertEquals(0.0, picture(test).getChange());
        }
    }

    /**
     * Test the other theme of a part of a stage: the colours go to it from the step where the hero enters the part, one
     * step by step, and go back once he left it. The play itself does not change.
     */
    @Test
    void testPart()
    {
        final Resources changed = new ChangedFiles().with(ChangedFiles.MEET_1,
                                                          "  }\n}",
                                                          CHANGE.formatted(ChangedFiles.COLD))
                                                    .toResources();
        try (PassagePlay test = new PassagePlay(PassagePlay.WIDE, changed);
             PassagePlay plain = new PassagePlay(PassagePlay.WIDE))
        {
            int count = 0;
            int most = 0;
            assertArrayEquals(plain.draw(1.0).copyPixels(), test.draw(1.0).copyPixels());
            for (int i = 0; i < 350; i++)
            {
                test.step();
                plain.step();
                final double x = test.getPlay().getPlace(0).getX();
                assertEquals(plain.getPlay().getPlace(0).getX(), x);
                count = Math.clamp(count + (x >= 10.0 && x < 20.0 ? 1 : -1), 0, STEPS);
                most = Math.max(most, count);
                assertEquals(count / 100.0, picture(test).getChange(), EPSILON);
            }
            assertTrue(most > STEPS / 2);
            assertEquals(0, count);
            for (int i = 0; i < 500; i++)
            {
                test.step();
                plain.step();
            }
            assertEquals(2, test.getScene().getLoads(), "a stage with another theme in a part ends as any other");
            assertEquals(1, plain.getScene().getLoads());
        }
    }

    /**
     * Test the other theme after a restart: the colours are at once those of the place of the hero, back at the start
     * of the stage.
     */
    @Test
    void testPartRestart()
    {
        final Resources changed = new ChangedFiles().with(ChangedFiles.MEET_1,
                                                          "  }\n}",
                                                          CHANGE.formatted(ChangedFiles.DUSK))
                                                    .toResources();
        try (PassagePlay test = new PassagePlay(PassagePlay.WIDE, changed))
        {
            final StagePlay play = test.getPlay();
            while (picture(test).getChange() < 0.3)
            {
                test.step();
            }
            assertTrue(play.getHeroes().get(play.getHero(0)).die(play.getPlace(0)));
            test.hold(Actions.RIGHT, false);
            double part = 0.0;
            for (int i = 0; i < DEATH && play.getRestarts(0) == 0; i++)
            {
                part = picture(test).getChange();
                test.step();
            }
            assertEquals(1, play.getRestarts(0));
            assertTrue(part > 0.3, "the colours of the place of the death");
            assertEquals(0.0, picture(test).getChange());
        }
    }

    /**
     * Test the stage {@code dusk} on the route of its playtest: from 40 cells on, its colours go to those of the dawn in
     * a whole slide, before its exit.
     */
    @Test
    void testDusk()
    {
        try (PassagePlay test = PassagePlay.enter(new ViewSize(320, 240), "dusk"))
        {
            assertEquals("dusk", test.getScene().getRun().getStage().id());
            final int limit = 700;
            while (picture(test).getChange() < 1.0 && test.getStep() < limit)
            {
                assertTrue(picture(test).getChange() == 0.0 || test.getPlay().getPlace(0).getX() >= 40.0);
                test.step();
            }
            assertEquals(1.0, picture(test).getChange());
            assertEquals(0, test.getPlay().getRestarts(0));
            assertEquals("dusk", test.getScene().getRun().getStage().id());
        }
    }
}
