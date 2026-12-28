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
package com.b3dgs.lionheart.cinematic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.OriginalScreen;

/**
 * Test the scenes of the intro against the numbers of specs/cinematics.md 4 to 6.
 */
final class IntroScenesTest
{
    /**
     * Get the script of the scene shown at a frame.
     * 
     * @param player The player.
     * @param frame The frame.
     * @return The script.
     */
    private static Script at(CinematicPlayer player, int frame)
    {
        Intro.until(player, frame);
        return player.getScript();
    }

    /**
     * Test the script of the landscape: the texts and the title in their passes, pass t shown at frame 234 + t, the
     * scroll from pass 438 (specs/cinematics.md 4.1).
     */
    @Test
    void testLandscape()
    {
        final CinematicPlayer player = Intro.player(1L);
        final LandscapeScript landscape = (LandscapeScript) at(player, 284);
        assertEquals(0, landscape.getWord());
        Intro.until(player, 285);
        assertEquals(2, landscape.getWord());
        final List<Text> texts = player.getShot().getTexts();
        assertEquals(List.of("intro.thalion", "intro.presents"), texts.stream().map(Text::key).toList());
        assertEquals(48 + 50, texts.get(0).x());
        assertEquals(8 + 23, texts.get(0).y());
        assertEquals(0xFFFFFF, texts.get(0).color());
        Intro.until(player, 234 + 333);
        assertEquals(-3, landscape.getWord());
        Intro.until(player, 234 + 437);
        assertEquals(0, player.getShot().getDraws().get(0).sx());
        Intro.until(player, 234 + 440);
        assertEquals(2, player.getShot().getDraws().get(0).sx());
        assertEquals("title", player.getShot().getDraws().get(1).name());
        final Draw object = player.getShot().getDraws().get(2);
        assertEquals(20 - 3, object.x(), "the objects move from the pass of the first move of the landscape (B18)");
        assertEquals(144 - 33, object.y());
        assertEquals(Draw.PLANE_5, object.plane());
        Intro.until(player, 234 + 1630);
        assertEquals(0, landscape.getWord());
        assertTrue(player.getShot().getTexts().isEmpty());
        assertEquals(82, player.getShot().getSplit());
    }

    /**
     * Test that the landscape and the objects in front of it start in the same pass, and that the gate ends at the
     * place of the next scene (bug B18 of docs/requirements.md).
     */
    @Test
    void testLandscapeScrollStart()
    {
        final CinematicPlayer player = Intro.player(1L);
        for (int pass = 436; pass < 446; pass++)
        {
            Intro.until(player, 234 + pass);
            final int moved = Math.max(0, pass - 437);
            final List<Draw> draws = player.getShot().getDraws();
            assertEquals((moved + 1) / 2, draws.get(0).sx(), "pass " + pass);
            assertEquals(20 - moved, draws.get(2).x(), "pass " + pass);
        }
        for (int frame = 2470; frame <= 2472; frame++)
        {
            Intro.until(player, frame);
            final Draw gate = player.getShot().getDraws().getLast();
            assertEquals("foreground-5", gate.name());
            assertEquals(frame < 2471 ? 49 : 48, gate.x(), "frame " + frame);
        }
    }

    /**
     * Test the name of the game design: its last letter chosen by a random number, one chance in four.
     */
    @Test
    void testRandomName()
    {
        int other = 0;
        for (long seed = 0; seed < 400; seed++)
        {
            final CinematicPlayer player = Intro.player(seed);
            player.step(false);
            if (((LandscapeScript) player.getScript()).isOther())
            {
                other++;
            }
        }
        assertTrue(other > 60 && other < 140, String.valueOf(other));
    }

    /**
     * Test the gate: closed 61 frames, then pictures 0 to 4 for 6 frames and picture 5, its right half mirrored
     * (specs/cinematics.md 4.2, 8.1).
     */
    @Test
    void testGate()
    {
        final CinematicPlayer player = Intro.player(1L);
        at(player, 2532);
        assertEquals("foreground-5", player.getShot().getDraws().get(0).name());
        at(player, 2533);
        assertEquals(0, player.getShot().getDraws().get(0).frame());
        assertTrue(player.getShot().getDraws().get(1).mirror());
        assertEquals(160, player.getShot().getDraws().get(1).x());
        at(player, 2563);
        assertEquals(5, player.getShot().getDraws().get(0).frame());
    }

