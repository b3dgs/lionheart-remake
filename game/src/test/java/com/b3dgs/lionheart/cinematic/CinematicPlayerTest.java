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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.view.ScreenFade;

/**
 * Test the player of the intro: the scenes in order on their steps, the fades of the palette, the skip by one press
 * (requirement S3, specs/cinematics.md 1.1, 4.8, 12).
 */
final class CinematicPlayerTest
{
    /**
     * Get the 16 first colours of the screen.
     * 
     * @param player The player.
     * @param count The colours.
     * @return The colours.
     */
    private static int[] colors(CinematicPlayer player, int count)
    {
        return Arrays.copyOf(player.getColors().get(), count);
    }

    /**
     * Test the whole intro without a press: every scene in order, each started on its step, the end on its step.
     */
    @Test
    void testWhole()
    {
        final CinematicPlayer player = Intro.player(1L);
        final Timeline timeline = player.getTimeline();
        final List<String> names = new ArrayList<>();
        final List<Integer> starts = new ArrayList<>();
        while (!player.isFinished())
        {
            player.step(false);
            final SceneData scene = player.getScene();
            if (scene != null && (names.isEmpty() || !names.get(names.size() - 1).equals(scene.name())))
            {
                names.add(scene.name());
                starts.add(Integer.valueOf(player.getStep()));
            }
            player.getShot();
        }
        assertEquals(timeline.getEntries().stream().map(entry -> entry.scene().name()).toList(), names);
        assertEquals(timeline.getEntries().stream().map(entry -> Integer.valueOf(entry.start())).toList(), starts);
        assertEquals(timeline.getEnd(), player.getStep());
        assertFalse(player.isSkipped());
        assertEquals(ScreenFade.State.BLACK, player.getScreen().getState());
    }

    /**
     * Test the fade in of the landscape: 16 turns of 4 frames from 171, the landscape needs 14 steps: final colours
     * from 223 (specs/cinematics.md 4.1).
     */
    @Test
    void testLandscapeFadesIn()
    {
        final CinematicPlayer player = Intro.player(1L);
        Intro.until(player, 170);
        assertArrayEquals(new int[16], colors(player, 16));
        Intro.until(player, 171);
        assertNotEquals(0, player.getColors().get(1));
        Intro.until(player, 222);
        assertNotEquals(Arrays.toString(Intro.palette("landscape")), Arrays.toString(colors(player, 16)));
        Intro.until(player, 223);
        assertArrayEquals(Intro.palette("landscape"), colors(player, 16));
        assertArrayEquals(Intro.palette("gate"), Arrays.copyOfRange(player.getColors().get(), 16, 32));
    }

    /**
     * Test a press during the setup and the roar, where the button is not tested: the intro goes on.
     */
    @Test
    void testPressNotTested()
    {
        final CinematicPlayer player = Intro.player(1L);
        player.step(true);
        Intro.until(player, 232);
        player.step(true);
        assertFalse(player.isSkipped());
        Intro.until(player, 4300);
        player.step(true);
        assertFalse(player.isSkipped());
        Intro.until(player, 4400);
        player.step(true);
        assertFalse(player.isSkipped());
    }

    /**
     * Test a press in the scroll of the first part: 15 steps of 2 frames to black, then the end (specs/cinematics.md
     * 4.8), with the parts after it skipped. The black over the frame rises, the colours stay.
     */
    @Test
    void testSkipFirstPart()
    {
        final CinematicPlayer player = Intro.player(1L);
        Intro.until(player, 1000);
        player.step(true);
        assertTrue(player.isSkipped());
        final int pressed = player.getStep();
        while (!player.isFinished())
        {
            player.step(true);
        }
        assertEquals(pressed + 15 * 2 + 1, player.getStep());
        assertEquals(ScreenFade.State.BLACK, player.getScreen().getState());
        assertNotEquals(0, player.getColors().get(1));
    }

    /**
     * Test a press while a text of the scroll is shown (owner, 2026-12-21): the text and the sky go to black with the
     * rest, under the black over the whole frame, whose level rises at the first frame of each step of 2 frames, from
     * the second frame after the press (specs/cinematics.md 4.8); the text and the colours stay as they are under it.
     */
    @Test
    void testSkipFadesTexts()
    {
        final CinematicPlayer player = Intro.player(1L);
        Intro.until(player, 300);
        final Text shown = player.getShot().getTexts().get(0);
        assertTrue(shown.alpha() > 0.0F);
        assertEquals(0.0, player.getScreen().getOpacity(), 0.0);
        player.step(true);
        assertTrue(player.isSkipped());
        for (int time = 1; time <= 15 * 2; time++)
        {
            player.step(false);
            final Shot shot = player.getShot();
            assertEquals(time / 2 / 15.0, player.getScreen().getOpacity(), 1E-9, () -> String.valueOf(shot.getStep()));
            assertFalse(shot.getTexts().isEmpty());
        }
        assertEquals(ScreenFade.State.BLACK, player.getScreen().getState());
        player.step(false);
        assertTrue(player.isFinished());
    }

