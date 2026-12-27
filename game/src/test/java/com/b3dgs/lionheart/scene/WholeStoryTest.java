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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.TileLayer;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.pickup.PickupRegistry;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.menu.GameMode;
import com.b3dgs.lionheart.menu.LauncherModel;
import com.b3dgs.lionheart.menu.LauncherScene;
import com.b3dgs.lionheart.menu.MenuScene;
import com.b3dgs.lionheart.save.Progress;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * Walk the whole story through the scenes of the game, from the launcher menu to both endings, in the four
 * difficulties (docs/reference/specs/game-loop.md, "Order of the stages"): the
 * stages are not played, the hero is put in the exit of each level, or before each boss, which is struck until it is
 * beaten. The walk checks what goes from a stage to the next: their order, the loading pictures, the level of the
 * difficulty, the stock, the save. {@link WholeStoryRoutesTest} plays the same way with the recorded routes.
 */
final class WholeStoryTest
{
    /** The stages of the story without the secret one, in the order of the original. */
    static final List<String> ORDER = List.of("1-1", "2-1", "1-2", "2-2", "1-3", "3-1", "3-2", "3-3", "4-1", "5-1", "6-1",
                                              "7-1", "7-2");
    /** The stage of the secret exit. */
    static final String CAVE = "4-1";
    /** The secret stage. */
    static final String SECRET = "8-1";
    /** The boss part of the stages that switch to another set, 4-1 and 7-2 having their boss in their own. */
    static final Map<String, String> PARTS = Map.of("1-3", "1-e", "5-1", "5-e", "6-1", "6-e");
    /** The stages whose hard level or objects are not the normal ones (docs/levels.md, "Hard levels"). */
    static final Set<String> HARDER = Set.of("1-1", "2-1", "1-2", "2-2", "1-3", "3-1", "3-2", "3-3", CAVE, "7-1",
                                                     SECRET);
    /** The beginner difficulty, which has a story of its own (docs/remake/beginner.md, "The chain"). */
    private static final String BEGINNER = "beginner";
    /** The last stage of the beginner: 7-2 as it is in the original. */
    private static final String NORKA = "norka";
    /** The normal difficulty. */
    private static final String NORMAL = "normal";
    /** The version of the hard levels. */
    private static final String HARD = "hard";
    /** The way of the original. */
    private static final Way ORIGINAL = new Way(ORDER,
                                                PARTS,
                                                Set.of("1-3", CAVE, "5-1", "6-1", "7-2"),
                                                Set.of("1-1", "3-1", CAVE, "5-1", "6-1", "7-1"),
                                                Set.of("5-1", "6-1"),
                                                Map.of("1-2",
                                                       Prize.HEART,
                                                       "2-2",
                                                       Prize.DEATH,
                                                       "3-1",
                                                       Prize.SWORD,
                                                       CAVE,
                                                       Prize.SWORD));
    /** The way of the beginner: a stage by world. */
    private static final Way SHORT = new Way(List.of("swamp", "ancient-town", "lava", "airship", "dragonfly", "tower", NORKA),
                                             Map.of("swamp",
                                                    "swamp-boss",
                                                    "airship",
                                                    "airship-boss",
                                                    "dragonfly",
                                                    "dragonfly-boss"),
                                             Set.of("swamp", "lava", "airship", "dragonfly", NORKA),
                                             Set.of("swamp", "ancient-town", "lava", "airship", "dragonfly", "tower"),
                                             Set.of("airship", "dragonfly"),
                                             Map.of("swamp",
                                                    Prize.HEART,
                                                    "ancient-town",
                                                    Prize.DEATH,
                                                    "lava",
                                                    Prize.SWORD,
                                                    "tower",
                                                    Prize.SWORD));
    /** The secret stages, whose exit is taken before a boss. */
    private static final Set<String> SECRETS = Set.of(SECRET, "secret", "spider-cave");
    /** Crystals added in each stage. */
    private static final int CRYSTALS = 3;
    /** Tolerance of a place, m. */
    private static final double EXACT = 1.0E-9;

    /** What a stage of the walk gives besides its crystals. */
    private enum Prize
    {
        /** A heart more. */
        HEART,
        /** A try less. */
        DEATH,
        /** A better sword. */
        SWORD
    }

