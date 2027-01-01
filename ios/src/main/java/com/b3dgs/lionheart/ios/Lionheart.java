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
package com.b3dgs.lionheart.ios;

import java.io.File;

import org.robovm.apple.coregraphics.CGRect;
import org.robovm.apple.foundation.NSPathUtilities;
import org.robovm.apple.uikit.UIScreen;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.audio.codec.ogg.OggVorbisDecoder;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.composition.LaunchOptions;
import com.b3dgs.lionengine.launcher.ios.GameApplication;
import com.b3dgs.lionengine.platform.ios.IosLogSink;
import com.b3dgs.lionengine.resources.SaveStore;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.save.Saves;
import com.b3dgs.lionheart.scene.DeveloperMode;
import com.b3dgs.lionheart.scene.Edition;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.scene.GameFiles;
import com.b3dgs.lionheart.scene.GameSetup;
import com.b3dgs.lionheart.sound.SongPackDecoder;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * iOS launcher, over the one of the engine, which owns the view, the touches, the gamepads and the sound
 * ({@link GameApplication}). The songs are those rendered by the build ({@link SongPackDecoder}), since no native
 * library of sc68 exists for iOS, and there is no network play. A game left starts again from its first scene: an
 * application of iOS does not close itself.
 */
public final class Lionheart extends GameApplication
{
    /** Folder of the options and the saves, in the folder of the application. */
    private static final String SAVES = "Library/Application Support";

    /**
     * Main function.
     * 
     * @param args The arguments (none).
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        launch(args, Lionheart.class);
    }

    /**
     * Open the options and the saves.
     * 
     * @param log The log.
     * @return The store.
     */
    private static SaveStore openStore(Log log)
    {
        final File folder = new File(NSPathUtilities.getHomeDirectory(), SAVES);
        return SaveStore.openOrOff(folder, log, SaveStore.DEFAULT_READ_LIMIT);
    }

    /** The log. */
    private final Log log = new Log(new IosLogSink());
    /** The files of the game, in the class path. */
    private final GameFiles files = Edition.createStandard(null).files();

    /**
     * Create the application, by the system.
     */
    public Lionheart()
    {
        super();
    }

    @Override
    protected LaunchOptions createOptions()
    {
        final Options options = Game.readOptions(openStore(log), log);
        final CGRect screen = UIScreen.getMainScreen().getNativeBounds();
        final int width = (int) Math.round(screen.getWidth());
        final int height = (int) Math.round(screen.getHeight());
        // The screen is given upright, the game is played in landscape
        final ViewSize frame = Game.frame(Math.max(width, height), Math.min(width, height), options);
        return LaunchOptions.of(Saves.GAME_ID, frame.width(), frame.height())
                            .withDisplay(Game.display(options))
                            .withLoop(Game.loop(Scale.RATE, LoopDriver.UNCAPPED))
                            .withCommandCapacity(Game.COMMAND_CAPACITY)
                            .withShaders(files.createResources())
                            .withLog(log);
    }

    @Override
    public Scene create(GameContext context)
    {
        final SongPackDecoder songs = new SongPackDecoder(new OggVorbisDecoder());
        final GameSetup setup = new GameSetup(openStore(log),
                                              DeveloperMode.OFF,
                                              TouchLayout.DEFAULT,
                                              false,
                                              null,
                                              (int) UIScreen.getMainScreen().getMaximumFramesPerSecond(),
                                              null,
                                              new Edition(files, (resources, warned) -> songs, null, false));
        return Game.createFactory(setup).create(context);
    }
}
