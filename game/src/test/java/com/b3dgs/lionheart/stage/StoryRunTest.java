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
import java.util.Map;
import java.util.function.Function;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.level.Level;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.LevelLoader;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.resources.ClassPathProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.core.Stock;

/**
 * Test {@link StoryRun} on the story and the difficulties of the game (docs/reference/specs/game-loop.md, "New game and
 * difficulty", "What is kept", "Game over and continue", "Order of the stages"; requirement P1).
 */
final class StoryRunTest
{
    /** The resources of the game. */
    private static final Resources RESOURCES = new Resources(new ClassPathProvider(StoryRunTest.class.getClassLoader(),
                                                                                   ""));
    /** The story of the game. */
    private static final StoryFile STORY = StoryFile.load(RESOURCES, new ResourceKey("stories/lionheart/story.json"));
    /** Hearts of a new game in normal. */
    private static final int HEARTS_NORMAL = 4;
    /** Hearts of a new game in hard and Lionhard. */
    private static final int HEARTS_HARD = 3;
    /** Tries of a new game: {@code numLives} 2. */
    private static final int TRIES = 3;
    /** Continues ({@code credits}) in normal. */
    private static final int CONTINUES_NORMAL = 6;
    /** Continues in hard and Lionhard. */
    private static final int CONTINUES_HARD = 3;

    /**
     * Load a difficulty of the game.
     * 
     * @param name The name of the difficulty.
     * @return The difficulty.
     */
    private static DifficultyFile difficulty(String name)
    {
        return DifficultyFile.load(RESOURCES, new ResourceKey("difficulties/" + name + ".json"));
    }

    /**
     * Test the difficulties of the story: the three of the original, then the beginner of the owner (normal with one
     * more heart and one more try, strokes x 2), all data (requirement P1).
     */
    @Test
    void testDifficulties()
    {
        assertEquals(4, STORY.difficulties().size());
        assertEquals(new DifficultyFile("difficulty.2", HEARTS_NORMAL, TRIES, CONTINUES_NORMAL, 1.0, "normal"),
                     difficulty("normal"));
        assertEquals(new DifficultyFile("difficulty.3", HEARTS_HARD, TRIES, CONTINUES_HARD, 1.0, "hard"),
                     difficulty("hard"));
        assertEquals(new DifficultyFile("difficulty.4", HEARTS_HARD, TRIES, CONTINUES_HARD, 0.5, "hard"),
                     difficulty("lionhard"));
        assertEquals(new DifficultyFile("difficulty.1", HEARTS_NORMAL + 1, TRIES + 1, CONTINUES_NORMAL, 2.0, "beginner"),
                     difficulty("beginner"));
        for (final ResourceKey key : STORY.difficulties())
        {
            assertTrue(RESOURCES.exists(key), key::toString);
        }
    }

    /**
     * Test the order of the stages: 1_1 leads to 2_1 by its exit, each stage file exists.
     */
    @Test
    void testStory()
    {
        assertEquals("1-1", STORY.start());
        assertEquals("2-1", STORY.getStage("1-1").links().get(0).to());
        for (final StoryStage stage : STORY.stages())
        {
            assertTrue(RESOURCES.exists(stage.stage()), stage::toString);
        }
        assertTrue(STORY.getStage("7-2").links().get(0).isEnd());
    }

    /**
     * Test a new game: the first stage from its start, the values of the difficulty given to the stock.
     */
    @Test
    void testNewGame()
    {
        final StoryRun run = new StoryRun(STORY, difficulty("hard"));
        assertEquals("1-1", run.getStage().id());
        assertEquals(LevelProgress.NO_ORDER, run.getCheckpoint());
        final Stock stock = Stock.createNewGame();
        run.give(stock);
        assertEquals(HEARTS_HARD, stock.getHearts());
        assertEquals(HEARTS_HARD, stock.getHitPoints());
        assertEquals(TRIES - 1, stock.getLives());
        assertEquals(Stock.SWORD_NEW_GAME, stock.getSword());
        assertEquals(0, stock.getCrystals());
        assertEquals(CONTINUES_HARD, run.getContinues());
    }

