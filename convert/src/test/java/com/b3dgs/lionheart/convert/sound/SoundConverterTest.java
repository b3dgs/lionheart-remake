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
package com.b3dgs.lionheart.convert.sound;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.audio.PcmSource;
import com.b3dgs.lionengine.audio.codec.sc68.SonicArrangerDecoder;
import com.b3dgs.lionheart.convert.Output;

/**
 * Test {@link SoundConverter}: the effects with their priority and length, the music modules, each decoded during 20
 * seconds.
 */
final class SoundConverterTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** Frames read at once. */
    private static final int FRAMES = 2048;
    /** Seconds decoded of each module. */
    private static final int SECONDS = 20;

    /**
     * Test the effects of 1_x: priority, rate of the period, length of the sample, and the synthetic effect rendered.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testEffects(@TempDir Path folder) throws IOException
    {
        new SoundConverter().convert(ORIGINAL, new Output(folder));

        final String sounds = Files.readString(folder.resolve("sounds/sounds.json"), StandardCharsets.UTF_8);
        assertTrue(sounds.contains("\"format\": \"lionheart.sounds\""));
        // Effect 1 of 1_x: period 960, priority 5, 754 bytes of sample at 3,546,895 / 960 = 3,695 Hz.
        assertTrue(sounds.contains("\"rate\": 3695"));
        assertTrue(sounds.contains("\"priority\": 5"));
        assertTrue(sounds.contains("\"length\": 204"));
        assertTrue(sounds.contains("\"file\": \"1-x/sample-11.wav\""));
        // Effect 0 of every module: the synthetic instrument fx7, rendered (3.149 s: 13 steps of 12 ticks heard).
        assertTrue(sounds.contains("\"file\": \"1-e/synthetic-note-80.wav\""));
        assertTrue(sounds.contains("\"length\": 3149"));
        assertTrue(!sounds.contains("\"synthetic\": true"), "every effect has a file");
        // 754 bytes, each held 12 times: 3,695 x 12 = 44,336 Hz.
        assertEquals(PaulaWave.HEADER + 754 * 12, Files.size(folder.resolve("sounds/1-x/sample-11.wav")));
        assertTrue(Files.isRegularFile(folder.resolve("sounds/options-ping/sample-00.wav")));
    }

    /**
     * Test the effects of world 4 in the module of the boss music (audio.md, "Which instrument"): effect 46 of 4_x
     * (boss 4 is hit) plays instrument 20 of 1_e, the sample 15 of effect 21, at note 45 (period 1076), lock 50.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testBossEffects(@TempDir Path folder) throws IOException
    {
        new SoundConverter().convert(ORIGINAL, new Output(folder));

        final String sounds = Files.readString(folder.resolve("sounds/sounds.json"), StandardCharsets.UTF_8);
        final int boss = sounds.indexOf("\"module\": \"1-e\"");
        final int next = sounds.indexOf("\"module\"", boss + 1);
        final String module = sounds.substring(boss, next);
        final int effect = module.indexOf("\"effect\": 46");
        assertTrue(effect > 0, "effect 46 in 1-e");
        final String row = module.substring(effect, module.indexOf('}', effect));
        assertTrue(row.contains("\"note\": 45"), row);
        assertTrue(row.contains("\"period\": 1076"), row);
        assertTrue(row.contains("\"lock\": 50"), row);
        assertTrue(row.contains("\"file\": \"1-e/sample-15-note-45.wav\""), row);
        assertTrue(module.indexOf("\"effect\": 13") < module.indexOf("\"effect\": 21"), "in the order of the effects");
        assertTrue(module.indexOf("\"effect\": 25") < effect);
    }

    /**
     * Test the same bytes for two runs.
     * 
     * @param first The first folder.
     * @param second The second folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testSameBytes(@TempDir Path first, @TempDir Path second) throws IOException
    {
        new SoundConverter().convert(ORIGINAL, new Output(first));
        new SoundConverter().convert(ORIGINAL, new Output(second));

        assertArrayEquals(Files.readAllBytes(first.resolve("sounds/sounds.json")),
                          Files.readAllBytes(second.resolve("sounds/sounds.json")));
        assertArrayEquals(Files.readAllBytes(first.resolve("music/music.json")),
                          Files.readAllBytes(second.resolve("music/music.json")));
    }

    /**
     * Test every module decoded with the replay program during 20 seconds: not silent, no error.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testModulesDecoded(@TempDir Path folder) throws IOException
    {
        new SoundConverter().convert(ORIGINAL, new Output(folder));

        final String music = Files.readString(folder.resolve("music/music.json"), StandardCharsets.UTF_8);
        assertTrue(music.contains("\"track\": 1"));
        final byte[] player = Files.readAllBytes(folder.resolve("music/replay.bin"));
        final List<Path> modules;
        try (Stream<Path> files = Files.list(folder.resolve("music")))
        {
            modules = files.filter(f -> f.toString().endsWith(".sa")).sorted().toList();
        }
        assertEquals(14, modules.size());
        for (final Path module : modules)
        {
            assertTrue(isNotSilent(new SonicArrangerDecoder(player), Files.readAllBytes(module)), module.toString());
        }
    }

    /**
     * Test a module with a header of 32 bytes: 8 bytes inserted, offsets increased, a module of 40 bytes unchanged.
     */
    @Test
    void testModuleHeader()
    {
        final byte[] shortHeader = new byte[40];
        shortHeader[3] = 32;
        shortHeader[7] = 36;
        shortHeader[39] = 7;
        final byte[] fixed = SoundConverter.module(shortHeader);

        assertEquals(48, fixed.length);
        assertEquals(40, fixed[3]);
        assertEquals(44, fixed[7]);
        assertEquals(7, fixed[47]);
        final byte[] same = new byte[48];
        same[3] = 40;
        assertArrayEquals(same, SoundConverter.module(same));
    }

    /**
     * Decode 20 seconds of a module.
     * 
     * @param decoder The decoder.
     * @param module The bytes of the module.
     * @return {@code true} if a sample is not zero.
     * @throws IOException If the module cannot be decoded.
     */
    private static boolean isNotSilent(SonicArrangerDecoder decoder, byte[] module) throws IOException
    {
        try (PcmSource source = decoder.open(new ByteArrayInputStream(module)))
        {
            final int channels = source.getFormat().channels();
            final int total = SECONDS * source.getFormat().sampleRate();
            final short[] buffer = new short[FRAMES * channels];
            int read = 0;
            boolean sound = false;
            while (read < total)
            {
                final int count = source.read(buffer, 0, FRAMES);
                if (count <= 0)
                {
                    break;
                }
                for (int i = 0; i < count * channels; i++)
                {
                    sound |= buffer[i] != 0;
                }
                read += count;
            }
            return sound && read >= total;
        }
    }
}
