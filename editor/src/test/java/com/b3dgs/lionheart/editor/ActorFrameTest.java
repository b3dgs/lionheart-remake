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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.editor.ObjectSprite;
import com.b3dgs.lionengine.graphics.Animation;
import com.b3dgs.lionengine.graphics.AnimationLoop;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.resources.file.FileProvider;
import com.b3dgs.lionheart.actor.ActorSheet;

/**
 * Test the default frame of an actor type, the rule of the frame the editor draws a placed record with: the first
 * frame of {@code idle}, else of the first of {@code stand}, {@code move}, {@code walk}, {@code fly} the sheet has,
 * else the cell 0 of the sheet through the first animation that shows it; none without animation, without type file
 * or without sheet file; never mirrored.
 */
final class ActorFrameTest
{
    /** The data folder of the game. */
    private static final File DATA = new File("../game/src/main/resources");
    /** The key of the sheets made by the test. */
    private static final ResourceKey SHEET = new ResourceKey("sheet.json");
    /** The size of a cell, meters. */
    private static final double CELL = 2.0;
    /** The duration of a frame, seconds. */
    private static final double DURATION = 0.02;

    /**
     * Create an animation.
     *
     * @param frames The cells of its frames.
     * @return The animation.
     */
    private static Animation animation(int... frames)
    {
        return new Animation(frames, DURATION, AnimationLoop.LOOP);
    }

    /**
     * Create a sheet.
     *
     * @param animations The names and animations, in pairs, in the order of the file.
     * @return The sheet.
     */
    private static ActorSheet sheet(Object... animations)
    {
        final Map<String, Animation> map = new LinkedHashMap<>();
        for (int i = 0; i < animations.length; i += 2)
        {
            map.put((String) animations[i], (Animation) animations[i + 1]);
        }
        return new ActorSheet(SHEET, CELL, CELL, map);
    }

    /**
     * Test a sheet with {@code idle}: its first frame, whatever the other animations and their order.
     */
    @Test
    void testIdle()
    {
        final ActorFrame frame = ActorFrame.choose(sheet("star",
                                                         animation(0),
                                                         "walk",
                                                         animation(1, 2),
                                                         ActorFrame.IDLE,
                                                         animation(3, 4)));
        assertEquals(new ActorFrame(new ObjectSprite(SHEET, ActorFrame.IDLE), 0), frame);
        assertFalse(ActorFrame.MIRROR, "a record has no facing: never mirrored");
    }

    /**
     * Test a sheet without {@code idle}: the first of {@code stand}, {@code move}, {@code walk}, {@code fly} it has,
     * in that order, not in the order of the file; else the cell 0 through the first animation that shows it; else the
     * first frame of the first animation; none without animation.
     */
    @Test
    void testWithoutIdle()
    {
        assertEquals(new ActorFrame(new ObjectSprite(SHEET, "move"), 0),
                     ActorFrame.choose(sheet("fly", animation(0), "walk", animation(1), "move", animation(2))));
        assertEquals(new ActorFrame(new ObjectSprite(SHEET, "stand"), 0),
                     ActorFrame.choose(sheet("fly", animation(0), "stand", animation(1))));
        assertEquals(new ActorFrame(new ObjectSprite(SHEET, "fly"), 0),
                     ActorFrame.choose(sheet("star", animation(0), "fly", animation(5))));
        assertEquals(new ActorFrame(new ObjectSprite(SHEET, "turn"), 2),
                     ActorFrame.choose(sheet("star", animation(3), "turn", animation(2, 1, 0))),
                     "the cell 0 of the sheet, third frame of the first animation that shows it");
        assertEquals(new ActorFrame(new ObjectSprite(SHEET, "star"), 0),
                     ActorFrame.choose(sheet("star", animation(3), "turn", animation(2))));
        assertNull(ActorFrame.choose(sheet()));
    }

    /**
     * Test the default frame of the types of the data: a type file with a sheet gives the frame of its sheet, a type
     * without type file gives none, so its records keep their data only.
     */
    @Test
    void testTypeFiles()
    {
        final Resources resources = new Resources(new FileProvider(DATA));
        final ActorFrame eater = ActorFrame.load(resources, new ResourceKey("worlds/world-1/sprites/eater-type.json"));
        assertNotNull(eater);
        assertEquals(new ActorFrame(new ObjectSprite(new ResourceKey("worlds/world-1/sprites/eater.json"), "move"), 0),
                     eater);
        assertNull(ActorFrame.load(resources, new ResourceKey("worlds/world-1/sprites/none-type.json")));
    }
}