    /**
     * What is expected of the story of a difficulty.
     * 
     * @param order Its stages without the secret ones, in their order.
     * @param parts The boss part of the stages that switch to another set.
     * @param fights The stages ended by a victory.
     * @param pictures The stages with a loading picture (game-loop.md, "Load of a stage").
     * @param maps The stages whose boss part has a map of its own.
     * @param prizes What the stages give besides their crystals.
     */
    private record Way(List<String> order, Map<String, String> parts, Set<String> fights, Set<String> pictures,
                       Set<String> maps, Map<String, Prize> prizes)
    {
        /**
         * Get the way of a game.
         * 
         * @param walk The game.
         * @return The way of its difficulty.
         */
        static Way get(StoryWalk walk)
        {
            return BEGINNER.equals(getDifficulty(walk)) ? SHORT : ORIGINAL;
        }
    }

    /**
     * Tell if two levels have the same tiles.
     * 
     * @param first A level.
     * @param second Another one.
     * @return {@code true} if the size and every tile of the ground are the same.
     */
    private static boolean isSame(Level first, Level second)
    {
        final TileLayer one = (TileLayer) first.layers().get(0);
        final TileLayer two = (TileLayer) second.layers().get(0);
        boolean same = one.width() == two.width() && one.height() == two.height();
        for (int y = 0; same && y < one.height(); y++)
        {
            for (int x = 0; same && x < one.width(); x++)
            {
                same = one.getTile(x, y) == two.getTile(x, y);
            }
        }
        return same;
    }

    /**
     * Check the level played: the tiles and the objects of the files of the stage in the version of the difficulty,
     * which are not those of the normal version in the hard stages that have their own.
     * 
     * @param walk The game.
     * @param levels The version of the levels.
     */
    private static void checkLevel(StoryWalk walk, String levels)
    {
        final StageLevel played = walk.getPlay().getStage();
        final String id = walk.getRun().getStage().id();
        final StageFile file = StageFile.load(StoryWalk.RESOURCES, walk.getRun().getStage().stage());
        assertEquals(NORKA.equals(id) ? NORMAL : levels, played.getDifficulty().levels(), id);
        assertTrue(isSame(file.loadLevel(StoryWalk.RESOURCES, file.getDifficulty(levels)), played.getLevel()), id);
        assertEquals(file.loadPlacement(StoryWalk.RESOURCES, file.getDifficulty(levels)).records().toString(),
                     played.getObjects().records().toString(),
                     id);

        final Level normal = file.loadLevel(StoryWalk.RESOURCES, file.getDifficulty(StageStart.NORMAL));
        assertEquals(HARD.equals(levels) && HARDER.contains(id), !isSame(normal, played.getLevel()), id);
    }

    /**
     * Check the start of a stage reached in the story: its id, its loading picture or none, the stock given by the
     * stage before with full hearts, its level.
     * 
     * @param walk The game, at the load of the stage.
     * @param id The id of the stage expected.
     * @param kept The stock expected.
     * @param picture {@code true} for a loading picture.
     */
    private static void checkStart(StoryWalk walk, String id, StoryWalk.Kept kept, boolean picture)
    {
        assertEquals(id, walk.getRun().getStage().id());
        assertEquals(picture, walk.passLoading(), () -> "the loading picture of " + id);
        assertEquals(kept, walk.getKept(walk.getPlay()), () -> "the stock at the start of " + id);
        assertEquals(kept.hearts(), walk.getPlay().getStock(0).getHitPoints(), () -> "full hearts in " + id);
        checkLevel(walk, walk.getRun().getDifficulty().levels());
        walk.passBlack();
        assertFalse(walk.getHero().isProtected(), "the protection of a victory is not kept");
    }

    /**
     * Change the stock as a play would, so that the stock given to the next stage is not the one of a new game: crystals
     * in each stage, a life lost, a heart won and a better sword on the way.
     * 
     * @param walk The game.
     * @param id The stage played.
     */
    private static void changeStock(StoryWalk walk, String id)
    {
        final Stock stock = walk.getPlay().getStock(0);
        stock.setCrystals(stock.getCrystals() + CRYSTALS);
        final Prize prize = Way.get(walk).prizes().get(id);
        if (prize == Prize.HEART)
        {
            stock.setHearts(stock.getHearts() + 1);
        }
        else if (prize == Prize.DEATH)
        {
            stock.setLives(stock.getLives() - 1);
        }
        else if (prize == Prize.SWORD)
        {
            stock.setSword(stock.getSword() + 1);
        }
    }

