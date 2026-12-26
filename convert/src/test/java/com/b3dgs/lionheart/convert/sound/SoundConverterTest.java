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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.audio.PcmSource;
import com.b3dgs.lionengine.audio.codec.sc68.SonicArrangerDecoder;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.sound.MusicTable;
import com.b3dgs.lionheart.sound.SoundBank;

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
    /** Length of one play of the song of the Desert, seconds, after which it starts again. */
    private static final double DESERT_LENGTH = 108.5;
    /** Tolerance of a length, seconds. */
    private static final double LENGTH_TOLERANCE = 0.2;
    /** The module of sounds of world 2. */
    private static final String WORLD_2 = "2-x";
    /** The effect of a stroke of the hero. */
    private static final int STROKE = 6;
    /** The effect of the small spider of world 2, asked by the urchin of Underworld. */
    private static final int URCHIN = 26;
    /** Windows of loudness per second. */
    private static final int WINDOWS = 10;
    /** Most windows decoded: three minutes. */
    private static final int MOST_WINDOWS = 1800;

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
     * Test the module of sounds of the modules of music (docs/remake/sound.md, "Effects of a stage"): a module written
     * for the remake, which has no instrument of an effect, names the one of world 2, written with the effects of the
     * hero and the one of the urchin of Underworld; a module of the original names none.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testEffectModules(@TempDir Path folder) throws IOException
    {
        new SoundConverter().convert(ORIGINAL, new Output(folder));
        final String music = Files.readString(folder.resolve("music/music.json"), StandardCharsets.UTF_8);
        final MusicTable table = MusicTable.read(new JsonReader().read(music, "music.json"));
        final String sounds = Files.readString(folder.resolve("sounds/sounds.json"), StandardCharsets.UTF_8);
        final SoundBank bank = SoundBank.read(new JsonReader().read(sounds, "sounds.json"));

        for (final String module : List.of("underworld", "desert"))
        {
            assertEquals(WORLD_2, table.getEffects(module), module);
            assertNull(bank.get(module, STROKE), "no effect of the play of its own");
        }
        for (final String module : List.of("1-x", WORLD_2, "8-x", "1-e", "intro"))
        {
            assertEquals(module, table.getEffects(module));
        }
        assertEquals(2, music.split("\"effects\"", -1).length - 1, "written for the two modules only");
        assertTrue(bank.get(WORLD_2, STROKE).isAudible());
        assertTrue(bank.get(WORLD_2, URCHIN).isAudible());
        assertNull(bank.get("8-x", URCHIN), "only in the module of world 2");
    }

    /**
     * Test the song of the Desert (docs/remake/desert.md, "Music"): the song 0 of its module, read from its own table,
     * loops from its first position; decoded with the replay program at the rate of the game, it sounds for 108.5
     * seconds, then ends, and the music of the engine starts it again.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testDesertSong(@TempDir Path folder) throws IOException
    {
        new SoundConverter().convert(ORIGINAL, new Output(folder));
        final JsonArray modules = new JsonReader().read(Files.readString(folder.resolve("music/music.json"),
                                                                        StandardCharsets.UTF_8),
                                                        "music.json")
                                                  .asObject()
                                                  .get("modules")
                                                  .asArray();
        JsonObject song = null;
        for (int i = 0; i < modules.size(); i++)
        {
            final JsonObject module = modules.get(i).asObject();
            if ("desert".equals(module.get("module").asString()))
            {
                assertEquals(1, module.get("songs").asArray().size());
                song = module.get("songs").asArray().get(0).asObject();
            }
        }
        assertNotNull(song);
        assertEquals(List.of(0, 7, 16, 0, 47, 0, 50, 1),
                     List.of(song.get("song").asInt(),
                             song.get("speed").asInt(),
                             song.get("rows").asInt(),
                             song.get("first").asInt(),
                             song.get("last").asInt(),
                             song.get("loop").asInt(),
                             song.get("tempo").asInt(),
                             song.get("track").asInt()));
        final double ticks = 7.0 * 16.0 * (47 + 1);
        assertEquals(DESERT_LENGTH, ticks / AudioSetup.REPLAY_RATE, LENGTH_TOLERANCE);
        final SonicArrangerDecoder decoder = new SonicArrangerDecoder(Files.readAllBytes(folder.resolve("music/replay.bin")),
                                                                      AudioSetup.REPLAY_RATE);
        final List<Double> loudness = new ArrayList<>();
        final int rate;
        try (PcmSource source = decoder.open(new ByteArrayInputStream(Files.readAllBytes(folder.resolve("music/desert.sa"))),
                                             1))
        {
            rate = source.getFormat().sampleRate();
            loudness(source, rate / WINDOWS, loudness);
        }
        assertEquals(DESERT_LENGTH, (double) loudness.size() / WINDOWS, LENGTH_TOLERANCE);
        int silent = 0;
        for (final Double value : loudness)
        {
            silent += value.doubleValue() == 0.0 ? 1 : 0;
        }
        assertTrue(silent < loudness.size() / 10, silent + " silent windows of " + loudness.size());
    }

    /**
     * Decode a source to its end into the mean of the absolute values of its samples, window by window.
     * 
     * @param source The source.
     * @param window The frames of a window.
     * @param values The mean of each whole window, completed.
     * @throws IOException If the source cannot be read.
     */
    private static void loudness(PcmSource source, int window, List<Double> values) throws IOException
    {
        final int channels = source.getFormat().channels();
        final short[] buffer = new short[window * channels];
        boolean ended = false;
        while (!ended && values.size() < MOST_WINDOWS)
        {
            int done = 0;
            while (!ended && done < window)
            {
                final int read = source.read(buffer, done * channels, window - done);
                ended = read <= 0;
                done += Math.max(0, read);
            }
            if (done == window)
            {
                double sum = 0.0;
                for (final short sample : buffer)
                {
                    sum += Math.abs(sample);
                }
                values.add(Double.valueOf(sum / buffer.length));
            }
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