    /**
     * Test a stage change: lives, hearts, sword and crystals kept, the hit points full, the checkpoint at the start.
     */
    @Test
    void testStageChange()
    {
        final StoryRun run = new StoryRun(STORY, difficulty("normal"));
        final Stock stock = Stock.createNewGame();
        run.give(stock);
        stock.setLives(1);
        stock.setHitPoints(1);
        stock.setHearts(5);
        stock.setCrystals(42);
        stock.setSword(2);
        run.setCheckpoint(3);
        run.take(stock);
        final StoryLink link = run.chooseLink(new ResourceKey("worlds/world-2/levels/2-1/level.json"),
                                              id -> new ResourceKey("worlds/world-2/levels/" + id + "/level.json"));
        assertEquals(LinkKind.NEXT, link.kind());
        run.follow(link);
        assertEquals("2-1", run.getStage().id());
        assertEquals(LevelProgress.NO_ORDER, run.getCheckpoint());
        final Stock next = Stock.createNewGame();
        run.give(next);
        assertEquals(1, next.getLives());
        assertEquals(5, next.getHearts());
        assertEquals(5, next.getHitPoints());
        assertEquals(42, next.getCrystals());
        assertEquals(2, next.getSword());
        assertFalse(run.isEnded());
    }

    /**
     * Test the choice of a link: by the level of the exit, else the first next, a condition only when met, the end of
     * the story.
     */
    @Test
    void testLinks()
    {
        final StoryRun run = StoryRun.resume(STORY, difficulty("normal"), "4-1", 2, stock(), TRIES, 1, 0L);
        assertEquals("4-1", run.getStage().id());
        assertEquals(2, run.getCheckpoint());
        final Map<String, String> levels = Map.of("8-1", "secret", "5-1", "ride");
        final StoryLink secret = run.chooseLink(new ResourceKey("secret"), id -> new ResourceKey(levels.get(id)));
        assertEquals(LinkKind.SECRET, secret.kind());
        assertEquals(LinkKind.SECRET, run.chooseLink(null, id -> null).kind());
        final StoryRun last = StoryRun.resume(STORY, difficulty("normal"), "7-2", -1, stock(), TRIES, 1, 0L);
        last.follow(last.chooseLink(null, id -> null));
        assertTrue(last.isEnded());
        last.follow(null);
        assertTrue(last.isEnded());
        assertEquals("1-1", StoryRun.resume(STORY, difficulty("normal"), "none", 2, stock(), 1, 1, 0L)
                                    .getStage()
                                    .id());
    }

    /**
     * Test that each exit of the converted levels, normal and hard, makes {@link StoryRun#chooseLink} take the link of
     * the story it was written from: the link whose stage plays the level of the exit, entered at its start or, for a
     * link {@code return}, at its way back (1-1 to 2-1 by {@code next}, 4-1 to 8-1 by {@code secret}), in the chain of each version
     * of the levels.
     * 
     * @param name The difficulty.
     */
    @ParameterizedTest
    @ValueSource(strings =
    {
        "normal", "beginner"
    })
    void testExitsOfTheLevels(String name)
    {
        final StoryFile story = STORY.getChain(difficulty(name).levels());
        final Function<String, ResourceKey> levelOf = id -> StageFile.load(RESOURCES, story.getStage(id).stage())
                                                                     .level();
        int count = 0;
        for (final StoryStage stage : story.stages())
        {
            final StageFile file = StageFile.load(RESOURCES, stage.stage());
            final StoryRun run = StoryRun.resume(STORY, difficulty(name), stage.id(), LevelProgress.NO_ORDER, stock(),
                                                 TRIES, 1, 0L);
            for (final StageDifficulty version : file.difficulties())
            {
                final Level level = new LevelLoader(RESOURCES).load(file.getLevel(version));
                for (final LevelLayer layer : level.layers())
                {
                    if (layer instanceof final ObjectLayer objects)
                    {
                        for (final LevelExit exit : objects.exits())
                        {
                            final StoryLink link = run.chooseLink(exit.level(), levelOf);
                            assertEquals(exit.level(), levelOf.apply(link.to()), stage.id());
                            assertEquals(link.kind() == LinkKind.RETURN ? "amulet" : "start", exit.entry());
                            count++;
                        }
                    }
                }
            }
        }
        assertTrue(count > 0);
    }

    /**
     * Test the links of two exits of the original: the way out of 1-1 and the secret way of 4-1.
     */
    @Test
    void testExitsOfTheOriginal()
    {
        final Function<String, ResourceKey> levelOf = id -> StageFile.load(RESOURCES, STORY.getStage(id).stage())
                                                                     .level();
        final StoryRun first = StoryRun.resume(STORY, difficulty("normal"), "1-1", LevelProgress.NO_ORDER, stock(),
                                                   TRIES, 1, 0L);
        final StoryLink next = first.chooseLink(new ResourceKey("worlds/world-2/levels/2-1/level.json"), levelOf);
        assertEquals(LinkKind.NEXT, next.kind());
        assertEquals("2-1", next.to());
        final StoryRun cave = StoryRun.resume(STORY, difficulty("normal"), "4-1", LevelProgress.NO_ORDER, stock(),
                                                  TRIES, 1, 0L);
        final StoryLink secret = cave.chooseLink(new ResourceKey("worlds/world-8/levels/8-1/level.json"), levelOf);
        assertEquals(LinkKind.SECRET, secret.kind());
        assertEquals("8-1", secret.to());
    }