    /**
     * Wait for the end of a stage won by a victory or by the amulet: the hero protected from its first step, nothing lost,
     * his pose of the end.
     * 
     * @param walk The game.
     * @param id The id of the stage.
     */
    private static void awaitVictory(StoryWalk walk, String id)
    {
        final StagePlay play = walk.getPlay();
        final Hero hero = walk.getHero();
        final int hitPoints = play.getStock(0).getHitPoints();
        final StoryWalk.Kept kept = walk.getKept(play);
        final int restarts = play.getRestarts(0);
        final int[] poses = new int[1];
        walk.awaitNext(() ->
        {
            assertTrue(hero.isProtected(), () -> "protected after the victory of " + id);
            assertEquals(hitPoints, play.getStock(0).getHitPoints(), id);
            assertEquals(kept, walk.getKept(play), id);
            poses[0] += Heroes.isHappy(hero) ? 1 : 0;
        });
        assertTrue(play.getBossSwitch().isEnded(), id);
        assertNull(play.getExit(), id);
        assertEquals(restarts, play.getRestarts(0), id);
        assertTrue(poses[0] > 0, () -> "the pose of the victory of " + id);
    }

    /**
     * Fight the boss of a stage until its victory.
     * 
     * @param walk The game.
     * @param id The id of the stage.
     */
    private static void fight(StoryWalk walk, String id)
    {
        walk.reachBoss();
        final BossSwitch boss = walk.getPlay().getBossSwitch();
        final Way way = Way.get(walk);
        final String part = way.parts().get(id);
        assertEquals(part == null ? null : walk.getStageKey(part), boss.getBossPart(), id);
        assertEquals(way.maps().contains(id), boss.hasOwnMap(), id);
        assertEquals(id, walk.getRun().getStage().id(), "a boss part is played in its stage");
        assertFalse(walk.getScene().isLoading(), "no loading picture before a boss");
        walk.beatBoss();
        assertEquals(id, walk.getRun().getStage().id());
    }

    /**
     * Walk stages of the story to their end, each from its load to the load of the next one, and check the save written
     * at each end.
     * 
     * @param walk The game, at the load of the first of the stages.
     * @param stages The ids of the stages, in the order expected.
     * @param start The stock at the start of the first one.
     * @param next The id of the stage after them, {@code null} for the end of the story.
     * @return The stock at the end of the last one.
     */
    private static StoryWalk.Kept walkStages(StoryWalk walk, List<String> stages, StoryWalk.Kept start, String next)
    {
        StoryWalk.Kept kept = start;
        for (int i = 0; i < stages.size(); i++)
        {
            final String id = stages.get(i);
            final String following = i + 1 < stages.size() ? stages.get(i + 1) : next;
            checkStart(walk, id, kept, Way.get(walk).pictures().contains(id));
            kept = endStage(walk, id, following);
        }
        return kept;
    }

    /**
     * Walk a stage started to its end, by its exit or the victory over its boss, and check the save written there.
     * 
     * @param walk The game.
     * @param id The id of the stage.
     * @param following The id of the stage after it, {@code null} for the end of the story.
     * @return The stock at its end.
     */
    private static StoryWalk.Kept endStage(StoryWalk walk, String id, String following)
    {
        changeStock(walk, id);
        final StagePlay play = walk.getPlay();
        final PlayScene scene = walk.getScene();
        final int loads = scene.getLoads();
        if (following != null && SECRETS.contains(following) || !Way.get(walk).fights().contains(id))
        {
            walk.takeExit(following);
            assertEquals(0, play.getProgress().getExitPlayer());
        }
        else
        {
            fight(walk, id);
            awaitVictory(walk, id);
        }
        assertFalse(play.isGameOver());
        final StoryWalk.Kept kept = StoryWalk.getKept(play, scene.getRun());
        if (following != null)
        {
            assertEquals(loads + 1, scene.getLoads(), "one load by stage");
            assertEquals(kept.toProgress(following, Progress.NO_CHECKPOINT), walk.readSave(getDifficulty(walk)));
        }
        return kept;
    }

    /**
     * Get the difficulty of the options of a game.
     * 
     * @param walk The game.
     * @return Its name.
     */
    private static String getDifficulty(StoryWalk walk)
    {
        return walk.getMenus().getServices().saves().getOptions().difficulty();
    }