    /**
     * Test the fades of the screen of the timeline: the castle fades in from black in 13 levels of 3 frames from
     * 4897, its colours set at once; the flight fades out in 13 levels of 3 frames from 5649.
     */
    @Test
    void testScreenFades()
    {
        final CinematicPlayer player = Intro.player(1L);
        Intro.until(player, 4600);
        assertEquals(ScreenFade.State.BLACK, player.getScreen().getState());
        Intro.until(player, 4897);
        assertEquals(1.0 - 1.0 / 13, player.getScreen().getOpacity(), 1E-9);
        assertArrayEquals(Arrays.copyOf(Intro.palette("castle"), 16), colors(player, 16));
        Intro.until(player, 4897 + 6 * 3);
        assertEquals(1.0 - 7.0 / 13, player.getScreen().getOpacity(), 1E-9);
        Intro.until(player, 4897 + 12 * 3);
        assertEquals(ScreenFade.State.SHOWN, player.getScreen().getState());
        Intro.until(player, 5648);
        assertEquals(0.0, player.getScreen().getOpacity(), 0.0);
        Intro.until(player, 5649);
        assertEquals(1.0 / 13, player.getScreen().getOpacity(), 1E-9);
        Intro.until(player, 5649 + 12 * 3);
        assertEquals(ScreenFade.State.BLACK, player.getScreen().getState());
    }

    /**
     * Test a press in the walk of the second part and in a page of the third: 13 steps of 3 frames to black.
     */
    @Test
    void testSkipLaterParts()
    {
        for (final int frame : new int[]
        {
            5000, 7000
        })
        {
            final CinematicPlayer player = Intro.player(1L);
            Intro.until(player, frame);
            player.step(true);
            assertTrue(player.isSkipped(), () -> String.valueOf(frame));
            final int pressed = player.getStep();
            while (!player.isFinished())
            {
                player.step(false);
            }
            assertEquals(pressed + 13 * 3 + 1, player.getStep());
            assertEquals(ScreenFade.State.BLACK, player.getScreen().getState());
        }
    }

    /**
     * Test the corridor: black at first, its colours lit by 15 steps at the passes of specs/cinematics.md 4.4, then
     * faded out before the equipment, which fades in to its colours in 12 steps (4.6).
     */
    @Test
    void testCorridorAndEquipmentColors()
    {
        final CinematicPlayer player = Intro.player(1L);
        Intro.until(player, 2712);
        final CorridorScript corridor = (CorridorScript) player.getScript();
        assertEquals(3, corridor.getPass());
        assertNotEquals(0, player.getColors().get(1));
        Intro.until(player, 3000);
        assertArrayEquals(Intro.palette("corridor-0"), colors(player, 16));
        Intro.until(player, 3426);
        assertEquals(190, corridor.getPass());
        assertEquals(640 + 32 * 189, corridor.getCamera());
        Intro.until(player, 3781);
        assertArrayEquals(new int[16], colors(player, 16));
        Intro.until(player, 3804);
        assertArrayEquals(Intro.palette("dressing"), player.getColors().get());
    }

    /**
     * Test the lightning of the roar: the four white flashes, colours 1 to 31, then the colours of the lightning
     * (specs/cinematics.md 4.7).
     */
    @Test
    void testFlashes()
    {
        final CinematicPlayer player = Intro.player(1L);
        Intro.until(player, 4412);
        final int[] white = player.getColors().get();
        assertEquals(0, white[0]);
        assertEquals(0xFFF, white[1]);
        assertEquals(0xFFF, white[31]);
        Intro.until(player, 4414);
        assertArrayEquals(Intro.FILE.getPalette("lightning"), player.getColors().get());
        Intro.until(player, 4535);
        assertEquals(ScreenFade.State.DOWN, player.getScreen().getState());
        Intro.until(player, 4536);
        assertEquals(ScreenFade.State.BLACK, player.getScreen().getState());
    }
}
