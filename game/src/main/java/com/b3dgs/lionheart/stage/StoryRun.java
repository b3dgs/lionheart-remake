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

import java.util.List;
import java.util.function.Function;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionheart.core.Stock;

/**
 * A game of a story in a difficulty (requirement P1): the stage reached and its farthest checkpoint, the tries, the
 * continues and what the hero keeps from a stage to the next (docs/reference/specs/game-loop.md, "What is kept",
 * "Game over and continue", "New game and difficulty").
 * 
 * <table>
 * <caption>What is kept</caption>
 * <tr>
 * <th>Value</th>
 * <th>Death</th>
 * <th>Stage change</th>
 * <th>Continue</th>
 * <th>New game</th>
 * </tr>
 * <tr>
 * <td>Tries</td>
 * <td>-1</td>
 * <td>kept</td>
 * <td>those of the difficulty</td>
 * <td>those of the difficulty</td>
 * </tr>
 * <tr>
 * <td>Hit points</td>
 * <td>full</td>
 * <td>full</td>
 * <td>full</td>
 * <td>the hearts of the difficulty</td>
 * </tr>
 * <tr>
 * <td>Hearts, sword, amulet</td>
 * <td>kept</td>
 * <td>kept</td>
 * <td>kept</td>
 * <td>new game</td>
 * </tr>
 * <tr>
 * <td>Crystals</td>
 * <td>kept</td>
 * <td>kept</td>
 * <td>0</td>
 * <td>0</td>
 * </tr>
 * <tr>
 * <td>Checkpoint</td>
 * <td>kept</td>
 * <td>start of the stage</td>
 * <td>start of the stage</td>
 * <td>start of the stage</td>
 * </tr>
 * </table>
 * 
 * <p>
 * The deaths are counted by the fight in the {@link Stock} of the player ({@code numLives}, tries - 1); the stock is
 * given to the play of each stage by {@link #give(int, Stock)} and taken back by {@link #take(List)}. Each player has
 * his own tries, hearts, crystals and sword ({@link StockKept}); the stage, the checkpoint, the continues, the points
 * and the amulet are those of all.
 */
public final class StoryRun
{
    /** The condition of a link met when the hero has the amulet. */
    public static final String AMULET = "amulet";

    /** The story. */
    private final StoryFile story;
    /** The difficulty. */
    private final DifficultyFile difficulty;
    /** The id of the stage reached. */
    private String stage;
    /** The order of the farthest checkpoint of the stage, {@link LevelProgress#NO_ORDER} for its start. */
    private int checkpoint;
    /** What each player keeps, by index. */
    private final StockKept[] players;
    /** The continues left. */
    private int continues;
    /** The points. */
    private long points;
    /** {@code true} with the amulet. */
    private boolean amuletKept;
    /** {@code true} if the stage was entered by the way back of a secret stage without prize. */
    private boolean returned;
    /** {@code true} once the last stage is ended. */
    private boolean ended;

    /**
     * Start a new game of one player.
     * 
     * @param story The story, played with the chain of the levels of the difficulty
     *            ({@link StoryFile#getChain(String)}).
     * @param difficulty The difficulty.
     */
    public StoryRun(StoryFile story, DifficultyFile difficulty)
    {
        this(story, difficulty, 1);
    }

    /**
     * Start a new game.
     * 
     * @param story The story, played with the chain of the levels of the difficulty
     *            ({@link StoryFile#getChain(String)}).
     * @param difficulty The difficulty.
     * @param players The count of players.
     */
    public StoryRun(StoryFile story, DifficultyFile difficulty, int players)
    {
        super();

        this.story = story.getChain(difficulty.levels());
        this.difficulty = difficulty;
        this.players = new StockKept[players];
        newGame();
    }

