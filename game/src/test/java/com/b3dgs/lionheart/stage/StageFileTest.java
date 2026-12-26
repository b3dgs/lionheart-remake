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
package com.b3dgs.lionheart.stage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.DefinitionException;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.DataExamples;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.view.Copper;

/**
 * Test {@link StageFile} on its example, {@code data/stage.json}.
 */
final class StageFileTest
{
    /** Name of the example. */
    private static final String EXAMPLE = "stage";

    /**
     * Test the reading of the example: theme, level, difficulties with their level, objects and rules.
     */
    @Test
    void testExample()
    {
        final StageFile stage = StageFile.load(DataExamples.resources(), DataExamples.key(EXAMPLE));

        assertEquals(DataExamples.key("theme"), stage.theme());
        assertEquals(DataExamples.key("level"), stage.level());
        assertEquals(3, stage.difficulties().size());
        assertTrue(stage.getDifficulty("normal").isSameLevel());
        assertEquals(new StageDifficulty("hard", null, DataExamples.key("level-hard")), stage.getDifficulty("hard"));
        assertEquals(new StageDifficulty("beginner", DataExamples.key("level-beginner"), null),
                     stage.getDifficulty("beginner"));
        assertFalse(stage.getDifficulty("hard").isSameLevel());
        assertNull(stage.getDifficulty("lionhard"));
        assertEquals(Map.of("explosion-big", DataExamples.key("actor")), stage.objects());
        assertEquals(new StageRules(true,
                                    null,
                                    StageRules.NO_WORLD,
                                    null,
                                    0,
                                    Copper.HERO_LINE,
                                    StageRules.NO_WATER,
                                    true,
                                    null,
                                    new Track("1-e", 2),
                                    null),
                     stage.rules());
        assertFalse(stage.rules().hasWater());
        assertNull(stage.placement());
        assertEquals(Map.of(), stage.actors());
        assertEquals(new ResourceKey("data/placement.json"), stage.getPlacement(stage.getDifficulty("normal")));
        assertEquals(new ResourceKey("data/placement.json"), stage.getPlacement(stage.getDifficulty("hard")));
        assertEquals(DataExamples.key("level-beginner"), stage.getLevel(stage.getDifficulty("beginner")));
        assertEquals(DataExamples.key("level"), stage.getLevel(stage.getDifficulty("hard")));
        assertEquals(stage.getDifficulty("normal"), stage.getDifficultyOrFirst("lionhard"));
        assertEquals(stage.getDifficulty("hard"), stage.getDifficultyOrFirst("hard"));
        assertEquals(10, StageFile.ROLES.size());
        assertEquals(List.of(new StageHint(2.0, 8.5, "training.walk", List.of(Actions.LEFT, Actions.RIGHT)),
                             new StageHint(8.5, 12.0, "training.slope", List.of())),
                     stage.hints());
    }

    /**
     * Test the hints: their part of the level, a part that ends before it starts and an action no text can name
     * refused.
     */
    @Test
    void testHints()
    {
        final StageHint hint = new StageHint(2.0, 8.5, "training.walk", List.of());
        assertFalse(hint.isAt(1.99));
        assertTrue(hint.isAt(2.0));
        assertTrue(hint.isAt(8.49));
        assertFalse(hint.isAt(8.5));
        final JsonValue empty = DataExamples.change(EXAMPLE, "\"to\": 8.5", "\"to\": 2");
        assertThrows(DefinitionException.class, () -> StageFile.read(empty));
        final JsonValue action = DataExamples.change(EXAMPLE, "\"left\"", "\"pause\"");
        assertThrows(DefinitionException.class, () -> StageFile.read(action));
    }