    /**
     * Test the camera entering the gate: the four pieces at their place and size, 6 lines more per pass up to the last
     * pass of the original (specs/cinematics.md 4.3, 8.2).
     */
    @Test
    void testZoom()
    {
        final CinematicPlayer player = Intro.player(1L);
        final ZoomScript zoom = (ZoomScript) at(player, 2595);
        assertEquals(144, zoom.getHeight());
        final List<Draw> pieces = player.getShot().getDraws();
        assertEquals(48, pieces.get(0).x());
        assertEquals(48, pieces.get(0).width());
        assertEquals(224, pieces.get(1).x());
        assertTrue(pieces.get(1).mirror());
        assertEquals(95, pieces.get(2).x());
        assertEquals(12, pieces.get(2).height());
        assertEquals(160, pieces.get(3).x());
        at(player, 2600);
        assertEquals(150, zoom.getHeight());
        at(player, 2698);
        assertEquals(144 + 26 * 6, zoom.getHeight());
    }

    /**
     * Test that the gate is drawn until it has left the view (owner, 2026-12-27: its rendering was cut before the full
     * entrance), in every width: its jambs go outward at each frame after the passes of the original, are out of the
     * frame before the corridor, and the corridor starts at its frame.
     * 
     * @param width The width of the frame.
     */
    @ParameterizedTest
    @ValueSource(ints = {320, 384, 426})
    void testZoomLeavesView(int width)
    {
        final int margin = (width - 320) / 2;
        final CinematicPlayer player = new CinematicPlayer(Intro.FILE,
                                                           Intro.PICTURES,
                                                           1L,
                                                           Set.of(),
                                                           Credits.NONE,
                                                           CinematicOptions.of(false, width));
        at(player, 2698);
        int left = player.getShot().getDraws().get(0).x() + player.getShot().getDraws().get(0).width();
        int right = player.getShot().getDraws().get(1).x();
        assertTrue(left > -margin && right < 320 + margin);
        for (int frame = 2699; frame < 2712; frame++)
        {
            at(player, frame);
            final List<Draw> pieces = player.getShot().getDraws();
            assertEquals("gate", pieces.get(0).name());
            assertTrue(pieces.get(0).x() + pieces.get(0).width() < left, "Frame " + frame);
            assertTrue(pieces.get(1).x() > right, "Frame " + frame);
            left = pieces.get(0).x() + pieces.get(0).width();
            right = pieces.get(1).x();
        }
        assertTrue(left <= -margin && right >= 320 + margin);
        at(player, 2712);
        assertEquals("corridor", player.getScene().name());
    }

    /**
     * Test the corridor: an object at its projected place and size (specs/cinematics.md 4.4).
     */
    @Test
    void testCorridor()
    {
        final CinematicPlayer player = Intro.player(1L);
        final CorridorScript corridor = (CorridorScript) at(player, 2712);
        assertEquals(640 + 64, corridor.getCamera());
        final Draw first = player.getShot().getDraws().get(0);
        final int d = 7500 - 704 + 256;
        final int height = 248 * 256 / d;
        assertEquals(height, first.height());
        assertEquals(72 - 50 * 256 / d - height, first.y());
        assertEquals(160 + -100 * 256 / d - height * 80 / 62 / 2, first.x());
        at(player, 2714);
        assertEquals(4, corridor.getPass());
    }

    /**
     * Test the hero seen from the back: 74 passes, at their positions of specs/cinematics.md 4.5.
     */
    @Test
    void testBack()
    {
        final CinematicPlayer player = Intro.player(1L);
        final WalkScript walk = (WalkScript) at(player, 3527);
        assertEquals(2, walk.getPass());
        assertEquals(239, walk.getX());
        assertEquals(143, walk.getY());
        at(player, 3525 + 59);
        assertEquals(182, walk.getX());
        assertEquals(29, walk.getY());
        at(player, 3525 + 74);
        assertEquals(173, walk.getX());
        assertEquals(15, walk.getY());
        at(player, 3700);
        assertEquals(74, walk.getPass());
        assertEquals("corridor-6", player.getShot().getDraws().get(3).name());
    }

    /**
     * Test the close-ups of the equipment, each over those before (specs/cinematics.md 4.6).
     */
    @Test
    void testEquipment()
    {
        final CinematicPlayer player = Intro.player(1L);
        at(player, 3910);
        assertEquals("dressing", lastPicture(player));
        at(player, 3911);
        assertEquals("equipment", lastPicture(player));
        at(player, 4124);
        final Draw last = player.getShot().getDraws().get(player.getShot().getDraws().size() - 1);
        assertEquals(8, last.frame());
        assertEquals(112, last.x());
        assertEquals(30, last.y());
    }