    /**
     * Get the stock of a new game.
     * 
     * @param walk The game, at the load of the first stage.
     * @return The stock of its difficulty.
     */
    private static StoryWalk.Kept newGame(StoryWalk walk)
    {
        final DifficultyFile difficulty = walk.getRun().getDifficulty();
        return new StoryWalk.Kept(difficulty.hearts(), difficulty.tries() - 1, 0, 1, difficulty.continues(), false);
    }

    /**
     * Check the end of the story: the extro with the ending of the amulet or without it, a new game saved in the place of
     * the story ended, then the launcher menu, which starts at the first stage again.
     * 
     * @param walk The game, after the last victory.
     * @param amulet {@code true} for the ending with the amulet.
     */
    private static void checkEnd(StoryWalk walk, boolean amulet)
    {
        final CinematicScene extro = assertInstanceOf(CinematicScene.class, walk.getActive());
        assertEquals(amulet, walk.getMenus().hasAmulet());
        assertEquals(amulet,
                     extro.getPlayer()
                          .getTimeline()
                          .getEntries()
                          .stream()
                          .anyMatch(entry -> "amulet".equals(entry.scene().name())));
        assertEquals(Way.get(walk).order().get(0), walk.readSave(getDifficulty(walk)).stage());

        walk.skipCinematic();
        walk.startAgain();
        checkStart(walk, Way.get(walk).order().get(0), newGame(walk), true);
    }

    /**
     * Test the way from the first scene to the play as the player goes it: the launcher menu, its mode the story, the
     * difficulty changed there by the keys, the introduction skipped by a press, "Start game" of the main menu, the
     * loading picture of 1-1; then the quit of the play back to the main menu, and of the main menu to the launcher.
     */
    @Test
    void testFromLauncher()
    {
        try (StoryWalk walk = new StoryWalk(new MemoryProvider(), null))
        {
            final LauncherModel model = walk.launch().getModel();
            assertEquals(GameMode.STORY, model.getMode());
            assertEquals(NORMAL, model.getOptions().difficulty());
            walk.tap(Key.DOWN);
            walk.tap(Key.DOWN);
            walk.tap(Key.RIGHT);
            walk.tap(Key.RIGHT);
            assertEquals("lionhard", model.getOptions().difficulty());
            walk.tap(Key.DOWN);
            walk.startMode();

            assertTrue(walk.getScene().isLoading());
            assertEquals(ORDER.get(0), walk.getRun().getStage().id());
            assertEquals(3, walk.getRun().getDifficulty().continues());
            assertEquals(0.5, walk.getRun().getDifficulty().strength(), EXACT);
            walk.passLoading();
            walk.passBlack();

            walk.tap(Key.ESCAPE);
            walk.tap(Key.CONTROL_RIGHT);
            walk.until(() -> walk.getActive() instanceof LauncherScene, "the launcher menu");
        }
    }

    /**
     * Test the way from the first scene to the play in the original game: the main menu of the original follows the
     * introduction and the play, and its quit comes back to the launcher menu.
     */
    @Test
    void testFromLauncherOriginal()
    {
        try (StoryWalk walk = new StoryWalk(new MemoryProvider(), NORMAL))
        {
            walk.launch().getModel().getPicture().toggleOriginalGame();
            walk.startAgain();
            walk.passLoading();
            walk.passBlack();

            walk.tap(Key.ESCAPE);
            walk.tap(Key.CONTROL_RIGHT);
            walk.awaitMenu();
            final MenuScene title = assertInstanceOf(MenuScene.class, walk.getActive());
            title.getPage().setCursor(title.getPage().getRows().size() - 1);
            walk.tap(Key.SPACE);
            walk.until(() -> walk.getActive() instanceof LauncherScene, "the launcher menu");
        }
    }

