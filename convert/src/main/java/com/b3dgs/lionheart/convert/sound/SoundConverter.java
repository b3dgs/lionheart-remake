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

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import com.b3dgs.lionengine.JsonWriter;
import com.b3dgs.lionheart.convert.Converter;
import com.b3dgs.lionheart.convert.Output;
import com.b3dgs.lionheart.convert.Provenance;
import com.b3dgs.lionheart.convert.Tables;

/**
 * The converter {@value #CONVERTER_NAME}: the sound effects and the music modules of the original.
 * 
 * <ul>
 * <li>{@code sounds/<module>/sample-<nn>.wav}: the samples played by an effect ({@code original/sounds/<module>/}),
 * 8 bits mono, at the period of the effect, each byte held as the sound chip does ({@link PaulaWave}); a sample played
 * at a second period has a second file, {@code sample-<nn>-note-<mm>.wav}; one that is not at the loudest volume is in
 * 16 bits;</li>
 * <li>{@code sounds/<module>/synthetic-note-<mm>.wav}: the synthetic instrument of an effect rendered at its note,
 * 16 bits mono ({@link SyntheticEffect}), once for the same sound;</li>
 * <li>{@code sounds/rain/}: the two loops of the rain, made by the converter ({@link RainLoops});</li>
 * <li>{@code sounds/sounds.json} ({@code lionheart.sounds}): by module the effects with their priority, the lock time
 * in rows, the note, the period, the rate of the chip ({@value #PAULA_CLOCK} / period, Hz), the length of the sound in
 * milliseconds and its file; those of the ambience of the remake among them ({@link AmbienceEffects});</li>
 * <li>{@code music/<module>.sa}: each Sonic Arranger module of {@code original/music}, copied as it is, and
 * {@code music/replay.bin}, the replay program given to {@code SonicArrangerDecoder};</li>
 * <li>{@code music/music.json} ({@code lionheart.music}): the modules, their file and their songs of
 * {@code songs.tsv} (track = song + 1); a module written for the remake names the module of sounds of its effects.</li>
 * </ul>
 */
