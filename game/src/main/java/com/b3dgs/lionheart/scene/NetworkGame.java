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

import java.util.List;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.network.GameKind;
import com.b3dgs.lionheart.network.NetworkStories;
import com.b3dgs.lionheart.network.StageOrder;
import com.b3dgs.lionheart.stage.DifficultyFile;
import com.b3dgs.lionheart.stage.Passage;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryStage;
import com.b3dgs.lionheart.view.ViewMode;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * What is played over the network, a kind of game, a story and a difficulty, and the numbers of its stages: only
 * numbers are sent, each one looked up in the files of the machine that receives it and refused when it is not there.
 *
 * @param kind The kind of game.
 * @param story The story.
 * @param difficulty The difficulty.
 */
record NetworkGame(GameKind kind, ResourceKey story, ResourceKey difficulty)
{
    /** Players of a network game. */
    static final int PLAYERS = 2;
    /** The view of each player, the same on both machines whatever their screens and their options. */
    static final ViewSize VIEW = new ViewSize(ViewMode.WIDE.getMaxWidth(), ViewMode.WIDE.getHeight());

    /**
     * Read the game of an order.
     * 
     * @param resources The resources of the game.
     * @param order The order received.
     * @return The game, {@code null} if this machine does not have it.
     */
    static NetworkGame read(Resources resources, StageOrder order)
    {
        final List<ResourceKey> stories = NetworkStories.load(resources);
        if (order.story() >= stories.size())
        {
            return null;
        }
        final ResourceKey story = stories.get(order.story());
        final boolean known = NetworkStories.VERSUS.equals(story) == (order.kind() == GameKind.VERSUS);
        final List<ResourceKey> difficulties = StoryFile.load(resources, story).difficulties();
        return known && order.difficulty() < difficulties.size()
            ? new NetworkGame(order.kind(), story, difficulties.get(order.difficulty()))
            : null;
    }

    /**
     * Get the stages of the game, in their order.
     * 
     * @param resources The resources of the game.
     * @return The stages.
     */
    private List<StoryStage> getStages(Resources resources)
    {
        return StoryFile.load(resources, story).getChain(DifficultyFile.load(resources, difficulty).levels()).stages();
    }

    /**
     * Write the order of a stage.
     * 
     * @param resources The resources of the game.
     * @param epoch The number of the stage in the game.
     * @param start How the stage starts.
     * @param passage How it follows the last one, {@code null} for a loading picture.
     * @return The order.
     */
    StageOrder order(Resources resources, int epoch, StageStart start, Passage passage)
    {
        final List<StoryStage> stages = getStages(resources);
        int index = 0;
        for (int i = 0; i < stages.size(); i++)
        {
            if (stages.get(i).stage().equals(start.stage()))
            {
                index = i;
            }
        }
        return new StageOrder(epoch,
                              kind,
                              NetworkStories.load(resources).indexOf(story),
                              Math.max(0, StoryFile.load(resources, story).difficulties().indexOf(difficulty)),
                              index,
                              start.checkpoint(),
                              start.amulet(),
                              passage == null ? 0 : passage.ordinal() + 1,
                              false);
    }

    /**
     * Read how the stage of an order starts.
     * 
     * @param resources The resources of the game.
     * @param order The order received.
     * @return The start, {@code null} if this machine does not have the stage. A point that the stage does
     *         not have is its start ({@link StageProgress#setOrder(int)}).
     */
    StageStart readStart(Resources resources, StageOrder order)
    {
        final List<StoryStage> stages = getStages(resources);
        if (order.stage() >= stages.size())
        {
            return null;
        }
        final DifficultyFile played = DifficultyFile.load(resources, difficulty);
        final ResourceKey stage = stages.get(order.stage()).stage();
        return new StageStart(stage,
                              played.levels(),
                              played.strength(),
                              order.checkpoint(),
                              false,
                              story,
                              order.amulet());
    }

    /**
     * Read how the stage of an order follows the last one.
     * 
     * @param order The order received.
     * @return The passage, {@code null} for a loading picture.
     */
    static Passage readPassage(StageOrder order)
    {
        final int index = order.passage() - 1;
        return index >= 0 && index < Passage.values().length ? Passage.values()[index] : null;
    }
}
