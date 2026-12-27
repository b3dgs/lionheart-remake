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
package com.b3dgs.lionheart.convert;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionheart.gallery.Contents;

/**
 * Test {@link Convert}: its command line, the rule "converted files are written again, never edited" through
 * {@code --check}, the same bytes for the same input, and the converted resources of the game up to date.
 */
final class ConvertTest
{
    /** The original material of the repository. */
    private static final Path ORIGINAL = Path.of("..", "original");
    /** The resources of the game. */
    private static final Path RESOURCES = Path.of("..", "game", "src", "main", "resources");

    /**
     * Run the command line.
     * 
     * @param converters The converters it knows.
     * @param args The arguments.
     * @return The exit code, then the output.
     */
    private static String[] launch(List<Converter> converters, String... args)
    {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        final int code;
        try (PrintStream stream = new PrintStream(bytes, true, StandardCharsets.UTF_8))
        {
            code = Convert.launch(args, stream, stream, converters);
        }
        return new String[]
        {
            String.valueOf(code), bytes.toString(StandardCharsets.UTF_8)
        };
    }

    /**
     * Read every file under a folder.
     * 
     * @param folder The folder.
     * @return The content of each file by its path from the folder, one character for each byte (pictures included).
     * @throws IOException If a file cannot be read.
     */
    private static Map<String, String> read(Path folder) throws IOException
    {
        final Map<String, String> files = new LinkedHashMap<>();
        try (Stream<Path> paths = Files.walk(folder))
        {
            for (final Path path : paths.filter(Files::isRegularFile).sorted().toList())
            {
                files.put(folder.relativize(path).toString().replace('\\', '/'),
                          Files.readString(path, StandardCharsets.ISO_8859_1));
            }
        }
        return files;
    }

    /**
     * Test the constructor.
     * 
     * @throws ReflectiveOperationException If the constructor is not found.
     */
    @Test
    void testConstructorPrivate() throws ReflectiveOperationException
    {
        final Constructor<Convert> constructor = Convert.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        final InvocationTargetException exception = assertThrows(InvocationTargetException.class,
                                                                 constructor::newInstance);
        assertInstanceOf(UnsupportedOperationException.class, exception.getCause());
    }

    /**
     * Test the help: every converter named, exit 0.
     */
    @Test
    void testHelp()
    {
        final String[] result = launch(Converters.create(), "help");

        assertEquals("0", result[0], result[1]);
        assertTrue(result[1].contains("--check"), result[1]);
        for (final String converter : Contents.CONVERTERS)
        {
            assertTrue(result[1].contains(converter), result[1]);
        }
    }

    /**
     * Test the usage errors: exit 2 with the help.
     * 
     * @param folder A folder.
     */
    @Test
    void testUsageErrors(@TempDir Path folder)
    {
        final String[][] errors =
        {
            {}, {
                "unknown"
            }, {
                "all", "--bad"
            }, {
                "all", "--original"
            }, {
                "level", "--original", folder.resolve("none").toString()
            }, {
                "level", "--original", folder.toString(), "--resources", folder.resolve("none").toString()
            }
        };
        for (final String[] args : errors)
        {
            final String[] result = launch(Converters.create(), args);

            assertEquals("2", result[0], String.join(" ", args) + ": " + result[1]);
        }
    }

    /**
     * Test the registry: one converter per name of the gallery, in its order, each in its own package.
     */
    @Test
    void testRegistry()
    {
        final List<String> names = new ArrayList<>();
        for (final Converter converter : Converters.create())
        {
            names.add(converter.getName());
            assertEquals(Converters.class.getPackageName() + "." + converter.getName(),
                         converter.getClass().getPackageName());
        }
        assertEquals(Contents.CONVERTERS, names);
    }

