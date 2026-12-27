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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionheart.core.OriginalRandom;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.OriginalScreen;

/**
 * Test the scenes of the extro (specs/cinematics.md 2.2, 7, 9 to 11, requirement S3).
 */
final class ExtroScenesTest
{
    /** Most steps between the start of a scene and its point of the music. */
    private static final int MUSIC_TOLERANCE = 2;
    /** Most frames between a point of the music at the tick rate of the original and its frame in the recording. */
    private static final int RECORDING_TOLERANCE = 5;

    /**
     * Get the step of a tick of the music of the remake: its decoder plays the ticks at the rate of the original,
     * 709,379 / 14,321 Hz (specs/audio.md "Timer"); the music of the extro starts at step 0.
     * 
     * @param tick The tick.
     * @return The step.
     */
    private static int step(int tick)
    {
        return (int) Math.round(tick * 50.0 * 14_321.0 / 709_379.0);
    }

    /**
     * Get the frame of the recording of a tick of the music, at the tick rate of the original (709,379 / 14,321 Hz,
     * specs/audio.md "Tick rate").
     * 
     * @param tick The tick.
     * @return The frame.
     */
    private static int recording(int tick)
    {
        return (int) Math.round(tick * 50.0 * 14_321.0 / 709_379.0);
    }

    /**
     * Get the names of the scenes of an ending.
     * 
     * @param flag The flag of the ending.
     * @return The names, in order.
     */
    private static List<String> scenes(String flag)
    {
        final List<String> names = new ArrayList<>();
        for (final Timeline.Entry entry : new Timeline(Extro.FILE, Set.of(flag)).getEntries())
        {
            names.add(entry.scene().name());
        }
        return names;
    }

    /**
     * Get an entry of an ending by name.
     * 
     * @param flag The flag of the ending.
     * @param name The name of the scene.
     * @return The entry.
     */
    private static Timeline.Entry entry(String flag, String name)
    {
        return new Timeline(Extro.FILE, Set.of(flag)).getEntries()
                                                      .stream()
                                                      .filter(entry -> entry.scene().name().equals(name))
                                                      .findFirst()
                                                      .orElseThrow();
    }

    /**
     * Test the scenes of both endings: the amulet chooses them (2.2 item 5, 11.2, 11.3).
     */
    @Test
    void testEndings()
    {
        assertEquals(List.of("fortress", "plain", "story", "hall", "credits"), scenes(Extro.NO_AMULET));
        assertEquals(List.of("fortress", "plain", "story", "hall-amulet", "amulet", "credits-amulet"),
                     scenes(Extro.AMULET));

        final CinematicPlayer without = Extro.player(false);
        Extro.until(without, 4400);
        assertTrue(without.getShot().getDraws().stream().noneMatch(draw -> "glow".equals(draw.name())));
        final CinematicPlayer with = Extro.player(true);
        Extro.until(with, 4400);
        assertTrue(with.getShot().getDraws().stream().anyMatch(draw -> "glow".equals(draw.name())));
    }

    /**
     * Test the songs: song 1 with the amulet, song 2 without, when the text of the hall ends (11.2, 11.3).
     */
    @Test
    void testSongs()
    {
        for (final boolean amulet : new boolean[]
        {
            true, false
        })
        {
            final CinematicPlayer player = Extro.player(amulet);
            int song = CinematicFile.NONE;
            int at = 0;
            while (song == CinematicFile.NONE && player.getStep() < 6000)
            {
                player.step(false);
                song = player.takeSong();
                at = player.getStep();
            }
            assertEquals(amulet ? 1 : 2, song);
            assertEquals(step(5105), at);
        }
    }

