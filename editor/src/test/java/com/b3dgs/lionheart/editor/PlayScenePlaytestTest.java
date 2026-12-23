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
package com.b3dgs.lionheart.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.runtime.Scene;

/**
 * Test the entry of the scene of a playtest ({@link PlayScenePlaytest}): a scene whose entry fails is left once, as the
 * scene manager of the engine does, and the failure is told.
 */
final class PlayScenePlaytestTest
{
    /**
     * Test the entry of a scene that fails, then of one that does not.
     */
    @Test
    void testEnterFailure()
    {
        final IllegalStateException failure = new IllegalStateException("refused");
        final List<String> calls = new ArrayList<>();

        assertSame(failure,
                   assertThrows(IllegalStateException.class,
                                () -> PlayScenePlaytest.enter(new Recorded(calls, failure))));
        assertEquals(List.of("enter", "exit"), calls);

        calls.clear();
        PlayScenePlaytest.enter(new Recorded(calls, null));
        assertEquals(List.of("enter"), calls, "left by the run");
    }

    /**
     * A scene that keeps its calls.
     * 
     * @param calls The calls.
     * @param failure Thrown by the entry, {@code null} for none.
     */
    private record Recorded(List<String> calls, RuntimeException failure) implements Scene
    {
        @Override
        public void enter()
        {
            calls.add("enter");
            if (failure != null)
            {
                throw failure;
            }
        }

        @Override
        public void update(double stepSeconds)
        {
            calls.add("update");
        }

        @Override
        public void render(double alpha, double unscaledDeltaSeconds)
        {
            calls.add("render");
        }

        @Override
        public void exit()
        {
            calls.add("exit");
        }
    }
}
