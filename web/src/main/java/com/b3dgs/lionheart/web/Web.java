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
package com.b3dgs.lionheart.web;

import java.io.IOException;

import org.teavm.jso.JSBody;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.audio.codec.ogg.OggVorbisDecoder;
import com.b3dgs.lionengine.composition.LaunchOptions;
import com.b3dgs.lionengine.launcher.web.WebLauncher;
import com.b3dgs.lionengine.platform.DisplayMode;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.platform.web.WebLogSink;
import com.b3dgs.lionengine.resources.SaveStore;
import com.b3dgs.lionengine.resources.web.WebFiles;
import com.b3dgs.lionengine.resources.web.WebSaves;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.scene.DeveloperMode;
import com.b3dgs.lionheart.scene.Edition;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.scene.GameSetup;
import com.b3dgs.lionheart.sound.SongPackDecoder;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Web launcher, over the one of the engine. The page is the window: the frame of the game has the shape the page has at
 * the start, and the full screen is left to the browser. The options and the saves are kept by the browser. The sound
 * starts at the first key or press, as a browser wants. The web edition has no network play, a page having no socket,
 * and its songs are decoded before ({@link SongPackDecoder}), the emulator of sc68 being a native library.
 */
public final class Web
{
    /** Folder of the files of the game, beside the page. */
    private static final String ASSETS = "assets";

    /**
     * Tell if the page is used with a finger first.
     * 
     * @return {@code true} on a phone or a tablet.
     */
    @JSBody(script = "return window.matchMedia('(pointer: coarse)').matches;")
    private static native boolean isTouchFirst();

    /**
     * Get the width of the page.
     * 
     * @return The width, in device pixels.
     */
    @JSBody(script = "return Math.max(1, Math.round(window.innerWidth * window.devicePixelRatio));")
    private static native int getWidth();

    /**
     * Get the height of the page.
     * 
     * @return The height, in device pixels.
     */
    @JSBody(script = "return Math.max(1, Math.round(window.innerHeight * window.devicePixelRatio));")
    private static native int getHeight();

    /**
     * Leave the page once the game is quit: back to the page the player came from, or the menu again in a tab opened
     * for the game.
     */
    @JSBody(script = "if (history.length > 1) { history.back(); } else { location.reload(); }")
    private static native void leave();

    /**
     * Show on the page why the game stopped: a phone has no console to read it from. An error of WebAssembly itself
     * reaches the page only, never the code of the game.
     */
    @JSBody(script = """
        window.showFailure = function(message) {
            if (!document.getElementById('error')) {
                var text = document.createElement('p');
                text.id = 'error';
                text.textContent = 'The game stopped: ' + message;
                document.body.appendChild(text);
            }
        };
        function check(error) {
            if (error instanceof RangeError || window.WebAssembly && error instanceof WebAssembly.RuntimeError) {
                window.showFailure(error.message);
            }
        }
        window.addEventListener('error', function(event) { check(event.error); });
        window.addEventListener('unhandledrejection', function(event) { check(event.reason); });
        """)
    private static native void watchFailures();

    /**
     * Show on the page why the game stopped.
     * 
     * @param message The message.
     */
    @JSBody(params = "message", script = "window.showFailure(message);")
    private static native void showFailure(String message);

    /**
     * Main function.
     * 
     * @param args The arguments (none).
     * @throws IOException If the server does not give the files.
     */
    public static void main(String[] args) throws IOException // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        watchFailures();
        final Log log = new Log(new WebLogSink());
        final PagePackage files = PagePackage.open(WebFiles.open(ASSETS));
        final SaveStore store = WebSaves.openOrOff(Saves.GAME_ID, log, SaveStore.DEFAULT_READ_LIMIT);
        final Options options = Game.readOptions(store, log);
        final ViewSize frame = getFrame(options);
        final DisplayRequest display = Game.display(options).withScreenMode(ScreenMode.WINDOWED);
        final LaunchOptions launch = LaunchOptions.of(Saves.GAME_ID, frame.width(), frame.height())
                                                  .withDisplay(display)
                                                  .withLoop(Game.loop(Scale.RATE, LoopDriver.UNCAPPED))
                                                  .withCommandCapacity(Game.COMMAND_CAPACITY)
                                                  .withShaders(files.createResources())
                                                  .withLog(log);
        final SongPackDecoder songs = new SongPackDecoder(new OggVorbisDecoder());
        final GameSetup setup = new GameSetup(store,
                                              DeveloperMode.OFF,
                                              isTouchFirst() ? TouchLayout.DEFAULT : null,
                                              false,
                                              null,
                                              DisplayMode.UNKNOWN,
                                              null,
                                              new Edition(files, (resources, warned) -> songs, null, true));
        try
        {
            WebLauncher.launch(launch, Game.createFactory(setup));
        }
        // CHECKSTYLE IGNORE LINE: IllegalCatch
        catch (final RuntimeException exception)
        {
            showFailure(exception.toString());
            throw exception;
        }
        leave();
    }

    /**
     * Get the logical frame of the game for the page.
     * 
     * @param options The options of the player.
     * @return The size: of a page in landscape, even if a phone is still held upright.
     */
    private static ViewSize getFrame(Options options)
    {
        final int width = getWidth();
        final int height = getHeight();
        if (isTouchFirst())
        {
            return Game.frame(Math.max(width, height), Math.min(width, height), options);
        }
        return Game.frame(width, height, options);
    }

    /**
     * Private constructor.
     */
    private Web()
    {
        throw new UnsupportedOperationException();
    }
}