    /**
     * Get the name of the picture drawn last.
     * 
     * @param player The player.
     * @return The name.
     */
    private static String lastPicture(CinematicPlayer player)
    {
        final List<Draw> draws = player.getShot().getDraws();
        return draws.get(draws.size() - 1).name();
    }

    /**
     * Test the walk in the castle: the states and the pictures of the hero, the pairs of the dragon and the view
     * (specs/cinematics.md 5).
     */
    @Test
    void testCastle()
    {
        final CinematicPlayer player = Intro.player(1L);
        final CastleScript castle = (CastleScript) at(player, 4984 + 1);
        assertEquals(165, castle.getWalkPasses());
        assertEquals(1, castle.getPass());
        assertEquals(26 + 1, castle.getHeroX());
        assertArrayEquals(new int[2], castle.getDragon());
        at(player, 4984 + 46);
        assertArrayEquals(new int[]
        {
            1, 1
        }, castle.getDragon());
        at(player, 4984 + 166);
        assertTrue(castle.getPicture() == 10 || castle.getPicture() == 11, () -> String.valueOf(castle.getPicture()));
        at(player, 4984 + 130);
        at(player, 4984 + 220);
        assertArrayEquals(new int[]
        {
            7, 15
        }, castle.getDragon());
        at(player, 4984 + 221);
        assertArrayEquals(new int[]
        {
            7, 14
        }, castle.getDragon());
        assertEquals(80, castle.getView());
        at(player, 4984 + 247);
        assertEquals(castle.getHeroX(), (416 + 165 * 20) / 16);
        at(player, 4984 + 248);
        assertTrue(castle.getPicture() == 14 || castle.getPicture() == 15, () -> String.valueOf(castle.getPicture()));
        assertEquals(castle.getHeroX(), (416 + 165 * 20 - 48) / 16);
        at(player, 4984 + 400);
        assertEquals(23, castle.getPicture());
        assertEquals(347, castle.getPass());
    }

    /**
     * Test the take-off: the rows read every 5 passes, the speeds of the table of specs/cinematics.md 5, the end mark
     * at pass 205.
     */
    @Test
    void testFlight()
    {
        final CinematicPlayer player = Intro.player(1L);
        final FlightScript flight = (FlightScript) at(player, 5341);
        assertEquals(0, flight.getPicture());
        assertEquals(174, flight.getX());
        assertEquals(10, flight.getY());
        at(player, 5350);
        assertEquals(1, flight.getPicture());
        at(player, 5344 + 31);
        assertEquals(6, flight.getPicture());
        assertEquals(174, flight.getX());
        at(player, 5344 + 205);
        assertEquals(16, flight.getPicture());
        at(player, 5344 + 206);
        assertEquals(-1, flight.getPicture());
        assertEquals(1, player.getShot().getDraws().size());
    }

    /**
     * Test the pages of the third part: the pictures stay, the text is that of the page, colour 1 (specs/cinematics.md
     * 6).
     */
    @Test
    void testPages()
    {
        final CinematicPlayer player = Intro.player(1L);
        final PagesScript pages = (PagesScript) at(player, 5885);
        assertEquals(0, pages.getPage());
        at(player, 6679);
        assertEquals(1, pages.getPage());
        at(player, 9198);
        assertEquals(3, pages.getPage());
        final Shot shot = player.getShot();
        assertEquals(4, shot.getDraws().size());
        assertEquals("story.intro.4", shot.getTexts().get(0).key());
        assertEquals(160, shot.getTexts().get(0).y());
        assertEquals(Palettes.toRgb(Intro.palette("story")[1]), shot.getTexts().get(0).color());
        assertFalse(player.isFinished());
    }

    /**
     * Test the place of the pages in the frame of 240 lines (owner, 2026-12-21: the top lines of the pictures were
     * missing): the screen of 256 lines of the original starts on the first line of the frame, so the first picture, at
     * y 0, is whole, and the last line of each text, 12 rows apart, ends in the frame in every language.
     */
    @Test
    void testPagesInFrame()
    {
        final CinematicPlayer player = Intro.player(1L);
        at(player, 5885);
        final int origin = player.getShot().getTop() - OriginalScreen.FRAME_TOP;
        assertEquals(0, origin);
        final int[] tops =
        {
            100, 120, 140, 160
        };
        for (final String language : Strings.LANGUAGES)
        {
            final StringTable strings = Strings.load(Intro.RESOURCES, language);
            for (int page = 0; page < tops.length; page++)
            {
                final int rows = strings.get("story.intro." + (page + 1)).split("\n").length;
                final int bottom = origin + tops[page] + rows * 12;
                assertTrue(bottom <= CinematicDrawing.HEIGHT, () -> language + " " + bottom);
            }
        }
    }
}
