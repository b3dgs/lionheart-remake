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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.DataExamples;
import com.b3dgs.lionheart.input.Actions;

/**
 * Test {@link StoryFile} on its example, {@code data/story.json}: three stages, every kind of link and passage.
 */
final class StoryFileTest
{
    /** Name of the example. */
    private static final String EXAMPLE = "story";

    /**
     * Test the reading of the example.
     */
    @Test
    void testExample()
    {
        final StoryFile story = StoryFile.load(DataExamples.resources(), DataExamples.key(EXAMPLE));

        assertEquals("story.example", story.title());
        assertEquals(List.of(DataExamples.key("difficulty")), story.difficulties());
        assertEquals("first", story.start());
        assertEquals(List.of("first", "secret", "second"), story.stages().stream().map(StoryStage::id).toList());
        assertEquals(DataExamples.key("stage"), story.getStage("first").stage());
        assertEquals(List.of(new StoryLink(LinkKind.NEXT, "second", null, null),
                             new StoryLink(LinkKind.SECRET, "secret", Passage.CUT, null)),
                     story.getStage("first").links());
        assertEquals(List.of(new StoryLink(LinkKind.RETURN, "second", Passage.SEAMLESS, null)),
                     story.getStage("secret").links());
        final List<StoryLink> last = story.getStage("second").links();
        assertEquals(new StoryLink(LinkKind.CONDITION, "first", null, "amulet"), last.get(0));
        assertEquals(LinkKind.BOSS_VICTORY, last.get(1).kind());
        assertTrue(last.get(1).isEnd());
        assertFalse(last.get(0).isEnd());
        assertNull(story.getStage("none"));
        assertEquals(List.of("first", "secret"), story.cheats());
        final StoryFile none = StoryFile.read(DataExamples.change(EXAMPLE,
                                                                  ",\n  \"cheats\": [\n    \"first\",\n    \"secret\"\n  ]",
                                                                  ""));
        assertEquals(List.of(), none.cheats());
    }

    /**
     * Test the chains: the version that has one plays it, the others play the stages of the story; a stage started apart
     * finds the chain that holds it.
     */
    @Test
    void testChains()
    {
        final String chain = "{\"levels\": \"%s\", \"start\": \"%s\", \"stages\": [{\"id\": \"short\","
                             + " \"stage\": \"data/short.json\", \"links\": [{\"kind\": \"next\"}]}]}";
        final String easy = chain.formatted("easy", "short");
        final String format = "\"version\": 1,";
        final StoryFile story = StoryFile.read(DataExamples.change(EXAMPLE, format, format + "\"chains\": [" + easy + "],"));
        final ResourceKey stage = new ResourceKey("data/short.json");

        final StoryFile played = story.getChain("easy");
        assertEquals("short", played.start());
        assertEquals(List.of("short"), played.stages().stream().map(StoryStage::id).toList());
        assertEquals(List.of(), played.cheats());
        assertEquals(story.title(), played.title());
        assertEquals("first", story.getChain("normal").start());

        assertEquals("short", story.getChain("easy", stage).start());
        assertEquals("short", story.getChain("normal", stage).start());
        assertEquals("first", story.getChain("easy", DataExamples.key("stage")).start());
        assertEquals("first", story.getChain("normal", new ResourceKey("data/none.json")).start());

        DataExamples.assertRefused(StoryFile::read, EXAMPLE, format,
                                   format + "\"chains\": [" + easy + ", " + easy + "],", "levels");
        DataExamples.assertRefused(StoryFile::read, EXAMPLE, format,
                                   format + "\"chains\": [" + chain.formatted("easy", "none") + "],", "start");
    }

    /**
     * Test the passage of a link: a link that names {@code fade} is not a link that names none.
     */
    @Test
    void testPassage()
    {
        final StoryFile named = StoryFile.read(DataExamples.change(EXAMPLE, "\"cut\"", "\"fade\""));

        assertEquals(Passage.FADE, named.getStage("first").links().get(1).passage());
        assertNull(named.getStage("first").links().get(0).passage());
    }

    /**
     * Test that no link of the original story names a cut or a fade: they pass as the original does.
     */
    @Test
    void testOriginal()
    {
        final StoryFile story = StoryFile.load(DataExamples.resources(),
                                               new ResourceKey("stories/lionheart/story.json"));
        for (final StoryStage stage : story.stages())
        {
            for (final StoryLink link : stage.links())
            {
                assertTrue(link.passage() == null || link.passage() == Passage.SEAMLESS, stage::id);
            }
        }
    }

    /**
     * Test the names of the kinds and passages in a file.
     */
    @Test
    void testFileNames()
    {
        assertEquals("boss-victory", LinkKind.BOSS_VICTORY.getFileName());
        assertEquals(LinkKind.BOSS_VICTORY, LinkKind.fromFileName("boss-victory"));
        assertEquals("seamless", Passage.SEAMLESS.getFileName());
        assertEquals(Passage.SEAMLESS, Passage.fromFileName("seamless"));
    }

    /**
     * Test the refusals: another format, a newer version, each missing field, an unknown field, an unknown kind, a
     * stage id twice, a start, a link or a cheat key to no stage, more cheat stages than keys, a condition without its kind, a condition link without condition.
     */
    @Test
    void testRefusals()
    {
        for (final String field : new String[]
        {
            "title", "difficulties", "start", "stages"
        })
        {
            DataExamples.assertCommonRefusals(StoryFile::read, EXAMPLE, StoryFile.FORMAT, field);
        }
        DataExamples.assertRefused(StoryFile::read, EXAMPLE, "\"kind\": \"next\"", "\"kind\": \"exit\"", "kind");
        DataExamples.assertRefused(StoryFile::read, EXAMPLE, "\"passage\": \"cut\"", "\"passage\": \"wipe\"",
                                   "passage");
        DataExamples.assertRefused(StoryFile::read, EXAMPLE, "\"id\": \"secret\"", "\"id\": \"first\"", "id");
        DataExamples.assertRefused(StoryFile::read, EXAMPLE, "\"start\": \"first\"", "\"start\": \"none\"", "start");
        DataExamples.assertRefused(StoryFile::read, EXAMPLE, "\"to\": \"second\",", "\"to\": \"none\",", "to");
        DataExamples.assertRefused(StoryFile::read, EXAMPLE, "\"condition\": \"amulet\"", "\"condition\": \"\"",
                                   "condition");
        DataExamples.assertRefused(StoryFile::read,
                                   EXAMPLE,
                                   "\"kind\": \"condition\"",
                                   "\"kind\": \"secret\"",
                                   "condition");
        DataExamples.assertRefused(StoryFile::read,
                                   EXAMPLE,
                                   "\"kind\": \"condition\",\n          \"to\": \"first\",\n          \"condition\": \"amulet\"",
                                   "\"kind\": \"condition\", \"to\": \"first\"",
                                   "kind");
        DataExamples.assertRefused(StoryFile::read, EXAMPLE, "\"data/difficulty.json\"", "", "difficulties");
        final String keys = "\"cheats\": [\n    \"first\"";
        DataExamples.assertRefused(StoryFile::read, EXAMPLE, keys, "\"cheats\": [\n    \"none\"", "cheats");
        DataExamples.assertRefused(StoryFile::read,
                                   EXAMPLE,
                                   keys,
                                   keys + ", \"first\"".repeat(Actions.STAGE_COUNT),
                                   "cheats");
    }
}
