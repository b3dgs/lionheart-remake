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
package com.b3dgs.lionheart.gallery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.scene.Game;

/**
 * Test {@link Contents}.
 */
final class ContentsTest
{
    /**
     * Test that a list written is read again, its files sorted.
     */
    @Test
    void testRoundTrip()
    {
        final Contents contents = new Contents("picture", List.of(new ResourceKey("b.png"), new ResourceKey("a.png")));

        final byte[] bytes = contents.write();
        final Contents read = Contents.read(new JsonReader().read(bytes, "gallery/picture.json"));

        assertEquals(new Contents("picture", List.of(new ResourceKey("a.png"), new ResourceKey("b.png"))), read);
        assertEquals(new ResourceKey("gallery/picture.json"), Contents.key("picture"));
    }

    /**
     * Test the refusals: another format, a newer version, an unknown converter, a missing member.
     */
    @Test
    void testRefusals()
    {
        final String text = new String(new Contents("level", List.of()).write(), StandardCharsets.UTF_8);

        for (final String[] change : new String[][]
        {
            {
                "lionheart.gallery", "lionheart.other"
            },
            {
                "\"version\": 1", "\"version\": 2"
            },
            {
                "\"level\"", "\"levels\""
            },
            {
                "\"files\"", "\"file\""
            }
        })
        {
            final String changed = text.replace(change[0], change[1]);
            final JsonValue root = new JsonReader().read(changed, "a.json");
            assertThrows(DefinitionException.class, () -> Contents.read(root));
        }
    }

    /**
     * Test that the resources of the game have the list of every converter, written by the module convert.
     */
    @Test
    void testGameLists()
    {
        final Resources resources = Game.createResources();
        for (final String converter : Contents.CONVERTERS)
        {
            final Contents contents = Contents.load(resources, converter);

            assertEquals(converter, contents.converter());
            for (final ResourceKey file : contents.files())
            {
                assertTrue(resources.exists(file), file.path());
            }
        }
    }
}
