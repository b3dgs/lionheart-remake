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

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngEncoder;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.PanelLayout;
import com.b3dgs.lionheart.panel.PieceKind;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.sound.QueuedInbox;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Follow the option "Original game" from the file {@code options.json} to the frame drawn: the flicker of the original
 * (requirement V4) and its 25 pictures per second in the flight (requirement V5); and the option of the sword level
 * (requirement S1) to the panel drawn. With the system property {@value StageFramesTest#FRAMES} naming a folder, the
 * pictures of the levels of the sword are written there.
 */
final class OptionsPictureTest
{
    /** Size of the view. */
    private static final ViewSize SIZE = new ViewSize(320, 240);
    /** Steps before the frames. */
    private static final int STEPS = 20;
    /** Steps from the start of 3-1 to the end of its first storm. */
    private static final int STORM_STEPS = 7000;
    /** Steps of the flight before the frames: the screen scrolls. */
    private static final int FLIGHT_STEPS = 100;
    /** A part of a step before its middle. */
    private static final double EARLY = 0.1;
    /** A part of a step after its middle. */
    private static final double LATE = 0.9;

    /**
     * Load a stage with an options file, on a display, without the dynamic effects.
     * 
     * @param id The stage.
     * @param option The member of the options file.
     * @param refreshRate The refresh rate of the display, hertz.
     * @return The stage.
     */
    private static DrawnStage load(String id, String option, int refreshRate)
    {
        return loadWith(id, option + ", \"dynamicEffects\": false", refreshRate);
    }

    /**
     * Load a stage with an options file, on a display.
     * 
     * @param id The stage.
     * @param option The members of the options file.
     * @param refreshRate The refresh rate of the display, hertz.
     * @return The stage.
     */
    private static DrawnStage loadWith(String id, String option, int refreshRate)
    {
        final MemoryProvider storage = new MemoryProvider();
        try (OutputStream output = storage.openWrite(Saves.OPTIONS_KEY))
        {
            output.write(("{\"format\": \"lionheart.options\", \"version\": 2, " + option + "}")
                                                                                               .getBytes(StandardCharsets.UTF_8));
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
        final Saves saves = new Saves(storage, new Log());
        saves.loadOptions();
        return new DrawnStage(id, SIZE, services ->
        {
            final PlayServices base = new PlayServices(services.resources(),
                                                       services.textures(),
                                                       services.strings(),
                                                       AudioSetup.createSilent(services.resources()),
                                                       null,
                                                       null,
                                                       false,
                                                       saves);
            return new MenuScenes(base,
                                  scene ->
                                  {
                                      // Not switched
                                  },
                                  new CommandBuffer(SIZE.width(), SIZE.height(), 1024),
                                  SIZE,
                                  Actions.createPlayers(1),
                                  false,
                                  filter -> true,
                                  refreshRate).getServices();
        });
    }

    /**
     * Draw the picture of 1-1, whose sky alternates, after an even number of steps.
     * 
     * @param flicker The option saved.
     * @param refreshRate The refresh rate of the display, hertz.
     * @return The pixels.
     */
    private static int[] sky(boolean flicker, int refreshRate)
    {
        try (DrawnStage stage = load("1-1", "\"originalGame\": " + flicker, refreshRate))
        {
            stage.step(STEPS);
            assertTrue(stage.getDrawing().getPicture(0).getAlternation().isAlternating());
            return stage.draw(1.0);
        }
    }

    /**
     * Test the flicker saved on a display of 50 hertz or a multiple of it: the picture is not the one of the mean.
     * 
     * @param refreshRate The refresh rate of the display, hertz.
     */
    @ParameterizedTest
    @ValueSource(ints =
    {
        50, 100
    })
    void testFlicker(int refreshRate)
    {
        assertFalse(Arrays.equals(sky(false, refreshRate), sky(true, refreshRate)));
    }

    /**
     * Test the flicker saved on a display of another rate, or of a rate not known: it is not applied, the picture is
     * the one of the mean.
     * 
     * @param refreshRate The refresh rate of the display, hertz.
     */
    @ParameterizedTest
    @ValueSource(ints =
    {
        60, 144, 0
    })
    void testFlickerNotOffered(int refreshRate)
    {
        assertArrayEquals(sky(false, refreshRate), sky(true, refreshRate));
    }

    /**
     * Test the 25 pictures per second saved, in 6-1: two steps by picture and nothing in between, after an odd number of
     * steps the state before the last one, after an even number the state after it; without the option the screen
     * scrolls between two steps.
     */
    @Test
    void testHalfRate()
    {
        try (DrawnStage half = load("6-1", "\"originalGame\": true", 60);
             DrawnStage full = load("6-1", "\"originalGame\": false", 60))
        {
            assertTrue(half.getPlay().getView(0).getPictureOptions().halfRate());
            assertFalse(full.getPlay().getView(0).getPictureOptions().halfRate());
            half.step(FLIGHT_STEPS);
            full.step(FLIGHT_STEPS);
            int moved = 0;
            for (int i = 0; i < 4; i++)
            {
                half.step(1);
                full.step(1);
                assertEquals(full.getPlay().getSteps(), half.getPlay().getSteps());
                final double shown = half.getPlay().getSteps() % 2 == 0 ? 1.0 : 0.0;
                assertArrayEquals(full.draw(shown), half.draw(EARLY));
                assertArrayEquals(full.draw(shown), half.draw(LATE));
                moved += Arrays.equals(full.draw(EARLY), full.draw(LATE)) ? 0 : 1;
            }
            assertTrue(moved > 0, "drawn between two steps without the option");
        }
    }

    /**
     * Test the ambience of the themes (requirement S10), of the dynamic effects: drawn at a first start, not once it is off nor with the option
     * "Original game"; the play is the same.
     */
    @Test
    void testAmbience()
    {
        try (DrawnStage first = loadWith("1-1", "\"originalGame\": false", 60);
             DrawnStage off = loadWith("1-1", "\"dynamicEffects\": false", 60);
             DrawnStage original = loadWith("1-1", "\"originalGame\": true, \"dynamicEffects\": true", 60);
             DrawnStage plain = loadWith("1-1", "\"originalGame\": true, \"dynamicEffects\": false", 60))
        {
            for (final DrawnStage stage : List.of(first, off, original, plain))
            {
                stage.step(4 * FLIGHT_STEPS);
            }
            assertTrue(first.getPlay().getView(0).getPictureOptions().ambience());
            assertFalse(original.getPlay().getView(0).getPictureOptions().ambience());
            assertFalse(Arrays.equals(off.draw(1.0), first.draw(1.0)));
            assertArrayEquals(plain.draw(1.0), original.draw(1.0));
            assertEquals(off.getPlay().getSimulation().getStepCount(), first.getPlay().getSimulation().getStepCount());
            assertEquals(off.getPlay().getPlace(0).getX(), first.getPlay().getPlace(0).getX());
        }
    }

    /**
     * Test the thunder of the first storm of 3-1: heard with the dynamic effects, never without them nor in the original game.
     */
    @Test
    void testAmbienceSounds()
    {
        assertTrue(countSounds("\"originalGame\": false") > 0);
        assertEquals(0, countSounds("\"dynamicEffects\": false"));
        assertEquals(0, countSounds("\"originalGame\": true, \"dynamicEffects\": true"));
    }

    /**
     * Count the sounds heard in the first storm of 3-1, nothing pressed.
     * 
     * @param option The members of the options file.
     * @return The number of sounds.
     */
    private static int countSounds(String option)
    {
        final FakeAudioBackend audio = new FakeAudioBackend(new QueuedInbox());
        try (DrawnStage stage = loadWith("3-1", option, 60);
             Sounds sounds = new AudioSetup(audio, null, Game.createResources()).createSounds())
        {
            stage.getPlay().getMusic().setSounds(sounds);
            stage.step(STORM_STEPS);
            return audio.getPlayed().size();
        }
    }

    /**
     * Count the pixels of a colour where the panel has the sword.
     * 
     * @param pixels The pixels of the view.
     * @param rgb The colour, {@code 0xRRGGBB}.
     * @return The number of pixels.
     */
    private static int count(int[] pixels, int rgb)
    {
        int count = 0;
        for (int y = 0; y < 18; y++)
        {
            for (int x = PanelLayout.SWORD_X; x < PanelLayout.SWORD_X + PanelLayout.SWORD_WIDTH; x++)
            {
                if ((pixels[y * SIZE.width() + x] & 0xFFFFFF) == rgb)
                {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Test the sword of the panel: with the option, in the three colours of the trail of each level, over its black
     * outline, from the pickup on; without it or in the original game, the panel of the original.
     * 
     * @throws IOException If a picture cannot be written.
     */
    @Test
    void testSwordLevel() throws IOException
    {
        final int[][] colors =
        {
            {
                0x99AA99, 0x778877, 0x666666
            },
            {
                0x44BB66, 0x229900, 0x006600
            },
            {
                0xDDCC00, 0x998800, 0x776600
            },
            {
                0xFFDD00, 0xFF6600, 0xFF3300
            }
        };
        try (DrawnStage plain = load("1-1", "\"swordLevel\": false", 60);
             DrawnStage original = load("1-1", "\"swordLevel\": true, \"originalGame\": true", 60);
             DrawnStage shown = load("1-1", "\"swordLevel\": true", 60))
        {
            plain.step(STEPS);
            original.step(STEPS);
            shown.step(STEPS);
            final PanelLayout layout = new PanelLayout(SIZE.width());
            for (final DrawnStage stage : List.of(plain, original))
            {
                assertTrue(stage.getPlay().getPanel(0).getPieces(layout).stream()
                                .noneMatch(piece -> piece.kind() == PieceKind.SWORD));
            }
            final int[] none = plain.draw(1.0);
            for (int level = 1; level <= colors.length; level++)
            {
                shown.getPlay().getSimulation().getStock(0).setSword(level);
                shown.getPlay().getPanel(0).refresh();
                final int[] pixels = shown.draw(1.0);
                write(pixels, "sword-" + level + ".png");
                for (final int rgb : colors[level - 1])
                {
                    assertTrue(count(pixels, rgb) >= 9, "level " + level + " " + Integer.toHexString(rgb));
                }
                for (int i = 0; i < pixels.length; i++)
                {
                    final int x = i % SIZE.width();
                    final boolean sword = i / SIZE.width() < 18 && x >= PanelLayout.SWORD_X
                                          && x < PanelLayout.SWORD_X + PanelLayout.SWORD_WIDTH;
                    assertTrue(sword || pixels[i] == none[i], "nothing else changes " + i);
                }
            }
        }
    }

    /**
     * Write a picture if the property names a folder.
     * 
     * @param pixels The pixels.
     * @param name The name of the file.
     * @throws IOException If it cannot be written.
     */
    private static void write(int[] pixels, String name) throws IOException
    {
        final String folder = System.getProperty(StageFramesTest.FRAMES);
        if (folder != null)
        {
            final PixelBuffer buffer = new PixelBuffer(SIZE.width(), SIZE.height());
            buffer.setPixels(pixels);
            Files.createDirectories(Path.of(folder));
            try (OutputStream output = Files.newOutputStream(Path.of(folder, name)))
            {
                new PngEncoder().encode(buffer, output);
            }
        }
    }
}
