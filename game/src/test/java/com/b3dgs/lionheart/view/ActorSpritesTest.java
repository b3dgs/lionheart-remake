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
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test the clip line of the actors drawn by {@link ActorSprites} (docs/reference/specs/objects-swamp-tower.md, "Type
 * 17: spike": drawn only above the line {@code y} of the record; "Type 24: alien with a tongue": not drawn below the
 * bottom of its area), the name of the colours of a stage and a template then the colours of a boss, the layer of
 * an actor drawn behind the tiles, and the colour of the hit flash of each world.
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

    /**
     * Test the colour register of the hit flash of each world (objects.md, "Colour of the hit flash"): 1 in the worlds
     * of 3 planes (1, 4, 5), 2 in those of 4 planes (3, 6, 7, 8), 17 in world 2; 1 out of the worlds of the original.
     */
    @Test
    void testFlashRegister()
    {
        final int[] expected =
        {
            1, 17, 2, 1, 1, 2, 2, 2
        };
        for (int world = 1; world <= expected.length; world++)
        {
            final ResourceKey tileset = new ResourceKey("worlds/world-" + world + "/tilesets/" + world + "-1.json");
            assertEquals(expected[world - 1], ActorSprites.getFlashRegister(tileset), "world " + world);
        }
        assertEquals(1, ActorSprites.getFlashRegister(new ResourceKey("worlds/custom/tilesets/a.json")));
        assertEquals(1, ActorSprites.getFlashRegister(new ResourceKey("worlds/world-9/tilesets/9-1.json")));
    }

    /**
     * Test the colour of the hit flash against the owner's recordings: pale grey-green 8B8 in 2_1 (colour 17, video
     * frames 1136 to 1142), grey-green 8A9 in 7_2 (colour 2 of the tiles, and of boss 7, which never changes it, frames
     * 5103 to 5127), pale pink EB9 for the flutterer of 1_e (colour 1 that boss 1 writes from 20 to 39 hit points,
     * frames 997 to 1016); never white.
     */
    @Test
    void testFlashColour()
    {
        final Resources resources = Game.createResources();
        final int[] world2 = PictureSetup.getTileRegisters(resources, new ResourceKey("worlds/world-2/tilesets/2-1.json"));
        assertEquals(0x88BB88, ActorSprites.getFlashColour(17, world2, null), "2_1");
        final int[] world7 = PictureSetup.getTileRegisters(resources, new ResourceKey("worlds/world-7/tilesets/7-2.json"));
        assertEquals(0x88AA99, ActorSprites.getFlashColour(2, world7, null), "7_2");
        final int[] boss7 =
        {
            0x000, 0xDDC, 0x8A9, 0x665, 0x543, 0x433, 0x222, 0x669, 0x447, 0x335, 0xE42, 0, 0, 0, 0, 0
        };
        assertEquals(0x88AA99, ActorSprites.getFlashColour(2, world7, boss7), "boss 7 never changes its colour 2");
        final int[] boss1 =
        {
            0x000, 0xEB9, 0xF85, 0xB64, 0x954, 0x733, 0x512, 0x000, 0, 0, 0, 0, 0, 0, 0, 0
        };
        final int[] world1 = PictureSetup.getTileRegisters(resources, new ResourceKey("worlds/world-1/tilesets/1-e.json"));
        assertEquals(0xEEBB99, ActorSprites.getFlashColour(1, world1, boss1), "1_e, boss 1 between 20 and 39 points");
    }

    /**
     * Test the slots of the silhouette of a flash drawn with the line palette: every pixel that is not transparent is
     * of the register of the flash, so it takes the colour of that register on its line.
     */
    @Test
    void testFlashSlots()
    {
        final int[] pixels =
        {
            0, 0xFF123456, 0x80FFFFFF, 0
        };
        final byte[] slots = ActorSprites.getFlashSlots(pixels, 2);
        assertEquals(0, slots[0]);
        assertEquals(2, slots[1]);
        assertEquals(2, slots[2]);
        assertEquals(0, slots[3]);
    }
}