    /**
     * Test the rule "converted files are written again, never edited": a conversion writes the files and their list,
     * {@code --check} passes on them, then finds a file edited by hand, a file missing and a file no longer converted,
     * which the next conversion removes.
     * 
     * @param original The original material.
     * @param resources The resources.
     * @throws IOException If a file cannot be written.
     */
    @Test
    void testCheck(@TempDir Path original, @TempDir Path resources) throws IOException
    {
        final Map<String, String> written = new LinkedHashMap<>();
        written.put("a/one.json", "1");
        written.put("a/two.json", "2");
        final List<Converter> converters = List.of(new Fake("level", written), new Fake("picture", Map.of()));
        final String[] where =
        {
            "--original", original.toString(), "--resources", resources.toString()
        };
        final String[] all = Stream.concat(Stream.of("all"), Stream.of(where)).toArray(String[]::new);
        final String[] check = Stream.concat(Stream.of(all), Stream.of("--check")).toArray(String[]::new);

        assertEquals("0", launch(converters, all)[0]);
        assertEquals("1", read(resources).get("a/one.json"));
        assertTrue(read(resources).get("gallery/level.json").contains("a/two.json"));
        assertTrue(read(resources).containsKey("gallery/provenance.json"));
        assertEquals("0", launch(converters, check)[0], launch(converters, check)[1]);

        Files.writeString(resources.resolve("a/one.json"), "edited");
        Files.delete(resources.resolve("gallery/picture.json"));
        String[] result = launch(converters, check);

        assertEquals("1", result[0], result[1]);
        assertTrue(result[1].contains("Differs from its converter: a/one.json"), result[1]);
        assertTrue(result[1].contains("Missing in the resources: gallery/picture.json"), result[1]);
        assertEquals("edited", read(resources).get("a/one.json"), "The check changes nothing");

        written.remove("a/two.json");
        result = launch(converters, "level", "--check", where[0], where[1], where[2], where[3]);
        assertEquals("1", result[0], result[1]);
        assertTrue(result[1].contains("No longer converted: a/two.json"), result[1]);

        result = launch(converters, all);
        assertEquals("0", result[0], result[1]);
        assertTrue(result[1].contains("Removed a/two.json"), result[1]);
        assertFalse(Files.exists(resources.resolve("a/two.json")));
        assertEquals("1", read(resources).get("a/one.json"));
        assertEquals("0", launch(converters, check)[0]);
    }

    /**
     * Test a file moved from a converter to another one: the file written is kept, in a full run and in a run of the
     * former converter alone.
     * 
     * @param original The original material.
     * @param resources The resources.
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testMovedFile(@TempDir Path original, @TempDir Path resources) throws IOException
    {
        final Map<String, String> first = new LinkedHashMap<>();
        first.put("a/moved.json", "1");
        final Map<String, String> second = new LinkedHashMap<>();
        final List<Converter> converters = List.of(new Fake("level", first), new Fake("picture", second));
        final String[] where =
        {
            "--original", original.toString(), "--resources", resources.toString()
        };
        final String[] all = Stream.concat(Stream.of("all"), Stream.of(where)).toArray(String[]::new);
        assertEquals("0", launch(converters, all)[0]);

        first.clear();
        second.put("a/moved.json", "1");
        String[] result = launch(converters, all);

        assertEquals("0", result[0], result[1]);
        assertEquals("1", read(resources).get("a/moved.json"), result[1]);

        second.clear();
        first.put("a/moved.json", "1");
        assertEquals("0", launch(converters, all)[0]);
        first.clear();
        result = launch(converters, "picture", where[0], where[1], where[2], where[3]);
        assertEquals("0", result[0], result[1]);
        result = launch(converters, "level", where[0], where[1], where[2], where[3]);
        assertEquals("0", result[0], result[1]);
        assertFalse(Files.exists(resources.resolve("a/moved.json")), "no list names it any more");

        first.put("a/kept.json", "2");
        assertEquals("0", launch(converters, all)[0]);
        second.put("a/kept.json", "2");
        assertEquals("0", launch(converters, "picture", where[0], where[1], where[2], where[3])[0]);
        first.clear();
        result = launch(converters, "level", where[0], where[1], where[2], where[3]);
        assertEquals("0", result[0], result[1]);
        assertEquals("2", read(resources).get("a/kept.json"), "still in the list of the other converter");
    }

    /**
     * Test a failure of a converter on malformed data: exit 2 with its message.
     * 
     * @param original The original material.
     * @param resources The resources.
     */
    @Test
    void testMalformedInput(@TempDir Path original, @TempDir Path resources)
    {
        final RuntimeException[] failures =
        {
            new IllegalStateException("bad row"), new DefinitionException("bad definition", "a.json", "x"),
            new IndexOutOfBoundsException("short file"), new java.nio.BufferUnderflowException()
        };
        for (final RuntimeException failure : failures)
        {
            final Converter converter = new Converter()
            {
                @Override
                public String getName()
                {
                    return "level";
                }

                @Override
                public void convert(Path source, Output output)
                {
                    throw failure;
                }
            };
            final String[] result = launch(List.of(converter),
                                           "all",
                                           "--original",
                                           original.toString(),
                                           "--resources",
                                           resources.toString());

            assertEquals("2", result[0], result[1]);
            assertTrue(result[1].contains("Conversion failed: "), result[1]);
        }
    }

