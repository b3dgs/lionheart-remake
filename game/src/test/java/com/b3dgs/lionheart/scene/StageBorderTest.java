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

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * Test the left border of the stages of world 2 (owner's playtest of 2026-12-21: the hero crossed the map at the left
 * border of 2_1 and 2_2): the walls of the column 0 of the original (requirements section 7, "Collision from the
 * tile", first line) stop the hero who walks left from the start, inside the map, without falling out of it.
 */
final class StageBorderTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Steps of the start: the hero lands. */
    private static final int LAND = 30;
    /** Steps of the walk to the left: more than the way to the border. */
    private static final int WALK = 400;
    /** Drop below the floor of the start that counts as a fall, meters (a hit of a climber may throw him up). */
    private static final double FALL = 1.0;

    /**
     * Test the walk to the left border.
     * 
     * @param stage The stage file.
     */
    @ParameterizedTest
    @ValueSource(strings = {"worlds/world-2/levels/2-1/stage.json", "worlds/world-2/levels/2-2/stage.json"})
    void testLeftBorder(String stage)
    {
        final StagePlay play = new StagePlay(RESOURCES,
                                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                                             StageStart.of(new ResourceKey(stage)),
                                             Actions.createPlayers(1),
                                             PlayTouch.split(new ViewSize(320, 240), 1),
                                             Strings.load(RESOURCES, Strings.REFERENCE));
        final List<ActionFrame> inputs = new ArrayList<>(List.of(new ActionFrame(Actions.LIST)));
        final ActionFrame input = inputs.get(0);
        for (int i = 0; i < LAND; i++)
        {
            input.clear();
            play.step(inputs);
        }
        final Transformable place = play.getPlace(0);
        final double feet = place.getY();
        for (int i = 0; i < WALK; i++)
        {
            input.clear();
            input.setDigital(Actions.LEFT, true, i == 0, false);
            play.step(inputs);
        }
        assertTrue(place.getX() > 0.0, stage + ": " + place.getX());
        assertTrue(place.getY() > feet - FALL, stage + ": not fallen out of the map, " + place.getY());
    }
}