    /**
     * Test the rules of an arena: none by default, the hearts of the panel at most, the waves or none, the supply, the
     * duel and the starts.
     */
    @Test
    void testArena()
    {
        assertNull(StageFile.load(DataExamples.resources(), DataExamples.key(EXAMPLE)).arena());
        assertEquals(new StageArena(8, new ResourceKey("data/waves.json"), null, false, List.of()),
                     readArena("\"hearts\": 8, \"waves\": \"data/waves.json\""));
        assertEquals(new StageArena(1, null, null, false, List.of()), readArena("\"hearts\": 1"));
        assertEquals(new StageArena(8, null, new ResourceKey("data/supply.json"), true, List.of(2.0, 6.5)),
                     readArena("\"hearts\": 8, \"supply\": \"data/supply.json\", \"duel\": true, \"starts\": [2, 6.5]"));
        for (final String refused : List.of("\"hearts\": 0", "\"hearts\": 9", "\"waves\": \"data/waves.json\""))
        {
            assertThrows(DefinitionException.class, () -> readArena(refused), refused);
        }
    }

    /**
     * Read the example with the rules of an arena.
     * 
     * @param members The members of the arena.
     * @return The rules.
     */
    private static StageArena readArena(String members)
    {
        return StageFile.read(DataExamples.change(EXAMPLE,
                                                  "\"theme\": \"data/theme.json\"",
                                                  "\"theme\": \"data/theme.json\", \"arena\": {" + members + "}"))
                        .arena();
    }

    /**
     * Test the other theme of a part of a stage: none by default; up to the end of the level without its right; a part
     * that ends before it starts, a missing theme or left and an unknown member refused.
     */
    @Test
    void testThemeChange()
    {
        assertNull(StageFile.load(DataExamples.resources(), DataExamples.key(EXAMPLE)).change());
        final ThemeChange part = readChange("\"theme\": \"data/theme.json\", \"from\": 4, \"to\": 9.5");
        assertEquals(new ThemeChange(DataExamples.key("theme"), 4.0, 9.5), part);
        assertFalse(part.isAt(3.99));
        assertTrue(part.isAt(4.0));
        assertTrue(part.isAt(9.49));
        assertFalse(part.isAt(9.5));
        assertTrue(readChange("\"theme\": \"data/theme.json\", \"from\": 4").isAt(1.0E6));
        for (final String refused : List.of("\"theme\": \"data/theme.json\", \"from\": 4, \"to\": 4",
                                            "\"theme\": \"data/theme.json\", \"from\": -1",
                                            "\"theme\": \"data/theme.json\"",
                                            "\"from\": 4",
                                            "\"theme\": \"data/theme.json\", \"from\": 4, \"steps\": 9"))
        {
            assertThrows(DefinitionException.class, () -> readChange(refused), refused);
        }
    }

    /**
     * Read the other theme of a stage.
     * 
     * @param members The members of the object of the change.
     * @return The change.
     */
    private static ThemeChange readChange(String members)
    {
        return StageFile.read(DataExamples.change(EXAMPLE,
                                                  "\"theme\": \"data/theme.json\"",
                                                  "\"theme\": \"data/theme.json\", \"themeChange\": {" + members + "}"))
                        .change();
    }

    /**
     * Test the defaults: no object, no rules.
     */
    @Test
    void testDefaults()
    {
        final StageFile stage = StageFile.read(DataExamples.change(EXAMPLE,
                                                                   "\"objects\": {\n    \"explosion-big\": \"data/actor.json\"\n  },\n  \"rules\": {\n    \"ride\": true,\n    \"victoryMusic\": \"1-e\",\n    \"victorySong\": 2\n  }",
                                                                   "\"rules\": {\"loading\": \"a.png\"}"));

        assertEquals(Map.of(), stage.objects());
        assertEquals(new ResourceKey("a.png"), stage.rules().loading());
        assertEquals(StageRules.DEFAULT,
                     new StageRules(false,
                                    null,
                                    StageRules.NO_WORLD,
                                    null,
                                    0,
                                    Copper.HERO_LINE,
                                    StageRules.NO_WATER,
                                    true,
                                    null,
                                    null,
                                    null));
    }

