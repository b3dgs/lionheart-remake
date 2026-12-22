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

import java.util.ArrayList;
import java.util.List;

import android.app.Activity;
import android.graphics.Rect;
import android.os.Build;
import android.util.DisplayMetrics;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.input.InputDevice;
import com.b3dgs.lionengine.input.android.AndroidInput;
import com.b3dgs.lionengine.platform.android.AndroidPlatform;

/**
 * The devices of the activity: its input, touches, keys and gamepads, the size of its window and the refresh rate of
 * its display.
 */
final class Devices
{
    /**
     * Create the input devices: the touches and the keys, then the gamepad slots; the game gives them to the first
     * player. Call it on the main thread, before the start of the platform.
     * 
     * @param platform The platform.
     * @param inbox The inbox of the loop.
     * @return The devices.
     */
    static List<InputDevice> create(AndroidPlatform platform, Inbox inbox)
    {
        final AndroidInput input = new AndroidInput(platform, inbox);
        final List<InputDevice> devices = new ArrayList<>();
        devices.add(input);
        for (int slot = 0; slot < input.getGamepadCount(); slot++)
        {
            devices.add(input.getGamepad(slot));
        }
        return devices;
    }

    /**
     * Get the bounds of the window of an activity, system bars included.
     * 
     * @param activity The activity.
     * @return The window bounds in pixels.
     */
    @SuppressWarnings("deprecation")
    static Rect getWindowBounds(Activity activity)
    {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
        {
            return activity.getWindowManager().getCurrentWindowMetrics().getBounds();
        }
        final DisplayMetrics metrics = new DisplayMetrics();
        activity.getWindowManager().getDefaultDisplay().getRealMetrics(metrics);
        return new Rect(0, 0, metrics.widthPixels, metrics.heightPixels);
    }

    /**
     * Get the refresh rate of the display of an activity, as it is at the call.
     * 
     * @param activity The activity.
     * @return The rate rounded to the hertz, 0 when the system does not tell it.
     */
    @SuppressWarnings("deprecation")
    static int getRefreshRate(Activity activity)
    {
        return Math.max(0, Math.round(activity.getWindowManager().getDefaultDisplay().getRefreshRate()));
    }

    /**
     * Private constructor.
     */
    private Devices()
    {
        throw new UnsupportedOperationException();
    }
}
