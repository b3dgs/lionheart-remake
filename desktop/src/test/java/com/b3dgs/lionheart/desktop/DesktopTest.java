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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.awt.EventQueue;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.composition.LaunchOptions;
import com.b3dgs.lionengine.launcher.desktop.DesktopLauncher;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.LogicalSize;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.platform.VerticalSync;
import com.b3dgs.lionengine.platform.WindowSize;
import com.b3dgs.lionengine.platform.awt.AwtPlatform;
import com.b3dgs.lionengine.platform.lwjgl.LwjglPlatform;
import com.b3dgs.lionheart.cinematic.effect.EffectFilter;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.scene.DeveloperMode;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test {@link Desktop}.
 */
final class DesktopTest
{
    /** The first scene check, shared with the Android check: game/src/test/resources. */
    private static final String FIRST_SCENE_CHECK = "/first-scene-check.json";
    /** Mask of a color channel. */
    private static final int CHANNEL = 0xFF;
    /** Bits of a color channel. */
    private static final int BITS = 8;
    /** Number of color channels. */
    private static final int CHANNELS = 3;
    /** Seconds the first scene check waits for the launcher menu, as {@code scripts/check-android.py}. */
    private static final int CHECK_SECONDS = 30;
    /** A silent log. */
    private static final Log LOG = new Log((level, message, error) ->
    {
        // Silent
    });

    /**
     * Test what the arguments add for a developer: the debug view alone, or a development build, in any order.
     */
    @Test
    void testGetDeveloperMode()
    {
        assertEquals(DeveloperMode.OFF, Desktop.getDeveloperMode());
        assertEquals(DeveloperMode.OFF, Desktop.getDeveloperMode(Desktop.ORIGINAL));
        assertEquals(DeveloperMode.DEBUG, Desktop.getDeveloperMode(Desktop.ORIGINAL, Desktop.DEBUG));
        assertEquals(DeveloperMode.DEVELOPMENT, Desktop.getDeveloperMode(Desktop.DEBUG, Desktop.DEVELOPMENT));
    }

    /**
     * Test the constructor.
     * 
     * @throws ReflectiveOperationException If the constructor is not found.
     */
    @Test
    void testConstructorPrivate() throws ReflectiveOperationException
    {
        final Constructor<Desktop> constructor = Desktop.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        final InvocationTargetException exception = assertThrows(InvocationTargetException.class,
                                                                 constructor::newInstance);
        assertInstanceOf(UnsupportedOperationException.class, exception.getCause());
    }