    /**
     * Test the start of each scene against the music within 2 steps (section 7).
     */
    @Test
    void testMusicPoints()
    {
        final String[][] scenes =
        {
            {
                Extro.NO_AMULET, "plain", "1150", "35"
            },
            {
                Extro.AMULET, "story", "2050", "12"
            },
            {
                Extro.NO_AMULET, "credits", "5105", "0"
            },
            {
                Extro.AMULET, "amulet", "5105", "0"
            },
            {
                Extro.AMULET, "credits-amulet", "8658", "0"
            }
        };
        for (final String[] scene : scenes)
        {
            final int music = step(Integer.parseInt(scene[2])) + Integer.parseInt(scene[3]);
            final int start = entry(scene[0], scene[1]).start();
            assertTrue(Math.abs(start - music) <= MUSIC_TOLERANCE, scene[1] + " " + start + " " + music);
        }
        assertEquals(0, entry(Extro.AMULET, "fortress").start());
        assertTrue(Math.abs(recording(8658) - 8743) <= RECORDING_TOLERANCE);
        assertTrue(Math.abs(recording(5105) - 5150) <= RECORDING_TOLERANCE);
        assertTrue(Math.abs(entry(Extro.AMULET, "credits-amulet").start() - 8743) <= RECORDING_TOLERANCE);
        assertTrue(Math.abs(entry(Extro.AMULET, "amulet").start() - 5150) <= RECORDING_TOLERANCE);
    }

    /**
     * Test the fortress: with the seed 17, 23 explosions in the approach and 66 in the fall, at most 30 at the same
     * time, 166 passes of the approach shown (9.1 to 9.3, 8.4).
     */
    @Test
    void testFortress()
    {
        final CinematicPlayer player = Extro.player(false);
        Extro.until(player, 58);
        final FortressScript fortress = assertInstanceOf(FortressScript.class, player.getScript());
        assertEquals(8000 - (1120 >> 4), fortress.getDistance());
        Extro.until(player, 752);
        assertEquals(23, fortress.getExplosions().getAdded());
        Extro.until(player, 753);
        assertEquals(23, fortress.getExplosions().getAdded());
        int most = 0;
        while (player.getFrame() < 990)
        {
            player.step(false);
            most = Math.max(most, fortress.getExplosions().getCount());
        }
        assertEquals(23 + 66, fortress.getExplosions().getAdded());
        assertEquals(30, most);
    }

    /**
     * Test the fade in: the fortress is drawn over the sky from its first frame, before the first pass of the approach
     * (original/timelines/extro.tsv, "Sky and fortress fade in", frames 10 to 57), and the dragon with its rider with it
     * (owner, 2026-12-27: they came with the first explosion only), flying toward the distance of that pass without any
     * explosion nor random number used.
     */
    @Test
    void testFortressFadeIn()
    {
        final CinematicPlayer player = Extro.player(false);
        for (int frame = 10; frame < 58; frame++)
        {
            Extro.until(player, frame);
            assertEquals(List.of("sky", "fortress", "flight-" + (frame - 10) / 4),
                         player.getShot().getDraws().stream().map(Draw::name).toList());
        }
        final FortressScript fortress = assertInstanceOf(FortressScript.class, player.getScript());
        assertEquals(8000, fortress.getDistance());
        assertEquals(0, fortress.getExplosions().getAdded());
        final Draw before = player.getShot().getDraws().get(2);
        Extro.until(player, 58);
        final List<Draw> first = player.getShot().getDraws();
        assertEquals("flight-0", first.get(first.size() - 1).name());
        assertEquals(1, fortress.getExplosions().getAdded());
        assertTrue(Math.abs(first.get(first.size() - 1).x() - before.x()) <= 1);
        assertTrue(Math.abs(first.get(first.size() - 1).y() - before.y()) <= 2);
    }

    /**
     * Test the random numbers of the programs (1.2).
     */
    @Test
    void testRandom()
    {
        final OriginalRandom random = new OriginalRandom(17);
        final long product = 17L * 0xD117;
        assertEquals((int) (product >> 8 & 0x7FFF), random.next());
        final long second = (product & 0xFFFF) * 0xD117 & 0xFFFF_FFFFL;
        assertEquals((int) (second >> 8 & 0x7FFF), random.next());
    }

