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
package com.b3dgs.lionheart.desktop;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.audio.javasound.JavaSoundBackend;
import com.b3dgs.lionengine.input.InputDevice;
import com.b3dgs.lionengine.input.awt.AwtInput;
import com.b3dgs.lionengine.input.sdl.SdlGamepads;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.platform.awt.AwtPlatform;
import com.b3dgs.lionengine.resources.FileStorageProvider;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionheart.core.DataFolder;
import com.b3dgs.lionheart.input.DeviceSet;
import com.b3dgs.lionheart.scene.DeveloperMode;
import com.b3dgs.lionheart.scene.Launch;

/**
 * What the desktop launcher gives the game: the keyboard and the mouse of the window, the gamepads, the sound line, the
 * storage of the player, the clock of the system, and the folder of the screenshots of the key F12 in the pictures
 * folder of the user (owner, 2026-12-21).
 */
final class DesktopLaunch
{
    /** Folder of the screenshots in the pictures folder of the user. */
    static final String SCREENSHOTS = "Lionheart Remake";
    /** Pictures folder in the home folder, without an XDG configuration. */
    static final String PICTURES = "Pictures";
    /** Name of the pictures folder in the XDG user folders. */
    static final String XDG_PICTURES = "XDG_PICTURES_DIR";
    /** Folder of the XDG configuration. */
    static final String XDG_CONFIG = "XDG_CONFIG_HOME";
    /** File of the XDG user folders in the configuration folder. */
    static final String USER_DIRS = "user-dirs.dirs";

    /** Extension of the started archive. */
    private static final String JAR = ".jar";
    /** Folder of the archive in a packaged application (jpackage). */
    private static final String APP = "app";
    /** Extension of the configuration of the launcher in that folder. */
    private static final String CONFIGURATION = ".cfg";
    /** Folder above {@value #APP} in a packaged application on Linux. */
    private static final String LIBRARIES = "lib";

    /**
     * Get the data folder of the player (requirement G7): {@value DataFolder#NAME} beside the application, found from
     * where the code of the launcher is, never from the working directory. That is the folder of the started JAR; in a
     * packaged application, whose JAR is in its own folder {@value #APP} (under {@value #LIBRARIES} on Linux), the root
     * of the application.
     * 
     * @param code The location of the code of the launcher, {@code null} when it is not known.
     * @param log The log, told of a location that cannot be read.
     * @return The folder, which may not exist; {@code null} if the code is not a JAR file (a class folder of the
     *         development and the tests) or its location cannot be read.
     */
    static File getData(URL code, Log log)
    {
        File data = null;
        if (code != null)
        {
            try
            {
                final File jar = Path.of(code.toURI()).toFile().getAbsoluteFile();
                if (jar.isFile() && jar.getName().endsWith(JAR))
                {
                    data = new File(getApplicationFolder(jar.getParentFile()), DataFolder.NAME);
                }
            }
            catch (final URISyntaxException | IllegalArgumentException | FileSystemNotFoundException exception)
            {
                log.log(LogLevel.WARNING, "No data folder: the launcher is not a file of this system", exception);
                data = null;
            }
        }
        return data;
    }

    /**
     * Get the folder of the application, for a JAR in a folder.
     * 
     * @param folder The folder of the JAR.
     * @return The root of a packaged application, else the folder given.
     */
    private static File getApplicationFolder(File folder)
    {
        final String[] configurations = folder.list((parent, name) -> name.endsWith(CONFIGURATION));
        final File above = folder.getParentFile();
        File application = folder;
        if (APP.equals(folder.getName()) && above != null && configurations != null && configurations.length > 0)
        {
            final File root = above.getParentFile();
            application = LIBRARIES.equals(above.getName()) && root != null ? root : above;
        }
        return application;
    }

    /**
     * Create the start of the desktop launcher.
     * 
     * @param platform The platform of the window.
     * @param storage The storage of the options and the saves of the player.
     * @param developer What is added for a developer.
     * @param original {@code true} for the original display.
     * @param refreshRate The refresh rate of the display, hertz, 0 when it is not known.
     * @param log The log of the game; it gets a warning when there is no sound line, the game then plays unheard, and
     *            when the gamepads cannot start, the game then goes on with the keyboard.
     * @return The start.
     */
    static Launch create(AwtPlatform platform,
                         ResourceProvider storage,
                         DeveloperMode developer,
                         boolean original,
                         int refreshRate,
                         Log log)
    {
        return new Launch(inbox -> createDevices(platform, inbox, log),
                          inbox -> JavaSoundBackend.openOrSilent(inbox, log),
                          storage,
                          developer,
                          null,
                          System::nanoTime,
                          Desktop.getMaxFrameRate(original),
                          original,
                          new FileStorageProvider(getScreenshots(System.getenv(),
                                                                 System.getProperty("user.home"),
                                                                 log)),
                          refreshRate,
                          log);
    }

