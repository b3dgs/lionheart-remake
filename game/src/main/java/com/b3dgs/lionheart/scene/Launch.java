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
package com.b3dgs.lionheart.scene;

import java.util.List;
import java.util.function.Function;

import com.b3dgs.lionengine.Inbox;
import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.input.InputDevice;
import com.b3dgs.lionengine.resources.ResourceProvider;
import com.b3dgs.lionengine.runtime.Clock;
import com.b3dgs.lionheart.input.TouchLayout;

/**
 * What a launcher gives the game at its start, besides its platform and its renderer.
 * 
 * @param devices Creates the input devices of the launcher over the inbox of the loop; they go to the first player.
 * @param audio Creates the audio backend of the launcher over the inbox of the loop, {@code null} result for none.
 * @param storage The writable storage of the options and the saves of the player.
 * @param development {@code true} for a development build: the game starts on the gallery, the play shows the debug
 *            view.
 * @param touch The layout of the touch controls of the first player, {@code null} without a touch screen.
 * @param clock The clock of the loop.
 * @param maxFrameRate The highest number of frames per second the platform presents, {@code LoopDriver.UNCAPPED} to
 *            present at the refresh rate of the display with the drawing interpolated between steps, or
 *            {@link com.b3dgs.lionheart.core.Scale#RATE} for one frame per update step (the original display).
 */
public record Launch(Function<Inbox, List<InputDevice>> devices,
                     Function<Inbox, AudioBackend> audio,
                     ResourceProvider storage,
                     boolean development,
                     TouchLayout touch,
                     Clock clock,
                     int maxFrameRate)
{
    // Record
}