    /**
     * Test that each converter writes the same bytes for the same input.
     * 
     * @param first The resources of the first run.
     * @param second The resources of the second run.
     * @throws IOException If a file cannot be read.
     */
    @Test
    void testSameBytes(@TempDir Path first, @TempDir Path second) throws IOException
    {
        for (final Converter converter : Converters.create())
        {
            assertEquals("0",
                         launch(Converters.create(),
                                converter.getName(),
                                "--original",
                                ORIGINAL.toString(),
                                "--resources",
                                first.toString())[0]);
            assertEquals("0",
                         launch(Converters.create(),
                                converter.getName(),
                                "--original",
                                ORIGINAL.toString(),
                                "--resources",
                                second.toString())[0]);
            assertEquals(read(first), read(second), converter.getName());
        }
    }

    /**
     * Test that the converted resources of the game are those the converters write: no converted file edited.
     */
    @Test
    void testGameResources()
    {
        final String[] result = launch(Converters.create(),
                                       "all",
                                       "--check",
                                       "--original",
                                       ORIGINAL.toString(),
                                       "--resources",
                                       RESOURCES.toString());

        assertEquals("0", result[0], result[1]);
    }

    /**
     * Test that the names of the converted files do not follow the default locale, one with its own digits included.
     */
    @Test
    void testDefaultLocale()
    {
        final Locale locale = Locale.getDefault(Locale.Category.FORMAT);
        Locale.setDefault(Locale.Category.FORMAT, Locale.forLanguageTag("ar-EG-u-nu-arab"));
        try
        {
            for (final String converter : new String[]
            {
                "sound", "picture"
            })
            {
                final String[] result = launch(Converters.create(),
                                               converter,
                                               "--check",
                                               "--original",
                                               ORIGINAL.toString(),
                                               "--resources",
                                               RESOURCES.toString());

                assertEquals("0", result[0], result[1]);
            }
        }
        finally
        {
            Locale.setDefault(Locale.Category.FORMAT, locale);
        }
    }

    /**
     * Test that the module is never shipped: no launcher, editor or game build depends on it.
     * 
     * @throws IOException If a build file cannot be read.
     */
    @Test
    void testNeverShipped() throws IOException
    {
        for (final Path build : new Path[]
        {
            Path.of("..", "game", "pom.xml"),
            Path.of("..", "desktop", "pom.xml"),
            Path.of("..", "editor", "pom.xml"),
            Path.of("..", "android", "build.gradle.kts")
        })
        {
            final String text = Files.readString(build, StandardCharsets.UTF_8);
            assertFalse(text.contains("lionheart-remake-convert"), build.toString());
            assertFalse(text.contains("convert/src"), build.toString());
        }
    }

    /**
     * A converter that writes given files.
     */
    private static final class Fake implements Converter
    {
        /** The name. */
        private final String name;
        /** The files it writes, by path. */
        private final Map<String, String> files;

        /**
         * Create the converter.
         * 
         * @param name The name.
         * @param files The files it writes, by path, read at each conversion.
         */
        private Fake(String name, Map<String, String> files)
        {
            this.name = name;
            this.files = files;
        }

        @Override
        public String getName()
        {
            return name;
        }

        @Override
        public void convert(Path original, Output output) throws IOException
        {
            for (final Map.Entry<String, String> file : files.entrySet())
            {
                output.write(file.getKey(), file.getValue().getBytes(StandardCharsets.UTF_8));
            }
        }
    }
}
