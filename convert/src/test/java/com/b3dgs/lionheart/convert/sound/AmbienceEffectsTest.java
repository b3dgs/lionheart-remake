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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionheart.convert.Output;

/**
 * Test {@link AmbienceEffects}: the thunder and the rain of the ancient town, the drop of Underworld (docs/remake/sound.md,
 * "Sounds of the ambience"), their files, their lengths and how loud they are beside the explosion.
 */
final class AmbienceEffectsTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** The file of the thunder. */
    private static final String THUNDER = "sounds/3-x/sample-04.wav";
    /** The file of the drop. */
    private static final String DROP = "sounds/underworld/synthetic-note-75.wav";
    /** The file of the explosion in the same module as the thunder. */
    private static final String EXPLOSION = "sounds/3-x/sample-11-note-33.wav";
    /** The file of a splash of the rain. */
    private static final String SPLASH = "sounds/3-x/sample-13-note-59.wav";
    /** The file of the quietest effect of the play that is heard, 46 of 4_x. */
    private static final String QUIETEST = "sounds/4-x/sample-15.wav";
    /** Volume written at each tick of the drop: its table by the volume 6 of its instrument, over 64. */
    private static final int[] VOLUMES = {5, 5, 4, 4, 4, 3, 3, 2, 2, 2, 1, 1};
    /**
     * Fewest times the power of a drop is under the one of the explosion, 19 dB: low, since there are a lot of them
     * (owner, 2026-12-26).
     */
    private static final double SOFTER = 80.0;
    /** Most times a thunder is as loud as the explosion: the owner asked for 30 % more than it was (2026-12-26). */
    private static final double LOUDER = 1.3;
    /** Times the power of a splash is under the one of the quietest effect: 12 dB, as there are many (same day). */
    private static final double UNDER = 15.8;
    /** Milliseconds of a window of loudness. */
    private static final int WINDOW = 50;
    /** Milliseconds in a second. */
    private static final int SECOND = 1000;

    /**
     * Get the effect of a module.
     * 
     * @param folder The output folder.
     * @param module The module.
     * @param number The number of the effect.
     * @return The effect.
     * @throws IOException If the file cannot be read.
     */
    private static JsonObject getEffect(Path folder, String module, int number) throws IOException
    {
        final String text = Files.readString(folder.resolve("sounds/sounds.json"), StandardCharsets.UTF_8);
        final JsonArray modules = new JsonReader().read(text, "sounds.json").asObject().get("modules").asArray();
        for (int i = 0; i < modules.size(); i++)
        {
            final JsonObject row = modules.get(i).asObject();
            if (module.equals(row.get("module").asString()))
            {
                final JsonArray effects = row.get("effects").asArray();
                for (int j = 0; j < effects.size(); j++)
                {
                    if (effects.get(j).asObject().get("effect").asInt() == number)
                    {
                        return effects.get(j).asObject();
                    }
                }
            }
        }
        throw new IllegalStateException(module + " " + number);
    }

    /**
     * Get the loudest window of a file, at the rate and the bits of its header.
     * 
     * @param file The file.
     * @return The mean of the squares of its samples, 1 at the loudest.
     * @throws IOException If the file cannot be read.
     */
    private static double getLoudest(Path file) throws IOException
    {
        final ByteBuffer wav = ByteBuffer.wrap(Files.readAllBytes(file)).order(ByteOrder.LITTLE_ENDIAN);
        final boolean words = wav.getShort(34) == PaulaWave.BITS_16;
        final int window = wav.getInt(24) * WINDOW / SECOND;
        final int count = (wav.capacity() - PaulaWave.HEADER) / (words ? Short.BYTES : 1);
        double loudest = 0.0;
        for (int start = 0; start + window <= count; start += window)
        {
            double sum = 0.0;
            for (int i = start; i < start + window; i++)
            {
                final double value = words ? wav.getShort(PaulaWave.HEADER + i * Short.BYTES) / 32_768.0
                                           : ((wav.get(PaulaWave.HEADER + i) & 0xFF) - 128) / 128.0;
                sum += value * value;
            }
            loudest = Math.max(loudest, sum / window);
        }
        return loudest;
    }

    /**
     * Test the three effects: from the player of the original, as every other one, no lock and the lowest priority, the
     * thunder longer than 0.8 second, the drop shorter than 0.3, the splash than 0.12; the thunder louder than the
     * explosion by 1.3 times at most, the drop and the splash much softer; the same bytes for two runs.
     * 
     * @param folder The output folder.
     * @param second The one of a second run.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testEffects(@TempDir Path folder, @TempDir Path second) throws IOException
    {
        new SoundConverter().convert(ORIGINAL, new Output(folder));
        new SoundConverter().convert(ORIGINAL, new Output(second));

        assertEffect(getEffect(folder, "3-x", 73), THUNDER, 1208, 1985);
        assertEffect(getEffect(folder, "underworld", 74), DROP, 190, 242);
        assertEffect(getEffect(folder, "3-x", 75), SPLASH, 480, 99);
        assertEquals(EXPLOSION, "sounds/" + getEffect(folder, "3-x", 12).get("file").asString());
        final double explosion = getLoudest(folder.resolve(EXPLOSION));
        final double thunder = getLoudest(folder.resolve(THUNDER));
        final double drop = getLoudest(folder.resolve(DROP));
        final double louder = Math.sqrt(thunder / explosion);
        assertTrue(louder <= LOUDER && louder > 1.0, "times the explosion: " + louder);
        final double under = getLoudest(folder.resolve(QUIETEST)) / getLoudest(folder.resolve(SPLASH));
        assertEquals(UNDER, under, UNDER / 5.0, "times under the quietest effect");
        assertTrue(drop < explosion / SOFTER && drop > 0.0, drop + " of " + explosion);
        for (final String file : new String[]
        {
            THUNDER, DROP, SPLASH
        })
        {
            assertArrayEquals(Files.readAllBytes(folder.resolve(file)), Files.readAllBytes(second.resolve(file)));
        }
        final String author = Files.readString(folder.resolve("sounds/underworld/provenance.json"));
        assertTrue(author.contains("Composed with Claude"), author);
    }

    /**
     * Test the sound of a spike that rises (docs/remake/sound.md, "The spikes"): the effect 17 in the modules of the
     * worlds 1, 5, 7 and 8 and in no other, the same row and the same file, that of world 1; the others in their order.
     * 
     * @param folder The output folder.
     * @throws IOException If a file cannot be read or written.
     */
    @Test
    void testSpikes(@TempDir Path folder) throws IOException
    {
        new SoundConverter().convert(ORIGINAL, new Output(folder));
        for (final String module : List.of("1-x", "5-x", "7-x", "8-x"))
        {
            final JsonObject effect = getEffect(folder, module, SpikeEffects.EFFECT);
            assertEquals("1-x/sample-23.wav", effect.get("file").asString());
            assertEquals(List.of(55, 604, 15, 0),
                         List.of(effect.get("note").asInt(),
                                 effect.get("period").asInt(),
                                 effect.get("lock").asInt(),
                                 effect.get("priority").asInt()));
        }
        for (final String module : List.of("1-e", "2-x", "3-x", "4-x", "6-x", "6-e", "underworld"))
        {
            assertThrows(IllegalStateException.class, () -> getEffect(folder, module, SpikeEffects.EFFECT), module);
        }
        final String text = Files.readString(folder.resolve("sounds/sounds.json"), StandardCharsets.UTF_8);
        final String airship = text.substring(text.indexOf("\"module\": \"5-x\""));
        assertTrue(airship.indexOf("\"effect\": 13,") < airship.indexOf("\"effect\": 17,"));
        assertTrue(airship.indexOf("\"effect\": 17,") < airship.indexOf("\"effect\": 47,"));
    }

    /**
     * Check an effect.
     * 
     * @param effect The effect.
     * @param file Its file.
     * @param period Its period.
     * @param length Its length, milliseconds.
     */
    private static void assertEffect(JsonObject effect, String file, int period, int length)
    {
        assertEquals(file, "sounds/" + effect.get("file").asString());
        assertEquals(period, effect.get("period").asInt());
        assertEquals(length, effect.get("length").asInt());
        assertEquals(0, effect.get("lock").asInt());
        assertEquals(0, effect.get("priority").asInt());
    }

    /**
     * Test the drop as the player plays its instrument: softer at each tick until silence, its note going up.
     * 
     * @throws IOException If the module cannot be read.
     */
    @Test
    void testDrop() throws IOException
    {
        final byte[] module = Files.readAllBytes(ORIGINAL.resolve("music/underworld.mus"));
        final SyntheticEffect.Ticks ticks = SyntheticEffect.ticks(AmbienceEffects.getInstrument(), module, 190);
        int highest = 190;
        for (int tick = 0; tick < VOLUMES.length; tick++)
        {
            assertEquals(VOLUMES[tick], ticks.volumes()[tick], "tick " + tick);
            assertTrue(ticks.periods()[tick] <= 190, "never lower at tick " + tick);
            highest = Math.min(highest, ticks.periods()[tick]);
        }
        for (int tick = VOLUMES.length; tick < ticks.count(); tick++)
        {
            assertEquals(0, ticks.volumes()[tick], "silent at tick " + tick);
        }
        assertEquals(190, ticks.periods()[0]);
        assertEquals(3.0, 12.0 * Math.log(190.0 / highest) / Math.log(2.0), 0.5, "half tones");
    }
}
