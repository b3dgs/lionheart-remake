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
package com.b3dgs.lionheart.editor.theme;

import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * The generator of the themes on the files of the game: a theme, its pictures and the choices it is made from, kept
 * beside it ({@link ThemeChoices}). It never writes over a file changed by hand unless told to: a file is as made when
 * it is the one its kept choices give.
 * 
 * <p>
 * Run {@code java -cp editor/target/lionheart-remake-editor.jar com.b3dgs.lionheart.editor.theme.ThemeTool
 * game/src/main/resources worlds/custom/theme/dusk.json} from the root to make a theme again from its kept choices,
 * with {@code --hour}, {@code --warmth}, {@code --contrast}, {@code --base}, {@code --limits} or {@code --ambience}
 * to change them, {@code --force} to lose the changes made by hand, {@code --check} to check a theme and write nothing.
 * </p>
 */
public final class ThemeTool
{
    /** Option of the hour. */
    private static final String HOUR = "--hour";
    /** Between two names of a choice. */
    private static final String OR = "|";
    /** How to run the tool. */
    private static final String USAGE = "Usage: ThemeTool <data folder> <theme file key> [--hour "
                                        + String.join(OR, Hour.names())
                                        + "] [--warmth <-1 to 1>] [--contrast <0 to 1>] [--base <theme file key>]"
                                        + " [--limits on|off] [--ambience "
                                        + String.join(OR, ThemeAmbiences.names())
                                        + "] [--force] | --check";
    /** Arguments before the options. */
    private static final int ARGS = 2;
    /** Option to write over the changes made by hand. */
    private static final String FORCE = "--force";
    /** Option to check a theme only. */
    private static final String CHECK = "--check";

    /**
     * Make a theme, or check it, then exit with the code 1 if it is refused or out of the limits.
     * 
     * @param args The data folder of the game, the theme file, then the options.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        boolean done = false;
        try (PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8))
        {
            done = run(args, out);
        }
        catch (final IllegalArgumentException exception)
        {
            Logger.getLogger(ThemeTool.class.getName()).severe(exception.getMessage());
        }
        catch (final IOException exception)
        {
            Logger.getLogger(ThemeTool.class.getName()).log(Level.SEVERE, "Theme not written", exception);
        }
        if (!done)
        {
            Runtime.getRuntime().exit(1);
        }
    }

    /**
     * Run the tool.
     * 
     * @param args The arguments.
     * @param out The output.
     * @return {@code true} if the theme was made or is inside the limits, {@code false} if not.
     * @throws IOException If a file cannot be read or written.
     * @throws IllegalArgumentException If the arguments are refused, or the choices give a theme out of the limits.
     */
    static boolean run(String[] args, PrintStream out) throws IOException
    {
        if (args.length < ARGS || !args[1].endsWith(ThemeMaker.JSON))
        {
            throw new IllegalArgumentException(USAGE);
        }
        final ThemeFiles files = new ThemeFiles(new File(args[0]));
        final ResourceKey theme = new ResourceKey(args[1]);
        final List<String> options = new ArrayList<>(Arrays.asList(args).subList(ARGS, args.length));
        if (options.equals(List.of(CHECK)))
        {
            return check(files, theme, out);
        }
        return make(files, theme, options, out);
    }

    /**
     * Check a theme.
     * 
     * @param files The files of the themes.
     * @param theme The theme file.
     * @param out The output.
     * @return {@code true} if it is inside the limits of the Amiga.
     */
    private static boolean check(ThemeFiles files, ResourceKey theme, PrintStream out)
    {
        final List<AmigaLimits.Excess> excess = files.check(theme);
        excess.forEach(one -> out.println(one.getMessage()));
        out.println(theme.path() + ", out of the limits of the Amiga: " + excess.size());
        return excess.isEmpty();
    }

    /**
     * Make a theme from its kept choices, changed by the options.
     * 
     * @param files The files of the themes.
     * @param theme The theme file.
     * @param options The options.
     * @param out The output.
     * @return {@code true} if it was made, {@code false} if a file was changed by hand.
     * @throws IOException If a file cannot be read or written.
     */
    private static boolean make(ThemeFiles files, ResourceKey theme, List<String> options, PrintStream out)
            throws IOException
    {
        final boolean force = options.remove(FORCE);
        final ThemeChoices kept = files.getKept(theme);
        final ThemeChoices choices = change(kept == null ? ThemeChoices.DEFAULT : kept, options);
        final List<String> changed = files.make(theme, choices, null, force);
        if (changed.isEmpty())
        {
            files.keep(theme, choices);
            out.println(theme.path() + ", made from " + choices);
        }
        else
        {
            out.println("Changed by hand, not written again without " + FORCE + ": " + String.join(", ", changed));
        }
        return changed.isEmpty();
    }

    /**
     * Change choices by the options of the command.
     * 
     * @param kept The choices kept.
     * @param options The options, each name followed by its value.
     * @return The choices changed.
     * @throws IllegalArgumentException If an option is refused.
     */
    private static ThemeChoices change(ThemeChoices kept, List<String> options)
    {
        ThemeChoices choices = kept;
        for (int i = 0; i < options.size(); i += 2)
        {
            if (i + 1 == options.size())
            {
                throw new IllegalArgumentException(USAGE);
            }
            choices = change(choices, options.get(i), options.get(i + 1));
        }
        return choices;
    }

    /**
     * Change a choice.
     * 
     * @param from The choices.
     * @param option The option.
     * @param value Its value.
     * @return The choices changed.
     * @throws IllegalArgumentException If the option is refused.
     */
    private static ThemeChoices change(ThemeChoices from, String option, String value)
    {
        final Hour hour = HOUR.equals(option) ? Hour.of(value) : from.hour();
        return switch (option)
        {
            case HOUR -> change(from, hour, from.warmth(), from.contrast());
            case "--warmth" -> change(from, hour, Double.parseDouble(value), from.contrast());
            case "--contrast" -> change(from, hour, from.warmth(), Double.parseDouble(value));
            case "--base" -> new ThemeChoices(hour,
                                              from.warmth(),
                                              from.contrast(),
                                              from.limits(),
                                              new ResourceKey(value),
                                              from.ambience());
            case "--limits" -> new ThemeChoices(hour,
                                                from.warmth(),
                                                from.contrast(),
                                                isOn(value),
                                                from.base(),
                                                from.ambience());
            case "--ambience" -> new ThemeChoices(hour,
                                                  from.warmth(),
                                                  from.contrast(),
                                                  from.limits(),
                                                  from.base(),
                                                  value);
            default -> throw new IllegalArgumentException("Not an option: " + option + ". " + USAGE);
        };
    }

    /**
     * Change the colours of choices.
     * 
     * @param from The choices.
     * @param hour The hour.
     * @param warmth The warmth.
     * @param contrast The contrast.
     * @return The choices changed.
     */
    private static ThemeChoices change(ThemeChoices from, Hour hour, double warmth, double contrast)
    {
        return new ThemeChoices(hour, warmth, contrast, from.limits(), from.base(), from.ambience());
    }

    /**
     * Read a switch.
     * 
     * @param value {@code on} or {@code off}.
     * @return {@code true} for {@code on}.
     * @throws IllegalArgumentException If it is neither.
     */
    private static boolean isOn(String value)
    {
        final boolean on = "on".equals(value);
        if (!on && !"off".equals(value))
        {
            throw new IllegalArgumentException(USAGE);
        }
        return on;
    }

    /**
     * No instance.
     */
    private ThemeTool()
    {
        throw new UnsupportedOperationException();
    }
}
