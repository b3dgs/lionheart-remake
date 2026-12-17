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
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.util.DisplayMetrics;

import com.b3dgs.lionengine.platform.android.AndroidLogSink;
import com.b3dgs.lionengine.platform.android.AndroidPlatform;
import com.b3dgs.lionengine.render.opengl.GlRenderBackend;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Android launcher. The platform installs the GL view and observes the activity lifecycle events.
 */
public final class GameActivity extends Activity
{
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
        Game.start(platform, new GlRenderBackend(platform, new Resources()), inbox -> List.of());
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
