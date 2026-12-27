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

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.BufferUnderflowException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.gallery.Contents;

/**
 * The command line of the converters:
 * {@code java -jar convert/target/lionheart-remake-convert.jar <converter...|all> [--original <dir>]
 * [--resources <dir>] [--check]}, run from the root of the repository.
 * 
 * <p>
 * Each converter named writes its whole output under the resources, then its list
 * {@code gallery/<converter>.json} ({@link Contents}); a file of its former list it no longer writes is removed. With
 * {@code --check}, the converters write into a temporary folder instead, and every file that differs from the
 * resources, is missing there or is no longer written is listed: a converted file edited by hand is found this way.
 * Exit codes: {@value #SUCCESS} done, or no difference; {@value #DIFFERENT} a file differs; {@value #ERROR} a usage,
 * input or output error.
 */
public final class Convert
{
    /** Exit code of a conversion done, or of a check without difference. */
    public static final int SUCCESS = 0;
    /** Exit code of a check that found a difference. */
    public static final int DIFFERENT = 1;
    /** Exit code of a usage, input or output error. */
    public static final int ERROR = 2;
    /** Name of the provenance file of a folder of the resources (scripts/check-assets.py). */
    static final String PROVENANCE = "provenance.json";
    /** Arguments that ask for the help. */
    private static final List<String> HELP = List.of("help", "-h", "--help");
    /** Prefix of the temporary folder. */
    private static final String PREFIX = "lionheart-convert";
    /** Permissions of the temporary folder, for its owner only. */
    private static final String OWNER_ONLY = "rwx------";
    /** Separator of the folders in a key. */
    private static final char SLASH = '/';
    /** The log of the failures. */
    private static final System.Logger LOGGER = System.getLogger(Convert.class.getName());

    /**
     * Run the command line, then exit with its code.
     * 
     * @param args The arguments.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        System.exit(launch(args,
                         new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8),
                         new PrintStream(new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8)));
    }

    /**
     * Run the command line with the converters of the registry.
     * 
     * @param args The arguments.
     * @param out The standard output.
     * @param err The standard error.
     * @return The exit code.
     */
    public static int launch(String[] args, PrintStream out, PrintStream err)
    {
        return launch(args, out, err, Converters.create());
    }

    /**
     * Run the command line with converters.
     * 
     * @param args The arguments.
     * @param out The standard output.
     * @param err The standard error.
     * @param converters The converters it knows.
     * @return The exit code.
     */
    public static int launch(String[] args, PrintStream out, PrintStream err, List<Converter> converters)
    {
        final int code;
        if (args.length == 1 && HELP.contains(args[0]))
        {
            out.print(usage(converters));
            code = SUCCESS;
        }
        else
        {
            code = run(args, out, err, converters);
        }
        return code;
    }

    /**
     * Run the converters, or their check.
     * 
     * @param args The arguments.
     * @param out The standard output.
     * @param err The standard error.
     * @param converters The converters it knows.
     * @return The exit code.
     */
    private static int run(String[] args, PrintStream out, PrintStream err, List<Converter> converters)
    {
        final Arguments arguments = parse(args, err, converters);
        int code = ERROR;
        if (arguments != null)
        {
            try
            {
                if (arguments.check())
                {
                    code = check(arguments, out);
                }
                else
                {
                    convert(arguments, out);
                    code = SUCCESS;
                }
            }
            catch (final IOException | UncheckedIOException | IllegalArgumentException | IllegalStateException
                         | DefinitionException | IndexOutOfBoundsException | BufferUnderflowException
                         | NegativeArraySizeException exception)
            {
                err.println("Conversion failed: " + describe(exception));
            }
        }
        return code;
    }

