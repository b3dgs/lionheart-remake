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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.AudioSetup;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the extro as a scene: its ending chosen by the amulet, the button held from the play that does not skip it, a
 * new press that does (specs/cinematics.md 2.2, 12, requirement S3).
 */
final class ExtroSceneTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = Game.createResources();
    /** The logical size. */
    private static final ViewSize SIZE = new ViewSize(320, 240);

    /** The scenes switched to. */
    private final List<Scene> switched = new ArrayList<>();

    /**
     * Create the extro.
     * 
     * @param input The input.
     * @param amulet {@code true} for the ending with the amulet.
     * @return The scene.
     */
    private CinematicScene create(InputState input, boolean amulet)
    {
        final PlayServices services = new PlayServices(RESOURCES,
                                                       new RecordingBackend(),
                                                       Strings.load(RESOURCES, Strings.REFERENCE),
                                                       AudioSetup.createSilent(RESOURCES),
                                                       null,
                                                       null,
                                                       false,
                                                       null);
        return new CinematicScene(() -> services,
                                  new CommandBuffer(SIZE.width(), SIZE.height(), 4096),
                                  SIZE,
                                  input,
                                  switched::add,
                                  () -> null,
                                  amulet ? CinematicScene.extroWithAmulet() : CinematicScene.extroWithoutAmulet());
    }

    /**
     * Test the endings: the flag of the amulet chooses the scenes.
     */
    @Test
    void testEndings()
    {
        assertEquals(Set.of("amulet"), CinematicScene.extroWithAmulet().flags());
        assertEquals(Set.of("no-amulet"), CinematicScene.extroWithoutAmulet().flags());
        final InputState input = Actions.createPlayers(1).get(0).getState();
        final CinematicScene extro = create(input, true);
        extro.enter();
        assertTrue(extro.getPlayer()
                        .getTimeline()
                        .getEntries()
                        .stream()
                        .anyMatch(entry -> "amulet".equals(entry.scene().name())));
        extro.exit();
    }

    /**
     * Test the button held from the play: it does not skip the extro; a new press does, then the next scene.
     */
    @Test
    void testHeldThenPressed()
    {
        final InputState input = Actions.createPlayers(1).get(0).getState();
        final CinematicScene extro = create(input, false);
        input.press(Key.SPACE);
        input.advance();
        extro.enter();
        for (int i = 0; i < 200; i++)
        {
            extro.update(1.0 / 50);
            extro.render(1.0, 1.0 / 50);
        }
        assertFalse(extro.getPlayer().isSkipped());
        input.release(Key.SPACE);
        extro.update(1.0 / 50);
        input.press(Key.SPACE);
        extro.update(1.0 / 50);
        input.release(Key.SPACE);
        assertTrue(extro.getPlayer().isSkipped());
        int steps = 0;
        while (switched.isEmpty() && steps < 100)
        {
            extro.update(1.0 / 50);
            steps++;
        }
        assertEquals(1, switched.size());
        extro.exit();
    }
}
