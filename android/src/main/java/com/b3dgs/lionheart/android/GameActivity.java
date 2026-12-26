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
package com.b3dgs.lionheart.android;

import java.io.File;

import android.Manifest;
import android.app.Activity;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LoopDriver;
import com.b3dgs.lionengine.audio.android.AndroidAudioBackend;
import com.b3dgs.lionengine.platform.android.AndroidLogSink;
import com.b3dgs.lionengine.platform.android.AndroidPlatform;
import com.b3dgs.lionengine.render.opengl.GlRenderBackend;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.resources.android.ApplicationStorage;
import com.b3dgs.lionheart.core.DataFolder;
import com.b3dgs.lionheart.input.TouchLayout;
import com.b3dgs.lionheart.save.Options;
import com.b3dgs.lionheart.scene.DeveloperMode;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.scene.GameRun;
import com.b3dgs.lionheart.scene.Launch;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Android launcher. The platform installs the GL view and observes the activity lifecycle events. The renderer reads
 * the shaders of the game from its resources ({@code cinematics/effects/}). The options and the saves go to the
 * private files folder of the application; the folder {@code data} of its external files folder replaces and adds
 * files of the game. The scenes are left and the sound is closed when the activity is destroyed.
 * A debuggable build started with the boolean extra
 * {@value #DEVELOPMENT} set is a development build, on the gallery (docs/decisions/0009-development-build.md):
 * {@code adb shell am start -n com.b3dgs.lionheart/.android.GameActivity --ez development true}. The extra
 * {@value #DEBUG} adds the debug view to the game instead, which starts as for a player.
 */
public final class GameActivity extends Activity
{
    /** Boolean extra of the intent of a development build, read by a debuggable build only. */
    public static final String DEVELOPMENT = "development";
    /** Boolean extra of the intent of the debug view, read by a debuggable build only. */
    public static final String DEBUG = "debug";

    /** The first Android which asks the player for the local network. */
    private static final int LOCAL_NETWORK_SDK = 37;

    /** The game, {@code null} until started. */
    private GameRun game;

    /**
     * Create the activity.
     */
    public GameActivity()
    {
        super();
    }

    @Override
    protected void onCreate(Bundle state)
    {
        super.onCreate(state);

        final Rect bounds = Devices.getWindowBounds(this);
        final ResourceProvider storage = ApplicationStorage.forFilesFolder(this);
        final Log log = new Log(new AndroidLogSink());
        final DataFolder data = Game.openDataFolder(getDataFolder(), log);
        final Options options = Game.readOptions(storage, log);
        final ViewSize frame = Game.frame(bounds.width(), bounds.height(), options);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        final AndroidPlatform platform = new AndroidPlatform(this,
                                                             frame.width(),
                                                             frame.height(),
                                                             Game.display(options),
                                                             log.getSink());
        final Launch launch = new Launch(inbox -> Devices.create(platform, inbox),
                                         inbox -> AndroidAudioBackend.openOrSilent(this, inbox, log),
                                         storage,
                                         getDeveloperMode(),
                                         TouchLayout.DEFAULT,
                                         System::nanoTime,
                                         LoopDriver.UNCAPPED,
                                         false,
                                         null,
                                         Devices.getRefreshRate(this),
                                         log).withDataFolder(data)
                                              .withLocalNetwork(this::askLocalNetwork);
        game = Game.start(platform, new GlRenderBackend(platform, Game.createPlayerResources(data)), launch);
    }

    /**
     * Leave the scenes and close the sound; the platform has ended the loop before. The system may destroy the
     * activity to create it again while the process lives, which starts a new game.
     */
    @Override
    protected void onDestroy()
    {
        super.onDestroy();
        if (game != null)
        {
            game.close();
        }
    }

    /**
     * Ask the player for the local network, where a network game is found and played. Called from the loop when he
     * hosts or joins a game, never before; a refusal leaves the game without an answer, as a network that is down.
     */
    private void askLocalNetwork()
    {
        if (Build.VERSION.SDK_INT >= LOCAL_NETWORK_SDK
            && checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED)
        {
            final String[] wanted =
            {
                Manifest.permission.ACCESS_LOCAL_NETWORK
            };
            runOnUiThread(() -> requestPermissions(wanted, 0));
        }
    }

    /**
     * Get the data folder of the player (requirement G7): {@value DataFolder#NAME} in the external files folder of the
     * application, which the player reaches without root.
     * 
     * @return The folder, which may not exist, {@code null} when the external storage is absent.
     */
    private File getDataFolder()
    {
        final File files = getExternalFilesDir(null);
        return files == null ? null : new File(files, DataFolder.NAME);
    }

    /**
     * Get what the intent adds for a developer: in a debuggable build, a development build with the extra
     * {@value #DEVELOPMENT}, else the debug view with the extra {@value #DEBUG}.
     * 
     * @return The mode.
     */
    private DeveloperMode getDeveloperMode()
    {
        final boolean debuggable = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        if (debuggable && getIntent().getBooleanExtra(DEVELOPMENT, false))
        {
            return DeveloperMode.DEVELOPMENT;
        }
        return debuggable && getIntent().getBooleanExtra(DEBUG, false) ? DeveloperMode.DEBUG : DeveloperMode.OFF;
    }
}