public final class SoundConverter implements Converter
{
    /** Name of the converter. */
    public static final String CONVERTER_NAME = "sound";
    /** Clock of the sound chip of the original, in Hertz, divided by the period of a note to get a rate. */
    public static final int PAULA_CLOCK = 3_546_895;
    /** Name of the member of the format. */
    private static final String FORMAT = "format";
    /** Name of the member of the version. */
    private static final String VERSION = "version";
    /** Column of the effect. */
    private static final int EFFECT = 1;
    /** Column of the instrument. */
    private static final int INSTRUMENT = 2;
    /** Column of the sample. */
    private static final int SAMPLE = 4;
    /** Column of the note. */
    private static final int NOTE = 5;
    /** Column of the period. */
    private static final int PERIOD = 6;
    /** Column of the lock time. */
    private static final int LOCK = 7;
    /** Column of the priority. */
    private static final int PRIORITY = 8;
    /** Column of the effects: the name of the instrument. */
    private static final int NAME = 3;
    /** Column of the effects: the bytes of the sample. */
    private static final int BYTES = 9;
    /** Column of the instruments: the name. */
    private static final int INSTRUMENT_NAME = 2;
    /** Column of the instruments: the type, {@value #SAMPLED} for a sample. */
    private static final int INSTRUMENT_TYPE = 3;
    /** Column of the instruments: the sample. */
    private static final int INSTRUMENT_SAMPLE = 4;
    /** Type of an instrument that plays a sample. */
    private static final String SAMPLED = "0";
    /** Module of the boss music of the worlds 1 and 4 (audio.md, "Which music plays when"). */
    static final String BOSS_MODULE = "1_e";
    /** Module of the world whose boss plays the music of {@value #BOSS_MODULE}: world 4. */
    static final String BOSS_WORLD_MODULE = "4_x";
    /** First effect of a world (14 to 72): the effects 0 to 13 are common (audio.md, "Which instrument"). */
    static final int FIRST_WORLD_EFFECT = 14;
    /** Folder of the sounds. */
    private static final String SOUNDS = "sounds";
    /** Folder of the music. */
    private static final String MUSIC = "music";
    /** Name of the replay program. */
    private static final String REPLAY = "replay.bin";
    /** Extension of a music module of the game. */
    private static final String EXTENSION = ".sa";
    /** Size of the header of a module with a table of 8 offsets only. */
    private static final int SHORT_HEADER = 32;
    /** Number of offsets of the table of a module. */
    private static final int OFFSETS = 8;
    /** Size of the bytes between the table and the subsongs of a module of the original. */
    private static final int HEADER_GAP = 8;
    /** Words of a song in the table of a module. */
    private static final int SONG_WORDS = 6;
    /** Bytes of a song in the table of a module. */
    private static final int SONG_BYTES = SONG_WORDS * Short.BYTES;
    /** Name of the member of the modules. */
    private static final String MODULES = "modules";
    /** Name of the member of a module. */
    private static final String MODULE = "module";
    /** Name of the member of a file. */
    private static final String FILE = "file";
    /** Separator of a folder. */
    private static final String SLASH = "/";
    /** Extension of a module of the original. */
    private static final String ORIGINAL_EXTENSION = ".mus";
    /** Author of what was made for the remake. */
    private static final String COMPOSED = "Composed with Claude for the owner of this repository, 2026";
    /** License of what was made for the remake. */
    private static final String GPL = "GPL-3.0-or-later";
    /** Name of the new module, not of the original. */
    private static final String NEW_MODULE = "underworld";
    /**
     * Name of the new module of the desert, with samples of the original ({@code original/provenance.json}): its song
     * is read from its own table, {@code songs.tsv} being of the original.
     */
    private static final String DESERT_MODULE = "desert";
    /** Name of the member of the effects of a module of sounds, and of the module of sounds of a module of music. */
    private static final String EFFECTS = "effects";
    /**
     * The module of sounds of world 2: the only one with the effect of the urchin of Underworld, and a module from
     * which the two modules written for the remake take samples.
     */
    private static final String EFFECT_MODULE = "2-x";
    /**
     * The module of sounds of the effects heard while a module written for the remake plays, which holds no instrument
     * of an effect (docs/remake/sound.md, "Effects of a stage").
     */
    private static final Map<String, String> EFFECT_MODULES = Map.of(NEW_MODULE,
                                                                     EFFECT_MODULE,
                                                                     DESERT_MODULE,
                                                                     EFFECT_MODULE);

    /**
     * Create the converter.
     */
    public SoundConverter()
    {
        super();
    }

    /**
     * Get the name of a module for the files of the game.
     * 
     * @param module The name in the original, such as {@code 1_x}.
     * @return The name with hyphens, such as {@code 1-x}.
     */
    public static String name(String module)
    {
        return module.replace('_', '-');
    }

    @Override
    public String getName()
    {
        return CONVERTER_NAME;
    }

    @Override
    public void convert(Path original, Output output) throws IOException
    {
        final Map<String, List<String>> files = new TreeMap<>();
        convertSounds(new EffectFiles(original.resolve(SOUNDS), original.resolve(MUSIC), output, files),
                      original.resolve(SOUNDS),
                      output,
                      files);
        files.put(RainLoops.FOLDER, RainLoops.write(output));
        convertMusic(original.resolve(MUSIC), original.resolve("sounds/songs.tsv"), output, files);
        for (final Map.Entry<String, List<String>> folder : files.entrySet())
        {
            output.write(folder.getKey() + "/provenance.json", provenance(folder.getKey(), folder.getValue()));
        }
    }

