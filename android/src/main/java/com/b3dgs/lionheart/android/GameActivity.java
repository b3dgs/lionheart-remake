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

import java.util.List;

import android.app.Activity;
import android.content.pm.ApplicationInfo;
import android.graphics.Rect;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.util.DisplayMetrics;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.audio.android.AndroidAudioBackend;
import com.b3dgs.lionengine.platform.android.AndroidLogSink;
import com.b3dgs.lionengine.platform.android.AndroidPlatform;
import com.b3dgs.lionengine.render.opengl.GlRenderBackend;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.android.ApplicationStorage;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Android launcher. The platform installs the GL view and observes the activity lifecycle events. The options and the
 * saves go to the private files folder of the application. A debuggable build started with the boolean extra
 * {@value #DEVELOPMENT} set is a development build, on the gallery (docs/decisions/0009-development-build.md):
 * {@code adb shell am start -n com.b3dgs.lionheart/.android.GameActivity --ez development true}.
 */
public final class GameActivity extends Activity
{
    /** Boolean extra of the intent of a development build, read by a debuggable build only. */
    public static final String DEVELOPMENT = "development";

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

        final Rect bounds = getWindowBounds();
        final ViewSize frame = Game.frame(bounds.width(), bounds.height());
        final AndroidPlatform platform = new AndroidPlatform(this,
                                                             frame.width(),
                                                             frame.height(),
                                                             Game.display(),
                                                             new AndroidLogSink());
        Game.start(platform,
                   new GlRenderBackend(platform, new Resources()),
                   inbox -> List.of(),
                   this::createAudio,
                   ApplicationStorage.forFilesFolder(this),
                   isDevelopment());
    }

    /**
     * Open the audio track of the device.
     * 
     * @param inbox The inbox of the loop, which receives the ends of the voices.
     * @return The backend, {@code null} without a track: the game plays without sound.
     */
    private AudioBackend createAudio(Inbox inbox)
    {
        try
        {
            setVolumeControlStream(AudioManager.STREAM_MUSIC);
            return new AndroidAudioBackend(this, inbox);
        }
        catch (final IllegalStateException exception)
        {
            return null;
        }
    }

    /**
     * Tell if the activity runs a development build: a debuggable build asked with the extra {@value #DEVELOPMENT}.
     * 
     * @return {@code true} for a development build.
     */
    private boolean isDevelopment()
    {
        final boolean debuggable = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        return debuggable && getIntent().getBooleanExtra(DEVELOPMENT, false);
    }

    /**
     * Get the bounds of the activity window, system bars included.
     * 
     * @return The window bounds in pixels.
     */
    @SuppressWarnings("deprecation")
    private Rect getWindowBounds()
    {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
        {
            return getWindowManager().getCurrentWindowMetrics().getBounds();
        }
        final DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(metrics);
        return new Rect(0, 0, metrics.widthPixels, metrics.heightPixels);
    }
}