    /**
     * Read the arguments and check their folders.
     * 
     * @param args The arguments.
     * @param err The standard error, where a refusal is written with the help.
     * @param converters The converters it knows.
     * @return The arguments, {@code null} if refused.
     */
    private static Arguments parse(String[] args, PrintStream err, List<Converter> converters)
    {
        Arguments arguments;
        try
        {
            arguments = Arguments.parse(args, converters);
            if (!Files.isDirectory(arguments.original()) || !Files.isDirectory(arguments.resources()))
            {
                throw new IllegalArgumentException("No folder " + arguments.original() + " or "
                                                   + arguments.resources());
            }
        }
        catch (final IllegalArgumentException exception)
        {
            err.println(describe(exception));
            err.print(usage(converters));
            arguments = null;
        }
        return arguments;
    }

    /**
     * Run the converters into the resources, then remove the files they no longer write.
     * 
     * @param arguments The arguments.
     * @param out The standard output.
     * @throws IOException If a file cannot be read, written or removed.
     */
    private static void convert(Arguments arguments, PrintStream out) throws IOException
    {
        for (final String file : convert(arguments, arguments.resources()))
        {
            Files.deleteIfExists(arguments.resources().resolve(file));
            out.println("Removed " + file);
        }
        out.println("Converted " + arguments.converters().size() + " converters into " + arguments.resources());
    }

    /**
     * Get the help of the command line.
     * 
     * @param converters The converters it knows.
     * @return The help, one line each.
     */
    static String usage(List<Converter> converters)
    {
        final List<String> names = new ArrayList<>();
        for (final Converter converter : converters)
        {
            names.add(converter.getName());
        }
        return String.join(System.lineSeparator(),
                           "Usage: java -jar convert/target/lionheart-remake-convert.jar <converter...|all>"
                                                   + " [--original <dir>] [--resources <dir>] [--check]",
                           "Converters: " + String.join(", ", names) + ".",
                           "  --original <dir>   folder of the original material, default "
                                                   + Arguments.DEFAULT_ORIGINAL,
                           "  --resources <dir>  resources of the game, default " + Arguments.DEFAULT_RESOURCES,
                           "  --check            convert into a temporary folder and list each file that differs",
                           "Exit codes: 0 done or no difference, 1 a file differs, 2 a usage, input or output error.",
                           "");
    }

    /**
     * Run the converters into a folder, each followed by its list, then the provenance of the lists.
     * 
     * @param arguments The arguments.
     * @param target The folder to write into.
     * @return The files of the former lists, in the resources, that no converter writes: not written in this run, and
     *         not named by the list of a converter left out of it.
     * @throws IOException If a file cannot be read or written.
     */
    private static Set<String> convert(Arguments arguments, Path target) throws IOException
    {
        final Set<String> stale = new TreeSet<>();
        final Set<String> kept = new HashSet<>();
        final Set<String> others = new HashSet<>(Contents.CONVERTERS);
        for (final Converter converter : arguments.converters())
        {
            final Output output = new Output(target);
            converter.convert(arguments.original(), output);
            final List<ResourceKey> files = output.getFiles();
            files.forEach(file -> kept.add(file.path()));
            others.remove(converter.getName());
            for (final ResourceKey former : readList(arguments.resources(), converter.getName()))
            {
                if (!files.contains(former) && Files.exists(arguments.resources().resolve(former.path())))
                {
                    stale.add(former.path());
                }
            }
            final Path list = target.resolve(Contents.key(converter.getName()).path());
            Files.createDirectories(list.getParent());
            Files.write(list, new Contents(converter.getName(), files).write());
        }
        Files.write(target.resolve(Contents.FOLDER + PROVENANCE), provenance());
        for (final String other : others)
        {
            readList(arguments.resources(), other).forEach(file -> kept.add(file.path()));
        }
        stale.removeAll(kept);
        return stale;
    }

