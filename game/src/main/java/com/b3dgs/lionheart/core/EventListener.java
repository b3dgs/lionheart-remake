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
package com.b3dgs.lionheart.core;

/**
 * Receives the events of each step, after the systems of the world, in the order they were posted.
 */
@FunctionalInterface
public interface EventListener
{
    /**
     * Receive an event. The listener may change the state of the game, as a system of the step; it may post other
     * events, received in the same step after the ones already posted. It never keeps the event.
     * 
     * @param event The event, valid during the call only.
     */
    void onEvent(Event event);
}