    /**
     * Test the walk of the whole story in a difficulty, without the amulet: the values of the difficulty at the start, the
     * strength of a stroke, each stage in the order of its story, the ending without the amulet.
     * 
     * @param difficulty The difficulty.
     * @param hearts Its hearts.
     * @param tries Its tries.
     * @param continues Its continues.
     * @param levels Its version of the levels.
     * @param strength The hit points taken by a stroke with the first sword.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "beginner, 5, 4, 6, beginner, 20", "normal, 4, 3, 6, normal, 10", "hard, 3, 3, 3, hard, 10",
        "lionhard, 3, 3, 3, hard, 5"
    })
    void testWalk(String difficulty, int hearts, int tries, int continues, String levels, int strength)
    {
        try (StoryWalk walk = new StoryWalk(new MemoryProvider(), difficulty))
        {
            walk.start();
            final List<String> order = Way.get(walk).order();
            final StoryWalk.Kept start = new StoryWalk.Kept(hearts, tries - 1, 0, 1, continues, false);
            assertEquals(1, walk.getScene().getLoads());
            assertEquals(levels, walk.getRun().getDifficulty().levels());
            checkStart(walk, order.get(0), start, true);

            assertEquals(strength, walk.strike(), "the strength of the stroke forward");

            final StoryWalk.Kept first = endStage(walk, order.get(0), order.get(1));
            final StoryWalk.Kept last = walkStages(walk, order.subList(1, order.size()), first, null);
            final int crystals = CRYSTALS * order.size();
            assertEquals(new StoryWalk.Kept(hearts + 1, tries - 2, crystals, 3, continues, false), last);
            checkEnd(walk, false);
        }
    }

    /**
     * Test the secret way in the normal difficulty: the secret exit of 4-1, 8-1 without loading picture, the amulet with
     * its jingle and its pose, the return to 4-1 at its entry {@code amulet} without loading picture, the amulet kept in
     * the stock and the save to the ending with the amulet. On the way, a game started from the save alone goes on in
     * the same stage with the same stock: in a stage, with the amulet, and in a boss part.
     */
    @Test
    void testSecretWay()
    {
        final MemoryProvider storage = new MemoryProvider();
        try (StoryWalk walk = new StoryWalk(storage, NORMAL))
        {
            walk.start();
            final int cave = ORDER.indexOf(CAVE);
            StoryWalk.Kept kept = walkStages(walk, ORDER.subList(0, 3), newGame(walk), ORDER.get(3));
            checkResumed(storage, walk, kept);
            kept = walkStages(walk, ORDER.subList(3, cave + 1), kept, SECRET);

            checkStart(walk, SECRET, kept, false);
            kept = takeAmulet(walk, CAVE);
            assertTrue(kept.amulet());
            checkResumed(storage, walk, kept);

            checkReturn(walk, CAVE, kept);
            kept = endStage(walk, CAVE, ORDER.get(cave + 1));

            checkStart(walk, "5-1", kept, true);
            walk.reachBoss();
            checkResumedBoss(storage, walk, kept);
            walk.beatBoss();
            awaitVictory(walk, "5-1");
            kept = walkStages(walk, ORDER.subList(cave + 2, ORDER.size()), kept, null);
            assertTrue(kept.amulet());
            checkEnd(walk, true);
        }
    }

    /**
     * Test the two secret ways of the beginner: the secret exit of the swamp, the spider cave without amulet, whose exit
     * leads back to the swamp at its entry, kept by the save; the secret exit of the lava, the amulet, the return to the
     * lava, the amulet kept to the ending.
     */
    @Test
    void testBeginnerSecretWays()
    {
        final MemoryProvider storage = new MemoryProvider();
        try (StoryWalk walk = new StoryWalk(storage, BEGINNER))
        {
            walk.start();
            final List<String> order = SHORT.order();
            final String swamp = order.get(0);
            StoryWalk.Kept kept = walkStages(walk, List.of(swamp), newGame(walk), "spider-cave");
            checkStart(walk, "spider-cave", kept, false);
            walk.takeExit(swamp);
            kept = StoryWalk.getKept(walk.getPlay(), walk.getRun());
            assertFalse(kept.amulet());
            assertTrue(walk.readSave(BEGINNER).returned(), "the way back in the save");
            try (StoryWalk other = new StoryWalk(storage, BEGINNER))
            {
                other.resume();
                checkReturn(other, swamp, kept);
            }
            checkReturn(walk, swamp, kept);
            kept = endStage(walk, swamp, order.get(1));
            assertFalse(walk.readSave(BEGINNER).returned());

            kept = walkStages(walk, order.subList(1, 3), kept, "secret");
            checkStart(walk, "secret", kept, false);
            kept = takeAmulet(walk, order.get(2));
            checkReturn(walk, order.get(2), kept);
            kept = endStage(walk, order.get(2), order.get(3));
            kept = walkStages(walk, order.subList(3, order.size()), kept, null);
            assertTrue(kept.amulet());
            checkEnd(walk, true);
        }
    }