    /**
     * Go on from a saved game of one player (requirement P2).
     * 
     * @param story The story.
     * @param difficulty The difficulty.
     * @param stage The id of the stage reached; a stage the story does not have starts a new game.
     * @param checkpoint The order of the farthest checkpoint of the stage, {@link LevelProgress#NO_ORDER} for its
     *            start.
     * @param stock The stock saved: most hearts, sword, crystals, amulet; the lives are not read.
     * @param tries The tries left, at least 1.
     * @param continues The continues left.
     * @param points The points.
     * @return The game.
     */
    public static StoryRun resume(StoryFile story,
                                  DifficultyFile difficulty,
                                  String stage,
                                  int checkpoint,
                                  Stock stock,
                                  int tries,
                                  int continues,
                                  long points)
    {
        final StoryRun run = new StoryRun(story, difficulty);
        if (run.resume(stage, checkpoint, continues, points))
        {
            run.resume(0, stock, tries);
        }
        return run;
    }

    /**
     * Go on from the values of a saved game that are those of all the players.
     * 
     * @param stage The id of the stage reached; a stage the story does not have leaves the new game.
     * @param checkpoint The order of the farthest checkpoint of the stage, {@link LevelProgress#NO_ORDER} for its
     *            start.
     * @param continues The continues left.
     * @param points The points.
     * @return {@code true} if the story has the stage: each player goes on then with {@link #resume(int, Stock, int)}.
     */
    public boolean resume(String stage, int checkpoint, int continues, long points)
    {
        final boolean found = story.getStage(stage) != null;
        if (found)
        {
            this.stage = stage;
            this.checkpoint = checkpoint;
            this.continues = Math.max(0, continues);
            this.points = points;
        }
        return found;
    }

    /**
     * Go on from what a player keeps in a saved game.
     * 
     * @param player The index of the player.
     * @param stock The stock saved: most hearts, sword, crystals, amulet; the lives are not read.
     * @param tries The tries left, at least 1.
     */
    public void resume(int player, Stock stock, int tries)
    {
        players[player].take(stock, tries);
        players[player].hearts = Math.clamp(stock.getHearts(), 1, DifficultyFile.MAX_HEARTS);
        amuletKept |= stock.hasAmulet();
    }

    /**
     * Start the game again from the first stage, with the values of the difficulty.
     */
    public void newGame()
    {
        stage = story.start();
        checkpoint = LevelProgress.NO_ORDER;
        for (int player = 0; player < players.length; player++)
        {
            players[player] = new StockKept(difficulty, story.sword());
        }
        continues = difficulty.continues();
        points = 0L;
        amuletKept = false;
        returned = false;
        ended = false;
    }

    /**
     * Give the values of the game to the stock of the first player.
     * 
     * @param stock The stock of the player in the play.
     */
    public void give(Stock stock)
    {
        give(0, stock);
    }

    /**
     * Give the values of the game to the stock of a player at the start of a stage, or after a continue: the hit
     * points full.
     * 
     * @param player The index of the player.
     * @param stock The stock of the player in the play.
     */
    public void give(int player, Stock stock)
    {
        players[player].give(stock);
        stock.setAmulet(amuletKept);
    }

    /**
     * Take back the values of the stock of a game of one player.
     * 
     * @param stock The stock of the player in the play.
     */
    public void take(Stock stock)
    {
        take(List.of(stock));
    }

    /**
     * Take back the values of the stocks of the players: at a checkpoint and at the end of a stage. The amulet of one
     * is the amulet of all. A player without a try left has one again: he plays the next stage.
     * 
     * @param stocks The stock of each player in the play, by index.
     */
    public void take(List<Stock> stocks)
    {
        boolean amulet = false;
        for (int player = 0; player < players.length; player++)
        {
            final Stock stock = stocks.get(player);
            players[player].take(stock, stock.getLives() + 1);
            amulet |= stock.hasAmulet();
        }
        amuletKept = amulet;
    }

