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

import com.b3dgs.lionengine.Clock;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.audio.AudioBackend;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.composition.GameWiring;
import com.b3dgs.lionengine.input.DeviceEvents;
import com.b3dgs.lionengine.input.InputDevice;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.input.DeviceSet;

/**
 * What a start is wired on ({@link Startup}): the loop, the scenes and the frame of the engine wiring, with the
 * platform, the devices and the sound, opened by a launcher of the engine or by the launcher of the game.
 * 
 * @param wiring The loop, the scenes and the frame, its renderer attached to the platform.
 * @param platform The platform owning the window.
 * @param renderer The renderer of the platform.
 * @param devices The input devices.
 * @param audio The audio backend.
 * @param clock The clock of the loop.
 * @param log The log of the game.
 */
record FrontEnd(GameWiring wiring,
                Platform platform,
                RenderBackend renderer,
                DeviceSet devices,
                AudioBackend audio,
                Clock clock,
                Log log)
{
    /**
     * Get what a launcher of the engine opened. It closes the devices and the audio backend itself: {@link #close()} is
     * not for this one.
     * 
     * @param context What the launcher gives.
     * @return The front-end; its keyboard is one without any key where the platform has none, as a headless one.
     */
    static FrontEnd of(GameContext context)
    {
        final GameWiring wiring = context.getWiring();
        final InputDevice device = context.getDevice();
        final InputDevice keyboard = device == null ? new DeviceEvents(wiring.getInbox()) : device;
        return new FrontEnd(wiring,
                            context.getPlatform(),
                            context.getRenderer(),
                            DeviceSet.of(keyboard, context.getGamepads()),
                            context.getAudioBackend(),
                            context.getClock(),
                            context.getOptions().log());
    }

    /**
     * Wire the platform of a launcher of the game, then open its devices and its sound, to release with
     * {@link #close()}.
     * 
     * @param platform The platform owning the window, not started.
     * @param renderer The renderer to attach and to present frames with.
     * @param launch What the launcher gives.
     * @return The front-end.
     */
    static FrontEnd of(Platform platform, RenderBackend renderer, Launch launch)
    {
        final GameWiring wiring = new GameWiring(platform,
                                                 renderer,
                                                 Game.COMMAND_CAPACITY,
                                                 Game.loop(Scale.RATE, launch.maxFrameRate()),
                                                 launch.clock(),
                                                 launch.log());
        return new FrontEnd(wiring,
                            platform,
                            renderer,
                            launch.devices().apply(wiring.getInbox()),
                            launch.audio().apply(wiring.getInbox()),
                            launch.clock(),
                            launch.log());
    }

    /**
     * Close what the launcher of the game opened: the audio backend, then the input devices, even if the first fails.
     */
    void close()
    {
        try
        {
            audio.close();
        }
        finally
        {
            devices.closer().run();
        }
    }
}