    /**
     * Check the return to a stage from its secret stage: no loading picture, the hero at the entry of the return, far from
     * the start of the stage.
     * 
     * @param walk The game, at the load of the stage.
     * @param id The id of the stage.
     * @param kept The stock expected.
     */
    private static void checkReturn(StoryWalk walk, String id, StoryWalk.Kept kept)
    {
        checkStart(walk, id, kept, false);
        final StagePlay play = walk.getPlay();
        assertTrue(play.getProgress().isAtAmulet(), id);
        assertTrue(play.getProgress().getRestartX() > play.getStage().getStartX() + 100.0, id);
        assertEquals(play.getProgress().getRestartX() + Scale.toMeters(StageLevel.HERO_MIDDLE),
                     play.getPlace(0).getX(),
                     EXACT,
                     id);
    }

    /**
     * Take the amulet of the secret stage: the hero put on it, its jingle asked, the hero protected during its pose, the save of the
     * return to the cave.
     * 
     * @param walk The game, in the secret stage.
     * @param cave The id of the stage it returns to.
     * @return The stock at the end of the stage.
     */
    private static StoryWalk.Kept takeAmulet(StoryWalk walk, String cave)
    {
        final StagePlay play = walk.getPlay();
        final PlayScene scene = walk.getScene();
        final Placed amulet = walk.findRecord(PickupRegistry.AMULET);
        assertFalse(play.getStock(0).hasAmulet());
        play.place(0, amulet.getX(), amulet.getY());
        walk.until(() -> play.getStock(0).hasAmulet(), "the amulet picked up");
        walk.frame();
        assertEquals(new Track("8-x", 1), scene.getSounds().getPlaying(), "the jingle of the amulet");
        awaitVictory(walk, walk.getRun().getStage().id());
        final StoryWalk.Kept kept = StoryWalk.getKept(play, scene.getRun());
        assertEquals(kept.toProgress(cave, Progress.NO_CHECKPOINT), walk.readSave(getDifficulty(walk)));
        return kept;
    }

    /**
     * Check that a game started from the save alone is at the start of the stage that the game walked has reached, with
     * the same stock. No row of the menus starts a game from its save: the test asks {@link MenuScenes#play()} for it.
     * 
     * @param storage The storage of the saves.
     * @param walk The game walked, at the load of a stage.
     * @param kept The stock expected.
     */
    private static void checkResumed(MemoryProvider storage, StoryWalk walk, StoryWalk.Kept kept)
    {
        try (StoryWalk other = new StoryWalk(storage, NORMAL))
        {
            other.resume();
            final String id = walk.getRun().getStage().id();
            checkStart(other, id, kept, ORIGINAL.pictures().contains(id) && !kept.amulet());
            assertEquals(Progress.NO_CHECKPOINT, other.getRun().getCheckpoint());
        }
    }

    /**
     * Check that a game started from the save written in the background during the boss part of 5-1 is at its boss point,
     * with the same stock, and switches to the airship.
     * 
     * @param storage The storage of the saves.
     * @param walk The game walked, in the boss part.
     * @param kept The stock expected.
     */
    private static void checkResumedBoss(MemoryProvider storage, StoryWalk walk, StoryWalk.Kept kept)
    {
        walk.toBackground();
        assertEquals(kept.toProgress("5-1", walk.getRun().getCheckpoint()), walk.readSave(NORMAL));
        assertNotEquals(Progress.NO_CHECKPOINT, walk.getRun().getCheckpoint());
        try (StoryWalk other = new StoryWalk(storage, NORMAL))
        {
            other.resume();
            checkStart(other, "5-1", kept, true);
            assertEquals(walk.getRun().getCheckpoint(), other.getRun().getCheckpoint());
            other.until(() -> other.getPlay().getBossSwitch().isSwitched(), "the airship");
            assertTrue(other.getPlay().getBossSwitch().hasOwnMap());
            assertEquals(0, other.getPlay().getRestarts(0));
        }
    }