    /**
     * Test that the AWT launcher covers the screen with its first scene until its window is closed.
     * 
     * @throws Exception If the display cannot be observed.
     */
    @Test
    @EnabledIfSystemProperty(named = "screenTest", matches = "true")
    void testCoversScreenWithFirstSceneUntilClosed() throws Exception
    {
        final Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment()
                                                    .getDefaultScreenDevice()
                                                    .getDefaultConfiguration()
                                                    .getBounds();
        final AtomicReference<Throwable> error = new AtomicReference<>();
        final Thread game = new Thread(() -> Desktop.main(new String[]
        {
            DesktopLauncher.AWT_ARGUMENT
        }));
        game.setUncaughtExceptionHandler((thread, failure) -> error.set(failure));
        final long start = System.nanoTime();
        game.start();

        final Frame frame = awaitVisibleFrame(game);
        assertNotNull(frame, () -> "No game window, launcher error " + error.get());
        System.out.println("Desktop startup to visible frame (ms) "
                           + TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
        try
        {
            final Robot robot = new Robot();
            robot.delay(1000);

            assertTrue(game.isAlive());
            assertEquals(screen, frame.getBounds());
            assertFirstScene(robot, screen);
        }
        finally
        {
            EventQueue.invokeAndWait(() -> frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_CLOSING)));
            game.join(TimeUnit.SECONDS.toMillis(10));
        }
        assertFalse(game.isAlive());
        assertNull(error.get());
    }

    /**
     * Test that the launcher draws its first scene with OpenGL, without any AWT window, until its thread is
     * interrupted.
     * 
     * @throws Exception If the display cannot be observed.
     */
    @Test
    @EnabledIfSystemProperty(named = "screenTest", matches = "true")
    void testFirstSceneWithOpenGl() throws Exception
    {
        assumeTrue(DesktopLauncher.isOpenGl(createOptions()), "No OpenGL here");
        final Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment()
                                                    .getDefaultScreenDevice()
                                                    .getDefaultConfiguration()
                                                    .getBounds();
        final AtomicReference<Throwable> error = new AtomicReference<>();
        final Thread game = new Thread(() -> Desktop.main(new String[0]));
        game.setUncaughtExceptionHandler((thread, failure) -> error.set(failure));
        game.start();
        try
        {
            final Robot robot = new Robot();
            robot.delay(1000);

            assertFirstScene(robot, screen);
            assertTrue(game.isAlive(), () -> "Launcher error " + error.get());
            for (final Frame frame : Frame.getFrames())
            {
                assertFalse(frame.isShowing());
            }
        }
        finally
        {
            game.interrupt();
            game.join(TimeUnit.SECONDS.toMillis(10));
        }
        assertFalse(game.isAlive());
        assertNull(error.get());
    }

    /**
     * Create the options of the original display, without a data folder of the player.
     * 
     * @return The options.
     */
    private static LaunchOptions createOptions()
    {
        return Desktop.createOptions(Game.frameOriginal(), true, null, LOG);
    }

    /**
     * Test the options given to the launcher of the engine: the logical frame, the loop at the rate of the game with
     * its cap, room for the commands of the busiest frame, the shaders of the effects of the cinematics, the log, and
     * no saves of the engine.
     */
    @Test
    void testCreateOptions()
    {
        final LaunchOptions original = createOptions();
        assertEquals(new LogicalSize(320, 240), original.size());
        assertEquals(Game.loop(Scale.RATE, Scale.RATE), original.loop());
        assertEquals(Game.COMMAND_CAPACITY, original.commandCapacity());
        for (final EffectFilter filter : EffectFilter.lights())
        {
            assertTrue(original.shaders().exists(filter.getFragmentShader()), filter::toString);
        }
        assertSame(LOG, original.log());
        assertTrue(original.gamepads());
        assertNull(original.storage());

        final LaunchOptions wide = Desktop.createOptions(new ViewSize(384, 240), false, null, LOG);
        assertEquals(new LogicalSize(384, 240), wide.size());
        assertEquals(Game.loop(Scale.RATE, LoopDriver.UNCAPPED), wide.loop());
    }

    /**
     * Test that the argument of the AWT window leaves OpenGL out.
     */
    @Test
    void testAwtArgument()
    {
        assertFalse(DesktopLauncher.isOpenGl(createOptions(), Desktop.DEBUG, DesktopLauncher.AWT_ARGUMENT));
    }

    /**
     * Test the vertical synchronization of the first request: on by default and the one of the options with OpenGL, the
     * one of the window with AWT, whatever the options say.
     */
    @Test
    void testVerticalSync()
    {
        final Options off = Options.DEFAULT.change().verticalSync(false).build();
        assertEquals(VerticalSync.ON, Desktop.getVerticalSync(true, Options.DEFAULT));
        assertEquals(VerticalSync.OFF, Desktop.getVerticalSync(true, off));
        assertEquals(VerticalSync.DEFAULT, Desktop.getVerticalSync(false, Options.DEFAULT));
        assertEquals(VerticalSync.DEFAULT, Desktop.getVerticalSync(false, off));
    }

    /**
     * Test the two windows: the one of OpenGL turns the vertical synchronization on and off, its default being on; the
     * one of AWT has none, and refuses nothing of the request.
     */
    @Test
    @EnabledIfSystemProperty(named = "screenTest", matches = "true")
    void testVerticalSyncOfTheWindows()
    {
        final ViewSize frame = Game.frameOriginal();
        final Platform awt = new AwtPlatform(frame.width(), frame.height(), Game.display(), LOG.getSink());
        assertFalse(awt.isVerticalSyncSupported(VerticalSync.ON));
        assertTrue(awt.isVerticalSyncSupported(VerticalSync.OFF));
        assertEquals(VerticalSync.OFF, awt.getEffectiveResult().effective().verticalSync());

        assumeTrue(DesktopLauncher.isOpenGl(createOptions()), "No OpenGL here");
        final Platform openGl = new LwjglPlatform(frame.width(), frame.height(), Game.display(), LOG.getSink());
        assertTrue(openGl.isVerticalSyncSupported(VerticalSync.ON));
        assertTrue(openGl.isVerticalSyncSupported(VerticalSync.OFF));
        assertEquals(VerticalSync.ON, openGl.getEffectiveResult().effective().verticalSync());
    }

    /**
     * Wait for the game window to be visible.
     * 
     * @param game The game thread.
     * @return The visible frame, <code>null</code> if none after the delay or if the game stopped.
     * @throws Exception If the wait is interrupted.
     */
    private static Frame awaitVisibleFrame(Thread game) throws Exception
    {
        final AtomicReference<Frame> window = new AtomicReference<>();
        for (int attempt = 0; attempt < 100 && game.isAlive() && window.get() == null; attempt++)
        {
            game.join(100);
            EventQueue.invokeAndWait(() ->
            {
                for (final Frame frame : Frame.getFrames())
                {
                    if (frame.isShowing())
                    {
                        window.set(frame);
                    }
                }
            });
        }
        return window.get();
    }

    /**
     * Assert that the screen passes the first scene check within {@link #CHECK_SECONDS}: enough pixels of its color.
     * The first scene is the launcher menu, black until its fade up.
     * 
     * @param robot The robot capturing the screen.
     * @param screen The bounds of the screen.
     * @throws IOException If the check cannot be read.
     */
    private static void assertFirstScene(Robot robot, Rectangle screen) throws IOException
    {
        final Configuration check;
        try (InputStream input = DesktopTest.class.getResourceAsStream(FIRST_SCENE_CHECK))
        {
            assertNotNull(input, FIRST_SCENE_CHECK);
            check = new Configuration(new JsonReader().read(input.readAllBytes(), FIRST_SCENE_CHECK).asObject());
        }
        final int color = Integer.parseInt(check.getString("color").substring(1), 16);
        final int tolerance = check.getInt("tolerance");
        double coverage = coverage(robot.createScreenCapture(screen), color, tolerance);
        for (int second = 0; second < CHECK_SECONDS && !isPassed(check, coverage); second++)
        {
            robot.delay(1000);
            coverage = coverage(robot.createScreenCapture(screen), color, tolerance);
        }
        final double shown = coverage;
        assertTrue(isPassed(check, shown),
                   () -> check.getString("name") + ": " + check.getString("description") + " Coverage " + shown);
    }

    /**
     * Tell whether a coverage passes the first scene check.
     * 
     * @param check The check.
     * @param coverage The share of the pixels of its color.
     * @return <code>true</code> if passed.
     */
    private static boolean isPassed(Configuration check, double coverage)
    {
        return coverage >= check.getDouble("coverage") && coverage <= check.getDouble("most");
    }

    /**
     * Get the share of the pixels of an image close to a color.
     * 
     * @param image The image.
     * @param color The color, alpha ignored.
     * @param tolerance The largest difference of a channel.
     * @return The share, from 0 to 1.
     */
    private static double coverage(BufferedImage image, int color, int tolerance)
    {
        long matching = 0L;
        for (int y = 0; y < image.getHeight(); y++)
        {
            for (int x = 0; x < image.getWidth(); x++)
            {
                if (isClose(image.getRGB(x, y), color, tolerance))
                {
                    matching++;
                }
            }
        }
        return matching / (double) (image.getWidth() * image.getHeight());
    }

    /**
     * Tell whether two colors differ by at most a tolerance on each channel.
     * 
     * @param rgb The pixel, alpha ignored.
     * @param color The expected color, alpha ignored.
     * @param tolerance The largest difference of a channel.
     * @return <code>true</code> if the pixel is close to the color.
     */
    private static boolean isClose(int rgb, int color, int tolerance)
    {
        boolean close = true;
        for (int channel = 0; channel < CHANNELS; channel++)
        {
            final int shift = channel * BITS;
            close &= Math.abs((rgb >> shift & CHANNEL) - (color >> shift & CHANNEL)) <= tolerance;
        }
        return close;
    }

    /**
     * Test the request of the original display: windowed, the largest whole scale of the frame of 320 x 240 fitting
     * the screen less the margins, so that the loading pictures and the menus are whole; the play draws its picture of
     * 280 x 208 inside it; the loop at the rate of the game.
     */
    @Test
    void testDisplayOriginal()
    {
        final DisplayRequest request = Desktop.displayOriginal(1920, 1080);

        assertEquals(ScreenMode.WINDOWED, request.screenMode());
        assertNull(request.displayMode());
        assertEquals(new WindowSize(320 * 4, 240 * 4), request.windowSize());
        assertEquals(new ViewSize(320, 240), Game.frameOriginal());
        assertEquals(new WindowSize(320 * 2, 240 * 2), Desktop.displayOriginal(1280, 800).windowSize());
        assertEquals(new WindowSize(320 * 3, 240 * 3), Desktop.displayOriginal(1280, 1024).windowSize());
        assertEquals(new WindowSize(320, 240), Desktop.displayOriginal(200, 100).windowSize());
        assertEquals(Scale.RATE, Game.loop(Scale.RATE, LoopDriver.UNCAPPED).updateRate());
        assertEquals(Scale.RATE, Desktop.getMaxFrameRate(true), "one frame per step on the original display");
        assertEquals(LoopDriver.UNCAPPED, Desktop.getMaxFrameRate(false));
    }

    /**
     * Test the refresh rate given to the game, for the flicker of the original game: 50 on the original display, else
     * the one of the mode of the screen, 0 when the system does not tell it.
     */
    @Test
    void testRefreshRate()
    {
        final java.awt.DisplayMode screen = new java.awt.DisplayMode(1920, 1080, 32, 144);
        final java.awt.DisplayMode unknown = new java.awt.DisplayMode(1920,
                                                                      1080,
                                                                      32,
                                                                      java.awt.DisplayMode.REFRESH_RATE_UNKNOWN);
        assertEquals(144, Desktop.getRefreshRate(false, screen));
        assertEquals(Scale.RATE, Desktop.getRefreshRate(true, screen));
        assertEquals(com.b3dgs.lionengine.platform.DisplayMode.UNKNOWN, Desktop.getRefreshRate(false, unknown));
    }

    /**
     * Test the folder of the screenshots of F12: the XDG pictures folder of the environment, else of the user folders
     * file, else the folder Pictures of the home folder, with the folder of the game in it.
     * 
     * @param home A home folder.
     * @throws IOException If the user folders file cannot be written.
     */
    @Test
    void testScreenshots(@TempDir Path home) throws IOException
    {
        final String root = home.toString();
        assertEquals(new File(new File("/pictures"), DesktopFolders.SCREENSHOTS),
                     DesktopFolders.getScreenshots(Map.of(DesktopFolders.XDG_PICTURES, "/pictures"), root, LOG));
        assertEquals(new File(new File(root, DesktopFolders.PICTURES), DesktopFolders.SCREENSHOTS),
                     DesktopFolders.getScreenshots(Map.of(), root, LOG));
        final Path config = Files.createDirectories(home.resolve(".config"));
        Files.writeString(config.resolve(DesktopFolders.USER_DIRS),
                          "# comment\nXDG_DESKTOP_DIR=\"$HOME/Desktop\"\nXDG_PICTURES_DIR=\"$HOME/Images\"\n",
                          StandardCharsets.UTF_8);
        assertEquals(new File(new File(root, "Images"), DesktopFolders.SCREENSHOTS),
                     DesktopFolders.getScreenshots(Map.of(), root, LOG));
        assertEquals(new File(new File(root, DesktopFolders.PICTURES), DesktopFolders.SCREENSHOTS),
                     DesktopFolders.getScreenshots(Map.of(DesktopFolders.XDG_CONFIG, home.resolve("none").toString()),
                                                  root,
                                                  LOG));
    }
}
