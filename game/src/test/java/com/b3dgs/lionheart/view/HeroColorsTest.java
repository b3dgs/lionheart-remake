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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.graphics.ColorMapping;
import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test the colours of the clothes of the players (docs/remake/versus.md, "Colours").
 */
final class HeroColorsTest
{
    /** Players of the file. */
    private static final int PLAYERS = 4;
    /** Colours of the clothes. */
    private static final int CLOTHES = 4;

    /** The resources of the game. */
    private final Resources resources = Game.createResources();

    /**
     * Test the file of the game: the first player keeps the colours of the original, the others have their own, all
     * different, and the colours start again after the last player.
     */
    @Test
    void testGame()
    {
        final HeroColors colors = HeroColors.load(resources);
        assertEquals(PLAYERS, colors.clothes().size());
        assertEquals(PLAYERS, colors.faces().size());
        assertEquals(ColorMapping.NONE, colors.getClothes(0));
        assertEquals(colors.getClothes(1), colors.getClothes(PLAYERS + 1));
        final Set<ColorMapping> looks = new HashSet<>();
        for (int player = 0; player < PLAYERS; player++)
        {
            assertEquals(player == 0 ? 0 : CLOTHES, colors.getClothes(player).size());
            looks.add(colors.getClothes(player));
            looks.add(colors.getFace(player));
        }
        assertEquals(PLAYERS * 2, looks.size());
    }

    /**
     * Test the pictures: one player has the colours he always had, a second one adds his clothes and his picture is
     * another image of the same cell.
     */
    @Test
    void testPictures()
    {
        final RecordingBackend backend = new RecordingBackend();
        final ImageCache cache = new ImageCache(resources, backend);
        final CommandBuffer commands = new CommandBuffer(320, 240, 4);
        try (HeroSprites one = new HeroSprites(resources, cache, new SheetGroup(cache));
             HeroSprites two = new HeroSprites(resources, cache, new SheetGroup(cache), 2))
        {
            assertEquals(one.getColors().length + CLOTHES, two.getColors().length);
            assertEquals(1L, Arrays.stream(two.getColors()).filter(color -> color == 0x225522).count());
            assertEquals(0L, Arrays.stream(one.getColors()).filter(color -> color == 0x225522).count());
            for (int player = 0; player < 2; player++)
            {
                two.render(commands, player, 100.0, 120.0, 11, true, 1, HeroSprites.NO_TRAIL, 0, null);
            }
            backend.present(commands);
            assertNotEquals(backend.getLastFrame().get(0).getTexture(), backend.getLastFrame().get(1).getTexture());
        }
    }

    /**
     * Test that a player without as many colours as the picture is refused.
     */
    @Test
    void testRefused()
    {
        final String text = """
            {"format": "lionheart.hero-colors", "version": 1, "clothes": ["#222255", "#555566"], "face": ["#444477"],
             "players": [{"name": "a", "clothes": ["#222255", "%s], "face": ["#447744"]}]}
            """;
        final HeroColors colors = HeroColors.read(new JsonReader().read(text.formatted("#111111\""), "colors"));
        assertEquals(1, colors.getClothes(0).size());
        final JsonValue one = new JsonReader().read(text.replace(", \"%s", ""), "colors");
        assertThrows(DefinitionException.class, () -> HeroColors.read(one));
    }
}
