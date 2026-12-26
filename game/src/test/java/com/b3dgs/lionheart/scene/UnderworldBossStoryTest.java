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
package com.b3dgs.lionheart.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.menu.LauncherModel;
import com.b3dgs.lionheart.menu.LauncherScene;
import com.b3dgs.lionheart.sound.Track;

/**
 * Walk the whole story set of the Underworld through the scenes of the game (docs/remake/underworld.md, "Story set"):
 * the launcher menu, where the player chooses it, the introduction, the main menu, its three stages, the boss struck
 * until its victory, then the launcher menu again, without the ending of the game.
 */
final class UnderworldBossStoryTest
{
    /** Crystals added in each stage. */
    private static final int CRYSTALS = 3;

    /**
     * Check a stage reached and pass its loading.
     * 
     * @param walk The game.
     * @param id The id of the stage expected.
     * @param picture {@code true} for a loading picture.
     * @param crystals The crystals kept.
     */
    private static void checkStart(StoryWalk walk, String id, boolean picture, int crystals)
    {
        assertEquals(id, walk.getRun().getStage().id());
        assertEquals(picture, walk.passLoading(), id);
        assertEquals(crystals, walk.getKept(walk.getPlay()).crystals(), id);
        walk.passBlack();
        walk.getPlay().getStock(0).setCrystals(crystals + CRYSTALS);
    }

    /**
     * Put the hero in the exit of the stage, then wait for the next one.
     * 
     * @param walk The game.
     */
    private static void takeExit(StoryWalk walk)
    {
        final StagePlay play = walk.getPlay();
        final LevelExit exit = findExit(play);
        play.place(0, exit.area().x() + exit.area().width() / 2.0, exit.area().y() + Scale.toMeters(1.0));
        walk.awaitNext(() -> assertNull(play.getProgress().getExit()));
    }

    /**
     * Find the exit of the level played.
     * 
     * @param play The play.
     * @return The exit.
     */
    private static LevelExit findExit(StagePlay play)
    {
        for (final LevelLayer layer : play.getStage().getLevel().layers())
        {
            if (layer instanceof final ObjectLayer objects && !objects.exits().isEmpty())
            {
                return objects.exits().get(0);
            }
        }
        throw new AssertionError("No exit");
    }

    /**
     * Test the walk: the story set chosen with the keys, each stage in its order with what the one before gave, the music
     * of the boss, its jingle at the victory, the pose of the hero, the launcher menu at the end.
     */
    @Test
    void testFromLauncher()
    {
        try (StoryWalk walk = new StoryWalk(new MemoryProvider(), "normal"))
        {
            final LauncherModel model = walk.launch().getModel();
            walk.tap(Key.DOWN);
            walk.tap(Key.RIGHT);
            assertEquals("underworld", model.getOptions().story());
            walk.tap(Key.DOWN);
            walk.tap(Key.DOWN);
            walk.startMode();

            checkStart(walk, "u-1", true, 0);
            takeExit(walk);
            checkStart(walk, "u-2", false, CRYSTALS);
            assertEquals(new Track("underworld", 0), walk.getScene().getSounds().getPlaying());
            takeExit(walk);
            checkStart(walk, "u-e", false, 2 * CRYSTALS);
            assertEquals(new Track("1-e", 0), walk.getScene().getSounds().getPlaying());

            walk.beatBoss();
            final PlayScene scene = walk.getScene();
            final StagePlay play = scene.getPlay();
            walk.frame();
            assertEquals(new Track("1-e", 2), scene.getSounds().getPlaying(), "the jingle of the victory");
            final int[] poses = new int[1];
            walk.awaitNext(() -> poses[0] += Heroes.isHappy(play.getHeroes().get(play.getHero(0))) ? 1 : 0);
            assertTrue(poses[0] >= 240, "the pose of 5 s: " + poses[0]);
            assertTrue(play.getBossSwitch().isEnded());
            walk.until(() -> walk.getActive() instanceof LauncherScene, "the launcher menu");
        }
    }
}
