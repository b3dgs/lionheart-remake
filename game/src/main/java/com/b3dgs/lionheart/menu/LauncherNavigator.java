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
package com.b3dgs.lionheart.menu;

import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * How a panel of the launcher menu opens another one and goes back to the one that opened it. A panel is shown at
 * once: only the scene fades, when it starts and when it leaves.
 */
public interface LauncherNavigator
{
    /**
     * Open a panel, keeping the current one and its cursor to come back to.
     * 
     * @param panel Creates the panel.
     */
    void open(Supplier<LauncherPanel> panel);

    /**
     * Open a panel with something to end when the player goes back from it.
     * 
     * @param panel Creates the panel.
     * @param left Called when the panel is left by the way back, <code>null</code> for nothing.
     */
    void open(Supplier<LauncherPanel> panel, Runnable left);

    /**
     * Go back to the panel that opened the current one; on the first panel, nothing happens.
     */
    void back();

    /**
     * Wait for a button: the next key or gamepad button pressed goes to the consumer, nothing else acts until then;
     * the back action stops waiting.
     * 
     * @param taker The consumer of the code of the button.
     */
    void capture(IntConsumer taker);

    /**
     * Tell if a button is waited for.
     * 
     * @return {@code true} while a binding is captured.
     */
    boolean isCapturing();
}
