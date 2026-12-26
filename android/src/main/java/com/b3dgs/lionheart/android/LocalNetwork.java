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

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;

import com.b3dgs.lionheart.network.NetworkPermission;

/**
 * Asks the player for the local network, where a network game is found and played, when he hosts or joins a game and
 * never before. The game asks and reads the answer in its loop, the system shows the question and tells the answer in
 * the thread of the activity.
 */
final class LocalNetwork implements NetworkPermission
{
    /** The first Android which asks. */
    private static final int FIRST_SDK = 37;

    /** The activity. */
    private final Activity activity;
    /** The answer to the last question. */
    private volatile Answer last = Answer.GRANTED;

    /**
     * Create the permission, nothing asked.
     * 
     * @param activity The activity.
     */
    LocalNetwork(Activity activity)
    {
        super();

        this.activity = activity;
    }

    /**
     * Check if the game can reach the local network.
     * 
     * @return {@code true} if so.
     */
    private boolean isGranted()
    {
        return Build.VERSION.SDK_INT < FIRST_SDK
               || activity.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK)
                  == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Read the answer of the player, in the thread of the activity. A question closed without an answer is a refusal.
     */
    void answer()
    {
        last = isGranted() ? Answer.GRANTED : Answer.REFUSED;
    }

    @Override
    public void ask()
    {
        if (isGranted())
        {
            last = Answer.GRANTED;
        }
        else if (last != Answer.AWAITED)
        {
            last = Answer.AWAITED;
            final String[] wanted =
            {
                Manifest.permission.ACCESS_LOCAL_NETWORK
            };
            activity.runOnUiThread(() -> activity.requestPermissions(wanted, 0));
        }
    }

    @Override
    public Answer getAnswer()
    {
        return last;
    }
}