    /**
     * Test the plain: one pass per frame, the lines of the clouds and of the ground by their own speed, the 16 lines of
     * the horizon by one shift (10).
     */
    @Test
    void testPlain()
    {
        final CinematicPlayer player = Extro.player(false);
        Extro.until(player, 1193 + 99);
        final PlainScript plain = assertInstanceOf(PlainScript.class, player.getScript());
        assertEquals(100, plain.getPass());
        assertEquals(394 * 100 >> 8, plain.getShift(394, 0));
        assertEquals(128 * 100 >> 8, plain.getShift(128, 1));
        Extro.until(player, 1193 + 199);
        assertEquals(200, plain.getPass());
        assertEquals(394 * 72 >> 8, plain.getShift(394, 0));
        assertEquals(128 * 200 >> 8, plain.getShift(128, 1));
        assertEquals(138 + 1 + 80 + 2, player.getShot().getDraws().size());
    }

    /**
     * Test the credits: 1 line per 4 steps, the slow scroll of the A500 (8.7, owner 2026-12-21), the names of the original authors at their lines, the scroll stopped at the
     * end of the list, the extro ended by a press only (11.4, requirement S3).
     */
    @Test
    void testCredits()
    {
        assertEquals(198, Extro.CREDITS.entries().size());
        assertEquals(5597, Extro.CREDITS.getLines());
        final CinematicPlayer player = Extro.player(false);
        Extro.until(player, 5151);
        final CreditsScript credits = assertInstanceOf(CreditsScript.class, player.getScript());
        assertEquals(1, credits.getPass());
        final int[] lines =
        {
            0, 24, 124, 197, 245, 305, 365, 425, 485, 545
        };
        final String[] names =
        {
            "Congratulations for", "completing LIONHEART !", "The staff:", "Erwin Kloibhofer", "Michael Bittner",
            "Henk Nieborg", "Erik Simon", "Matthias Steinwachs", "Matthias Moerstedt", "Jurie Horneman"
        };
        for (int i = 0; i < lines.length; i++)
        {
            final int entry = index(names[i]);
            Extro.until(player, 5151 + 4 * (lines[i] + 1));
            assertEquals(lines[i] + 2, credits.getPass(), names[i]);
            assertEquals(256, credits.getRow(entry), names[i]);
            for (int step = 0; step < 4; step++)
            {
                player.step(false);
            }
            assertEquals(255, credits.getRow(entry), names[i]);
        }
        assertEquals(5598, credits.getEnd());
        Extro.until(player, 5151 + 4 * 5597 - 1);
        assertEquals(5597, credits.getPass());
        Extro.until(player, 5151 + 4 * 5597 + 1000);
        assertEquals(5598, credits.getPass());
        assertFalse(player.isFinished());
        player.step(true);
        for (int i = 0; i < 3 * 15 + 1; i++)
        {
            player.step(false);
        }
        assertTrue(player.isFinished());
    }

    /**
     * Get the entry of a text of the credits.
     * 
     * @param text The text.
     * @return The index of its first entry.
     */
    private static int index(String text)
    {
        for (int i = 0; i < Extro.CREDITS.entries().size(); i++)
        {
            if (text.equals(Extro.CREDITS.entries().get(i).text()))
            {
                return i;
            }
        }
        throw new AssertionError(text);
    }

    /**
     * Test the skip: one press skips the extro from its first scene, the button held from the play does not (S3).
     */
    @Test
    void testSkip()
    {
        final CinematicPlayer player = Extro.player(true);
        Extro.until(player, 100);
        player.step(true);
        assertTrue(player.isSkipped());
        for (int i = 0; i < 3 * 15 + 1; i++)
        {
            player.step(false);
        }
        assertTrue(player.isFinished());
    }

    /**
     * Get the brightest component of the colours of a shot, those that change by line included.
     * 
     * @param shot The shot.
     * @return The component, from 0 for a black screen to 15.
     */
    private static int brightest(Shot shot)
    {
        int brightest = 0;
        for (int line = 0; line < shot.getLines(); line++)
        {
            for (int i = 0; i < Palettes.COLORS; i++)
            {
                final int color = shot.getColor(line, i);
                brightest = Math.max(brightest, Math.max(color >> 8, Math.max(color >> 4 & 0xF, color & 0xF)));
            }
        }
        return brightest;
    }