    /**
     * Test the members added for the play of a story: the placement, the actors by enemy index, the rules of the
     * loading picture, the songs, the hero line, the blinking and the water (game-loop.md, "Load of a stage").
     */
    @Test
    void testPlayMembers()
    {
        final String members = "\"placement\": \"data/objects.json\", "
                               + "\"actors\": {\"12\": \"data/actor.json\", \"3\": \"data/actor.json\"}, "
                               + "\"rules\": {\"world\": 1, \"music\": \"1-x\", \"song\": 2, "
                               + "\"heroLine\": 17, \"water\": 48, \"blink\": false, "
                               + "\"bossMusic\": \"2-e\", \"victoryMusic\": \"3-e\", \"victorySong\": 4, "
                               + "\"amuletMusic\": \"4-x\", \"amuletSong\": 5}";
        final StageFile stage = StageFile.read(DataExamples.change(EXAMPLE,
                                                                   "\"rules\": {\n    \"ride\": true,\n    \"victoryMusic\": \"1-e\",\n    \"victorySong\": 2\n  }",
                                                                   members));
        assertEquals(new ResourceKey("data/objects.json"), stage.placement());
        assertEquals(new ResourceKey("data/objects.json"), stage.getPlacement(stage.getDifficulty("normal")));
        assertEquals(new ResourceKey("data/placement.json"), stage.getPlacement(stage.getDifficulty("beginner")));
        final ResourceKey actor = DataExamples.key("actor");
        assertEquals(Map.of(Integer.valueOf(3), actor, Integer.valueOf(12), actor), stage.actors());
        assertEquals(new StageRules(false,
                                    null,
                                    1,
                                    "1-x",
                                    2,
                                    17,
                                    48,
                                    false,
                                    new Track("2-e", 0),
                                    new Track("3-e", 4),
                                    new Track("4-x", 5)),
                     stage.rules());
        assertTrue(stage.rules().hasWater());
        DataExamples.assertRefused(StageFile::read,
                                   EXAMPLE,
                                   "\"ride\": true",
                                   "\"ride\": true}, \"actors\": {\"a\": \"data/actor.json\"}, \"other\": {\"ride\": true",
                                   "actors");
        DataExamples.assertRefused(StageFile::read, EXAMPLE, "\"ride\": true", "\"water\": -2", "water");
        DataExamples.assertRefused(StageFile::read, EXAMPLE, "\"victorySong\": 2", "\"victorySong\": -1",
                                   "victorySong");
        DataExamples.assertRefused(StageFile::read, EXAMPLE, "\"ride\": true", "\"blink\": 0", "blink");
    }

    /**
     * Test the refusals: another format, a newer version, each missing field, an unknown field, an unknown role, no
     * difficulty, a version named twice, a level and differences together.
     */
    @Test
    void testRefusals()
    {
        for (final String field : new String[]
        {
            "theme", "level", "difficulties"
        })
        {
            DataExamples.assertCommonRefusals(StageFile::read, EXAMPLE, StageFile.FORMAT, field);
        }
        DataExamples.assertRefused(StageFile::read, EXAMPLE, "\"explosion-big\"", "\"explosion\"", "explosion");
        DataExamples.assertRefused(StageFile::read, EXAMPLE, "\"ride\": true", "\"ride\": 1", "ride");
        DataExamples.assertRefused(StageFile::read, EXAMPLE, "\"levels\": \"normal\"", "\"levels\": \"\"", "levels");
        DataExamples.assertRefused(StageFile::read, EXAMPLE, "\"levels\": \"beginner\"", "\"levels\": \"hard\"",
                                   "levels");
        DataExamples.assertRefused(StageFile::read,
                                   EXAMPLE,
                                   "\"differences\": \"data/level-hard.json\"",
                                   "\"differences\": \"data/level-hard.json\", \"level\": \"data/a.json\"",
                                   "differences");
    }
}