    /**
     * Tell if the game is over for a player: no try left at the end of his death (game-loop.md, "Game over and
     * continue", {@code numLives} = -1).
     * 
     * @param stock The stock of the player.
     * @return {@code true} if the game is over.
     */
    public static boolean isGameOver(Stock stock)
    {
        return stock.getLives() < 0;
    }

    /**
     * Go on after a game over: with a continue left, it is spent, the crystals are 0, the tries those of the
     * difficulty and the stage goes on from its start without a load; else the game starts again from its first
     * stage (game-loop.md, "Game over and continue"). The farthest checkpoint is forgotten in both cases; after a
     * continue the checkpoints already used stay used (docs/game.md, "Open points").
     * 
     * @return {@code true} if a continue is spent, {@code false} for a new game.
     */
    public boolean useContinue()
    {
        final boolean used = continues > 0;
        if (used)
        {
            continues--;
            for (final StockKept player : players)
            {
                player.crystals = 0;
                player.tries = difficulty.tries();
            }
            checkpoint = LevelProgress.NO_ORDER;
        }
        else
        {
            newGame();
        }
        return used;
    }

    /**
     * Choose the link of the stage taken by an exit: the link whose stage plays the level the exit leads to, else the
     * first {@link LinkKind#NEXT}, else the first link. A link of condition counts only when it is met.
     * 
     * @param exitLevel The level the exit leads to, {@code null} if unknown.
     * @param levelOf The level file of a stage of the story, by the id of the stage.
     * @return The link, {@code null} if the stage has none.
     */
    public StoryLink chooseLink(ResourceKey exitLevel, Function<String, ResourceKey> levelOf)
    {
        StoryLink next = null;
        StoryLink first = null;
        for (final StoryLink link : getStage().links())
        {
            if (isMet(link))
            {
                if (exitLevel != null && !link.isEnd() && exitLevel.equals(levelOf.apply(link.to())))
                {
                    return link;
                }
                if (next == null && link.kind() == LinkKind.NEXT)
                {
                    next = link;
                }
                if (first == null)
                {
                    first = link;
                }
            }
        }
        return next != null ? next : first;
    }

    /**
     * Tell if a link may be taken.
     * 
     * @param link The link.
     * @return {@code true} if it has no condition, or its condition is met.
     */
    private boolean isMet(StoryLink link)
    {
        return link.kind() != LinkKind.CONDITION || AMULET.equals(link.condition()) && amuletKept;
    }

    /**
     * Go to the stage of a link, from its start; the end of the story when the link leads nowhere.
     * 
     * @param link The link taken.
     */
    public void follow(StoryLink link)
    {
        checkpoint = LevelProgress.NO_ORDER;
        returned = !amuletKept && link != null && link.kind() == LinkKind.RETURN;
        if (link == null || link.isEnd())
        {
            ended = true;
        }
        else
        {
            stage = link.to();
        }
    }

    /**
     * Jump to a stage from its start: the stage keys of the cheat mode (game-loop.md, "Cheat mode", "Jump to a
     * stage"). The stock is kept: take it before.
     * 
     * @param id The id of the stage in the story.
     * @throws IllegalArgumentException If the story has no such stage.
     */
    public void jump(String id)
    {
        if (story.getStage(id) == null)
        {
            throw new IllegalArgumentException("No stage " + id);
        }
        checkpoint = LevelProgress.NO_ORDER;
        returned = false;
        stage = id;
        ended = false;
    }

    /**
     * Go on after the victory over a boss: from a stage, through its link to its boss part
     * ({@link Passage#SEAMLESS}), then the link {@link LinkKind#BOSS_VICTORY} of the boss part, else the link chosen
     * as by an exit; the end of the story when there is none.
     * 
     * @return The link followed, {@code null} if there is none.
     */
    public StoryLink followBossVictory()
    {
        final StoryLink seamless = BossLinks.getLink(story, getStage().stage());
        if (seamless != null)
        {
            stage = seamless.to();
        }
        StoryLink victory = null;
        for (final StoryLink link : getStage().links())
        {
            if (victory == null && link.kind() == LinkKind.BOSS_VICTORY)
            {
                victory = link;
            }
        }
        final StoryLink followed = victory != null ? victory : chooseLink(null, id -> null);
        follow(followed);
        return followed;
    }

