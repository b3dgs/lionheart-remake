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
 * given to the play of each stage by {@link #give(Stock)} and taken back by {@link #take(Stock)}.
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
    /** The most hearts. */
    private int hearts;
    /** The tries left. */
    private int tries;
    /** The continues left. */
    private int continues;
    /** The crystals. */
    private int crystals;
    /** The sword level. */
    private int sword;
    /** The points. */
    private long points;
    /** {@code true} with the amulet. */
    private boolean amuletKept;
    /** {@code true} if the stage was entered by the way back of a secret stage without prize. */
    private boolean returned;
    /** {@code true} once the last stage is ended. */
    private boolean ended;

    /**
     * Start a new game.
     * 
     * @param story The story, played with the chain of the levels of the difficulty
     *            ({@link StoryFile#getChain(String)}).
     * @param difficulty The difficulty.
     */
    public StoryRun(StoryFile story, DifficultyFile difficulty)
    {
        super();

        this.story = story.getChain(difficulty.levels());
        this.difficulty = difficulty;
        newGame();
    }

    /**
     * Go on from a saved game (requirement P2).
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
        if (run.story.getStage(stage) != null)
        {
            run.stage = stage;
            run.checkpoint = checkpoint;
            run.hearts = Math.clamp(stock.getHearts(), 1, DifficultyFile.MAX_HEARTS);
            run.sword = stock.getSword();
            run.crystals = stock.getCrystals();
            run.amuletKept = stock.hasAmulet();
            run.tries = Math.max(1, tries);
            run.continues = Math.max(0, continues);
            run.points = points;
        }
        return run;
    }

    /**
     * Start the game again from the first stage, with the values of the difficulty.
     */
    public void newGame()
    {
        stage = story.start();
        checkpoint = LevelProgress.NO_ORDER;
        hearts = difficulty.hearts();
        tries = difficulty.tries();
        continues = difficulty.continues();
        crystals = 0;
        sword = story.sword();
        points = 0L;
        amuletKept = false;
        returned = false;
        ended = false;
    }

    /**
     * Give the values of the game to the stock of a player at the start of a stage, or after a continue: the hit
     * points full.
     * 
     * @param stock The stock of the player in the play.
     */
    public void give(Stock stock)
    {
        stock.setHearts(hearts);
        stock.setHitPoints(hearts);
        stock.setLives(tries - 1);
        stock.setSword(sword);
        stock.setCrystals(crystals);
        stock.setAmulet(amuletKept);
    }

    /**
     * Take back the values of the stock of a player: at a checkpoint and at the end of a stage.
     * 
     * @param stock The stock of the player in the play.
     */
    public void take(Stock stock)
    {
        hearts = stock.getHearts();
        tries = Math.max(1, stock.getLives() + 1);
        sword = stock.getSword();
        crystals = stock.getCrystals();
        amuletKept = stock.hasAmulet();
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
     * stage (game-loop.md, "Game over and continue"). The farthest checkpoint is forgotten in both cases, so every
     * checkpoint of the stage counts again (docs/game.md, "Open points").
     * 
     * @return {@code true} if a continue is spent, {@code false} for a new game.
     */
    public boolean useContinue()
    {
        final boolean used = continues > 0;
        if (used)
        {
            continues--;
            crystals = 0;
            tries = difficulty.tries();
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
     * Get the most hearts.
     * 
     * @return The hearts.
     */
    public int getHearts()
    {
        return hearts;
    }

    /**
     * Get the tries left.
     * 
     * @return The tries, at least 1.
     */
    public int getTries()
    {
        return tries;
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
     * Get the crystals.
     * 
     * @return The crystals.
     */
    public int getCrystals()
    {
        return crystals;
    }

    /**
     * Get the sword level.
     * 
     * @return The sword, from 1.
     */
    public int getSword()
    {
        return sword;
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
