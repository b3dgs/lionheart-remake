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
package com.b3dgs.lionheart.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;
import com.b3dgs.lionheart.input.Actions;

/**
 * Test {@link SoundService}: the effects posted in a step are played after its systems, the other events ignored.
 */
final class SoundServiceTest
{
    /** Sound of an object hit with points left (objects-swamp-tower.md, "Standard reaction to a hit"). */
    private static final int HIT_SOUND = 7;
    /** A service that plays nothing. */
    private static final SoundService SILENT = (effect, x, y) ->
    {
        // Nothing to play.
    };

    /**
     * Test that the service plays the sound events of a step, and only them.
     */
    @Test
    void testPlaysSoundEvents()
    {
        final Simulation simulation = new Simulation(Simulation.DEFAULT_SEED, Actions.createPlayers(1));
        final List<String> played = new ArrayList<>();
        simulation.getEvents().addListener((SoundService) (effect, x, y) -> played.add(effect + " " + x + " " + y));
        simulation.getEvents().addListener(SILENT);
        simulation.getWorld().addSystem(step ->
        {
            simulation.getEvents().hit(1L, 2L, 1);
            simulation.getEvents().sound(HIT_SOUND, 1.5, 2.0);
            simulation.getEvents().pickup(0, 3L, 5);
        }, Slots.FIGHT);

        simulation.step(Scale.STEP_SECONDS);

        assertEquals(List.of(HIT_SOUND + " 1.5 2.0"), played);
    }
}
