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
package com.b3dgs.lionheart.arena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * Test {@link WaveFile}: its values in steps, what it refuses, and the waves of the battle.
 */
final class WaveFileTest
{
    /** Start of a file. */
    private static final String HEAD = "{\"format\": \"lionheart.waves\", \"version\": 1, ";
    /** An object. */
    private static final String OBJECT = "{\"record\": 1, \"enemy\": 3, \"type\": 7, \"area\": [1.0, 2.0, 3.0, 3.0]}";

    /**
     * Read a file.
     * 
     * @param members Its members after the version.
     * @return The file.
     */
    private static WaveFile read(String members)
    {
        return WaveFile.read(new JsonReader().read(HEAD + members + "}", "test"));
    }

    /**
     * Test the values: the times in steps, the objects as records.
     */
    @Test
    void testRead()
    {
        final WaveFile file = read("\"end\": 10.0, \"most\": 4, \"waves\": [{\"time\": 1.5, \"objects\": ["
                                   + OBJECT
                                   + "]}, {\"time\": 1.5, \"objects\": ["
                                   + OBJECT
                                   + "]}]");
        assertEquals(500, file.end());
        assertEquals(4, file.most());
        assertEquals(List.of(75, 75), file.waves().stream().map(Wave::step).toList());
        assertEquals(7, file.waves().get(0).objects().get(0).getType());
        assertEquals(5.0, file.waves().get(0).objects().get(0).getTop());
    }

    /**
     * Test what is refused: a wave before the one before it or after the end, a wave without object, no place for an
     * enemy, an unknown member.
     * 
     * @param members The members of the file.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "\"end\": 9, \"most\": 1, \"waves\": [{\"time\": 2, \"objects\": [#]}, {\"time\": 1, \"objects\": [#]}]",
        "\"end\": 9, \"most\": 1, \"waves\": [{\"time\": 9.5, \"objects\": [#]}]",
        "\"end\": 9, \"most\": 1, \"waves\": [{\"time\": 1, \"objects\": []}]",
        "\"end\": 9, \"most\": 0, \"waves\": []",
        "\"end\": 0, \"most\": 1, \"waves\": []",
        "\"most\": 1, \"waves\": []",
        "\"end\": 9, \"most\": 1, \"waves\": [{\"time\": 1, \"objects\": [#], \"speed\": 2}]"
    })
    void testRefused(String members)
    {
        final String text = members.replace("#", OBJECT);
        assertThrows(DefinitionException.class, () -> read(text));
    }

    /**
     * Test the waves of the battle: the 84 of the old remake, each object with a kind of the stage and its type.
     */
    @Test
    void testBattle()
    {
        final Resources resources = Game.createResources();
        final StageFile stage = StageFile.load(resources,
                                               new ResourceKey("worlds/arena/levels/battle/stage.json"));
        final WaveFile file = WaveFile.load(resources, stage.arena().waves());
        assertEquals(84, file.waves().size());
        assertEquals(50, file.waves().get(0).step());
        assertEquals(8150, file.waves().get(83).step());
        assertEquals(8835, file.end());
        assertEquals(169, file.waves().stream().mapToInt(wave -> wave.objects().size()).sum());
        file.waves()
            .forEach(wave -> wave.objects()
                                 .forEach(placed -> assertTrue(stage.actors()
                                                                    .containsKey(Integer.valueOf(placed.getEnemy())))));
    }
}