    /**
     * Convert the effects.
     * 
     * @param effects The files of the effects.
     * @param folder The folder {@code original/sounds}.
     * @param output The output.
     * @param files The files written by folder, completed.
     * @throws IOException If a file cannot be read or written.
     */
    private static void convertSounds(EffectFiles effects,
                                      Path folder,
                                      Output output,
                                      Map<String, List<String>> files) throws IOException
    {
        final Map<String, List<String[]>> modules = new TreeMap<>();
        for (final String[] row : Tables.rows(folder.resolve("effects.tsv")))
        {
            modules.computeIfAbsent(row[0], m -> new ArrayList<>()).add(row);
        }
        addBossEffects(modules, Tables.rows(folder.resolve("instruments.tsv")));
        SpikeEffects.add(modules);
        AmbienceEffects.add(modules);
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionheart.sounds");
        writer.name(VERSION).value(1);
        writer.name("clock").value(PAULA_CLOCK);
        writer.name(MODULES).beginArray();
        for (final Map.Entry<String, List<String[]>> module : modules.entrySet())
        {
            final String name = name(module.getKey());
            writer.beginObject();
            writer.name(MODULE).value(name);
            writer.name(EFFECTS).beginArray();
            for (final String[] row : module.getValue())
            {
                writeEffect(writer, effects, row);
            }
            writer.endArray();
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
        output.write("sounds/sounds.json", writer.toBytes());
        files.computeIfAbsent(SOUNDS, f -> new ArrayList<>()).add("sounds.json");
    }

    /**
     * Add to the module of the boss the effects of the world whose boss plays its music (audio.md, "Which instrument"):
     * after the switch to the boss music in 4_1 the module is {@value #BOSS_MODULE}, so any effect of world 4 that is
     * still asked plays the instrument of that number of {@value #BOSS_MODULE}, at its note. Effect 46 (boss 4 is hit)
     * is meant for it: instrument 20 of {@value #BOSS_MODULE}, the sound of effect 21, at note 45. Only the effects
     * of the world ({@value #FIRST_WORLD_EFFECT} and above) that the module lacks, whose instrument it has.
     * 
     * @param modules The rows of the effects by module, completed and kept in the order of the effects.
     * @param instruments The rows of the instruments of every module.
     */
    static void addBossEffects(Map<String, List<String[]>> modules, List<String[]> instruments)
    {
        final List<String[]> boss = modules.get(BOSS_MODULE);
        final List<String[]> world = modules.get(BOSS_WORLD_MODULE);
        if (boss == null || world == null)
        {
            return;
        }
        final Map<Integer, String[]> own = new TreeMap<>();
        for (final String[] row : instruments)
        {
            if (BOSS_MODULE.equals(row[0]))
            {
                own.put(Integer.valueOf(row[1]), row);
            }
        }
        final Map<Integer, String[]> effects = new TreeMap<>();
        for (final String[] row : boss)
        {
            effects.put(Integer.valueOf(row[EFFECT]), row);
        }
        for (final String[] row : world)
        {
            final Integer effect = Integer.valueOf(row[EFFECT]);
            final String[] instrument = own.get(Integer.valueOf(row[INSTRUMENT]));
            if (effect.intValue() >= FIRST_WORLD_EFFECT && !effects.containsKey(effect) && instrument != null)
            {
                effects.put(effect, toBoss(row, instrument));
            }
        }
        boss.clear();
        boss.addAll(effects.values());
    }

    /**
     * Get the row of an effect of the world played by the instrument of the same number of the module of the boss.
     * 
     * @param row The row of the effect in the module of the world.
     * @param instrument The row of the instrument in the module of the boss.
     * @return The row of the effect in the module of the boss.
     */
    private static String[] toBoss(String[] row, String[] instrument)
    {
        final String[] added = row.clone();
        added[0] = BOSS_MODULE;
        added[NAME] = instrument[INSTRUMENT_NAME];
        added[SAMPLE] = SAMPLED.equals(instrument[INSTRUMENT_TYPE]) ? instrument[INSTRUMENT_SAMPLE] : "";
        added[BYTES] = "";
        return added;
    }

    /**
     * Write an effect, and the file of its sample or of its synthetic instrument.
     * 
     * @param writer The writer.
     * @param effects The files of the effects.
     * @param row The row of the effect, whose module holds its instrument.
     * @throws IOException If a file cannot be read or written.
     */
    private static void writeEffect(JsonWriter writer, EffectFiles effects, String[] row) throws IOException
    {
        final String module = row[0];
        final int period = Integer.parseInt(row[PERIOD]);
        final int note = Integer.parseInt(row[NOTE]);
        final int rate = (int) Math.round((double) PAULA_CLOCK / period);
        writer.beginObject();
        writer.name("effect").value(Integer.parseInt(row[EFFECT]));
        writer.name("note").value(note);
        writer.name("period").value(period);
        writer.name("rate").value(rate);
        writer.name("lock").value(Integer.parseInt(row[LOCK]));
        writer.name("priority").value(Integer.parseInt(row[PRIORITY]));
        final EffectFiles.Written written;
        if (row[SAMPLE].isEmpty())
        {
            written = effects.synthetic(module, Integer.parseInt(row[INSTRUMENT]), period, note);
        }
        else
        {
            written = effects.sample(module,
                                     Integer.parseInt(row[SAMPLE]),
                                     period,
                                     note,
                                     AmbienceEffects.getVolume(row));
        }
        writer.name(FILE).value(written.file());
        writer.name("length").value(written.length());
        writer.endObject();
    }

    /**
     * Convert the music.
     * 
     * @param folder The folder {@code original/music}.
     * @param songs The file {@code songs.tsv}.
     * @param output The output.
     * @param files The files written by folder, completed.
     * @throws IOException If a file cannot be read or written.
     */
    private static void convertMusic(Path folder,
                                     Path songs,
                                     Output output,
                                     Map<String, List<String>> files) throws IOException
    {
        final List<String[]> rows = Tables.rows(songs);
        final List<String> modules;
        try (Stream<Path> found = Files.list(folder))
        {
            modules = found.map(f -> f.getFileName().toString())
                 .filter(f -> f.endsWith(ORIGINAL_EXTENSION))
                 .map(f -> f.substring(0, f.length() - ORIGINAL_EXTENSION.length()))
                 .sorted()
                 .toList();
        }
        final List<String> written = files.computeIfAbsent(MUSIC, f -> new ArrayList<>());
        final JsonWriter writer = new JsonWriter();
        writer.beginObject();
        writer.name(FORMAT).value("lionheart.music");
        writer.name(VERSION).value(1);
        writer.name("player").value(REPLAY);
        writer.name(MODULES).beginArray();
        for (final String module : modules)
        {
            final String file = name(module) + EXTENSION;
            output.write(MUSIC + SLASH + file, module(Files.readAllBytes(folder.resolve(module + ORIGINAL_EXTENSION))));
            written.add(file);
            writer.beginObject();
            writer.name(MODULE).value(name(module));
            writer.name(FILE).value(file);
            if (EFFECT_MODULES.containsKey(module))
            {
                writer.name(EFFECTS).value(EFFECT_MODULES.get(module));
            }
            writeSongs(writer, module, rows, folder);
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
        output.write(MUSIC + SLASH + REPLAY, Files.readAllBytes(folder.resolve(REPLAY)));
        output.write("music/music.json", writer.toBytes());
        written.add(REPLAY);
        written.add("music.json");
    }

    /**
     * Get a module with the header the decoder expects: a table of 8 offsets followed by 8 bytes, 40 bytes, as in
     * every module of the original. A module with a table of 8 offsets only, such as the first version of Underworld,
     * gets the 8 bytes (zeros) and each offset increased by 8. Any other module is returned as it is.
     * 
     * @param module The bytes of the module.
     * @return The bytes of the module with a header of 40 bytes.
     */
    static byte[] module(byte[] module)
    {
        final ByteBuffer in = ByteBuffer.wrap(module);
        final byte[] result;
        if (in.getInt(0) == SHORT_HEADER)
        {
            final ByteBuffer out = ByteBuffer.allocate(module.length + HEADER_GAP);
            for (int i = 0; i < OFFSETS; i++)
            {
                out.putInt(in.getInt(i * Integer.BYTES) + HEADER_GAP);
            }
            out.position(SHORT_HEADER + HEADER_GAP);
            out.put(module, SHORT_HEADER, module.length - SHORT_HEADER);
            result = out.array();
        }
        else
        {
            result = module;
        }
        return result;
    }

    /**
     * Write the songs of a module: those of {@code songs.tsv}, or those of its own table for the module of the desert.
     * 
     * @param writer The writer.
     * @param module The name of the module.
     * @param rows The rows of {@code songs.tsv}.
     * @param folder The folder {@code original/music}.
     * @throws IOException If the module cannot be read.
     */
    private static void writeSongs(JsonWriter writer, String module, List<String[]> rows, Path folder)
            throws IOException
    {
        writer.name("songs").beginArray();
        for (final String[] row : rows)
        {
            if (row[0].equals(module))
            {
                writeSong(writer, row);
            }
        }
        if (module.equals(DESERT_MODULE))
        {
            for (final String[] row : songs(module, Files.readAllBytes(folder.resolve(module + ORIGINAL_EXTENSION))))
            {
                writeSong(writer, row);
            }
        }
        writer.endArray();
    }

    /**
     * Read the songs of a module from its own table, in the columns of {@code songs.tsv}: the table of the songs goes
     * from the first offset of the header to the second one, each song of 6 words: speed, rows, first, last and loop
     * positions, tempo.
     * 
     * @param module The name of the module.
     * @param bytes The bytes of the module.
     * @return The rows: module, song, speed, rows, first, last, loop, tempo.
     */
    static List<String[]> songs(String module, byte[] bytes)
    {
        final ByteBuffer in = ByteBuffer.wrap(bytes);
        final int first = in.getInt(0);
        final int end = in.getInt(Integer.BYTES);
        final List<String[]> songs = new ArrayList<>();
        for (int offset = first; offset + SONG_BYTES <= end; offset += SONG_BYTES)
        {
            final String[] row = new String[SONG_WORDS + 2];
            row[0] = module;
            row[1] = String.valueOf(songs.size());
            for (int i = 0; i < SONG_WORDS; i++)
            {
                row[i + 2] = String.valueOf(Short.toUnsignedInt(in.getShort(offset + i * Short.BYTES)));
            }
            songs.add(row);
        }
        return songs;
    }

    /**
     * Write a song.
     * 
     * @param writer The writer.
     * @param row The row of {@code songs.tsv}.
     */
    private static void writeSong(JsonWriter writer, String[] row)
    {
        final String[] names = {"song", "speed", "rows", "first", "last", "loop", "tempo"};
        writer.beginObject();
        for (int i = 0; i < names.length; i++)
        {
            writer.name(names[i]).value(Integer.parseInt(row[i + 1]));
        }
        writer.name("track").value((long) Integer.parseInt(row[1]) + 1);
        writer.endObject();
    }

    /**
     * Write the provenance of a folder.
     * 
     * @param folder The folder.
     * @param names The files of the folder.
     * @return The bytes.
     */
    private static byte[] provenance(String folder, List<String> names)
    {
        final Map<String, Provenance.Origin> files = new TreeMap<>();
        for (final String name : names)
        {
            files.put(name, origin(folder, name));
        }
        return Provenance.bytes(files);
    }

    /**
     * Get the origin of a file of the sounds: its data is new, its sounds are of the original or new.
     * 
     * @param folder The folder of the file.
     * @param name The name of the file.
     * @return The origin.
     */
    private static Provenance.Origin origin(String folder, String name)
    {
        final boolean rain = RainLoops.FOLDER.equals(folder);
        if (rain || name.endsWith(".json"))
        {
            return new Provenance.Origin(rain ? COMPOSED : "Byron 3D Games Studio",
                                         GPL,
                                         rain ? RainLoops.COMMENT : "Converted from original/");
        }
        final String author;
        String license = Provenance.THALION_LICENSE;
        String comment = Provenance.FROM_ORIGINAL;
        if (name.startsWith(NEW_MODULE) || (SOUNDS + SLASH + NEW_MODULE).equals(folder))
        {
            author = COMPOSED;
        }
        else if (name.startsWith(DESERT_MODULE))
        {
            author = COMPOSED + ". Strings, plucked notes, drums: " + Provenance.THALION;
            license = GPL + " AND " + Provenance.THALION_LICENSE;
            comment = "Converted from original/. The music under the licence of the code of the remake, by decision of"
                      + " the repository owner (docs/remake/desert.md, \"Decisions\"); the samples: all rights"
                      + " reserved by their holders";
        }
        else
        {
            author = Provenance.THALION;
        }
        return new Provenance.Origin(author, license, comment);
    }
}
