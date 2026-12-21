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
package com.b3dgs.lionheart.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.graphics.ColorMapping;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;

/**
 * Test the clip line of the actors drawn by {@link ActorSprites} (docs/reference/specs/objects-swamp-tower.md, "Type
 * 17: spike": drawn only above the line {@code y} of the record; "Type 24: alien with a tongue": not drawn below the
 * bottom of its area), the name of the colours of a stage and a template then the colours of a boss, and the layer of
 * an actor drawn behind the tiles.
 */
final class ActorSpritesTest
{
    /** Height of the picture of the spike, pixels. */
    private static final int SPIKE = 32;
    /** Height of the picture of the alien with a tongue, pixels. */
    private static final int ALIEN = 61;
    /** Type of the explosion of the death of boss 1. */
    private static final int RISING_EXPLOSION = 53;

    /**
     * Test the spike: at its record (pos 0) nothing is shown, at the peep (pos 8) its top 8 lines, risen to its top
     * (pos 32) all its 32 lines.
     */
    @Test
    void testSpike()
    {
        final long line = 100L;
        assertEquals(0, ActorSprites.getShownRows(line, line, SPIKE), "pos 0, hidden in the ground");
        assertEquals(8, ActorSprites.getShownRows(line - 8L, line, SPIKE), "pos 8, peeping");
        assertEquals(SPIKE, ActorSprites.getShownRows(line - 32L, line, SPIKE), "pos 32, risen");
    }

    /**
     * Test the alien: hidden while its top is under the bottom of its area, out when its whole picture is above it,
     * half out on the way; never more lines than its picture.
     */
    @Test
    void testAlien()
    {
        final long bottom = 200L;
        assertEquals(0, ActorSprites.getShownRows(bottom + 7L, bottom, ALIEN), "hidden, all under the line");
        assertEquals(ALIEN, ActorSprites.getShownRows(bottom - 61L, bottom, ALIEN), "out");
        assertEquals(30, ActorSprites.getShownRows(bottom - 30L, bottom, ALIEN), "half out");
        assertEquals(ALIEN, ActorSprites.getShownRows(bottom - 100L, bottom, ALIEN), "never more than the picture");
    }

    /**
     * Test the layer of an actor: behind the tiles with the body of the boss when its type file says
     * {@value ActorSprites#BEHIND_TILES} (the explosions of the death of boss 1, owner 2026-12-21), else among the
     * objects.
     */
    @Test
    void testBehindTiles()
    {
        final ActorKind behind = ActorFixture.kind(RISING_EXPLOSION, "{\"behindTiles\": true}", "move 1 1 once");
        final ActorKind front = ActorFixture.kind(RISING_EXPLOSION, null, "move 1 1 once");
        assertEquals(StagePicture.LAYER_BACKGROUND, ActorSprites.getLayer(behind, StagePicture.LAYER_OBJECTS));
        assertTrue(StagePicture.LAYER_BACKGROUND < StagePicture.LAYER_TILES, "behind the tiles");
        assertEquals(StagePicture.LAYER_OBJECTS, ActorSprites.getLayer(front, StagePicture.LAYER_OBJECTS));
    }

    /**
     * Test the name of the colours of a stage: the name of its theme file.
     */
    @Test
    void testColours()
    {
        assertEquals("5-e", ActorSprites.getColours(new ResourceKey("worlds/world-5/theme/5-e.json")));
        assertEquals("2-2", ActorSprites.getColours(new ResourceKey("2-2")));
    }

    /**
     * Test a template of a stage then the colours of a boss: a colour of the template takes the colour of the boss of
     * its target, a colour of the boss alone keeps its own.
     */
    @Test
    void testCompose()
    {
        final ColorMapping stage = ColorMapping.NONE.with(0xFF11_1111, 0xFF22_2222).with(0xFF33_3333, 0xFF44_4444);
        final ColorMapping boss = ColorMapping.NONE.with(0xFF22_2222, 0xFF55_5555).with(0xFF11_1111, 0xFF66_6666)
                                                   .with(0xFF77_7777, 0xFF88_8888);
        final ColorMapping both = ActorSprites.compose(stage, boss);
        assertEquals(0xFF55_5555, both.apply(0xFF11_1111));
        assertEquals(0xFF44_4444, both.apply(0xFF33_3333));
        assertEquals(0xFF88_8888, both.apply(0xFF77_7777));
        assertEquals(0xFF55_5555, both.apply(0xFF22_2222));
        assertEquals(4, both.size());
        assertTrue(ActorSprites.compose(ColorMapping.NONE, ColorMapping.NONE).isIdentity());
        assertEquals(boss, ActorSprites.compose(ColorMapping.NONE, boss));
    }
}