    /**
     * Create the input devices: the keyboard and the mouse of the window, then the slots of the gamepads, which SDL
     * reads; they are plugged in and out while the game runs.
     * 
     * @param platform The platform of the window.
     * @param inbox The inbox of the loop.
     * @param log The log, told when SDL cannot start: there is then no slot, and the game goes on with the keyboard.
     * @return The devices, SDL closed with them.
     */
    static DeviceSet createDevices(AwtPlatform platform, Inbox inbox, Log log)
    {
        return withGamepads(platform, inbox, new AwtInput(platform, inbox), log);
    }

    /**
     * Add the slots of the gamepads to a device.
     * 
     * @param platform The platform, whose focus the gamepads follow.
     * @param inbox The inbox of the loop.
     * @param device The device of the window.
     * @param log The log, told when SDL cannot start.
     * @return The devices, SDL closed with them.
     */
    static DeviceSet withGamepads(Platform platform, Inbox inbox, InputDevice device, Log log)
    {
        final SdlGamepads gamepads = SdlGamepads.openOrNone(platform, inbox, log);
        return DeviceSet.of(device, gamepads, gamepads::close);
    }

    /**
     * Get the folder of the screenshots of the key F12: the folder {@value #SCREENSHOTS} in the pictures folder of the
     * user, {@code XDG_PICTURES_DIR} when set (in the environment, else in {@code user-dirs.dirs} of the XDG
     * configuration), else {@code Pictures} in the home folder, as on Windows and macOS. The folder is created by the
     * first screenshot.
     * 
     * @param environment The environment variables.
     * @param home The home folder of the user.
     * @param log The log, told of user folders that cannot be read.
     * @return The folder.
     */
    static File getScreenshots(Map<String, String> environment, String home, Log log)
    {
        String pictures = environment.get(XDG_PICTURES);
        if (pictures == null || pictures.isBlank())
        {
            final String config = environment.get(XDG_CONFIG);
            final Path folder = config == null || config.isBlank() ? Path.of(home, ".config") : Path.of(config);
            pictures = readUserDirs(folder.resolve(USER_DIRS), home, log);
        }
        final File folder = pictures == null || pictures.isBlank() ? new File(home, PICTURES) : new File(pictures);
        return new File(folder, SCREENSHOTS);
    }

    /**
     * Read the pictures folder in a file of XDG user folders: its line {@code XDG_PICTURES_DIR="$HOME/Pictures"}.
     * 
     * @param dirs The file, {@code user-dirs.dirs}.
     * @param home The home folder of the user, for {@code $HOME}.
     * @param log The log, told of a file that cannot be read.
     * @return The folder, {@code null} if the file or the line is missing.
     */
    static String readUserDirs(Path dirs, String home, Log log)
    {
        String pictures = null;
        if (Files.isReadable(dirs))
        {
            try
            {
                pictures = findPictures(Files.readAllLines(dirs, StandardCharsets.UTF_8), home);
            }
            catch (final IOException exception)
            {
                log.log(LogLevel.WARNING, "No user folders", exception);
            }
        }
        return pictures;
    }

    /**
     * Find the pictures folder in the lines of a file of XDG user folders.
     * 
     * @param lines The lines of {@code user-dirs.dirs}.
     * @param home The home folder of the user, for {@code $HOME}.
     * @return The folder of the first line {@code XDG_PICTURES_DIR=}, {@code null} if there is none.
     */
    private static String findPictures(List<String> lines, String home)
    {
        for (final String line : lines)
        {
            final String trimmed = line.trim();
            if (trimmed.startsWith(XDG_PICTURES + "="))
            {
                return trimmed.substring(XDG_PICTURES.length() + 1).replace("\"", "").replace("$HOME", home);
            }
        }
        return null;
    }

    /**
     * Private constructor.
     */
    private DesktopLaunch()
    {
        throw new UnsupportedOperationException();
    }
}
