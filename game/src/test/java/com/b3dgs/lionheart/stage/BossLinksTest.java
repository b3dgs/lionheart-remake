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
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.ClassPathProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;

/**
 * Test {@link BossLinks} on the story of the game (docs/reference/specs/game-loop.md, "Order of the stages": the boss
 * parts and the way back of the secret stage 8_1).
 */
final class BossLinksTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = new Resources(new ClassPathProvider(BossLinksTest.class.getClassLoader(),
                                                                                   ""));
    /** The story of the game. */
    private static final StoryFile STORY = StoryFile.load(RESOURCES, new ResourceKey("stories/lionheart/story.json"));
    /** The stage 1_3. */
    private static final ResourceKey STAGE_1_3 = new ResourceKey("worlds/world-1/levels/1-3/stage.json");
    /** The boss part 1_e. */
    private static final ResourceKey STAGE_1_E = new ResourceKey("worlds/world-1/levels/1-e/stage.json");
    /** The stage 4_1. */
    private static final ResourceKey STAGE_4_1 = new ResourceKey("worlds/world-4/levels/4-1/stage.json");
    /** The secret stage 8_1. */
    private static final ResourceKey STAGE_8_1 = new ResourceKey("worlds/world-8/levels/8-1/stage.json");

    /**
     * Test the boss part of 1_3 and its host.
     */
    @Test
    void testBossPart()
    {
        assertEquals(STAGE_1_E, BossLinks.getBossPart(STORY, STAGE_1_3));
        assertEquals(STAGE_1_3, BossLinks.getHost(STORY, STAGE_1_E));
        assertNull(BossLinks.getHost(STORY, STAGE_1_3));
    }

    /**
     * Test the way back of the secret stage 8_1: a link {@link LinkKind#RETURN} to 4_1, none for 4_1 itself.
     */
    @Test
    void testReturn()
    {
        final StoryLink link = BossLinks.getReturn(STORY, STAGE_8_1);

        assertEquals(LinkKind.RETURN, link.kind());
        assertEquals("4-1", link.to());
        assertNull(BossLinks.getReturn(STORY, STAGE_4_1));
        assertNull(BossLinks.getReturn(STORY, STAGE_1_3));
    }
}