    /**
     * Test the way back of the two secret stages of the beginner: the spider cave without prize, whose return is kept
     * until the next stage, then the one of the amulet, where the amulet alone tells it.
     */
    @Test
    void testReturn()
    {
        final StoryRun run = new StoryRun(STORY, difficulty("beginner"));
        assertEquals("swamp", run.getStage().id());
        assertFalse(run.isAtReturn());
        run.jump("spider-cave");
        run.follow(run.chooseLink(null, id -> null));
        assertEquals("swamp", run.getStage().id());
        assertTrue(run.isReturned());
        assertTrue(run.isAtReturn());
        run.follow(run.followBossVictory());
        assertFalse(run.isReturned());

        run.jump("secret");
        final Stock stock = stock();
        stock.setAmulet(true);
        run.take(stock);
        run.follow(run.chooseLink(null, id -> null));
        assertEquals("lava", run.getStage().id());
        assertFalse(run.isReturned(), "told by the amulet");
        assertTrue(run.isAtReturn());
    }

    /**
     * Create a stock saved.
     * 
     * @return The stock.
     */
    private static Stock stock()
    {
        return new Stock(5, 2, 0, 2);
    }

    /**
     * Test the game over and the continues: a continue gives the tries back, the crystals 0, the stage from its start;
     * without continue the game starts again from the first stage.
     */
    @Test
    void testContinue()
    {
        final StoryRun run = StoryRun.resume(STORY, difficulty("normal"), "2-1", 1, stock(), TRIES, 1, 0L);
        final Stock stock = Stock.createNewGame();
        run.give(stock);
        stock.setCrystals(30);
        assertFalse(StoryRun.isGameOver(stock));
        stock.setLives(-1);
        assertTrue(StoryRun.isGameOver(stock));
        run.take(stock);
        assertTrue(run.useContinue());
        assertEquals(0, run.getContinues());
        assertEquals("2-1", run.getStage().id());
        assertEquals(LevelProgress.NO_ORDER, run.getCheckpoint());
        run.give(stock);
        assertEquals(TRIES - 1, stock.getLives());
        assertEquals(0, stock.getCrystals());
        assertEquals(5, stock.getHitPoints());
        assertFalse(run.useContinue());
        assertEquals("1-1", run.getStage().id());
        assertEquals(CONTINUES_NORMAL, run.getContinues());
        assertEquals(HEARTS_NORMAL, run.getHearts());
        assertNull(run.getStory().getStage("none"));
    }

    /**
     * Test the stocks of two players (docs/remake/coop.md, "Stocks"): each keeps his own through the story, one amulet
     * is the amulet of both, a player without a try has one again in the next stage; a continue is for both.
     */
    @Test
    void testTwoPlayers()
    {
        final StoryRun run = new StoryRun(STORY, difficulty("normal"), 2);
        final Stock first = run.getStock(0);
        final Stock second = run.getStock(1);
        first.setCrystals(12);
        first.setSword(3);
        first.setLives(-1);
        second.setCrystals(5);
        second.setHearts(6);
        second.setAmulet(true);
        run.take(List.of(first, second));
        assertTrue(run.hasAmulet());

        final Stock next = Stock.createNewGame();
        run.give(0, next);
        assertEquals(0, next.getLives());
        assertEquals(12, next.getCrystals());
        assertEquals(3, next.getSword());
        assertTrue(next.hasAmulet());
        run.give(1, next);
        assertEquals(TRIES - 1, next.getLives());
        assertEquals(5, next.getCrystals());
        assertEquals(6, next.getHitPoints());
        assertEquals(1, next.getSword());

        assertTrue(run.useContinue());
        for (int player = 0; player < run.getPlayers(); player++)
        {
            assertEquals(TRIES - 1, run.getStock(player).getLives());
            assertEquals(0, run.getStock(player).getCrystals());
        }
        assertEquals(3, run.getStock(0).getSword());
        assertEquals(6, run.getStock(1).getHearts());
    }
}
