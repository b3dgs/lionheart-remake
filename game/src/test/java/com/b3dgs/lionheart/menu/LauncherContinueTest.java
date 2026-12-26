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
package com.b3dgs.lionheart.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.save.Saves;

/**
 * Test {@link LauncherContinue}: the row Continue of the first panel, shown for the save of the mode, the story set and
 * the difficulty chosen.
 */
final class LauncherContinueTest
{
    /** The original story set. */
    private static final String STORY = "lionheart";
    /** The difficulty of a first start. */
    private static final String NORMAL = "normal";

    /** The fixture. */
    private final LauncherFixture fixture = new LauncherFixture();
    /** The model. */
    private final LauncherModel model = fixture.model();
    /** The save under test. */
    private final LauncherContinue saved = model.getContinue();

    /**
     * Write a saved story.
     * 
     * @param saves The saves.
     * @param story The name of the save.
     * @param difficulty The difficulty.
     * @param stage The stage reached.
     * @param checkpoint The checkpoint reached.
     */
    static void save(Saves saves, String story, String difficulty, String stage, int checkpoint)
    {
        saves.setProgress(story, difficulty, new Progress(stage, checkpoint, 4, 4, 2, 3, 7, 2, 0L, false));
        saves.write();
    }

    /**
     * Get the row Continue of the first panel.
     * 
     * @return The row.
     */
    private LauncherRow getRow()
    {
        return new LauncherPage(LauncherPanels.first(model)).getPanel().actions().get(0);
    }

    /**
     * Test the row: hidden without a save, then over Start game with the stage reached; it asks to resume, the options
     * written.
     */
    @Test
    void testRow()
    {
        assertFalse(getRow().isShown());
        model.resume();
        assertEquals(List.of(), fixture.asked, "nothing to resume");

        save(fixture.saves, STORY, NORMAL, "2-1", Progress.NO_CHECKPOINT);
        assertFalse(saved.isOffered(), "looked for once");
        saved.refresh();
        assertTrue(getRow().isShown());
        assertEquals("Continue", getRow().getLabel());
        assertEquals("Stage 2-1", getRow().getHint());

        assertTrue(getRow().activate());
        assertEquals(List.of("resume"), fixture.asked);
    }

    /**
     * Test the start of a story: a new game has nothing to resume before its first checkpoint, in the chain of stages of
     * the difficulty; a stage that the story does not have is not resumed.
     */
    @Test
    void testStart()
    {
        save(fixture.saves, STORY, NORMAL, "1-1", Progress.NO_CHECKPOINT);
        assertNull(saved.getStage());
        save(fixture.saves, STORY, NORMAL, "1-1", 1);
        saved.refresh();
        assertEquals("1-1", saved.getStage());
        save(fixture.saves, STORY, NORMAL, "9-9", 1);
        saved.refresh();
        assertNull(saved.getStage());

        save(fixture.saves, STORY, "beginner", "swamp", Progress.NO_CHECKPOINT);
        model.changeDifficulty(-1);
        assertEquals("beginner", model.getOptions().difficulty());
        assertNull(saved.getStage());
        save(fixture.saves, STORY, "beginner", "lava", Progress.NO_CHECKPOINT);
        saved.refresh();
        assertEquals("lava", saved.getStage());
    }

    /**
     * Test the choices: each story set, each difficulty and the co-op have their save, the other modes none.
     */
    @Test
    void testChoices()
    {
        save(fixture.saves, STORY, NORMAL, "2-1", 1);
        save(fixture.saves, STORY + Saves.SHARED, NORMAL, "3-1", 1);
        save(fixture.saves, "underworld", NORMAL, "u-2", 1);
        assertEquals("2-1", saved.getStage());

        model.changeDifficulty(1);
        assertNull(saved.getStage());
        model.changeDifficulty(-1);
        model.changeStory(1);
        assertEquals("u-2", saved.getStage());
        model.changeStory(-1);
        assertEquals("2-1", saved.getStage());

        for (final GameMode mode : GameMode.values())
        {
            assertEquals(mode, model.getMode());
            final String expected = mode == GameMode.STORY ? "2-1" : mode == GameMode.COOP ? "3-1" : null;
            assertEquals(expected, saved.getStage(), mode.getId());
            model.changeMode(1);
        }
    }
}