    /**
     * Get the story.
     * 
     * @return The story.
     */
    public StoryFile getStory()
    {
        return story;
    }

    /**
     * Get the difficulty.
     * 
     * @return The difficulty.
     */
    public DifficultyFile getDifficulty()
    {
        return difficulty;
    }

    /**
     * Get the stage reached.
     * 
     * @return The stage of the story.
     */
    public StoryStage getStage()
    {
        return story.getStage(stage);
    }

    /**
     * Get the farthest checkpoint of the stage reached.
     * 
     * @return The order of the checkpoint, {@link LevelProgress#NO_ORDER} for the start of the stage.
     */
    public int getCheckpoint()
    {
        return checkpoint;
    }

    /**
     * Keep the farthest checkpoint of the stage.
     * 
     * @param checkpoint The order of the checkpoint, {@link LevelProgress#NO_ORDER} for the start of the stage.
     */
    public void setCheckpoint(int checkpoint)
    {
        this.checkpoint = checkpoint;
    }

    /**
     * Get the count of players.
     * 
     * @return The count.
     */
    public int getPlayers()
    {
        return players.length;
    }

    /**
     * Get what a player keeps, as a stock.
     * 
     * @param player The index of the player.
     * @return A new stock, as {@link #give(int, Stock)} fills it.
     */
    public Stock getStock(int player)
    {
        final Stock stock = Stock.createNewGame();
        give(player, stock);
        return stock;
    }

    /**
     * Get the most hearts of the first player.
     * 
     * @return The hearts.
     */
    public int getHearts()
    {
        return players[0].hearts;
    }

    /**
     * Get the tries left of the first player.
     * 
     * @return The tries, at least 1.
     */
    public int getTries()
    {
        return players[0].tries;
    }

    /**
     * Get the continues left.
     * 
     * @return The continues.
     */
    public int getContinues()
    {
        return continues;
    }

    /**
     * Get the crystals of the first player.
     * 
     * @return The crystals.
     */
    public int getCrystals()
    {
        return players[0].crystals;
    }

    /**
     * Get the sword level of the first player.
     * 
     * @return The sword, from 1.
     */
    public int getSword()
    {
        return players[0].sword;
    }

    /**
     * Get the points.
     * 
     * @return The points.
     */
    public long getPoints()
    {
        return points;
    }

    /**
     * Tell if the hero has the amulet.
     * 
     * @return {@code true} with the amulet.
     */
    public boolean hasAmulet()
    {
        return amuletKept;
    }

    /**
     * Tell if the stage was entered by the way back of a secret stage ({@link LinkKind#RETURN}).
     * 
     * @return {@code true} after the secret stage.
     */
    public boolean isReturned()
    {
        return returned;
    }

    /**
     * Set if the stage was entered by the way back of a secret stage, from a saved game.
     * 
     * @param returned {@code true} after the secret stage.
     */
    public void setReturned(boolean returned)
    {
        this.returned = returned;
    }

    /**
     * Tell if the stage starts at its place of the way back of its secret stage, where its exits are plain checkpoints:
     * with the amulet as in the original (game-loop.md, "Start position and checkpoints"), or after a secret stage
     * without prize, the cave of the beginner (docs/remake/beginner.md, "The chain").
     * 
     * @return {@code true} to start there.
     */
    public boolean isAtReturn()
    {
        return amuletKept || returned;
    }

    /**
     * Tell if the last stage of the story is ended.
     * 
     * @return {@code true} at the end of the story.
     */
    public boolean isEnded()
    {
        return ended;
    }
}