    /**
     * Test the fade of a skip in every scene of both endings: each step darkens the screen, the colours of the lines of
     * the sky and of the plain with it, to black before the end.
     * 
     * @param amulet {@code true} for the ending with the amulet.
     */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void testSkipFadesEveryScene(boolean amulet)
    {
        for (final Timeline.Entry entry : Extro.player(amulet).getTimeline().getEntries())
        {
            final CinematicPlayer player = Extro.player(amulet);
            Extro.until(player, entry.scene().first() + 150);
            assertEquals(entry.scene().name(), player.getScene().name());
            player.step(true);
            int last = brightest(player.getShot());
            assertTrue(last > 7, entry.scene().name());
            for (int i = 0; i < 3 * 15; i++)
            {
                player.step(false);
                final int now = brightest(player.getShot());
                assertTrue(now <= last && now >= last - 1, entry.scene().name());
                last = now;
            }
            assertFalse(player.isFinished());
            assertEquals(0, last, entry.scene().name());
            player.step(false);
            assertTrue(player.isFinished());
        }
    }

    /**
     * Test the fades between the parts, without a press: the screen is black at the end of the fortress, of the plain
     * and of the story.
     */
    @Test
    void testPartsEndBlack()
    {
        final CinematicPlayer player = Extro.player(false);
        for (final int frame : new int[] {1040, 1760, 4311})
        {
            Extro.until(player, frame);
            assertEquals(0, brightest(player.getShot()), () -> "Frame " + frame);
        }
    }

    /**
     * Test the place of the pictures of the last part in the frame of 240 lines (owner, 2026-12-27: their top lines were
     * missing, as those of the intro before): the screen of 256 lines of the original starts on the first line of the
     * frame, and the last line of each text, 12 rows apart, ends in the frame in every language.
     * 
     * @param amulet {@code true} for the ending with the amulet.
     */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void testPicturesInFrame(boolean amulet)
    {
        final List<StringTable> languages = Strings.LANGUAGES.stream()
                                                             .map(name -> Strings.load(Extro.RESOURCES, name))
                                                             .toList();
        final CinematicPlayer player = Extro.player(amulet);
        for (int frame = 2077; frame < 9000; frame += 25)
        {
            Extro.until(player, frame);
            final Shot shot = player.getShot();
            final int origin = shot.getTop() - OriginalScreen.FRAME_TOP;
            assertEquals(0, origin);
            assertTrue(shot.getDraws().stream().allMatch(draw -> draw.y() >= 0));
            for (final Text text : shot.getTexts())
            {
                for (final StringTable strings : languages)
                {
                    if (!text.literal())
                    {
                        final int rows = strings.get(text.key()).split("\n").length;
                        assertTrue(origin + text.y() + rows * text.line() <= CinematicDrawing.HEIGHT, text::key);
                    }
                }
            }
        }
    }

    /**
     * Test the ending with the amulet: the glow of the amulet, the darkened hall, Ilene, the eyes, the reunion (11.3).
     */
    @Test
    void testAmulet()
    {
        final CinematicPlayer player = Extro.player(true);
        Extro.until(player, 5164);
        assertTrue(player.getShot().getDraws().stream().anyMatch(draw -> "glow".equals(draw.name()) && draw.frame() == 1));
        Extro.until(player, 5461);
        assertEquals("hall-dark", player.getShot().getDraws().get(0).name());
        assertTrue(player.getShot().getTexts().isEmpty());
        Extro.until(player, 5470);
        assertEquals("story.ending.6", player.getShot().getTexts().get(0).key());
        Extro.until(player, 7100);
        assertEquals(List.of("ilene"), player.getShot().getDraws().stream().map(Draw::name).toList());
        Extro.until(player, 7900);
        assertTrue(player.getShot().getDraws().stream().anyMatch(draw -> "eyes".equals(draw.name())));
        Extro.until(player, 8200);
        assertEquals(List.of("reunion"), player.getShot().getDraws().stream().map(Draw::name).toList());
        assertEquals(Extro.PICTURES.get("reunion").palette()[1], player.getColors().get(1));
    }
}