    /**
     * Create a temporary folder only its owner can access, where the system supports it.
     * 
     * @return The new folder.
     * @throws IOException If the folder cannot be created.
     */
    private static Path temporaryFolder() throws IOException
    {
        final FileAttribute<?>[] attributes;
        if (FileSystems.getDefault().supportedFileAttributeViews().contains("posix"))
        {
            attributes = new FileAttribute<?>[]
            {
                PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString(OWNER_ONLY))
            };
        }
        else
        {
            attributes = new FileAttribute<?>[0];
        }
        return Files.createTempDirectory(PREFIX, attributes);
    }

    /**
     * Convert into a temporary folder and compare with the resources.
     * 
     * @param arguments The arguments.
     * @param out The standard output, where each difference is listed.
     * @return {@link #SUCCESS} without difference, else {@link #DIFFERENT}.
     * @throws IOException If a file cannot be read or written.
     */
    private static int check(Arguments arguments, PrintStream out) throws IOException
    {
        final Path temporary = temporaryFolder();
        try
        {
            final List<String> differences = new ArrayList<>();
            for (final String file : convert(arguments, temporary))
            {
                differences.add("No longer converted: " + file);
            }
            final List<String> files = list(temporary);
            for (final String file : files)
            {
                final Path resource = arguments.resources().resolve(file);
                if (!Files.isRegularFile(resource))
                {
                    differences.add("Missing in the resources: " + file);
                }
                else if (!Arrays.equals(Files.readAllBytes(temporary.resolve(file)), Files.readAllBytes(resource)))
                {
                    differences.add("Differs from its converter: " + file);
                }
            }
            differences.forEach(out::println);
            out.println("Checked " + files.size() + " files: " + differences.size() + " differences");
            return differences.isEmpty() ? SUCCESS : DIFFERENT;
        }
        finally
        {
            delete(temporary);
        }
    }

    /**
     * Read the former list of a converter in the resources.
     * 
     * @param resources The folder of the resources.
     * @param converter The name of the converter.
     * @return The files of the list, empty if there is no list or it is refused.
     * @throws IOException If the list cannot be read.
     */
    private static List<ResourceKey> readList(Path resources, String converter) throws IOException
    {
        final Path list = resources.resolve(Contents.key(converter).path());
        List<ResourceKey> files = List.of();
        if (Files.isRegularFile(list))
        {
            try
            {
                files = Contents.read(new JsonReader().read(Files.readAllBytes(list), list.toString())).files();
            }
            catch (final DefinitionException exception)
            {
                LOGGER.log(System.Logger.Level.WARNING, "List refused, written again: " + list, exception);
                files = List.of();
            }
        }
        return files;
    }

    /**
     * Get the message of a failure, as shown to the user, and keep the failure itself in the debug log.
     * 
     * @param exception The failure.
     * @return The message of the failure.
     */
    private static String describe(Exception exception)
    {
        LOGGER.log(System.Logger.Level.DEBUG, "Failure of the conversion", exception);
        return exception.getMessage() != null ? exception.getMessage() : exception.getClass().getSimpleName();
    }

    /**
     * Get the provenance of the lists of the gallery: generated by this tool.
     * 
     * @return The bytes of the provenance file.
     */
    private static byte[] provenance()
    {
        final List<String> names = new ArrayList<>();
        for (final String converter : Contents.CONVERTERS)
        {
            final String path = Contents.key(converter).path();
            names.add(path.substring(path.lastIndexOf(SLASH) + 1));
        }
        return Provenance.bytes(names, new Provenance.Origin("Byron 3D Games Studio", "GPL-3.0-or-later", null));
    }

    /**
     * List the files under a folder.
     * 
     * @param folder The folder.
     * @return The paths of the files from the folder, with {@code /}, sorted.
     * @throws IOException If the folder cannot be read.
     */
    private static List<String> list(Path folder) throws IOException
    {
        try (Stream<Path> paths = Files.walk(folder))
        {
            return paths.filter(Files::isRegularFile)
                        .map(path -> folder.relativize(path).toString().replace(path.getFileSystem().getSeparator(),
                                                                                "/"))
                        .sorted()
                        .toList();
        }
    }

    /**
     * Delete a folder and its content.
     * 
     * @param folder The folder.
     * @throws IOException If a file cannot be deleted.
     */
    private static void delete(Path folder) throws IOException
    {
        try (Stream<Path> paths = Files.walk(folder))
        {
            for (final Path path : paths.sorted(Comparator.reverseOrder()).toList())
            {
                Files.delete(path);
            }
        }
    }

    /**
     * Private constructor.
     */
    private Convert()
    {
        throw new UnsupportedOperationException();
    }
}