    /**
     * Test the game over in the middle of the story: the tries lost one by one, the question, YES goes on in the same
     * stage, then to the next one; the next game over answered NO shows the game over, then the launcher menu, whose "Start
     * game" starts at 1-1 with the stock of a new game.
     */
    @Test
    void testGameOver()
    {
        try (StoryWalk walk = new StoryWalk(new MemoryProvider(), NORMAL))
        {
            walk.start();
            walkStages(walk, ORDER.subList(0, 2), newGame(walk), ORDER.get(2));
            walk.passLoading();
            final StagePlay play = walk.getPlay();
            final PlayScene scene = walk.getScene();
            final int loads = scene.getLoads();
            final int continues = walk.getRun().getContinues();
            loseTries(walk);
            walk.answerContinue(true);

            walk.until(() -> walk.getActive() == scene, "back to the play");
            assertSame(play, scene.getPlay());
            assertEquals(loads, scene.getLoads(), "no load after a YES");
            assertEquals(new StoryWalk.Kept(4, 2, 0, 1, continues - 1, false), walk.getKept(play));
            walk.passBlack();
            final StoryWalk.Kept kept = endStage(walk, ORDER.get(2), ORDER.get(3));
            checkStart(walk, ORDER.get(3), kept, false);

            loseTries(walk);
            final Object question = walk.getActive();
            walk.answerContinue(false);
            walk.until(() -> walk.getActive() != question, "the game over");
            assertInstanceOf(MenuScene.class, walk.getActive());
            assertEquals(ORDER.get(0), walk.readSave(NORMAL).stage());
            final Object over = walk.getActive();
            walk.awaitMenu();
            walk.tap(Key.SPACE);
            walk.until(() -> walk.getActive() != over, "the launcher menu");
            walk.startAgain();
            checkStart(walk, ORDER.get(0), newGame(walk), true);
        }
    }

    /**
     * Test what "Start game" does with a save (requirement P2, owner 2026-12-21): a game stopped in 2-1 and started again
     * by the menus begins at 1-1 with the stock of a new game, saved in the place of the progress.
     */
    @Test
    void testStartGameForgetsSave()
    {
        final MemoryProvider storage = new MemoryProvider();
        try (StoryWalk walk = new StoryWalk(storage, NORMAL))
        {
            walk.start();
            walkStages(walk, ORDER.subList(0, 1), newGame(walk), ORDER.get(1));
        }
        try (StoryWalk walk = new StoryWalk(storage, NORMAL))
        {
            assertEquals(ORDER.get(1), walk.readSave(NORMAL).stage());
            walk.start();
            checkStart(walk, ORDER.get(0), newGame(walk), true);
            assertEquals(newGame(walk).toProgress(ORDER.get(0), Progress.NO_CHECKPOINT), walk.readSave(NORMAL));
        }
    }

    /**
     * Test the row Continue of the launcher menu (requirement P2, owner 2026-12-26): a game stopped in 2-1 goes on in
     * that stage, with the stock kept, without introduction nor main menu.
     */
    @Test
    void testContinue()
    {
        final MemoryProvider storage = new MemoryProvider();
        final StoryWalk.Kept kept;
        try (StoryWalk walk = new StoryWalk(storage, NORMAL))
        {
            walk.start();
            kept = walkStages(walk, ORDER.subList(0, 1), newGame(walk), ORDER.get(1));
        }
        try (StoryWalk walk = new StoryWalk(storage, NORMAL))
        {
            walk.resumeFromLauncher();
            checkStart(walk, ORDER.get(1), kept, Way.get(walk).pictures().contains(ORDER.get(1)));
        }
    }

    /**
     * Lose every try, one death after the other, until the question of the continue.
     * 
     * @param walk The game.
     */
    private static void loseTries(StoryWalk walk)
    {
        final StagePlay play = walk.getPlay();
        while (play.getStock(0).getLives() >= 0 && walk.getActive() instanceof PlayScene)
        {
            walk.passBlack();
            final int lives = play.getStock(0).getLives();
            final int restarts = play.getRestarts(0);
            play.getFights().kill(0);
            walk.until(() -> play.getRestarts(0) > restarts || walk.getActive() instanceof MenuScene, "the end of a death");
            assertEquals(lives - 1, play.getStock(0).getLives());
        }
        assertInstanceOf(MenuScene.class, walk.getActive(), "the question of the continue");
        assertTrue(play.isGameOver());
    }
}
